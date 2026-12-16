package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AnimatedCardEntrance
import com.example.ui.components.CalmEmptyFoundationCard
import com.example.ui.components.CalmLedgerErrorState
import com.example.ui.components.CalmLedgerLoadingState
import com.example.ui.components.LedgerMetricTile
import com.example.ui.components.SectionHeaderRow
import com.example.utils.CurrencyFormatter
import com.example.viewmodel.InsightsViewModel
import com.example.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
  viewModel: InsightsViewModel,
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
      LazyColumn(
        modifier = modifier.fillMaxSize().testTag("insights_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        item {
          Text(
            text = stringResource(R.string.insights_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          )
        }

        item {
          AnimatedCardEntrance(modifier = Modifier.widthIn(max = 680.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              LedgerMetricTile(
                label = stringResource(R.string.home_summary_net_cashflow),
                formattedAmount =
                  CurrencyFormatter.formatLkr(data.totalIncomeMinor - data.totalExpenseMinor),
                icon = Icons.Outlined.Insights,
                modifier = Modifier.weight(1f),
              )
              LedgerMetricTile(
                label = stringResource(R.string.home_summary_savings),
                formattedAmount = CurrencyFormatter.formatLkr(data.totalSavingsMinor),
                icon = Icons.Outlined.Savings,
                accentColor = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        item {
          AnimatedCardEntrance(delayMillis = 50, modifier = Modifier.widthIn(max = 680.dp)) {
            Card(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(24.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                SectionHeaderRow(
                  title = stringResource(R.string.settings_categories_seeded),
                  trailingBadge = "${data.categories.size}",
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  data.categories.forEach { category ->
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.surfaceContainerLow,
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                      Text(
                        text = category.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        item {
          AnimatedCardEntrance(delayMillis = 75, modifier = Modifier.widthIn(max = 680.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              InsightsShortcutCard(
                icon = Icons.Outlined.Savings,
                title = stringResource(R.string.daily_savings_title),
                subtitle = "Track daily saving targets, streak, weekly and monthly goals",
                onClick = onOpenDailySavingPlanner,
                testTag = "insights_open_daily_savings_card",
              )
              InsightsShortcutCard(
                icon = Icons.Outlined.History,
                title = stringResource(R.string.transactions_title),
                subtitle = "Search, filter, edit, delete, and share receipts for all payments",
                onClick = onOpenTransactionHistory,
                testTag = "insights_open_transactions_card",
              )
            }
          }
        }

        item {
          AnimatedCardEntrance(delayMillis = 90, modifier = Modifier.widthIn(max = 680.dp)) {
            CalmEmptyFoundationCard(
              icon = Icons.Outlined.Insights,
              title = stringResource(R.string.insights_empty_title),
              description = stringResource(R.string.insights_empty_body),
              badgeText = "incomes, expenses & savings ready",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun InsightsShortcutCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  val shape = RoundedCornerShape(22.dp)
  Card(
    modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick).testTag(testTag),
    shape = shape,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Icon(
        imageVector = Icons.Outlined.ChevronRight,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
