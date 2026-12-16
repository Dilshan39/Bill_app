package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.CalmLedgerDatabase
import com.example.data.repository.BillUpsertRequest
import com.example.data.repository.DebtUpsertRequest
import com.example.data.repository.OfflineFirstCalmLedgerRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.BillFrequency
import com.example.domain.DebtCategory
import com.example.domain.PaymentMethod
import com.example.settings.AppThemeMode
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.DailySavingPlannerScreen
import com.example.ui.screens.DebtsScreen
import com.example.ui.screens.TransactionHistoryScreen
import com.example.ui.theme.CalmLedgerTheme
import com.example.utils.DateTimeUtils
import com.example.viewmodel.BillsViewModel
import com.example.viewmodel.DailySavingPlannerViewModel
import com.example.viewmodel.DebtsViewModel
import com.example.viewmodel.TransactionsViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase04ComposeUiRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var database: CalmLedgerDatabase
  private lateinit var repository: OfflineFirstCalmLedgerRepository
  private lateinit var settingsRepository: SettingsRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    database =
      Room.inMemoryDatabaseBuilder(context, CalmLedgerDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository = OfflineFirstCalmLedgerRepository(database)
    val app = context.applicationContext as CalmLedgerApplication
    settingsRepository =
      SettingsRepository(
        preferencesManager = app.appContainer.preferencesManager,
        userSettingsDao = database.userSettingsDao(),
        cloudAuthGateway = com.example.domain.LocalOnlyCloudAuthGateway(),
      )
    runBlocking { repository.ensureDatabaseSeeded() }
  }

  @After
  fun tearDown() {
    database.close()
  }

  private fun waitForTag(tag: String) {
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithTag(tag).assertExists()
          true
        }
        .getOrDefault(false)
    }
  }

  @Test
  fun billsScreen_quickChipsCelebrationPersistsUntilOk_andHistoryEditDeleteWorks() {
    val billId = runBlocking {
      repository.saveOrUpdateBill(
        BillUpsertRequest(
          title = "CEB Electricity",
          categoryId = "cat_bill_utilities",
          targetAmountMinor = 150_000L, // Rs. 1,500
          paidSoFarMinor = 0L,
          dueDateEpochMillis = DateTimeUtils.nowEpochMillis() + 5 * 86_400_000L,
          contactName = "CEB Office",
          contactPhone = "0112345678",
          notes = "",
          frequency = BillFrequency.MONTHLY,
        )
      )
    }

    val billsViewModel = BillsViewModel(repository, settingsRepository)
    composeTestRule.setContent {
      CalmLedgerTheme(themeMode = AppThemeMode.MINT_IVORY) {
        BillsScreen(viewModel = billsViewModel)
      }
    }

    waitForTag("pay_bill_$billId")
    composeTestRule.onNodeWithTag("pay_bill_$billId").performScrollTo().performClick()
    waitForTag("quick_chip_500")

    composeTestRule.onNodeWithTag("quick_chip_500").performClick()
    composeTestRule.onNodeWithTag("payment_amount_input").assertTextContains("500")
    composeTestRule.onNodeWithTag("payment_method_bank_transfer").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("payment_submit_button").performScrollTo().performClick()

    // Celebration popup must appear and stay visible until OK is clicked
    waitForTag("payment_celebration_dialog")
    composeTestRule.onNodeWithTag("celebration_sticker_badge").assertIsDisplayed()
    composeTestRule.onNodeWithText("+ Rs. 500 Added").assertIsDisplayed()
    composeTestRule.onNodeWithTag("celebration_ok_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithTag("payment_celebration_dialog").assertDoesNotExist()
          true
        }
        .getOrDefault(false)
    }

    // Card reflects updated balance
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithText("Remaining: Rs. 1,000 / Rs. 1,500").assertExists()
          true
        }
        .getOrDefault(false)
    }

    // Expand card payment history, verify entry, then edit amount to Rs. 1,500
    composeTestRule.onNodeWithTag("expand_history_bill_$billId").performScrollTo().performClick()
    val paymentId =
      (billsViewModel.uiState.value as UiState.Success).data.items.first().payments.first().id
    waitForTag("edit_payment_$paymentId")
    composeTestRule.onNodeWithTag("edit_payment_$paymentId").performScrollTo().performClick()
    waitForTag("edit_payment_amount_input")
    composeTestRule.onNodeWithTag("edit_payment_amount_input").performTextClearance()
    composeTestRule.onNodeWithTag("edit_payment_amount_input").performTextInput("1500")
    composeTestRule.onNodeWithTag("edit_payment_save_button").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithText("Remaining: Rs. 0 / Rs. 1,500").assertExists()
          true
        }
        .getOrDefault(false)
    }

    // Delete payment transaction and verify balance restores (swipe up so FAB doesn't overlap bottom-right delete icon)
    composeTestRule.onNodeWithTag("bills_screen").performTouchInput { swipeUp() }
    composeTestRule.onNodeWithTag("delete_payment_$paymentId").performScrollTo().performClick()
    waitForTag("confirm_delete_payment_button")
    composeTestRule.onNodeWithTag("confirm_delete_payment_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithText("Remaining: Rs. 1,500 / Rs. 1,500").assertExists()
          true
        }
        .getOrDefault(false)
    }
  }

  @Test
  fun debtsScreen_overpaymentConfirmation_andReceiptPreviewWorks() {
    val debtId = runBlocking {
      repository.saveOrUpdateDebt(
        DebtUpsertRequest(
          lenderName = "Nimal Fernando",
          debtCategory = DebtCategory.BORROWED_FROM_PERSON,
          originalAmountMinor = 200_000L, // Rs. 2,000
          paidAmountMinor = 50_000L, // Rs. 500
          dueDateEpochMillis = DateTimeUtils.nowEpochMillis() + 86_400_000L,
          contactNumber = "0771234567",
          interestRateBps = 0,
          installmentAmountMinor = null,
          notes = "",
        )
      )
    }

    val debtsViewModel = DebtsViewModel(repository, settingsRepository)
    composeTestRule.setContent {
      CalmLedgerTheme(themeMode = AppThemeMode.SLATE_MIDNIGHT) {
        DebtsScreen(viewModel = debtsViewModel)
      }
    }

    waitForTag("pay_debt_$debtId")
    composeTestRule.onNodeWithTag("pay_debt_$debtId").performScrollTo().performClick()
    waitForTag("payment_amount_input")

    // Entering Rs. 2,000 when Rs. 1,500 remains triggers overpayment confirmation dialog
    composeTestRule.onNodeWithTag("payment_amount_input").performTextInput("2000")
    composeTestRule.onNodeWithTag("payment_submit_button").performScrollTo().performClick()
    waitForTag("confirm_overpayment_button")
    composeTestRule.onNodeWithTag("confirm_overpayment_button").performClick()

    waitForTag("payment_celebration_dialog")
    composeTestRule.onNodeWithText("Overpaid Credit").assertExists()
    composeTestRule.onNodeWithTag("celebration_ok_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithTag("payment_celebration_dialog").assertDoesNotExist()
          true
        }
        .getOrDefault(false)
    }

    // Open Notify receipt preview and verify pre-filled contact phone and receipt fields
    composeTestRule.onNodeWithTag("notify_debt_$debtId").performScrollTo().performClick()
    waitForTag("receipt_phone_input")
    composeTestRule.onNodeWithTag("receipt_phone_input").assertTextContains("0771234567")
    composeTestRule
      .onNodeWithTag("receipt_message_input")
      .assertTextContains("Nimal Fernando", substring = true)
    composeTestRule.onNodeWithTag("share_whatsapp_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("share_sms_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("share_sheet_button").assertIsDisplayed()
  }

  @Test
  fun dailySavingPlannerScreen_logsDailySaving_updatesStreak_andKeepsObligationsUntouched() {
    val billId = runBlocking {
      repository.saveOrUpdateBill(
        BillUpsertRequest(
          title = "Shop Rent",
          categoryId = "cat_bill_housing",
          targetAmountMinor = 300_000L, // Rs. 3,000
          paidSoFarMinor = 0L,
          dueDateEpochMillis = DateTimeUtils.nowEpochMillis() + 10 * 86_400_000L,
          contactName = "",
          contactPhone = "",
          notes = "",
          frequency = BillFrequency.MONTHLY,
        )
      )
    }

    val viewModel = DailySavingPlannerViewModel(repository, settingsRepository)
    composeTestRule.setContent {
      CalmLedgerTheme(themeMode = AppThemeMode.OCEAN_MIST) {
        DailySavingPlannerScreen(viewModel = viewModel)
      }
    }

    waitForTag("add_daily_saving_fab")
    composeTestRule.onNodeWithTag("add_daily_saving_fab").performClick()
    waitForTag("daily_quick_500")
    composeTestRule.onNodeWithTag("daily_saving_amount_input").performTextClearance()
    composeTestRule.onNodeWithTag("daily_quick_500").performClick()
    composeTestRule.onNodeWithTag("daily_saving_submit_button").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule
            .onNodeWithTag("daily_saved_today_value")
            .assertTextContains("Rs. 500", substring = true)
          true
        }
        .getOrDefault(false)
    }
    composeTestRule.onNodeWithText("1 day").performScrollTo().assertIsDisplayed()

    val billCycle = runBlocking { database.billDao().getBillWithCyclesById(billId)!!.cycles.first() }
    assertEquals(0L, billCycle.paidAmountMinor)
    assertEquals(300_000L, billCycle.expectedAmountMinor)
  }

  @Test
  fun transactionHistoryScreen_searchAndFilterByTypeAndMethodWorks() {
    runBlocking {
      val now = DateTimeUtils.nowEpochMillis()
      val billId =
        repository.saveOrUpdateBill(
          BillUpsertRequest(
            title = "Fiber Internet",
            categoryId = "cat_bill_connectivity",
            targetAmountMinor = 200_000L,
            paidSoFarMinor = 0L,
            dueDateEpochMillis = now + 86_400_000L,
            contactName = "",
            contactPhone = "",
            notes = "",
            frequency = BillFrequency.MONTHLY,
          )
        )
      val cycleId = database.billDao().getBillWithCyclesById(billId)!!.cycles.first().id
      repository.recordBillPaymentTransaction(
        cycleId = cycleId,
        amountMinor = 80_000L,
        paymentMethod = PaymentMethod.CASH,
        paidAtEpochMillis = now,
        note = "SLT Cash",
        clientRequestKey = "tx-bill-1",
      )

      val debtId =
        repository.saveOrUpdateDebt(
          DebtUpsertRequest(
            lenderName = "Sampath Bank",
            debtCategory = DebtCategory.BUSINESS_LOAN,
            originalAmountMinor = 500_000L,
            paidAmountMinor = 0L,
            dueDateEpochMillis = now + 172_800_000L,
            contactNumber = "0112303050",
            interestRateBps = 0,
            installmentAmountMinor = null,
            notes = "",
          )
        )
      repository.recordDebtPaymentTransaction(
        debtId = debtId,
        amountMinor = 120_000L,
        paymentMethod = PaymentMethod.CARD,
        paidAtEpochMillis = now + 1000L,
        note = "Visa settlement",
        clientRequestKey = "tx-debt-1",
      )
    }

    val txViewModel = TransactionsViewModel(repository)
    composeTestRule.setContent {
      CalmLedgerTheme(themeMode = AppThemeMode.MINT_IVORY) {
        TransactionHistoryScreen(viewModel = txViewModel)
      }
    }

    waitForTag("transaction_history_screen")
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithText("2 matching transaction(s)").assertIsDisplayed()
          true
        }
        .getOrDefault(false)
    }

    composeTestRule.onNodeWithTag("transaction_history_screen").performScrollToNode(hasText("Sampath Bank"))
    composeTestRule.onNodeWithText("Sampath Bank").assertIsDisplayed()
    composeTestRule.onNodeWithTag("transaction_history_screen").performScrollToNode(hasText("Fiber Internet"))
    composeTestRule.onNodeWithText("Fiber Internet").assertIsDisplayed()

    composeTestRule.onNodeWithTag("transaction_history_screen").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("tx_filter_bills").performClick()
    composeTestRule.onNodeWithText("Fiber Internet").assertIsDisplayed()
    composeTestRule.onNodeWithText("Sampath Bank").assertDoesNotExist()

    composeTestRule.onNodeWithTag("transaction_history_screen").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("tx_filter_card").performScrollTo().performClick()
    composeTestRule.onNodeWithText("Sampath Bank").assertIsDisplayed()
    composeTestRule.onNodeWithText("Fiber Internet").assertDoesNotExist()

    composeTestRule.onNodeWithTag("transaction_history_screen").performScrollToIndex(0)
    composeTestRule.onNodeWithTag("tx_filter_all").performScrollTo().performClick()
    composeTestRule.onNodeWithTag("transaction_history_screen").performScrollToIndex(0)
    composeTestRule.onNodeWithTag("transactions_search_input").performTextInput("Sampath")
    composeTestRule.onNodeWithText("Sampath Bank").assertIsDisplayed()
    composeTestRule.onNodeWithText("Fiber Internet").assertDoesNotExist()
  }
}
