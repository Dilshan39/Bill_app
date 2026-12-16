package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entities.PaymentEntity
import com.example.ui.components.AnimatedCardEntrance
import com.example.ui.components.CalmEmptyFoundationCard
import com.example.ui.components.CalmLedgerErrorState
import com.example.ui.components.CalmLedgerLoadingState
import com.example.ui.components.CardPrimaryActionRow
import com.example.ui.components.DeleteBillConfirmationDialog
import com.example.ui.components.DeletePaymentConfirmationDialog
import com.example.ui.components.EditPaymentBottomSheet
import com.example.ui.components.ExpandablePaymentHistorySection
import com.example.ui.components.LedgerMetricTile
import com.example.ui.components.ObligationFilterChipsRow
import com.example.ui.components.ObligationProgressBar
import com.example.ui.components.ObligationSearchAndSortBar
import com.example.ui.components.ObligationStatusBadge
import com.example.ui.components.PaymentCelebrationDialog
import com.example.ui.components.ReceiptShareBottomSheet
import com.example.ui.components.RecordPaymentBottomSheet
import com.example.ui.theme.CalmLedgerThemeTokens
import com.example.ui.theme.LedgerNumericSmallStyle
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import com.example.viewmodel.BillCardUiModel
import com.example.viewmodel.BillsViewModel
import com.example.viewmodel.UiState

