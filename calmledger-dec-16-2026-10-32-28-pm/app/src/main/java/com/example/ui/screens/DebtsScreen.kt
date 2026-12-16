package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.DebtCategory
import com.example.ui.components.AnimatedCardEntrance
import com.example.ui.components.CalmEmptyFoundationCard
import com.example.ui.components.CalmLedgerErrorState
import com.example.ui.components.CalmLedgerLoadingState
import com.example.ui.components.CardPrimaryActionRow
import com.example.ui.components.DeleteOrArchiveDebtConfirmationDialog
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
import com.example.viewmodel.DebtCardUiModel
import com.example.viewmodel.DebtsViewModel
import com.example.viewmodel.UiState
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun DebtsScreen(
  viewModel: DebtsViewModel,
  modifier: Modifier = Modifier,
  onOpenTransactionHistory: () -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val formState by viewModel.formState.collectAsStateWithLifecycle()
  val selectedDetail by viewModel.selectedDebtForDetail.collectAsStateWithLifecycle()
  val pendingDelete by viewModel.pendingDeleteDebt.collectAsStateWithLifecycle()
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
        DebtFormBottomSheet(
          formState = formState,
          onDismiss = viewModel::dismissDebtSheet,
          onLenderNameChanged = viewModel::onLenderNameChanged,
          onDebtCategorySelected = viewModel::onDebtCategorySelected,
          onOriginalAmountChanged = viewModel::onOriginalAmountChanged,
          onPaidAmountChanged = viewModel::onPaidAmountChanged,
          onDueDateSelected = viewModel::onDueDateSelected,
          onContactNumberChanged = viewModel::onContactNumberChanged,
          onInterestRateChanged = viewModel::onInterestRateChanged,
          onInstallmentAmountChanged = viewModel::onInstallmentAmountChanged,
          onNotesChanged = viewModel::onNotesChanged,
          onSubmit = viewModel::submitDebtForm,
        )
      }

      selectedDetail?.let { detail ->
        DebtDetailsBottomSheet(
          item = detail,
          onDismiss = viewModel::dismissDebtDetails,
          onEdit = { viewModel.openEditDebtSheet(detail) },
          onDelete = { viewModel.requestDeleteDebt(detail) },
          onRecordPayment = { amount -> viewModel.recordQuickDebtPayment(detail, amount) },
          onOpenFullPayment = { viewModel.openRecordPaymentSheet(detail) },
          onNotify = {
            viewModel.dismissDebtDetails()
            viewModel.openReceiptForDebt(detail)
          },
        )
      }

      pendingDelete?.let { toDelete ->
        DeleteOrArchiveDebtConfirmationDialog(
          lenderName = toDelete.lenderName,
          onConfirmDelete = { viewModel.confirmDeleteOrArchiveDebt(archiveOnly = false) },
          onConfirmArchive = { viewModel.confirmDeleteOrArchiveDebt(archiveOnly = true) },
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
            onClick = viewModel::openAddDebtSheet,
            icon = { Icon(imageVector = Icons.Outlined.Add, contentDescription = null) },
            text = { Text(text = stringResource(R.string.debts_add_cta)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.testTag("add_debt_fab"),
          )
        },
      ) { innerPadding ->
        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("debts_screen"),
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
                text = stringResource(R.string.debts_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (data.totalDebtsCount > 0) {
                  Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                  ) {
                    Text(
                      text = "${data.items.size} / ${data.totalDebtsCount}",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                  }
                }
                IconButton(
                  onClick = onOpenTransactionHistory,
                  modifier = Modifier.testTag("debts_open_history_button"),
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
                  label = stringResource(R.string.debts_total_remaining),
                  formattedAmount = CurrencyFormatter.formatLkr(data.totalRemainingDebtMinor),
                  icon = Icons.Outlined.AccountBalanceWallet,
                  accentColor = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.weight(1f),
                )
                LedgerMetricTile(
                  label = stringResource(R.string.debts_total_paid),
                  formattedAmount = CurrencyFormatter.formatLkr(data.totalPaidDebtMinor),
                  icon = Icons.Outlined.CheckCircle,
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
                placeholder = stringResource(R.string.debts_search_placeholder),
                selectedSort = data.selectedSort,
                onSortSelected = viewModel::onSortSelected,
                searchTestTag = "debts_search_input",
                sortTestTag = "debts_sort_button",
              )

              // Debt Category Filter Strip
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = data.selectedCategory == null,
                  onClick = { viewModel.onCategoryFilterSelected(null) },
                  label = { Text("All Types") },
                  shape = RoundedCornerShape(20.dp),
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                      selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("debts_type_all"),
                )
                DebtCategory.entries.forEach { category ->
                  FilterChip(
                    selected = data.selectedCategory == category,
                    onClick = { viewModel.onCategoryFilterSelected(category) },
                    label = { Text(category.label) },
                    shape = RoundedCornerShape(20.dp),
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                      ),
                    modifier =
                      Modifier.heightIn(min = 48.dp)
                        .testTag("debts_type_${category.name.lowercase()}"),
                  )
                }
              }

              ObligationFilterChipsRow(
                selectedFilter = data.selectedFilter,
                onFilterSelected = viewModel::onFilterSelected,
                tagPrefix = "debts_filter",
              )
            }
          }

          if (data.items.isEmpty()) {
            item {
              AnimatedCardEntrance(delayMillis = 40, modifier = Modifier.widthIn(max = 680.dp)) {
                CalmEmptyFoundationCard(
                  icon = Icons.Outlined.AccountBalanceWallet,
                  title =
                    if (data.totalDebtsCount == 0) {
                      stringResource(R.string.debts_empty_title)
                    } else {
                      stringResource(R.string.debts_filtered_empty_title)
                    },
                  description =
                    if (data.totalDebtsCount == 0) {
                      stringResource(R.string.debts_empty_body)
                    } else {
                      stringResource(R.string.debts_filtered_empty_body)
                    },
                  badgeText = if (data.totalDebtsCount == 0) "Loans & Debts Ready" else null,
                  modifier = Modifier.testTag("debts_empty_card"),
                )
              }
            }
          } else {
            items(data.items, key = { it.debtId }) { item ->
              DebtCard(
                item = item,
                onClick = { viewModel.openDebtDetails(item) },
                onPayClick = { viewModel.openRecordPaymentSheet(item) },
                onNotifyClick = { viewModel.openReceiptForDebt(item) },
                onEditClick = { viewModel.openEditDebtSheet(item) },
                onDeleteClick = { viewModel.requestDeleteDebt(item) },
                onEditPayment = { payment ->
                  viewModel.openEditPaymentSheet(payment, item.lenderName)
                },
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
private fun DebtCard(
  item: DebtCardUiModel,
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
        .testTag("debt_card_${item.debtId}"),
    shape = cardShape,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
            text = item.lenderName,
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
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            ) {
              Text(
                text = item.debtCategory.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Text(
              text =
                item.dueDateEpochMillis?.let { "Due ${DateTimeUtils.formatShortDate(it)}" }
                  ?: "No fixed due date",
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

      if (item.interestRateBps > 0 || item.installmentAmountMinor != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (item.interestRateBps > 0) {
            val rateText =
              BigDecimal(item.interestRateBps)
                .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
              Text(
                text = "Interest: $rateText%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          item.installmentAmountMinor?.let { installment ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
              Text(
                text = "Installment: ${CurrencyFormatter.formatLkr(installment)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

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

      CardPrimaryActionRow(
        payTestTag = "pay_debt_${item.debtId}",
        notifyTestTag = "notify_debt_${item.debtId}",
        editTestTag = "edit_debt_${item.debtId}",
        deleteTestTag = "delete_debt_${item.debtId}",
        itemLabel = item.lenderName,
        onPayClick = onPayClick,
        onNotifyClick = onNotifyClick,
        onEditClick = onEditClick,
        onDeleteClick = onDeleteClick,
      )

      ExpandablePaymentHistorySection(
        payments = item.payments,
        expandToggleTestTag = "expand_history_debt_${item.debtId}",
        onEditPayment = onEditPayment,
        onDeletePayment = onDeletePayment,
      )
    }
  }
}
