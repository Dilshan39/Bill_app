package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DebtCategory
import com.example.ui.components.CalmLedgerDatePickerDialog
import com.example.ui.components.ObligationProgressBar
import com.example.ui.components.ObligationStatusBadge
import com.example.ui.theme.LedgerNumericMediumStyle
import com.example.ui.theme.LedgerNumericSmallStyle
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import com.example.viewmodel.DebtCardUiModel
import com.example.viewmodel.DebtFormState
import java.math.BigDecimal
import java.math.RoundingMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DebtFormBottomSheet(
  formState: DebtFormState,
  onDismiss: () -> Unit,
  onLenderNameChanged: (String) -> Unit,
  onDebtCategorySelected: (DebtCategory) -> Unit,
  onOriginalAmountChanged: (String) -> Unit,
  onPaidAmountChanged: (String) -> Unit,
  onDueDateSelected: (Long?) -> Unit,
  onContactNumberChanged: (String) -> Unit,
  onInterestRateChanged: (String) -> Unit,
  onInstallmentAmountChanged: (String) -> Unit,
  onNotesChanged: (String) -> Unit,
  onSubmit: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showDatePicker by remember { mutableStateOf(false) }

  if (showDatePicker) {
    CalmLedgerDatePickerDialog(
      initialLocalMillis = formState.dueDateEpochMillis,
      onDateSelected = {
        showDatePicker = false
        onDueDateSelected(it)
      },
      onDismiss = { showDatePicker = false },
    )
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text =
          if (formState.editingDebtId == null) {
            stringResource(R.string.debts_new_title)
          } else {
            stringResource(R.string.debts_edit_title)
          },
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Loan / Debt Type",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          DebtCategory.entries.forEach { category ->
            val label =
              when (category) {
                DebtCategory.PERSONAL_LOAN -> "Personal Loans"
                DebtCategory.BORROWED_FROM_PERSON -> "Money Borrowed from People"
                DebtCategory.BUSINESS_LOAN -> "Business Loans"
                DebtCategory.OTHER_DEBT -> "Other Debts"
              }
            FilterChip(
              selected = formState.debtCategory == category,
              onClick = { onDebtCategorySelected(category) },
              label = { Text(label) },
              shape = RoundedCornerShape(20.dp),
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier =
                Modifier.heightIn(min = 48.dp)
                  .testTag("debt_category_chip_${category.name.lowercase()}"),
            )
          }
        }
      }

      OutlinedTextField(
        value = formState.lenderName,
        onValueChange = onLenderNameChanged,
        label = { Text("Lender Name *") },
        placeholder = { Text("e.g., Commercial Bank, Kasun") },
        isError = formState.lenderNameError != null,
        supportingText = formState.lenderNameError?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions =
          KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
          ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("debt_form_lender_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = formState.originalAmountText,
          onValueChange = onOriginalAmountChanged,
          label = { Text("Original Amount (Rs.) *") },
          placeholder = { Text("50000") },
          isError = formState.originalAmountError != null,
          supportingText = formState.originalAmountError?.let { { Text(it) } },
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Decimal,
              imeAction = ImeAction.Next,
            ),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).testTag("debt_form_original_input"),
        )

        OutlinedTextField(
          value = formState.paidAmountText,
          onValueChange = onPaidAmountChanged,
          label = { Text("Paid Amount (Rs.)") },
          placeholder = { Text("0") },
          isError = formState.paidAmountError != null,
          supportingText = formState.paidAmountError?.let { { Text(it) } },
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Decimal,
              imeAction = ImeAction.Next,
            ),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).testTag("debt_form_paid_input"),
        )
      }

      // Due Date Picker Trigger
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { showDatePicker = true }
            .testTag("debt_form_due_date_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Due Date",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                formState.dueDateEpochMillis?.let { DateTimeUtils.formatShortDate(it) }
                  ?: "No fixed due date",
              style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (formState.dueDateEpochMillis != null) {
              IconButton(onClick = { onDueDateSelected(null) }) {
                Icon(
                  imageVector = Icons.Outlined.Close,
                  contentDescription = "Clear due date",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            IconButton(onClick = { showDatePicker = true }) {
              Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = "Select due date",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      OutlinedTextField(
        value = formState.contactNumber,
        onValueChange = onContactNumberChanged,
        label = { Text("Contact Number") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("debt_form_contact_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = formState.interestRateText,
          onValueChange = onInterestRateChanged,
          label = { Text("Interest % (Opt.)") },
          placeholder = { Text("e.g., 12.5") },
          isError = formState.interestRateError != null,
          supportingText = formState.interestRateError?.let { { Text(it) } },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).testTag("debt_form_interest_input"),
        )

        OutlinedTextField(
          value = formState.installmentAmountText,
          onValueChange = onInstallmentAmountChanged,
          label = { Text("Installment (Opt.)") },
          placeholder = { Text("e.g., 5000") },
          isError = formState.installmentAmountError != null,
          supportingText = formState.installmentAmountError?.let { { Text(it) } },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).testTag("debt_form_installment_input"),
        )
      }

      OutlinedTextField(
        value = formState.notes,
        onValueChange = onNotesChanged,
        label = { Text("Notes") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("debt_form_notes_input"),
      )

      if (!formState.submitError.isNullOrBlank()) {
        Text(
          text = formState.submitError,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(1f).height(50.dp),
        ) {
          Text(text = stringResource(R.string.action_cancel))
        }
        Button(
          onClick = onSubmit,
          enabled = !formState.isSaving,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("debt_form_submit_button"),
        ) {
          Text(text = if (formState.isSaving) "Saving..." else stringResource(R.string.action_save))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDetailsBottomSheet(
  item: DebtCardUiModel,
  onDismiss: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onRecordPayment: (String) -> Unit,
  onOpenFullPayment: () -> Unit = {},
  onNotify: () -> Unit = {},
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var quickPayText by remember(item.debtId) { mutableStateOf("") }
  var quickPayError by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = item.lenderName,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${item.debtCategory.label} • ${item.paymentCount} payment(s)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        ObligationStatusBadge(status = item.metrics.displayStatus)
      }

      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Remaining Debt", style = MaterialTheme.typography.labelLarge)
            Text(
              text =
                "${CurrencyFormatter.formatLkr(item.metrics.remainingMinor)} / ${CurrencyFormatter.formatLkr(item.metrics.targetMinor)}",
              style = LedgerNumericMediumStyle,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Total Paid", style = MaterialTheme.typography.labelLarge)
            Text(
              text = CurrencyFormatter.formatLkr(item.metrics.paidMinor),
              style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
            )
          }
          if (item.metrics.overpaidMinor > 0L) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Overpaid Credit", style = MaterialTheme.typography.labelLarge)
              Text(
                text = CurrencyFormatter.formatLkr(item.metrics.overpaidMinor),
                style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
          }
          ObligationProgressBar(progressFraction = item.metrics.progressFraction)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text =
                item.dueDateEpochMillis?.let { "Due: ${DateTimeUtils.formatShortDate(it)}" }
                  ?: "No fixed due date",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = item.metrics.dailyTargetText,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      if (
        item.contactNumber.isNotBlank() ||
          item.interestRateBps > 0 ||
          item.installmentAmountMinor != null ||
          item.notes.isNotBlank()
      ) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (item.contactNumber.isNotBlank()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Call,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(text = "Contact: ${item.contactNumber}", style = MaterialTheme.typography.bodyMedium)
              }
            }
            if (item.interestRateBps > 0) {
              val rateText =
                BigDecimal(item.interestRateBps)
                  .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
                  .stripTrailingZeros()
                  .toPlainString()
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Percent,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(text = "Interest Rate: $rateText%", style = MaterialTheme.typography.bodyMedium)
              }
            }
            item.installmentAmountMinor?.let { installment ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Payments,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "Installment: ${CurrencyFormatter.formatLkr(installment)}",
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
            if (item.notes.isNotBlank()) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Text(
                text = item.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (item.metrics.remainingMinor > 0L) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          OutlinedTextField(
            value = quickPayText,
            onValueChange = {
              quickPayText = it
              quickPayError = null
            },
            label = { Text("Add Repayment (Rs.)") },
            isError = quickPayError != null,
            supportingText = quickPayError?.let { { Text(it) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = {
              val parsed = CurrencyFormatter.parseLkrInputToMinor(quickPayText)
              if (parsed == null || parsed <= 0L) {
                quickPayError = "Enter > 0"
              } else {
                onRecordPayment(quickPayText)
              }
            },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.padding(top = 6.dp).height(52.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Payments,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pay")
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onOpenFullPayment,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("Quick Chips & Method", maxLines = 1)
        }
        OutlinedButton(
          onClick = onNotify,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(0.75f).height(48.dp),
        ) {
          Text("Notify", maxLines = 1)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDelete,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_delete),
            color = MaterialTheme.colorScheme.error,
          )
        }
        Button(
          onClick = onEdit,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.action_edit))
        }
      }
    }
  }
}