@Composable
fun BillsScreen(
  viewModel: BillsViewModel,
  modifier: Modifier = Modifier,
  onOpenTransactionHistory: () -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val formState by viewModel.formState.collectAsStateWithLifecycle()
  val selectedDetail by viewModel.selectedBillForDetail.collectAsStateWithLifecycle()
  val pendingDelete by viewModel.pendingDeleteBill.collectAsStateWithLifecycle()
  val paymentSheetState by viewModel.paymentSheetState.collectAsStateWithLifecycle()
  val celebrationState by viewModel.celebrationState.collectAsStateWithLifecycle()
  val paymentEditState by viewModel.paymentEditSheetState.collectAsStateWithLifecycle()
  val pendingDeletePayment by viewModel.pendingDeletePayment.collectAsStateWithLifecycle()
  val receiptSheetState by viewModel.receiptSheetState.collectAsStateWithLifecycle()

  when (val state = uiState) {
    UiState.Loading -> CalmLedgerLoadingState(modifier = modifier)
    is UiState.Error -> CalmLedgerErrorState(message = state.message, modifier = modifier)
    is UiState.Success -> {
      val data = state.data

      if (formState.isVisible) {
        BillFormBottomSheet(
          formState = formState,
          categories = data.categories,
          onDismiss = viewModel::dismissBillSheet,
          onTitleChanged = viewModel::onTitleChanged,
          onCategorySelected = viewModel::onCategorySelected,
          onTargetAmountChanged = viewModel::onTargetAmountChanged,
          onPaidSoFarChanged = viewModel::onPaidSoFarChanged,
          onDueDateSelected = viewModel::onDueDateSelected,
          onContactNameChanged = viewModel::onContactNameChanged,
          onContactPhoneChanged = viewModel::onContactPhoneChanged,
          onNotesChanged = viewModel::onNotesChanged,
          onFrequencySelected = viewModel::onFrequencySelected,
          onCustomIntervalChanged = viewModel::onCustomIntervalChanged,
          onSubmit = viewModel::submitBillForm,
        )
      }

      selectedDetail?.let { detail ->
        BillDetailsBottomSheet(
          item = detail,
          onDismiss = viewModel::dismissBillDetails,
          onEdit = { viewModel.openEditBillSheet(detail) },
          onDelete = { viewModel.requestDeleteBill(detail) },
          onRecordPayment = { amount -> viewModel.recordQuickBillPayment(detail, amount) },
          onOpenFullPayment = { viewModel.openRecordPaymentSheet(detail) },
          onNotify = {
            viewModel.dismissBillDetails()
            viewModel.openReceiptForBill(detail)
          },
        )
      }

      pendingDelete?.let { toDelete ->
        DeleteBillConfirmationDialog(
          billTitle = toDelete.title,
          onConfirmDelete = viewModel::confirmDeleteBill,
          onDismiss = viewModel::dismissDeleteDialog,
        )
      }

      if (paymentSheetState.isVisible) {
        RecordPaymentBottomSheet(
          state = paymentSheetState,
          onDismiss = viewModel::dismissPaymentSheet,
          onAmountChanged = viewModel::onPaymentAmountChanged,
          onQuickAddMinor = viewModel::applyQuickPaymentAdd,
          onPayRemaining = viewModel::applyPayRemaining,
          onMethodSelected = viewModel::onPaymentMethodSelected,
          onDateSelected = viewModel::onPaymentDateSelected,
          onNoteChanged = viewModel::onPaymentNoteChanged,
          onSubmit = viewModel::submitPayment,
          onDismissOverpaymentConfirm = viewModel::dismissOverpaymentConfirm,
        )
      }

      if (paymentEditState.isVisible) {
        EditPaymentBottomSheet(
          state = paymentEditState,
          onDismiss = viewModel::dismissEditPaymentSheet,
          onAmountChanged = viewModel::onEditPaymentAmountChanged,
          onMethodSelected = viewModel::onEditPaymentMethodSelected,
          onDateSelected = viewModel::onEditPaymentDateSelected,
          onNoteChanged = viewModel::onEditPaymentNoteChanged,
          onSubmit = viewModel::submitEditPayment,
        )
      }

      pendingDeletePayment?.let { payment ->
        DeletePaymentConfirmationDialog(
          amountMinor = payment.amountMinor,
          onConfirmDelete = viewModel::confirmDeletePayment,
          onDismiss = viewModel::dismissDeletePaymentDialog,
        )
      }

      if (receiptSheetState.isVisible) {
        ReceiptShareBottomSheet(
          state = receiptSheetState,
          onPhoneChanged = viewModel::onReceiptPhoneChanged,
          onMessageChanged = viewModel::onReceiptMessageChanged,
          onDismiss = viewModel::dismissReceiptSheet,
        )
      }

      celebrationState?.let { celebration ->
        PaymentCelebrationDialog(
          celebration = celebration,
          onOk = viewModel::dismissCelebration,
        )
      }

      Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
          ExtendedFloatingActionButton(
            onClick = viewModel::openAddBillSheet,
            icon = { Icon(imageVector = Icons.Outlined.Add, contentDescription = null) },
            text = { Text(text = stringResource(R.string.bills_add_cta)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.testTag("add_bill_fab"),
          )
        },
      ) { innerPadding ->
        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("bills_screen"),
          contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.bills_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (data.totalBillsCount > 0) {
                  Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Text(
                      text = "${data.items.size} / ${data.totalBillsCount}",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }
                IconButton(
                  onClick = onOpenTransactionHistory,
                  modifier = Modifier.testTag("bills_open_history_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = "Open transaction history",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }

          item {
            AnimatedCardEntrance(modifier = Modifier.widthIn(max = 680.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                LedgerMetricTile(
                  label = stringResource(R.string.home_remaining_bills),
                  formattedAmount = CurrencyFormatter.formatLkr(data.totalPendingMinor),
                  icon = Icons.Outlined.Receipt,
                  modifier = Modifier.weight(1f),
                )
                LedgerMetricTile(
                  label = stringResource(R.string.bills_total_paid),
                  formattedAmount = CurrencyFormatter.formatLkr(data.totalPaidMinor),
                  icon = Icons.Outlined.CheckCircle,
                  accentColor = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          item {
            Column(
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              ObligationSearchAndSortBar(
                query = data.searchQuery,
                onQueryChange = viewModel::onSearchQueryChanged,
                placeholder = stringResource(R.string.bills_search_placeholder),
                selectedSort = data.selectedSort,
                onSortSelected = viewModel::onSortSelected,
                searchTestTag = "bills_search_input",
                sortTestTag = "bills_sort_button",
              )
              ObligationFilterChipsRow(
                selectedFilter = data.selectedFilter,
                onFilterSelected = viewModel::onFilterSelected,
                tagPrefix = "bills_filter",
              )
            }
          }

          if (data.items.isEmpty()) {
            item {
              AnimatedCardEntrance(delayMillis = 40, modifier = Modifier.widthIn(max = 680.dp)) {
                CalmEmptyFoundationCard(
                  icon = Icons.Outlined.Receipt,
                  title =
                    if (data.totalBillsCount == 0) {
                      stringResource(R.string.bills_empty_title)
                    } else {
                      stringResource(R.string.bills_filtered_empty_title)
                    },
                  description =
                    if (data.totalBillsCount == 0) {
                      stringResource(R.string.bills_empty_body)
                    } else {
                      stringResource(R.string.bills_filtered_empty_body)
                    },
                  badgeText = if (data.totalBillsCount == 0) "9 Bill Categories Ready" else null,
                  modifier = Modifier.testTag("bills_empty_card"),
                )
              }
            }
          } else {
            items(data.items, key = { it.billId }) { item ->
              BillCard(
                item = item,
                onClick = { viewModel.openBillDetails(item) },
                onPayClick = { viewModel.openRecordPaymentSheet(item) },
                onNotifyClick = { viewModel.openReceiptForBill(item) },
                onEditClick = { viewModel.openEditBillSheet(item) },
                onDeleteClick = { viewModel.requestDeleteBill(item) },
                onEditPayment = { payment -> viewModel.openEditPaymentSheet(payment, item.title) },
                onDeletePayment = { payment -> viewModel.requestDeletePayment(payment) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BillCard(
  item: BillCardUiModel,
  onClick: () -> Unit,
  onPayClick: () -> Unit,
  onNotifyClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onEditPayment: (PaymentEntity) -> Unit,
  onDeletePayment: (PaymentEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  val cardShape = RoundedCornerShape(24.dp)

  Card(
    modifier =
      modifier
        .clip(cardShape)
        .clickable(onClick = onClick)
        .testTag("bill_card_${item.billId}"),
    shape = cardShape,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header Row: Title + Category + Cycle + Status
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            ) {
              Text(
                text = item.categoryName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
              Text(
                text = "Cycle #${item.cycleNumber}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Text(
              text = "Due ${DateTimeUtils.formatShortDate(item.dueDateEpochMillis)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
        ObligationStatusBadge(status = item.metrics.displayStatus)
      }

      // Single-line Currency Layout
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text =
            "Remaining: ${CurrencyFormatter.formatLkr(item.metrics.remainingMinor)} / ${CurrencyFormatter.formatLkr(item.metrics.targetMinor)}",
          style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Paid: ${CurrencyFormatter.formatLkr(item.metrics.paidMinor)}",
            style = LedgerNumericSmallStyle,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (item.metrics.overpaidMinor > 0L) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = extended.positiveContainer,
            ) {
              Text(
                text = "Overpaid: ${CurrencyFormatter.formatLkr(item.metrics.overpaidMinor)}",
                style = MaterialTheme.typography.labelSmall,
                color = extended.onPositiveContainer,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          } else {
            Text(
              text = "${item.metrics.progressPercent}%",
              style = LedgerNumericSmallStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      ObligationProgressBar(progressFraction = item.metrics.progressFraction)

      // Daily Saving Target Pill
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Text(
          text = item.metrics.dailyTargetText,
          style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }

      // Pay, Notify, Edit & Delete Actions
      CardPrimaryActionRow(
        payTestTag = "pay_bill_${item.billId}",
        notifyTestTag = "notify_bill_${item.billId}",
        editTestTag = "edit_bill_${item.billId}",
        deleteTestTag = "delete_bill_${item.billId}",
        itemLabel = item.title,
        onPayClick = onPayClick,
        onNotifyClick = onNotifyClick,
        onEditClick = onEditClick,
        onDeleteClick = onDeleteClick,
      )

      // Expandable Payment History inside card
      ExpandablePaymentHistorySection(
        payments = item.payments,
        expandToggleTestTag = "expand_history_bill_${item.billId}",
        onEditPayment = onEditPayment,
        onDeletePayment = onDeletePayment,
      )
    }
  }
}
