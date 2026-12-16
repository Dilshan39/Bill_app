package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.DailyTargetStatus
import com.example.data.repository.LedgerOverviewSummary
import com.example.ui.theme.CalmLedgerThemeTokens
import com.example.ui.theme.LedgerHeroCurrencyStyle
import com.example.ui.theme.LedgerNumericMediumStyle
import com.example.ui.theme.LedgerNumericSmallStyle
import com.example.utils.CurrencyFormatter
import kotlin.math.roundToLong

@Composable
fun CalmLedgerBrandMark(
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  containerColor: Color = MaterialTheme.colorScheme.primary,
  strokeColor: Color = MaterialTheme.colorScheme.onPrimary,
  accentColor: Color = MaterialTheme.colorScheme.secondaryContainer,
) {
  val cd = stringResource(R.string.cd_brand_mark)
  Surface(
    modifier = modifier.size(size).semantics { contentDescription = cd },
    shape = CircleShape,
    color = containerColor,
    tonalElevation = 2.dp,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.22f)) {
      val w = this.size.width
      val h = this.size.height
      val strokePx = w * 0.09f

      val leftPage =
        Path().apply {
          moveTo(w * 0.5f, h * 0.82f)
          lineTo(w * 0.12f, h * 0.66f)
          lineTo(w * 0.12f, h * 0.2f)
          lineTo(w * 0.5f, h * 0.36f)
          close()
        }
      drawPath(
        path = leftPage,
        color = strokeColor,
        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      val rightLeaf =
        Path().apply {
          moveTo(w * 0.5f, h * 0.82f)
          lineTo(w * 0.88f, h * 0.66f)
          lineTo(w * 0.88f, h * 0.2f)
          lineTo(w * 0.5f, h * 0.36f)
        }
      drawPath(
        path = rightLeaf,
        color = accentColor,
        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      drawLine(
        color = accentColor,
        start = Offset(w * 0.5f, h * 0.36f),
        end = Offset(w * 0.5f, h * 0.82f),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = accentColor,
        start = Offset(w * 0.2f, h * 0.94f),
        end = Offset(w * 0.8f, h * 0.94f),
        strokeWidth = strokePx * 0.85f,
        cap = StrokeCap.Round,
      )
    }
  }
}

@Composable
fun AnimatedCardEntrance(
  delayMillis: Int = 0,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val alpha = remember { androidx.compose.animation.core.Animatable(0f) }
  val offsetY = remember { androidx.compose.animation.core.Animatable(18f) }

  LaunchedEffect(Unit) {
    if (delayMillis > 0) {
      kotlinx.coroutines.delay(delayMillis.toLong())
    }
    alpha.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
    )
  }
  LaunchedEffect(Unit) {
    if (delayMillis > 0) {
      kotlinx.coroutines.delay(delayMillis.toLong())
    }
    offsetY.animateTo(
      targetValue = 0f,
      animationSpec = tween(durationMillis = 270, easing = FastOutSlowInEasing),
    )
  }

  Box(
    modifier =
      modifier.graphicsLayer {
        this.alpha = alpha.value
        translationY = offsetY.value
      }
  ) {
    content()
  }
}

