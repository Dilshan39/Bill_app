package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.CalmLedgerDatabase
import com.example.data.repository.OfflineFirstCalmLedgerRepository
import com.example.settings.AppThemeMode
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.DebtsScreen
import com.example.ui.theme.CalmLedgerTheme
import com.example.viewmodel.BillsViewModel
import com.example.viewmodel.DebtsViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BillsAndDebtsComposeUiRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var database: CalmLedgerDatabase
  private lateinit var repository: OfflineFirstCalmLedgerRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    database =
      Room.inMemoryDatabaseBuilder(context, CalmLedgerDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository = OfflineFirstCalmLedgerRepository(database)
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
  fun billsScreen_createEditSearchFilterAndDeleteWithConfirmation() {
    val billsViewModel = BillsViewModel(repository)
    composeTestRule.setContent {
      CalmLedgerTheme(themeMode = AppThemeMode.MINT_IVORY) {
        BillsScreen(viewModel = billsViewModel)
      }
    }

    waitForTag("bills_screen")
    composeTestRule.onNodeWithTag("add_bill_fab").performClick()
    waitForTag("bill_form_title_input")

    composeTestRule.onNodeWithTag("bill_form_title_input").performTextInput("City Water Bill")
    composeTestRule.onNodeWithTag("bill_form_target_input").performTextInput("1500")
    composeTestRule.onNodeWithTag("bill_form_paid_input").performTextClearance()
    composeTestRule.onNodeWithTag("bill_form_paid_input").performTextInput("1109")
    composeTestRule.onNodeWithTag("bill_form_submit_button").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithText("City Water Bill").assertIsDisplayed()
          true
        }
        .getOrDefault(false)
    }
    composeTestRule.onNodeWithText("Remaining: Rs. 391 / Rs. 1,500").assertIsDisplayed()
    composeTestRule.onNodeWithText("Paid: Rs. 1,109").assertIsDisplayed()

    // Search filters out non-matching query and restores on clear
    composeTestRule.onNodeWithTag("bills_search_input").performTextInput("Nonexistent")
    waitForTag("bills_empty_card")
    composeTestRule.onNodeWithTag("bills_search_input").performTextClearance()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithText("City Water Bill").assertIsDisplayed()
          true
        }
        .getOrDefault(false)
    }

    // Edit the bill title via Edit button on card
    val billId =
      (billsViewModel.uiState.value as com.example.viewmodel.UiState.Success)
        .data.items.first().billId
    composeTestRule.onNodeWithTag("edit_bill_$billId").performScrollTo().performClick()
    waitForTag("bill_form_title_input")
    composeTestRule.onNodeWithTag("bill_form_title_input").performTextClearance()
    composeTestRule.onNodeWithTag("bill_form_title_input").performTextInput("Main Shop Water")
    composeTestRule.onNodeWithTag("bill_form_submit_button").performScrollTo().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithText("Main Shop Water").assertIsDisplayed()
          true
        }
        .getOrDefault(false)
    }

    // Delete requires confirmation dialog (scroll card above bottom-right FAB first)
    composeTestRule.onNodeWithTag("bills_screen").performTouchInput {
      val centerX = center.x
      down(androidx.compose.ui.geometry.Offset(centerX, bottom - 40f))
      moveTo(androidx.compose.ui.geometry.Offset(centerX, top + 40f))
      up()
    }
    composeTestRule.onNodeWithTag("delete_bill_$billId").performClick()
    waitForTag("confirm_delete_bill_button")
    composeTestRule.onNodeWithTag("confirm_delete_bill_button").performClick()
    waitForTag("bills_empty_card")
  }

  @Test
  fun debtsScreen_createDisplayAndDeleteConfirmationWorks() {
    val debtsViewModel = DebtsViewModel(repository)
    composeTestRule.setContent {
      CalmLedgerTheme(themeMode = AppThemeMode.OCEAN_MIST) {
        DebtsScreen(viewModel = debtsViewModel)
      }
    }

    waitForTag("debts_screen")
    composeTestRule.onNodeWithTag("add_debt_fab").performClick()
    waitForTag("debt_form_lender_input")

    composeTestRule.onNodeWithTag("debt_form_lender_input").performTextInput("Kasun Perera")
    composeTestRule.onNodeWithTag("debt_form_original_input").performTextInput("5000")
    composeTestRule.onNodeWithTag("debt_form_paid_input").performTextClearance()
    composeTestRule.onNodeWithTag("debt_form_paid_input").performTextInput("2000")
    composeTestRule.onNodeWithTag("debt_form_submit_button").performScrollTo().performClick()

    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      runCatching {
          composeTestRule.onNodeWithText("Kasun Perera").assertIsDisplayed()
          true
        }
        .getOrDefault(false)
    }
    composeTestRule.onNodeWithText("Remaining: Rs. 3,000 / Rs. 5,000").assertIsDisplayed()
    composeTestRule.onNodeWithText("Paid: Rs. 2,000").assertIsDisplayed()

    val debtId =
      (debtsViewModel.uiState.value as com.example.viewmodel.UiState.Success)
        .data.items.first().debtId
    composeTestRule.onNodeWithTag("debts_screen").performTouchInput {
      val centerX = center.x
      down(androidx.compose.ui.geometry.Offset(centerX, bottom - 40f))
      moveTo(androidx.compose.ui.geometry.Offset(centerX, top + 40f))
      up()
    }
    composeTestRule.onNodeWithTag("delete_debt_$debtId").performClick()
    waitForTag("confirm_archive_debt_button")
    composeTestRule.onNodeWithTag("confirm_archive_debt_button").performClick()
    waitForTag("debts_empty_card")
  }
}
