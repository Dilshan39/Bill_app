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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.data.entities.CategoryEntity
import com.example.domain.BillFrequency
import com.example.ui.components.CalmLedgerDatePickerDialog
import com.example.ui.components.ObligationProgressBar
import com.example.ui.components.ObligationStatusBadge
import com.example.ui.theme.LedgerNumericMediumStyle
import com.example.ui.theme.LedgerNumericSmallStyle
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import com.example.viewmodel.BillCardUiModel
import com.example.viewmodel.BillFormState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BillFormBottomSheet(
  formState: BillFormState,
  categories: List<CategoryEntity>,
  onDismiss: () -> Unit,
  onTitleChanged: (String) -> Unit,
  onCategorySelected: (String) -> Unit,
  onTargetAmountChanged: (String) -> Unit,
  onPaidSoFarChanged: (String) -> Unit,
  onDueDateSelected: (Long) -> Unit,
  onContactNameChanged: (String) -> Unit,
  onContactPhoneChanged: (String) -> Unit,
  onNotesChanged: (String) -> Unit,
  onFrequencySelected: (BillFrequency) -> Unit,
  onCustomIntervalChanged: (String) -> Unit,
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
          if (formState.editingBillId == null) {
            stringResource(R.string.bills_new_title)
          } else {
            stringResource(R.string.bills_edit_title)
          },
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      OutlinedTextField(
        value = formState.title,
        onValueChange = onTitleChanged,
        label = { Text("Bill Name *") },
        placeholder = { Text("e.g., Shop Rent, CEB Electricity") },
        isError = formState.titleError != null,
        supportingText = formState.titleError?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions =
          KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
          ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("bill_form_title_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Category",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          categories.forEach { category ->
            val selected = formState.categoryId == category.id
            FilterChip(
              selected = selected,
              onClick = { onCategorySelected(category.id) },
              label = { Text(category.name) },
              shape = RoundedCornerShape(20.dp),
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier =
                Modifier.heightIn(min = 48.dp).testTag("bill_category_chip_${category.name}"),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = formState.targetAmountText,
          onValueChange = onTargetAmountChanged,
          label = { Text("Target (Rs.) *") },
          placeholder = { Text("1500") },
          isError = formState.targetAmountError != null,
          supportingText = formState.targetAmountError?.let { { Text(it) } },
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Decimal,
              imeAction = ImeAction.Next,
            ),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).testTag("bill_form_target_input"),
        )

        OutlinedTextField(
          value = formState.paidSoFarText,
          onValueChange = onPaidSoFarChanged,
          label = { Text("Paid So Far (Rs.)") },
          placeholder = { Text("0") },
          isError = formState.paidSoFarError != null,
          supportingText = formState.paidSoFarError?.let { { Text(it) } },
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Decimal,
              imeAction = ImeAction.Next,
            ),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).testTag("bill_form_paid_input"),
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
            .testTag("bill_form_due_date_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Due Date",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = DateTimeUtils.formatShortDate(formState.dueDateEpochMillis),
              style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = "Select due date",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      // Recurrence Selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Recurrence Type",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val recurrenceOptions =
          listOf(
            BillFrequency.MONTHLY,
            BillFrequency.WEEKLY,
            BillFrequency.YEARLY,
            BillFrequency.CUSTOM,
          )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          recurrenceOptions.forEach { freq ->
            FilterChip(
              selected = formState.frequency == freq,
              onClick = { onFrequencySelected(freq) },
              label = { Text(freq.label) },
              shape = RoundedCornerShape(20.dp),
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
              modifier =
                Modifier.heightIn(min = 48.dp)
                  .testTag("bill_frequency_${freq.name.lowercase()}"),
            )
          }
        }
        if (formState.frequency == BillFrequency.CUSTOM) {
          OutlinedTextField(
            value = formState.customIntervalDaysText,
            onValueChange = onCustomIntervalChanged,
            label = { Text("Repeat Every (Days) *") },
            isError = formState.customIntervalError != null,
            supportingText = formState.customIntervalError?.let { { Text(it) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("bill_form_custom_interval_input"),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = formState.contactName,
          onValueChange = onContactNameChanged,
          label = { Text("Contact Name") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).testTag("bill_form_contact_name_input"),
        )
        OutlinedTextField(
          value = formState.contactPhone,
          onValueChange = onContactPhoneChanged,
          label = { Text("Contact Phone") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.weight(1f).testTag("bill_form_contact_phone_input"),
        )
      }

      OutlinedTextField(
        value = formState.notes,
        onValueChange = onNotesChanged,
        label = { Text("Notes") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("bill_form_notes_input"),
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
          modifier = Modifier.weight(1f).height(50.dp).testTag("bill_form_submit_button"),
        ) {
          Text(text = if (formState.isSaving) "Saving..." else stringResource(R.string.action_save))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillDetailsBottomSheet(
  item: BillCardUiModel,
  onDismiss: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onRecordPayment: (String) -> Unit,
  onOpenFullPayment: () -> Unit = {},
  onNotify: () -> Unit = {},
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var quickPayText by remember(item.billId) { mutableStateOf("") }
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
            text = item.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${item.categoryName} • Cycle #${item.cycleNumber}",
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
            Text("Remaining", style = MaterialTheme.typography.labelLarge)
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
            Text("Paid So Far", style = MaterialTheme.typography.labelLarge)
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
              text = "Due: ${DateTimeUtils.formatShortDate(item.dueDateEpochMillis)}",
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

      // Recurrence, Contact & Notes metadata
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Repeat,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
            val freqText =
              if (item.frequency == BillFrequency.CUSTOM && item.customIntervalDays != null) {
                "Custom (every ${item.customIntervalDays} days)"
              } else {
                item.frequency.label
              }
            Text(text = "Recurrence: $freqText", style = MaterialTheme.typography.bodyMedium)
          }
          if (item.contactName.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.PersonOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(text = "Contact: ${item.contactName}", style = MaterialTheme.typography.bodyMedium)
            }
          }
          if (item.contactPhone.isNotBlank()) {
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
              Text(text = "Phone: ${item.contactPhone}", style = MaterialTheme.typography.bodyMedium)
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
            label = { Text("Add Payment (Rs.)") },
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