@Composable
fun HeroFinancialSummaryCard(
  summary: LedgerOverviewSummary,
  monthLabel: String,
  onCardClick: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.985f else 1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "hero_card_press_scale",
    )

  val animatedObligations by
    animateFloatAsState(
      targetValue = summary.totalRemainingObligationsMinor.toFloat(),
      animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
      label = "hero_obligations_counter",
    )

  val cardShape = RoundedCornerShape(26.dp)

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .shadow(
          elevation = 16.dp,
          shape = cardShape,
          ambientColor = extended.heroBottomShadow,
          spotColor = extended.heroBottomShadow,
        )
        .clip(cardShape)
        .background(
          Brush.verticalGradient(
            colors = listOf(extended.heroCardTop, extended.heroCardBottom)
          )
        )
        .border(
          width = 1.dp,
          brush =
            Brush.verticalGradient(
              colors = listOf(extended.heroTopHighlight, extended.heroBottomShadow)
            ),
          shape = cardShape,
        )
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = extended.heroCardOnSurface.copy(alpha = 0.2f)),
          onClick = onCardClick,
        )
        .testTag("hero_financial_summary_card")
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.home_remaining_obligations_label),
            style = MaterialTheme.typography.labelLarge,
            color = extended.heroCardOnMuted,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = CurrencyFormatter.formatLkr(animatedObligations.roundToLong()),
            style = LedgerHeroCurrencyStyle,
            color = extended.heroCardOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("home_net_balance_value"),
          )
        }
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = extended.heroCardOnSurface.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, extended.heroTopHighlight),
        ) {
          Text(
            text = monthLabel,
            style = MaterialTheme.typography.labelMedium,
            color = extended.heroCardOnSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      // 2x2 Key Obligation Metrics
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HeroStatPill(
            label = stringResource(R.string.home_total_monthly_bills),
            value = CurrencyFormatter.formatLkr(summary.totalMonthlyBillsMinor),
            textColor = extended.heroCardOnSurface,
            mutedColor = extended.heroCardOnMuted,
            surfaceColor = extended.heroCardOnSurface.copy(alpha = 0.10f),
            modifier = Modifier.weight(1f),
          )
          HeroStatPill(
            label = stringResource(R.string.home_remaining_bills),
            value = CurrencyFormatter.formatLkr(summary.pendingBillsMinor),
            textColor = extended.heroCardOnSurface,
            mutedColor = extended.heroCardOnMuted,
            surfaceColor = extended.heroCardOnSurface.copy(alpha = 0.10f),
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HeroStatPill(
            label = stringResource(R.string.home_remaining_debt),
            value = CurrencyFormatter.formatLkr(summary.activeOwedByMeMinor),
            textColor = extended.heroCardOnSurface,
            mutedColor = extended.heroCardOnMuted,
            surfaceColor = extended.heroCardOnSurface.copy(alpha = 0.10f),
            modifier = Modifier.weight(1f),
          )
          HeroStatPill(
            label = stringResource(R.string.home_paid_this_month),
            value = CurrencyFormatter.formatLkr(summary.totalPaidThisMonthMinor),
            textColor = extended.heroCardOnSurface,
            mutedColor = extended.heroCardOnMuted,
            surfaceColor = extended.heroCardOnSurface.copy(alpha = 0.10f),
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Due Today & Overdue Strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(20.dp),
          color = extended.heroCardOnSurface.copy(alpha = 0.12f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.home_bills_due_today),
              style = MaterialTheme.typography.labelSmall,
              color = extended.heroCardOnMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (summary.billsDueTodayCount > 0) {
                  "${summary.billsDueTodayCount} • ${CurrencyFormatter.formatLkr(summary.billsDueTodayMinor)}"
                } else {
                  "0"
                },
              style = LedgerNumericSmallStyle,
              color = extended.heroCardOnSurface,
              maxLines = 1,
            )
          }
        }

        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(20.dp),
          color =
            if (summary.overduePaymentsCount > 0) {
              MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.88f)
            } else {
              extended.heroCardOnSurface.copy(alpha = 0.12f)
            },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.home_overdue_payments),
              style = MaterialTheme.typography.labelSmall,
              color =
                if (summary.overduePaymentsCount > 0) {
                  MaterialTheme.colorScheme.onErrorContainer
                } else {
                  extended.heroCardOnMuted
                },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (summary.overduePaymentsCount > 0) {
                  "${summary.overduePaymentsCount} • ${CurrencyFormatter.formatLkr(summary.overduePaymentsMinor)}"
                } else {
                  "0"
                },
              style = LedgerNumericSmallStyle,
              color =
                if (summary.overduePaymentsCount > 0) {
                  MaterialTheme.colorScheme.onErrorContainer
                } else {
                  extended.heroCardOnSurface
                },
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeroStatPill(
  label: String,
  value: String,
  textColor: Color,
  mutedColor: Color,
  surfaceColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = surfaceColor,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = mutedColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun CalmLedgerOverallProgressCard(
  progressFraction: Float,
  progressPercent: Int,
  dailySavingTargetMinor: Long,
  dailyTargetStatus: DailyTargetStatus,
  daysRemainingInMonth: Int,
  modifier: Modifier = Modifier,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  val safeFraction = progressFraction.coerceIn(0f, 1f)
  val animatedFraction by
    animateFloatAsState(
      targetValue = safeFraction,
      animationSpec = tween(durationMillis = 330, easing = FastOutSlowInEasing),
      label = "overall_progress_fill",
    )
  val animatedPercent by
    animateIntAsState(
      targetValue = progressPercent.coerceIn(0, 100),
      animationSpec = tween(durationMillis = 330, easing = FastOutSlowInEasing),
      label = "overall_progress_percent",
    )

  Card(
    modifier = modifier.fillMaxWidth().testTag("overall_progress_card"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.home_overall_progress),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "$animatedPercent%",
          style = LedgerNumericMediumStyle.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("overall_progress_percent_text"),
        )
      }

      // Large Pill Progress Track with Layered Gradient Fill & Specular Highlight
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(22.dp)
            .clip(CircleShape)
            .background(extended.progressTrack)
            .border(1.dp, extended.progressTrackBorder, CircleShape)
            .testTag("overall_progress_bar")
      ) {
        if (animatedFraction > 0.01f) {
          Box(
            modifier =
              Modifier.fillMaxWidth(animatedFraction)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(extended.progressFillStart, extended.progressFillEnd)
                  )
                )
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(7.dp)
                  .align(Alignment.TopCenter)
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(extended.progressSpecular, Color.Transparent)
                    )
                  )
            )
          }
        }
      }

      // Daily Target Display + Status Pill
      val (statusText, statusBg, statusFg, statusIcon) =
        when (dailyTargetStatus) {
          DailyTargetStatus.OVERDUE_ACTION_REQUIRED ->
            StatusVisuals(
              text = stringResource(R.string.home_status_overdue),
              bg = MaterialTheme.colorScheme.errorContainer,
              fg = MaterialTheme.colorScheme.onErrorContainer,
              icon = Icons.Outlined.WarningAmber,
            )
          DailyTargetStatus.DUE_TODAY ->
            StatusVisuals(
              text = stringResource(R.string.home_status_due_today),
              bg = extended.warningContainer,
              fg = extended.onWarningContainer,
              icon = Icons.Outlined.Schedule,
            )
          DailyTargetStatus.ON_TRACK ->
            StatusVisuals(
              text = stringResource(R.string.home_status_on_track),
              bg = extended.positiveContainer,
              fg = extended.onPositiveContainer,
              icon = Icons.Outlined.CheckCircle,
            )
        }

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text =
                stringResource(
                  R.string.home_daily_target_format,
                  CurrencyFormatter.formatLkr(dailySavingTargetMinor.coerceAtLeast(0L)),
                ),
              style = LedgerNumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("daily_saving_target_text"),
            )
            Text(
              text =
                "${stringResource(R.string.home_daily_target_label)} • $daysRemainingInMonth days left",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = statusBg,
            modifier = Modifier.testTag("daily_target_status_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = statusIcon,
                contentDescription = null,
                tint = statusFg,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = statusFg,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}

private data class StatusVisuals(
  val text: String,
  val bg: Color,
  val fg: Color,
  val icon: ImageVector,
)

@Composable
fun CalmLedgerLoadingState(modifier: Modifier = Modifier) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    CircularProgressIndicator(
      color = MaterialTheme.colorScheme.primary,
      strokeWidth = 3.dp,
    )
  }
}

