package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.entities.PaymentEntity
import com.example.domain.CelebrationSticker
import com.example.domain.PaymentMethod
import com.example.domain.StickerBadgeShape
import com.example.domain.StickerPaletteSlot
import com.example.ui.theme.CalmLedgerThemeTokens
import com.example.ui.theme.LedgerNumericMediumStyle
import com.example.ui.theme.LedgerNumericSmallStyle
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import com.example.utils.ReceiptGenerator
import com.example.viewmodel.PaymentCelebrationUiState
import com.example.viewmodel.PaymentEditSheetState
import com.example.viewmodel.ReceiptShareSheetState
import com.example.viewmodel.RecordPaymentSheetState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordPaymentBottomSheet(
  state: RecordPaymentSheetState,
  onDismiss: () -> Unit,
  onAmountChanged: (String) -> Unit,
  onQuickAddMinor: (Long) -> Unit,
  onPayRemaining: () -> Unit,
  onMethodSelected: (PaymentMethod) -> Unit,
  onDateSelected: (Long) -> Unit,
  onNoteChanged: (String) -> Unit,
  onSubmit: (Boolean) -> Unit,
  onDismissOverpaymentConfirm: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showDatePicker by remember { mutableStateOf(false) }

  if (showDatePicker) {
    CalmLedgerDatePickerDialog(
      initialLocalMillis = state.paidAtEpochMillis,
      onDateSelected = {
        showDatePicker = false
        onDateSelected(it)
      },
      onDismiss = { showDatePicker = false },
    )
  }

  state.pendingOverpaymentConfirmMinor?.let { pendingMinor ->
    AlertDialog(
      onDismissRequest = onDismissOverpaymentConfirm,
      shape = RoundedCornerShape(24.dp),
      title = { Text("Confirm Overpayment?") },
      text = {
        val overpayMinor = (pendingMinor - state.remainingMinor).coerceAtLeast(0L)
        Text(
          text =
            "You are paying ${CurrencyFormatter.formatLkr(pendingMinor)}, which is ${CurrencyFormatter.formatLkr(overpayMinor)} more than the remaining balance of ${CurrencyFormatter.formatLkr(state.remainingMinor)}. Save this payment anyway?",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = { onSubmit(true) },
          modifier = Modifier.testTag("confirm_overpayment_button"),
        ) {
          Text("Confirm Payment")
        }
      },
      dismissButton = {
        TextButton(
          onClick = onDismissOverpaymentConfirm,
          modifier = Modifier.testTag("cancel_overpayment_button"),
        ) {
          Text(stringResource(R.string.action_cancel))
        }
      },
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
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.payment_sheet_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = state.targetName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Remaining",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = CurrencyFormatter.formatLkr(state.remainingMinor),
              style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "Paid / Target",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text =
                "${CurrencyFormatter.formatLkr(state.paidSoFarMinor)} / ${CurrencyFormatter.formatLkr(state.targetMinor)}",
              style = LedgerNumericSmallStyle,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // Quick Payment Chips
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Quick Payment Chips",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          QuickAmountChip(
            label = "+ Rs. 500",
            onClick = { onQuickAddMinor(50_000L) },
            testTag = "quick_chip_500",
          )
          QuickAmountChip(
            label = "+ Rs. 1,000",
            onClick = { onQuickAddMinor(100_000L) },
            testTag = "quick_chip_1000",
          )
          QuickAmountChip(
            label = "+ Rs. 5,000",
            onClick = { onQuickAddMinor(500_000L) },
            testTag = "quick_chip_5000",
          )
          if (state.remainingMinor > 0L) {
            QuickAmountChip(
              label = "Pay Remaining",
              onClick = onPayRemaining,
              highlighted = true,
              testTag = "quick_chip_pay_remaining",
            )
          }
          if (state.dailyTargetMinor > 0L) {
            QuickAmountChip(
              label = "+ ${CurrencyFormatter.formatLkr(state.dailyTargetMinor)}/day",
              onClick = { onQuickAddMinor(state.dailyTargetMinor) },
              testTag = "quick_chip_daily",
            )
          }
        }
      }

      OutlinedTextField(
        value = state.amountText,
        onValueChange = onAmountChanged,
        label = { Text("Payment Amount (Rs.) *") },
        placeholder = { Text("e.g., 1500") },
        isError = state.amountError != null,
        supportingText = state.amountError?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Payment Method",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PaymentMethod.entries.forEach { method ->
            FilterChip(
              selected = state.paymentMethod == method,
              onClick = { onMethodSelected(method) },
              label = { Text(method.label) },
              shape = RoundedCornerShape(20.dp),
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
              modifier =
                Modifier.heightIn(min = 48.dp)
                  .testTag("payment_method_${method.name.lowercase()}"),
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { showDatePicker = true }
            .testTag("payment_date_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Payment Date",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = DateTimeUtils.formatShortDate(state.paidAtEpochMillis),
              style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = "Select payment date",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      OutlinedTextField(
        value = state.note,
        onValueChange = onNoteChanged,
        label = { Text("Description (Optional)") },
        placeholder = { Text("e.g., Counter receipt #402") },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("payment_note_input"),
      )

      if (!state.submitError.isNullOrBlank()) {
        Text(
          text = state.submitError,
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
          Text(stringResource(R.string.action_cancel))
        }
        Button(
          onClick = { onSubmit(false) },
          enabled = !state.isSubmitting,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("payment_submit_button"),
        ) {
          Text(if (state.isSubmitting) "Saving..." else "Save Payment")
        }
      }
    }
  }
}

