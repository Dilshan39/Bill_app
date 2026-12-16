package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entities.DailySavingRecordEntity
import com.example.domain.DailyCompletionState
import com.example.ui.components.CalmEmptyFoundationCard
import com.example.ui.components.CalmLedgerDatePickerDialog
import com.example.ui.components.CalmLedgerErrorState
import com.example.ui.components.CalmLedgerLoadingState
import com.example.ui.components.LedgerMetricTile
import com.example.ui.components.ObligationProgressBar
import com.example.ui.theme.CalmLedgerThemeTokens
import com.example.ui.theme.LedgerNumericMediumStyle
import com.example.ui.theme.LedgerNumericSmallStyle
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import com.example.viewmodel.DailyGoalConfigState
import com.example.viewmodel.DailySavingFormState
import com.example.viewmodel.DailySavingPlannerViewModel
import com.example.viewmodel.UiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailySavingPlannerScreen(
  viewModel: DailySavingPlannerViewModel,
  onNavigateBack: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val formState by viewModel.formState.collectAsStateWithLifecycle()
  val goalConfigState by viewModel.goalConfigState.collectAsStateWithLifecycle()
  val pendingDelete by viewModel.pendingDeleteRecord.collectAsStateWithLifecycle()

  when (val state = uiState) {
    UiState.Loading -> CalmLedgerLoadingState(modifier = modifier)
    is UiState.Error -> CalmLedgerErrorState(message = state.message, modifier = modifier)
    is UiState.Success -> {
      val data = state.data
      val summary = data.summary
      val extended = CalmLedgerThemeTokens.extendedColors

      if (formState.isVisible) {
        DailySavingFormBottomSheet(
          formState = formState,
          remainingDailyTargetMinor = summary.remainingDailyTargetMinor,
          onDismiss = viewModel::dismissSavingSheet,
          onAmountChanged = viewModel::onAmountChanged,
          onQuickAddMinor = viewModel::applyQuickAddMinor,
          onUseExactMinor = viewModel::applyExactAmountMinor,
          onDateSelected = viewModel::onDateSelected,
          onNoteChanged = viewModel::onNoteChanged,
          onSubmit = viewModel::submitSavingForm,
        )
      }

      if (goalConfigState.isVisible) {
        DailyGoalConfigDialog(
          state = goalConfigState,
          derivedDailyTargetMinor = summary.derivedObligationDailyTargetMinor,
          onGoalChanged = viewModel::onGoalTextChanged,
          onSave = viewModel::saveCustomDailyGoal,
          onUseAuto = viewModel::resetToAutoObligationGoal,
          onDismiss = viewModel::dismissGoalConfigDialog,
        )
      }

      pendingDelete?.let { record ->
        AlertDialog(
          onDismissRequest = viewModel::dismissDeleteDialog,
          shape = RoundedCornerShape(24.dp),
          title = { Text("Delete Saving Entry?") },
          text = {
            Text(
              text =
                "Remove ${CurrencyFormatter.formatLkr(record.amountMinor)} from your saving planner? Bill and debt balances remain unchanged.",
              style = MaterialTheme.typography.bodyMedium,
            )
          },
          confirmButton = {
            TextButton(
              onClick = viewModel::confirmDeleteRecord,
              colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
              modifier = Modifier.testTag("confirm_delete_daily_saving_button"),
            ) {
              Text(stringResource(R.string.action_delete))
            }
          },
          dismissButton = {
            TextButton(onClick = viewModel::dismissDeleteDialog) {
              Text(stringResource(R.string.action_cancel))
            }
          },
        )
      }

      Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
          TopAppBar(
            title = { Text(text = stringResource(R.string.daily_savings_title)) },
            navigationIcon = {
              IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("daily_savings_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                  contentDescription = "Back",
                )
              }
            },
            actions = {
              IconButton(
                onClick = viewModel::openGoalConfigDialog,
                modifier = Modifier.testTag("daily_goal_config_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Tune,
                  contentDescription = "Configure daily saving target",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            },
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
              ),
          )
        },
        floatingActionButton = {
          ExtendedFloatingActionButton(
            onClick = { viewModel.openAddSavingSheet(summary.remainingDailyTargetMinor) },
            icon = { Icon(imageVector = Icons.Outlined.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.daily_savings_log_cta)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.testTag("add_daily_saving_fab"),
          )
        },
      ) { innerPadding ->
        LazyColumn(
          modifier =
            Modifier.fillMaxSize().padding(innerPadding).testTag("daily_saving_planner_screen"),
          contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Today's Progress + Completion Indicator Card
          item {
            Card(
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              shape = RoundedCornerShape(26.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                val (badgeLabel, badgeBg, badgeFg, badgeIcon) =
                  when (summary.completionState) {
                    DailyCompletionState.COMPLETED ->
                      CompletionBadgeSpec(
                        "Daily Goal Completed",
                        extended.positiveContainer,
                        extended.onPositiveContainer,
                        Icons.Outlined.CheckCircle,
                      )
                    DailyCompletionState.IN_PROGRESS ->
                      CompletionBadgeSpec(
                        "In Progress",
                        extended.warningContainer,
                        extended.onWarningContainer,
                        Icons.Outlined.Schedule,
                      )
                    DailyCompletionState.NO_TARGET_SAVED ->
                      CompletionBadgeSpec(
                        "Saved Today",
                        extended.positiveContainer,
                        extended.onPositiveContainer,
                        Icons.Outlined.CheckCircle,
                      )
                    DailyCompletionState.NOT_STARTED ->
                      CompletionBadgeSpec(
                        "Not Started Today",
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        Icons.Outlined.Schedule,
                      )
                  }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Saved Today",
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = CurrencyFormatter.formatLkr(summary.savedTodayMinor),
                      style = LedgerNumericMediumStyle.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.testTag("daily_saved_today_value"),
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = badgeBg,
                    modifier = Modifier.testTag("daily_completion_badge"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(15.dp),
                      )
                      Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeFg,
                      )
                    }
                  }
                }

                ObligationProgressBar(progressFraction = summary.dailyProgressFraction)

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text =
                      "Today's Target: ${CurrencyFormatter.formatLkr(summary.todayTargetMinor)}" +
                        if (summary.isUsingCustomTarget) " (Custom)" else " (Auto)",
                    style = LedgerNumericSmallStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("daily_today_target_value"),
                  )
                  Text(
                    text = "${(summary.dailyProgressFraction * 100f).roundToInt()}%",
                    style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "Remaining Daily Target",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = CurrencyFormatter.formatLkr(summary.remainingDailyTargetMinor),
                    style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("daily_remaining_target_value"),
                  )
                }
              }
            }
          }

          // Weekly, Monthly & Streak Metrics
          item {
            Row(
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              LedgerMetricTile(
                label = "Weekly Target",
                formattedAmount = CurrencyFormatter.formatLkr(summary.weeklyTargetMinor),
                icon = Icons.Outlined.Savings,
                modifier = Modifier.weight(1f).testTag("daily_weekly_target_value"),
              )
              LedgerMetricTile(
                label = "Monthly Target",
                formattedAmount = CurrencyFormatter.formatLkr(summary.monthlyTargetMinor),
                icon = Icons.Outlined.Savings,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f).testTag("daily_monthly_target_value"),
              )
            }
          }

          item {
            Row(
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              LedgerMetricTile(
                label = "Saving Streak",
                formattedAmount =
                  "${summary.currentStreakDays} ${if (summary.currentStreakDays == 1) "day" else "days"}",
                icon = Icons.Outlined.LocalFireDepartment,
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f).testTag("daily_streak_value"),
              )
              LedgerMetricTile(
                label = "Saved This Month",
                formattedAmount = CurrencyFormatter.formatLkr(summary.savedThisMonthMinor),
                icon = Icons.Outlined.CheckCircle,
                modifier = Modifier.weight(1f),
              )
            }
          }

          // Clear isolation banner
          item {
            Surface(
              modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Info,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = stringResource(R.string.daily_savings_isolation_note),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          if (data.records.isEmpty()) {
            item {
              CalmEmptyFoundationCard(
                icon = Icons.Outlined.Savings,
                title = stringResource(R.string.daily_savings_empty_title),
                description = stringResource(R.string.daily_savings_empty_body),
                modifier = Modifier.widthIn(max = 680.dp).testTag("daily_savings_empty_card"),
              )
            }
          } else {
            items(data.records, key = { it.id }) { record ->
              DailySavingRecordCard(
                record = record,
                onEdit = { viewModel.openEditSavingSheet(record) },
                onDelete = { viewModel.requestDeleteRecord(record) },
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
              )
            }
          }
        }
      }
    }
  }
}