@Composable
fun CalmLedgerErrorState(
  message: String,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize().padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors =
        CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.errorContainer,
          contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
      shape = MaterialTheme.shapes.medium,
    ) {
      Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Something needs attention", style = MaterialTheme.typography.titleMedium)
        Text(text = message, style = MaterialTheme.typography.bodyMedium)
      }
    }
  }
}

@Composable
fun LedgerMetricTile(
  label: String,
  formattedAmount: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  accentColor: Color = MaterialTheme.colorScheme.primary,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = accentColor.copy(alpha = 0.12f),
          modifier = Modifier.size(32.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = formattedAmount,
        style = LedgerNumericMediumStyle,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun CalmEmptyFoundationCard(
  icon: ImageVector,
  title: String,
  description: String,
  modifier: Modifier = Modifier,
  badgeText: String? = null,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(50.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(24.dp),
          )
        }
      }
      if (!badgeText.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun GoogleSignInPendingDialog(
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = MaterialTheme.shapes.large,
    title = {
      Text(
        text = stringResource(R.string.welcome_google_unavailable_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Text(
        text = stringResource(R.string.welcome_google_unavailable_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("google_pending_dismiss_button"),
      ) {
        Text(text = stringResource(R.string.action_got_it))
      }
    },
  )
}

@Composable
fun SectionHeaderRow(
  title: String,
  trailingBadge: String? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (!trailingBadge.isNullOrBlank()) {
      Spacer(modifier = Modifier.width(8.dp))
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Text(
          text = trailingBadge,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }
  }
}