@Composable
private fun QuickAmountChip(
  label: String,
  onClick: () -> Unit,
  highlighted: Boolean = false,
  testTag: String,
) {
  AssistChip(
    onClick = onClick,
    label = {
      Text(
        text = label,
        style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.Medium),
        maxLines = 1,
      )
    },
    shape = RoundedCornerShape(20.dp),
    colors =
      AssistChipDefaults.assistChipColors(
        containerColor =
          if (highlighted) MaterialTheme.colorScheme.secondaryContainer
          else MaterialTheme.colorScheme.surfaceContainerLow,
        labelColor =
          if (highlighted) MaterialTheme.colorScheme.onSecondaryContainer
          else MaterialTheme.colorScheme.onSurface,
      ),
    border =
      BorderStroke(
        1.dp,
        if (highlighted) MaterialTheme.colorScheme.secondary
        else MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = Modifier.heightIn(min = 48.dp).testTag(testTag),
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditPaymentBottomSheet(
  state: PaymentEditSheetState,
  onDismiss: () -> Unit,
  onAmountChanged: (String) -> Unit,
  onMethodSelected: (PaymentMethod) -> Unit,
  onDateSelected: (Long) -> Unit,
  onNoteChanged: (String) -> Unit,
  onSubmit: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showDatePicker by remember { mutableStateOf(false) }

  if (showDatePicker) {
    CalmLedgerDatePickerDialog(
      initialLocalMillis = state.paidAtEpochMillis,
      onDateSelected = {
        showDatePicker = false
        onDateSelected(it)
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
        text = stringResource(R.string.payment_edit_sheet_title),
        style = MaterialTheme.typography.headlineSmall,
      )
      Text(
        text = state.targetName,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
      )

      OutlinedTextField(
        value = state.amountText,
        onValueChange = onAmountChanged,
        label = { Text("Payment Amount (Rs.) *") },
        isError = state.amountError != null,
        supportingText = state.amountError?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("edit_payment_amount_input"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PaymentMethod.entries.forEach { method ->
          FilterChip(
            selected = state.paymentMethod == method,
            onClick = { onMethodSelected(method) },
            label = { Text(method.label) },
            shape = RoundedCornerShape(20.dp),
            modifier =
              Modifier.heightIn(min = 48.dp)
                .testTag("edit_payment_method_${method.name.lowercase()}"),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { showDatePicker = true }
            .testTag("edit_payment_date_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = DateTimeUtils.formatShortDate(state.paidAtEpochMillis),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
          )
          Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = "Edit payment date",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      OutlinedTextField(
        value = state.note,
        onValueChange = onNoteChanged,
        label = { Text("Description") },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("edit_payment_note_input"),
      )

      if (!state.submitError.isNullOrBlank()) {
        Text(
          text = state.submitError,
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
          Text(stringResource(R.string.action_cancel))
        }
        Button(
          onClick = onSubmit,
          enabled = !state.isSaving,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("edit_payment_save_button"),
        ) {
          Text(if (state.isSaving) "Saving..." else stringResource(R.string.action_save))
        }
      }
    }
  }
}

@Composable
fun DeletePaymentConfirmationDialog(
  amountMinor: Long,
  onConfirmDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(24.dp),
    title = { Text(stringResource(R.string.delete_payment_title)) },
    text = {
      Text(
        text = stringResource(R.string.delete_payment_body, CurrencyFormatter.formatLkr(amountMinor)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      TextButton(
        onClick = onConfirmDelete,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("confirm_delete_payment_button"),
      ) {
        Text(stringResource(R.string.action_delete))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_delete_payment_button"),
      ) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
fun PaymentCelebrationDialog(
  celebration: PaymentCelebrationUiState,
  onOk: () -> Unit,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  val scale = remember { Animatable(0.7f) }
  val alpha = remember { Animatable(0f) }

  LaunchedEffect(celebration.sticker.index, celebration.summary.paymentDateEpochMillis) {
    scale.snapTo(0.7f)
    alpha.snapTo(0f)
    alpha.animateTo(1f, animationSpec = tween(220))
    scale.animateTo(
      1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessLow,
        ),
    )
  }

  val infiniteTransition = rememberInfiniteTransition(label = "celebration_float")
  val floatOffsetY by
    infiniteTransition.animateFloat(
      initialValue = -5f,
      targetValue = 5f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(1700, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "sticker_float_y",
    )
  val particlePhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(3600, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "celebration_particle_phase",
    )

  Dialog(
    onDismissRequest = { /* User MUST tap OK button to dismiss */ },
    properties =
      DialogProperties(
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
      ),
  ) {
    Card(
      modifier =
        Modifier.fillMaxWidth()
          .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            this.alpha = alpha.value
          }
          .testTag("payment_celebration_dialog"),
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
    ) {
      Box(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        // Gentle celebratory particles
        val pColor1 = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        val pColor2 = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
        val pColor3 = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)
        Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
          val w = size.width
          val h = size.height
          val dots =
            listOf(
              Triple(0.14f, 0.22f, pColor1),
              Triple(0.86f, 0.20f, pColor2),
              Triple(0.22f, 0.72f, pColor3),
              Triple(0.79f, 0.76f, pColor1),
              Triple(0.10f, 0.50f, pColor3),
              Triple(0.90f, 0.48f, pColor2),
            )
          dots.forEachIndexed { idx, (fx, fy, color) ->
            val dx = cos(particlePhase + idx) * 7f
            val dy = sin(particlePhase + idx * 1.3f) * 6f
            drawCircle(
              color = color,
              radius = if (idx % 2 == 0) 6.dp.toPx() else 4.dp.toPx(),
              center = Offset(w * fx + dx, h * fy + dy),
            )
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(22.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.graphicsLayer { translationY = floatOffsetY }
                .testTag("celebration_sticker_badge")
          ) {
            CelebrationStickerBadge(sticker = celebration.sticker)
          }

          Text(
            text = celebration.sticker.headline,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )
          Text(
            text = celebration.summary.targetName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
          )

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = extended.positiveContainer,
          ) {
            Text(
              text = "+ ${CurrencyFormatter.formatLkr(celebration.summary.amountAddedMinor)} Added",
              style = LedgerNumericMediumStyle.copy(fontWeight = FontWeight.Bold),
              color = extended.onPositiveContainer,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
          }

          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CelebrationMetricRow(
                label = "Updated Total Paid",
                value = CurrencyFormatter.formatLkr(celebration.summary.updatedTotalPaidMinor),
                valueColor = MaterialTheme.colorScheme.primary,
              )
              CelebrationMetricRow(
                label = "Remaining Balance",
                value = CurrencyFormatter.formatLkr(celebration.summary.remainingBalanceMinor),
                valueColor = MaterialTheme.colorScheme.onSurface,
              )
              if (celebration.summary.overpaidMinor > 0L) {
                CelebrationMetricRow(
                  label = "Overpaid Credit",
                  value = CurrencyFormatter.formatLkr(celebration.summary.overpaidMinor),
                  valueColor = MaterialTheme.colorScheme.tertiary,
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("Updated Progress", style = MaterialTheme.typography.labelMedium)
                Text(
                  text = "${celebration.summary.progressPercent}%",
                  style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              ObligationProgressBar(progressFraction = celebration.summary.progressFraction)
            }
          }

          Text(
            text = celebration.encouragingMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("celebration_encouraging_message"),
          )

          Button(
            onClick = onOk,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("celebration_ok_button"),
          ) {
            Text(text = stringResource(R.string.celebration_ok_cta))
          }
        }
      }
    }
  }
}

@Composable
private fun CelebrationMetricRow(
  label: String,
  value: String,
  valueColor: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
      color = valueColor,
    )
  }
}

@Composable
fun CelebrationStickerBadge(
  sticker: CelebrationSticker,
  modifier: Modifier = Modifier,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  val (bgColor, accentColor) =
    when (sticker.paletteSlot) {
      StickerPaletteSlot.PRIMARY_EMERALD ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
      StickerPaletteSlot.SECONDARY_TEAL ->
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
      StickerPaletteSlot.TERTIARY_GOLD ->
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
      StickerPaletteSlot.POSITIVE_MINT ->
        extended.positiveContainer to extended.onPositiveContainer
      StickerPaletteSlot.WARM_AMBER ->
        extended.warningContainer to extended.onWarningContainer
    }

  Box(
    modifier = modifier.size(104.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val cx = w / 2f
      val cy = h / 2f
      val radius = minOf(w, h) * 0.44f
      val brush = Brush.radialGradient(listOf(bgColor, bgColor.copy(alpha = 0.72f)))

      when (sticker.shape) {
        StickerBadgeShape.CIRCLE_HALO -> {
          drawCircle(color = accentColor.copy(alpha = 0.16f), radius = radius * 1.12f)
          drawCircle(brush = brush, radius = radius)
          drawCircle(color = accentColor.copy(alpha = 0.45f), radius = radius, style = Stroke(2.dp.toPx()))
        }
        StickerBadgeShape.SQUIRCLE_CREST -> {
          drawRoundRect(
            brush = brush,
            topLeft = Offset(cx - radius, cy - radius),
            size = Size(radius * 2f, radius * 2f),
            cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
          )
          drawRoundRect(
            color = accentColor.copy(alpha = 0.5f),
            topLeft = Offset(cx - radius, cy - radius),
            size = Size(radius * 2f, radius * 2f),
            cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
            style = Stroke(2.dp.toPx()),
          )
        }
        StickerBadgeShape.SCALLOP_BURST -> {
          val points = 12
          val path = Path()
          for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) radius * 1.06f else radius * 0.90f
            val angle = (i * PI / points).toFloat()
            val x = cx + cos(angle) * r
            val y = cy + sin(angle) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
          }
          path.close()
          drawPath(path, brush = brush)
          drawPath(path, color = accentColor.copy(alpha = 0.5f), style = Stroke(1.8.dp.toPx()))
        }
        StickerBadgeShape.SHIELD_BADGE -> {
          val path =
            Path().apply {
              moveTo(cx, cy - radius)
              lineTo(cx + radius * 0.88f, cy - radius * 0.62f)
              lineTo(cx + radius * 0.78f, cy + radius * 0.25f)
              lineTo(cx, cy + radius)
              lineTo(cx - radius * 0.78f, cy + radius * 0.25f)
              lineTo(cx - radius * 0.88f, cy - radius * 0.62f)
              close()
            }
          drawPath(path, brush = brush)
          drawPath(path, color = accentColor.copy(alpha = 0.55f), style = Stroke(2.dp.toPx()))
        }
        StickerBadgeShape.HEXAGON_SEAL -> {
          val path = Path()
          for (i in 0 until 6) {
            val angle = (i * PI / 3.0 - PI / 6.0).toFloat()
            val x = cx + cos(angle) * radius
            val y = cy + sin(angle) * radius
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
          }
          path.close()
          drawPath(path, brush = brush)
          drawPath(path, color = accentColor.copy(alpha = 0.5f), style = Stroke(2.dp.toPx()))
        }
        StickerBadgeShape.DIAMOND_PILL -> {
          val path =
            Path().apply {
              moveTo(cx, cy - radius * 1.05f)
              lineTo(cx + radius * 1.05f, cy)
              lineTo(cx, cy + radius * 1.05f)
              lineTo(cx - radius * 1.05f, cy)
              close()
            }
          drawPath(path, brush = brush)
          drawPath(path, color = accentColor.copy(alpha = 0.5f), style = Stroke(2.dp.toPx()))
        }
        StickerBadgeShape.CLOVER_MEDAL -> {
          val lobeOffset = radius * 0.42f
          val lobeR = radius * 0.58f
          drawCircle(brush = brush, radius = lobeR, center = Offset(cx - lobeOffset, cy - lobeOffset))
          drawCircle(brush = brush, radius = lobeR, center = Offset(cx + lobeOffset, cy - lobeOffset))
          drawCircle(brush = brush, radius = lobeR, center = Offset(cx - lobeOffset, cy + lobeOffset))
          drawCircle(brush = brush, radius = lobeR, center = Offset(cx + lobeOffset, cy + lobeOffset))
          drawCircle(color = accentColor.copy(alpha = 0.45f), radius = radius * 0.82f, style = Stroke(1.8.dp.toPx()))
        }
        StickerBadgeShape.ARCH_RIBBON -> {
          drawRoundRect(
            brush = brush,
            topLeft = Offset(cx - radius * 0.92f, cy - radius),
            size = Size(radius * 1.84f, radius * 2f),
            cornerRadius = CornerRadius(radius, radius),
          )
          drawCircle(color = accentColor.copy(alpha = 0.4f), radius = radius * 0.72f, style = Stroke(1.5.dp.toPx()))
        }
        StickerBadgeShape.DOUBLE_RING -> {
          drawCircle(brush = brush, radius = radius)
          drawCircle(color = accentColor.copy(alpha = 0.55f), radius = radius, style = Stroke(2.5.dp.toPx()))
          drawCircle(color = accentColor.copy(alpha = 0.35f), radius = radius * 0.78f, style = Stroke(1.5.dp.toPx()))
        }
        StickerBadgeShape.STAR_MEDALLION -> {
          val path = Path()
          for (i in 0 until 16) {
            val r = if (i % 2 == 0) radius * 1.08f else radius * 0.80f
            val angle = (i * PI / 8.0 - PI / 2.0).toFloat()
            val x = cx + cos(angle) * r
            val y = cy + sin(angle) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
          }
          path.close()
          drawPath(path, brush = brush)
          drawPath(path, color = accentColor.copy(alpha = 0.55f), style = Stroke(1.8.dp.toPx()))
        }
      }
    }

    Icon(
      imageVector = sticker.icon,
      contentDescription = "${sticker.iconName} celebration sticker",
      tint = accentColor,
      modifier = Modifier.size(40.dp),
    )

    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(30.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(text = sticker.emoji, style = MaterialTheme.typography.titleSmall)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptShareBottomSheet(
  state: ReceiptShareSheetState,
  onPhoneChanged: (String) -> Unit,
  onMessageChanged: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
        text = stringResource(R.string.receipt_sheet_title),
        style = MaterialTheme.typography.headlineSmall,
      )
      Text(
        text = "${state.itemTypeLabel} • ${state.targetName}",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
      )

      OutlinedTextField(
        value = state.contactPhone,
        onValueChange = onPhoneChanged,
        label = { Text("Recipient Phone (Optional)") },
        placeholder = { Text("e.g., 0771234567") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("receipt_phone_input"),
      )

      OutlinedTextField(
        value = state.messageText,
        onValueChange = onMessageChanged,
        label = { Text("Review & Edit Receipt Message") },
        minLines = 6,
        maxLines = 10,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("receipt_message_input"),
      )

      Text(
        text = "Messages open in your chosen app for final confirmation before sending.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = {
            ReceiptGenerator.launchWhatsAppWithFallback(
              context = context,
              phone = state.contactPhone,
              message = state.messageText,
            )
          },
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("share_whatsapp_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.ChatBubbleOutline,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.receipt_send_whatsapp), maxLines = 1)
        }

        OutlinedButton(
          onClick = {
            ReceiptGenerator.launchSmsWithFallback(
              context = context,
              phone = state.contactPhone,
              message = state.messageText,
            )
          },
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("share_sms_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Sms,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.receipt_send_sms), maxLines = 1)
        }

        OutlinedButton(
          onClick = {
            ReceiptGenerator.launchShareSheet(
              context = context,
              message = state.messageText,
            )
          },
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.weight(0.9f).height(48.dp).testTag("share_sheet_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = stringResource(R.string.receipt_send_more), maxLines = 1)
        }
      }
    }
  }
}

@Composable
fun ExpandablePaymentHistorySection(
  payments: List<PaymentEntity>,
  expandToggleTestTag: String,
  onEditPayment: (PaymentEntity) -> Unit,
  onDeletePayment: (PaymentEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxWidth()) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(14.dp))
          .clickable { expanded = !expanded }
          .padding(horizontal = 4.dp, vertical = 8.dp)
          .testTag(expandToggleTestTag),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.History,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "${stringResource(R.string.payment_history_label)} (${payments.size})",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Icon(
        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
        contentDescription = if (expanded) "Collapse payment history" else "Expand payment history",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    AnimatedVisibility(
      visible = expanded,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      if (payments.isEmpty()) {
        Text(
          text = stringResource(R.string.payment_history_empty),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
        )
      } else {
        Column(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          payments.forEach { payment ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text = CurrencyFormatter.formatLkr(payment.amountMinor),
                    style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text =
                      "${DateTimeUtils.formatShortDate(payment.paidAtEpochMillis)} • ${payment.paymentMethod}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (payment.note.isNotBlank()) {
                    Text(
                      text = payment.note,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { onEditPayment(payment) },
                    modifier = Modifier.testTag("edit_payment_${payment.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Edit,
                      contentDescription = "Edit payment",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  IconButton(
                    onClick = { onDeletePayment(payment) },
                    modifier = Modifier.testTag("delete_payment_${payment.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.DeleteOutline,
                      contentDescription = "Delete payment",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CardPrimaryActionRow(
  payTestTag: String,
  notifyTestTag: String,
  editTestTag: String,
  deleteTestTag: String,
  itemLabel: String,
  onPayClick: () -> Unit,
  onNotifyClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(
        onClick = onPayClick,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.heightIn(min = 48.dp).testTag(payTestTag),
      ) {
        Icon(
          imageVector = Icons.Outlined.Payments,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(R.string.action_pay))
      }
      OutlinedButton(
        onClick = onNotifyClick,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.heightIn(min = 48.dp).testTag(notifyTestTag),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.Send,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(R.string.action_notify))
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onEditClick,
        modifier = Modifier.testTag(editTestTag),
      ) {
        Icon(
          imageVector = Icons.Outlined.Edit,
          contentDescription = "Edit $itemLabel",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
      IconButton(
        onClick = onDeleteClick,
        modifier = Modifier.testTag(deleteTestTag),
      ) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = "Delete $itemLabel",
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
