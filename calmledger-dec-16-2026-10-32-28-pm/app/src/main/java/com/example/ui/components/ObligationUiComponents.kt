package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.ObligationDisplayStatus
import com.example.domain.ObligationFilter
import com.example.domain.ObligationSort
import com.example.ui.theme.CalmLedgerThemeTokens
import com.example.utils.DateTimeUtils

@Composable
fun ObligationSearchAndSortBar(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  selectedSort: ObligationSort,
  onSortSelected: (ObligationSort) -> Unit,
  searchTestTag: String,
  sortTestTag: String,
  modifier: Modifier = Modifier,
) {
  var sortExpanded by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.weight(1f).testTag(searchTestTag),
        placeholder = {
          Text(
            text = placeholder,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
        },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
              Icon(imageVector = Icons.Outlined.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(22.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
          ),
      )

      Box {
        OutlinedButton(
          onClick = { sortExpanded = true },
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.heightIn(min = 52.dp).testTag(sortTestTag),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.Sort,
            contentDescription = "Sort",
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              when (selectedSort) {
                ObligationSort.DUE_DATE -> "Due Date"
                ObligationSort.HIGHEST_REMAINING -> "Highest"
                ObligationSort.LOWEST_REMAINING -> "Lowest"
                ObligationSort.RECENTLY_ADDED -> "Recent"
              },
            maxLines = 1,
          )
        }

        DropdownMenu(
          expanded = sortExpanded,
          onDismissRequest = { sortExpanded = false },
        ) {
          ObligationSort.entries.forEach { sortOption ->
            DropdownMenuItem(
              text = {
                Text(
                  text = sortOption.label,
                  fontWeight =
                    if (sortOption == selectedSort) FontWeight.SemiBold else FontWeight.Normal,
                )
              },
              leadingIcon = {
                if (sortOption == selectedSort) {
                  Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              },
              onClick = {
                sortExpanded = false
                onSortSelected(sortOption)
              },
              modifier = Modifier.testTag("sort_option_${sortOption.name.lowercase()}"),
            )
          }
        }
      }
    }
  }
}

@Composable
fun ObligationFilterChipsRow(
  selectedFilter: ObligationFilter,
  onFilterSelected: (ObligationFilter) -> Unit,
  tagPrefix: String,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    ObligationFilter.entries.forEach { filter ->
      val selected = filter == selectedFilter
      FilterChip(
        selected = selected,
        onClick = { onFilterSelected(filter) },
        label = { Text(text = filter.label, maxLines = 1) },
        shape = RoundedCornerShape(20.dp),
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        modifier = Modifier.heightIn(min = 48.dp).testTag("${tagPrefix}_${filter.name.lowercase()}"),
      )
    }
  }
}

@Composable
fun ObligationStatusBadge(
  status: ObligationDisplayStatus,
  modifier: Modifier = Modifier,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  val (bg, fg, icon) =
    when (status) {
      ObligationDisplayStatus.COMPLETED ->
        Triple(extended.positiveContainer, extended.onPositiveContainer, Icons.Outlined.CheckCircle)
      ObligationDisplayStatus.OVERDUE ->
        Triple(
          MaterialTheme.colorScheme.errorContainer,
          MaterialTheme.colorScheme.onErrorContainer,
          Icons.Outlined.WarningAmber,
        )
      ObligationDisplayStatus.DUE_TODAY ->
        Triple(extended.warningContainer, extended.onWarningContainer, Icons.Outlined.Schedule)
      ObligationDisplayStatus.PARTIALLY_PAID ->
        Triple(
          MaterialTheme.colorScheme.secondaryContainer,
          MaterialTheme.colorScheme.onSecondaryContainer,
          Icons.Outlined.Schedule,
        )
      ObligationDisplayStatus.UPCOMING ->
        Triple(
          MaterialTheme.colorScheme.surfaceContainerHigh,
          MaterialTheme.colorScheme.onSurfaceVariant,
          Icons.Outlined.Schedule,
        )
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = bg,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = status.label,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = fg,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun ObligationProgressBar(
  progressFraction: Float,
  modifier: Modifier = Modifier,
) {
  val extended = CalmLedgerThemeTokens.extendedColors
  val safeFraction = progressFraction.coerceIn(0f, 1f)
  val animatedFraction by
    animateFloatAsState(
      targetValue = safeFraction,
      animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
      label = "card_progress_fill",
    )

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(10.dp)
        .clip(CircleShape)
        .background(extended.progressTrack)
        .border(0.75.dp, extended.progressTrackBorder, CircleShape)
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
              .height(3.dp)
              .align(Alignment.TopCenter)
              .background(
                Brush.verticalGradient(colors = listOf(extended.progressSpecular, Color.Transparent))
              )
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalmLedgerDatePickerDialog(
  initialLocalMillis: Long?,
  onDateSelected: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val initialUtcMillis =
    remember(initialLocalMillis) {
      DateTimeUtils.localMillisToUtcDatePickerMillis(
        initialLocalMillis ?: DateTimeUtils.nowEpochMillis()
      )
    }
  val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(
        onClick = {
          val selectedUtc = datePickerState.selectedDateMillis ?: initialUtcMillis
          onDateSelected(DateTimeUtils.utcDatePickerMillisToLocalMiddayMillis(selectedUtc))
        }
      ) {
        Text(text = stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  ) {
    DatePicker(state = datePickerState)
  }
}

@Composable
fun DeleteBillConfirmationDialog(
  billTitle: String,
  onConfirmDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(24.dp),
    title = {
      Text(
        text = stringResource(R.string.delete_bill_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Text(
        text = stringResource(R.string.delete_bill_body, billTitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      TextButton(
        onClick = onConfirmDelete,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("confirm_delete_bill_button"),
      ) {
        Text(text = stringResource(R.string.action_delete))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_delete_bill_button"),
      ) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}

@Composable
fun DeleteOrArchiveDebtConfirmationDialog(
  lenderName: String,
  onConfirmDelete: () -> Unit,
  onConfirmArchive: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(24.dp),
    title = {
      Text(
        text = stringResource(R.string.delete_debt_title),
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.delete_debt_body, lenderName),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Prefer keeping for history?",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            TextButton(
              onClick = onConfirmArchive,
              modifier = Modifier.testTag("confirm_archive_debt_button"),
            ) {
              Text(text = stringResource(R.string.action_archive))
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onConfirmDelete,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.testTag("confirm_delete_debt_button"),
      ) {
        Text(text = stringResource(R.string.action_delete))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_delete_debt_button"),
      ) {
        Text(text = stringResource(R.string.action_cancel))
      }
    },
  )
}
