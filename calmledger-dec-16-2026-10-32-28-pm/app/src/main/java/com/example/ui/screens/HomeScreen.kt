package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.repository.RecentPaymentItem
import com.example.data.repository.UpcomingBillItem
import com.example.data.repository.UpcomingDebtItem
import com.example.domain.DailyCompletionState
import com.example.domain.DailySavingPlannerSummary
import com.example.domain.DebtDirection
import com.example.ui.components.AnimatedCardEntrance
import com.example.ui.components.CalmEmptyFoundationCard
import com.example.ui.components.CalmLedgerBrandMark
import com.example.ui.components.CalmLedgerErrorState
import com.example.ui.components.CalmLedgerLoadingState
import com.example.ui.components.CalmLedgerOverallProgressCard
import com.example.ui.components.HeroFinancialSummaryCard
import com.example.ui.components.LedgerMetricTile
import com.example.ui.components.ObligationProgressBar
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.CalmLedgerThemeTokens
import com.example.ui.theme.LedgerNumericSmallStyle
import com.example.utils.CurrencyFormatter
import com.example.utils.DateTimeUtils
import com.example.viewmodel.HomeViewModel
import com.example.viewmodel.UiState

@Composable
fun HomeScreen(
  viewModel: HomeViewModel,
  modifier: Modifier = Modifier,
  onOpenDailySavingPlanner: () -> Unit = {},
  onOpenTransactionHistory: () -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  when (val state = uiState) {
    UiState.Loading -> CalmLedgerLoadingState(modifier = modifier)
    is UiState.Error -> CalmLedgerErrorState(message = state.message, modifier = modifier)
    is UiState.Success -> {
      val data = state.data
      val summary = data.summary
      val timezoneId = data.preferences.timezoneId

      LazyColumn(
        modifier = modifier.fillMaxSize().testTag("home_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CalmLedgerBrandMark(size = 42.dp)
              Column {
                Text(
                  text = stringResource(R.string.home_greeting),
                  style = MaterialTheme.typography.headlineMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                  text = "${data.currentMonthLabel} • $timezoneId",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = stringResource(R.string.home_mode_local_badge),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        }

        // 3D-Inspired Hero Summary Card
        item {
          AnimatedCardEntrance(
            delayMillis = 30,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            HeroFinancialSummaryCard(
              summary = summary,
              monthLabel = data.currentMonthLabel,
            )
          }
        }

        // Large Overall Progress Bar + Daily Target Display
        item {
          AnimatedCardEntrance(
            delayMillis = 70,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            CalmLedgerOverallProgressCard(
              progressFraction = summary.overallProgressFraction,
              progressPercent = summary.overallProgressPercent,
              dailySavingTargetMinor = summary.dailySavingTargetMinor,
              dailyTargetStatus = summary.dailyTargetStatus,
              daysRemainingInMonth = summary.daysRemainingInMonth,
            )
          }
        }

        // Section 1: Upcoming Bills
        item {
          AnimatedCardEntrance(
            delayMillis = 110,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              SectionHeaderRow(
                title = stringResource(R.string.home_section_upcoming_bills),
                trailingBadge =
                  if (summary.upcomingBills.isNotEmpty()) "${summary.upcomingBills.size}" else null,
              )
              if (summary.upcomingBills.isEmpty()) {
                CalmEmptyFoundationCard(
                  icon = Icons.Outlined.ReceiptLong,
                  title = stringResource(R.string.home_empty_upcoming_bills_title),
                  description = stringResource(R.string.home_empty_upcoming_bills_body),
                  modifier = Modifier.testTag("empty_upcoming_bills_card"),
                )
              } else {
                DashboardListCard(modifier = Modifier.testTag("upcoming_bills_section_card")) {
                  summary.upcomingBills.forEachIndexed { index, bill ->
                    UpcomingBillRow(item = bill, timezoneId = timezoneId)
                    if (index < summary.upcomingBills.lastIndex) {
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                  }
                }
              }
            }
          }
        }

        // Section 2: Upcoming Debt Payments
        item {
          AnimatedCardEntrance(
            delayMillis = 140,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              SectionHeaderRow(
                title = stringResource(R.string.home_section_upcoming_debts),
                trailingBadge =
                  if (summary.upcomingDebts.isNotEmpty()) "${summary.upcomingDebts.size}" else null,
              )
              if (summary.upcomingDebts.isEmpty()) {
                CalmEmptyFoundationCard(
                  icon = Icons.Outlined.AccountBalanceWallet,
                  title = stringResource(R.string.home_empty_upcoming_debts_title),
                  description = stringResource(R.string.home_empty_upcoming_debts_body),
                  modifier = Modifier.testTag("empty_upcoming_debts_card"),
                )
              } else {
                DashboardListCard(modifier = Modifier.testTag("upcoming_debts_section_card")) {
                  summary.upcomingDebts.forEachIndexed { index, debt ->
                    UpcomingDebtRow(item = debt, timezoneId = timezoneId)
                    if (index < summary.upcomingDebts.lastIndex) {
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                  }
                }
              }
            }
          }
        }

        // Section 3: Recent Payments
        item {
          AnimatedCardEntrance(
            delayMillis = 170,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.home_section_recent_payments),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                )
                TextButton(
                  onClick = onOpenTransactionHistory,
                  modifier = Modifier.testTag("home_open_transactions_button"),
                ) {
                  Text("View All")
                }
              }
              if (summary.recentPayments.isEmpty()) {
                CalmEmptyFoundationCard(
                  icon = Icons.Outlined.Payments,
                  title = stringResource(R.string.home_empty_recent_payments_title),
                  description = stringResource(R.string.home_empty_recent_payments_body),
                  modifier = Modifier.testTag("empty_recent_payments_card"),
                )
              } else {
                DashboardListCard(modifier = Modifier.testTag("recent_payments_section_card")) {
                  summary.recentPayments.forEachIndexed { index, payment ->
                    RecentPaymentRow(item = payment, timezoneId = timezoneId)
                    if (index < summary.recentPayments.lastIndex) {
                      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                  }
                }
              }
            }
          }
        }

        // Section 4: Monthly Financial Overview
        item {
          AnimatedCardEntrance(
            delayMillis = 200,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            Column(
              modifier = Modifier.testTag("monthly_financial_overview_section"),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              SectionHeaderRow(
                title = stringResource(R.string.home_section_monthly_overview),
                trailingBadge = data.preferences.defaultCurrencyCode,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                LedgerMetricTile(
                  label = stringResource(R.string.home_summary_income),
                  formattedAmount = CurrencyFormatter.formatLkr(summary.totalIncomeMinor),
                  icon = Icons.Outlined.ArrowDownward,
                  modifier = Modifier.weight(1f),
                )
                LedgerMetricTile(
                  label = stringResource(R.string.home_summary_expenses),
                  formattedAmount = CurrencyFormatter.formatLkr(summary.totalExpenseMinor),
                  icon = Icons.Outlined.ArrowUpward,
                  accentColor = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                LedgerMetricTile(
                  label = stringResource(R.string.home_summary_savings),
                  formattedAmount = CurrencyFormatter.formatLkr(summary.totalSavingsMinor),
                  icon = Icons.Outlined.Savings,
                  accentColor = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.weight(1f),
                )
                LedgerMetricTile(
                  label = stringResource(R.string.home_summary_net_cashflow),
                  formattedAmount = CurrencyFormatter.formatLkr(summary.netCashflowMinor),
                  icon = Icons.Outlined.TrendingUp,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        // Section 5 (Index 7): Daily Saving Planner Entry Card
        item {
          AnimatedCardEntrance(
            delayMillis = 220,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          ) {
            HomeDailySavingPlannerCard(
              summary = data.dailySavingSummary,
              onClick = onOpenDailySavingPlanner,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HomeDailySavingPlannerCard(
  summary: DailySavingPlannerSummary,
  onClick: () -> Unit,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  val shape = RoundedCornerShape(24.dp)
  val completionLabel =
    when (summary.completionState) {
      DailyCompletionState.COMPLETED -> "Goal Completed"
      DailyCompletionState.IN_PROGRESS -> "In Progress"
      DailyCompletionState.NO_TARGET_SAVED -> "Saved Today"
      DailyCompletionState.NOT_STARTED -> "Open Planner"
    }

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .clickable(onClick = onClick)
        .testTag("home_daily_saving_planner_card"),
    shape = shape,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(40.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Outlined.Savings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.daily_savings_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                "Saved today: ${CurrencyFormatter.formatLkr(summary.savedTodayMinor)} / ${CurrencyFormatter.formatLkr(summary.todayTargetMinor)}",
              style = LedgerNumericSmallStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Icon(
          imageVector = Icons.Outlined.ChevronRight,
          contentDescription = "Open Daily Saving Planner",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      ObligationProgressBar(progressFraction = summary.dailyProgressFraction)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.LocalFireDepartment,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "${summary.currentStreakDays}-day streak",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = RoundedCornerShape(16.dp),
          color =
            if (summary.completionState == DailyCompletionState.COMPLETED ||
              summary.completionState == DailyCompletionState.NO_TARGET_SAVED
            ) {
              extended.positiveContainer
            } else {
              MaterialTheme.colorScheme.secondaryContainer
            },
        ) {
          Text(
            text = completionLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color =
              if (summary.completionState == DailyCompletionState.COMPLETED ||
                summary.completionState == DailyCompletionState.NO_TARGET_SAVED
              ) {
                extended.onPositiveContainer
              } else {
                MaterialTheme.colorScheme.onSecondaryContainer
              },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun DashboardListCard(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
      content()
    }
  }
}

@Composable
private fun UpcomingBillRow(
  item: UpcomingBillItem,
  timezoneId: String,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  val (badgeText, badgeBg, badgeFg) =
    when {
      item.isOverdue ->
        Triple(
          "Overdue",
          MaterialTheme.colorScheme.errorContainer,
          MaterialTheme.colorScheme.onErrorContainer,
        )
      item.isDueToday ->
        Triple("Due Today", extended.warningContainer, extended.onWarningContainer)
      else ->
        Triple(
          DateTimeUtils.formatShortDate(item.dueDateEpochMillis, timezoneId),
          MaterialTheme.colorScheme.surfaceContainerLow,
          MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(38.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.ReceiptLong,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = badgeFg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = CurrencyFormatter.formatLkr(item.remainingMinor),
      style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
  }
}

@Composable
private fun UpcomingDebtRow(
  item: UpcomingDebtItem,
  timezoneId: String,
) {
  val subtitle =
    buildString {
      append(if (item.direction == DebtDirection.OWED_BY_ME) "Owed to " else "Owed by ")
      append(item.counterpartyName)
      item.dueDateEpochMillis?.let {
        append(" • ")
        append(DateTimeUtils.formatShortDate(it, timezoneId))
      }
    }

  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(38.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.AccountBalanceWallet,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = CurrencyFormatter.formatLkr(item.remainingMinor),
      style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
  }
}

@Composable
private fun RecentPaymentRow(
  item: RecentPaymentItem,
  timezoneId: String,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = extended.positiveContainer,
        modifier = Modifier.size(38.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.Payments,
            contentDescription = null,
            tint = extended.onPositiveContainer,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            "${item.paymentMethod} • ${DateTimeUtils.formatShortDate(item.paidAtEpochMillis, timezoneId)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = CurrencyFormatter.formatLkr(item.amountMinor),
      style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.primary,
      maxLines = 1,
    )
  }
}