private data class CompletionBadgeSpec(
  val label: String,
  val bg: androidx.compose.ui.graphics.Color,
  val fg: androidx.compose.ui.graphics.Color,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
private fun DailySavingRecordCard(
  record: DailySavingRecordEntity,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.testTag("daily_saving_card_${record.id}"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = CurrencyFormatter.formatLkr(record.amountMinor),
          style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = DateTimeUtils.formatShortDate(record.recordedAtEpochMillis),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (record.note.isNotBlank()) {
          Text(
            text = record.note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onEdit,
          modifier = Modifier.testTag("edit_daily_saving_${record.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = "Edit saving entry",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_daily_saving_${record.id}"),
        ) {
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = "Delete saving entry",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DailySavingFormBottomSheet(
  formState: DailySavingFormState,
  remainingDailyTargetMinor: Long,
  onDismiss: () -> Unit,
  onAmountChanged: (String) -> Unit,
  onQuickAddMinor: (Long) -> Unit,
  onUseExactMinor: (Long) -> Unit,
  onDateSelected: (Long) -> Unit,
  onNoteChanged: (String) -> Unit,
  onSubmit: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showDatePicker by remember { mutableStateOf(false) }

  if (showDatePicker) {
    CalmLedgerDatePickerDialog(
      initialLocalMillis = formState.recordedAtEpochMillis,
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
        text = if (formState.editingRecordId == null) "Log Daily Saving" else "Edit Daily Saving",
        style = MaterialTheme.typography.headlineSmall,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        AssistChip(
          onClick = { onQuickAddMinor(25_000L) },
          label = { Text("+ Rs. 250") },
          modifier = Modifier.heightIn(min = 48.dp).testTag("daily_quick_250"),
        )
        AssistChip(
          onClick = { onQuickAddMinor(50_000L) },
          label = { Text("+ Rs. 500") },
          modifier = Modifier.heightIn(min = 48.dp).testTag("daily_quick_500"),
        )
        AssistChip(
          onClick = { onQuickAddMinor(100_000L) },
          label = { Text("+ Rs. 1,000") },
          modifier = Modifier.heightIn(min = 48.dp).testTag("daily_quick_1000"),
        )
        if (remainingDailyTargetMinor > 0L) {
          AssistChip(
            onClick = { onUseExactMinor(remainingDailyTargetMinor) },
            label = { Text("Fill Remaining") },
            modifier = Modifier.heightIn(min = 48.dp).testTag("daily_quick_remaining"),
          )
        }
      }

      OutlinedTextField(
        value = formState.amountText,
        onValueChange = onAmountChanged,
        label = { Text("Saved Amount (Rs.) *") },
        isError = formState.amountError != null,
        supportingText = formState.amountError?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("daily_saving_amount_input"),
      )

      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { showDatePicker = true },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = DateTimeUtils.formatShortDate(formState.recordedAtEpochMillis),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
          )
          Icon(
            imageVector = Icons.Outlined.CalendarMonth,
            contentDescription = "Select saving date",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      OutlinedTextField(
        value = formState.note,
        onValueChange = onNoteChanged,
        label = { Text("Note (Optional)") },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("daily_saving_note_input"),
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
          Text(stringResource(R.string.action_cancel))
        }
        Button(
          onClick = onSubmit,
          enabled = !formState.isSaving,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("daily_saving_submit_button"),
        ) {
          Text(if (formState.isSaving) "Saving..." else stringResource(R.string.action_save))
        }
      }
    }
  }
}

@Composable
private fun DailyGoalConfigDialog(
  state: DailyGoalConfigState,
  derivedDailyTargetMinor: Long,
  onGoalChanged: (String) -> Unit,
  onSave: () -> Unit,
  onUseAuto: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(24.dp),
    title = { Text("Configure Daily Saving Goal") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text =
            "Auto target from active obligations: ${CurrencyFormatter.formatLkr(derivedDailyTargetMinor)} / day. Leave blank or tap Auto to use it.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = state.customGoalText,
          onValueChange = onGoalChanged,
          label = { Text("Custom Daily Goal (Rs.)") },
          isError = state.goalError != null,
          supportingText = state.goalError?.let { { Text(it) } },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("daily_goal_custom_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onSave,
        modifier = Modifier.testTag("daily_goal_save_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(
          onClick = onUseAuto,
          modifier = Modifier.testTag("daily_goal_auto_button"),
        ) {
          Text("Use Auto")
        }
        TextButton(onClick = onDismiss) {
          Text(stringResource(R.string.action_cancel))
        }
      }
    },
  )
}
