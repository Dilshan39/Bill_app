package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.CalmLedgerDatabase
import com.example.data.repository.OfflineFirstCalmLedgerRepository
import com.example.domain.BillFrequency
import com.example.domain.DebtCategory
import com.example.domain.ObligationDisplayStatus
import com.example.domain.ObligationFilter
import com.example.domain.ObligationSort
import com.example.utils.DateTimeUtils
import com.example.viewmodel.BillsViewModel
import com.example.viewmodel.DebtsViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BillsAndDebtsViewModelRobolectricTest {

  private val mainDispatcher = UnconfinedTestDispatcher()
  private lateinit var database: CalmLedgerDatabase
  private lateinit var repository: OfflineFirstCalmLedgerRepository

  @Before
  fun setUp() {
    Dispatchers.setMain(mainDispatcher)
    val context = ApplicationProvider.getApplicationContext<Context>()
    database =
      Room.inMemoryDatabaseBuilder(context, CalmLedgerDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    repository = OfflineFirstCalmLedgerRepository(database)
  }

  @After
  fun tearDown() {
    database.close()
    Dispatchers.resetMain()
  }

  @Test
  fun billsAndDebtsViewModels_validateInputs_editSafely_andUpdateDashboard() = runTest {
    repository.ensureDatabaseSeeded()

    val billsVm = BillsViewModel(repository)
    val debtsVm = DebtsViewModel(repository)

    // Keep stateIn active via background collectors
    val billsCollector = backgroundScope.launch { billsVm.uiState.collect {} }
    val debtsCollector = backgroundScope.launch { debtsVm.uiState.collect {} }

    // Wait for initial seeded state
    val initialBills =
      billsVm.uiState.first { it is UiState.Success && it.data.categories.size == 9 } as UiState.Success
    assertEquals(0, initialBills.data.totalBillsCount)

    // 1. Bill form validation rejects empty name, negative target, negative paid
    billsVm.openAddBillSheet()
    billsVm.onTitleChanged("   ")
    billsVm.onTargetAmountChanged("-50")
    billsVm.onPaidSoFarChanged("-10")
    billsVm.submitBillForm()

    assertNotNull(billsVm.formState.value.titleError)
    assertNotNull(billsVm.formState.value.targetAmountError)
    assertNotNull(billsVm.formState.value.paidSoFarError)

    // 2. Valid bill with 0 paid and Custom recurrence
    val futureDate = DateTimeUtils.nowEpochMillis() + (10L * 86_400_000L)
    billsVm.onTitleChanged("Shop Lease Rent")
    billsVm.onCategorySelected("cat_bill_housing")
    billsVm.onTargetAmountChanged("1500")
    billsVm.onPaidSoFarChanged("0")
    billsVm.onDueDateSelected(futureDate)
    billsVm.onFrequencySelected(BillFrequency.CUSTOM)
    billsVm.onCustomIntervalChanged("14")
    billsVm.onContactNameChanged("Mr. Perera")
    billsVm.onContactPhoneChanged("0770001122")
    billsVm.onNotesChanged("Pay before noon")
    billsVm.submitBillForm()

    val afterBillAdd =
      billsVm.uiState.first { it is UiState.Success && it.data.totalBillsCount == 1 } as UiState.Success
    val addedBill = afterBillAdd.data.items.first()
    assertEquals("Shop Lease Rent", addedBill.title)
    assertEquals("Shop Rent", addedBill.categoryName)
    assertEquals(150_000L, addedBill.metrics.remainingMinor)
    assertEquals(0L, addedBill.metrics.paidMinor)
    assertNull(billsVm.formState.value.titleError)

    // 3. Edit the bill to overpaid (Rs. 2,000 paid on Rs. 1,500 target) -> remaining 0, overpaid 500
    billsVm.openEditBillSheet(addedBill)
    billsVm.onPaidSoFarChanged("2000")
    billsVm.submitBillForm()

    val afterBillEdit =
      billsVm.uiState.first {
        it is UiState.Success &&
          it.data.items.firstOrNull()?.metrics?.displayStatus == ObligationDisplayStatus.COMPLETED
      } as UiState.Success
    val editedBill = afterBillEdit.data.items.first()
    assertEquals(0L, editedBill.metrics.remainingMinor)
    assertEquals(50_000L, editedBill.metrics.overpaidMinor)

    // 4. Debt form validation rejects negative paid & invalid interest; saves valid Business Loan
    debtsVm.openAddDebtSheet()
    debtsVm.onLenderNameChanged("")
    debtsVm.onOriginalAmountChanged("0")
    debtsVm.onPaidAmountChanged("-5")
    debtsVm.onInterestRateChanged("-1")
    debtsVm.submitDebtForm()

    assertNotNull(debtsVm.formState.value.lenderNameError)
    assertNotNull(debtsVm.formState.value.originalAmountError)
    assertNotNull(debtsVm.formState.value.paidAmountError)
    assertNotNull(debtsVm.formState.value.interestRateError)

    debtsVm.onDebtCategorySelected(DebtCategory.BUSINESS_LOAN)
    debtsVm.onLenderNameChanged("HNB SME")
    debtsVm.onOriginalAmountChanged("10000")
    debtsVm.onPaidAmountChanged("2500")
    debtsVm.onDueDateSelected(futureDate)
    debtsVm.onContactNumberChanged("0112462462")
    debtsVm.onInterestRateChanged("11.5")
    debtsVm.onInstallmentAmountChanged("1250")
    debtsVm.onNotesChanged("Working capital")
    debtsVm.submitDebtForm()

    val afterDebtAdd =
      debtsVm.uiState.first { it is UiState.Success && it.data.totalDebtsCount == 1 } as UiState.Success
    val addedDebt = afterDebtAdd.data.items.first()
    assertEquals("HNB SME", addedDebt.lenderName)
    assertEquals(DebtCategory.BUSINESS_LOAN, addedDebt.debtCategory)
    assertEquals(750_000L, addedDebt.metrics.remainingMinor)
    assertEquals(1150, addedDebt.interestRateBps)

    // 5. Dashboard summary reflects live updates (bill completed = 0 pending, debt remaining = Rs. 7,500)
    val overview = repository.observeOverviewSummary().first()
    assertEquals(0L, overview.pendingBillsMinor)
    assertEquals(750_000L, overview.activeOwedByMeMinor)
    assertEquals(750_000L, overview.totalRemainingObligationsMinor)

    // 6. Search, Filter, and Sort on Bills & Debts
    billsVm.onSearchQueryChanged("Lease")
    val searchMatch =
      billsVm.uiState.first { it is UiState.Success && it.data.searchQuery == "Lease" } as UiState.Success
    assertEquals(1, searchMatch.data.items.size)

    billsVm.onFilterSelected(ObligationFilter.UNPAID)
    val unpaidBills =
      billsVm.uiState.first {
        it is UiState.Success && it.data.selectedFilter == ObligationFilter.UNPAID
      } as UiState.Success
    assertEquals(0, unpaidBills.data.items.size)

    debtsVm.onCategoryFilterSelected(DebtCategory.BUSINESS_LOAN)
    debtsVm.onSortSelected(ObligationSort.HIGHEST_REMAINING)
    val filteredDebts =
      debtsVm.uiState.first {
        it is UiState.Success && it.data.selectedSort == ObligationSort.HIGHEST_REMAINING
      } as UiState.Success
    assertEquals(1, filteredDebts.data.items.size)

    // 7. Record a quick bill payment, then soft-delete bill & archive debt -> payment history (2 rows) stays intact
    billsVm.onSearchQueryChanged("")
    billsVm.onFilterSelected(ObligationFilter.ALL)
    billsVm.recordQuickBillPayment(editedBill, "100")
    billsVm.requestDeleteBill(editedBill)
    billsVm.confirmDeleteBill()

    debtsVm.requestDeleteDebt(addedDebt)
    debtsVm.confirmDeleteOrArchiveDebt(archiveOnly = true)
    val afterArchive =
      debtsVm.uiState.first { it is UiState.Success && it.data.totalDebtsCount == 0 } as UiState.Success
    assertTrue(afterArchive.data.items.isEmpty())
    assertEquals(2, database.paymentDao().observeAllActive().first().size)

    billsCollector.cancel()
    debtsCollector.cancel()
  }
}
