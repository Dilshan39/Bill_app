package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.settings.AccountMode
import com.example.settings.AppThemeMode
import com.example.ui.components.AnimatedCardEntrance
import com.example.ui.components.CalmLedgerErrorState
import com.example.ui.components.CalmLedgerLoadingState
import com.example.ui.components.GoogleSignInPendingDialog
import com.example.ui.theme.MintIvoryBackground
import com.example.ui.theme.MintIvoryPrimary
import com.example.ui.theme.MintIvorySecondary
import com.example.ui.theme.OceanMistBackground
import com.example.ui.theme.OceanMistPrimary
import com.example.ui.theme.OceanMistTertiary
import com.example.ui.theme.SlateMidnightBackground
import com.example.ui.theme.SlateMidnightPrimary
import com.example.ui.theme.SlateMidnightSecondary
import com.example.viewmodel.SettingsViewModel
import com.example.viewmodel.UiState

@Composable
fun SettingsScreen(
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  when (val state = uiState) {
    UiState.Loading -> CalmLedgerLoadingState(modifier = modifier)
    is UiState.Error -> CalmLedgerErrorState(message = state.message, modifier = modifier)
    is UiState.Success -> {
      val data = state.data

      if (data.showGoogleNotConfiguredDialog) {
        GoogleSignInPendingDialog(onDismiss = viewModel::dismissGoogleDialog)
      }

      LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        item {
          Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
          )
        }

        // Appearance & Theme Section
        item {
          AnimatedCardEntrance(
            delayMillis = 20,
            modifier = Modifier.widthIn(max = 680.dp),
          ) {
            SettingsSectionCard(
              title = stringResource(R.string.settings_section_appearance),
              icon = Icons.Outlined.Palette,
            ) {
              Text(
                text = stringResource(R.string.settings_theme_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              val themeOptions =
                listOf(
                  ThemeOptionMeta(
                    mode = AppThemeMode.SYSTEM_DEFAULT,
                    title = stringResource(R.string.theme_system_default),
                    description = stringResource(R.string.theme_system_default_desc),
                    swatchPrimary = MaterialTheme.colorScheme.primary,
                    swatchSecondary = MaterialTheme.colorScheme.secondary,
                    swatchBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                    testTag = "theme_option_system_default",
                  ),
                  ThemeOptionMeta(
                    mode = AppThemeMode.MINT_IVORY,
                    title = stringResource(R.string.theme_mint_ivory),
                    description = stringResource(R.string.theme_mint_ivory_desc),
                    swatchPrimary = MintIvoryPrimary,
                    swatchSecondary = MintIvorySecondary,
                    swatchBackground = MintIvoryBackground,
                    testTag = "theme_option_mint_ivory",
                  ),
                  ThemeOptionMeta(
                    mode = AppThemeMode.SLATE_MIDNIGHT,
                    title = stringResource(R.string.theme_slate_midnight),
                    description = stringResource(R.string.theme_slate_midnight_desc),
                    swatchPrimary = SlateMidnightPrimary,
                    swatchSecondary = SlateMidnightSecondary,
                    swatchBackground = SlateMidnightBackground,
                    testTag = "theme_option_slate_midnight",
                  ),
                  ThemeOptionMeta(
                    mode = AppThemeMode.OCEAN_MIST,
                    title = stringResource(R.string.theme_ocean_mist),
                    description = stringResource(R.string.theme_ocean_mist_desc),
                    swatchPrimary = OceanMistPrimary,
                    swatchSecondary = OceanMistTertiary,
                    swatchBackground = OceanMistBackground,
                    testTag = "theme_option_ocean_mist",
                  ),
                )

              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                themeOptions.forEach { option ->
                  ThemeOptionRow(
                    option = option,
                    selected = data.preferences.themeMode == option.mode,
                    onClick = { viewModel.setThemeMode(option.mode) },
                  )
                }
              }
            }
          }
        }

        // Account & Sync Mode Section
        item {
          AnimatedCardEntrance(
            delayMillis = 60,
            modifier = Modifier.widthIn(max = 680.dp),
          ) {
            SettingsSectionCard(
              title = stringResource(R.string.settings_section_account),
            ) {
              val modeText =
                when (data.preferences.accountMode) {
                  AccountMode.LOCAL_ONLY -> stringResource(R.string.settings_mode_local)
                  AccountMode.GOOGLE_CLOUD ->
                    data.cloudAccountState.email ?: stringResource(R.string.settings_mode_cloud_pending)
                  AccountMode.UNDECIDED -> stringResource(R.string.settings_mode_local)
                }

              SettingsInfoRow(
                icon = Icons.Outlined.CloudSync,
                label = stringResource(R.string.settings_mode_label),
                value = modeText,
              )

              Spacer(modifier = Modifier.height(6.dp))

              Button(
                onClick = viewModel::switchToAccountModeSelection,
                modifier =
                  Modifier.fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_switch_account_mode_button"),
                shape = RoundedCornerShape(20.dp),
              ) {
                Icon(imageVector = Icons.Outlined.SwapHoriz, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.settings_switch_to_welcome))
              }

              OutlinedButton(
                onClick = viewModel::onConnectGoogleAccountClicked,
                modifier =
                  Modifier.fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_connect_google_button"),
                shape = RoundedCornerShape(20.dp),
              ) {
                Text(text = stringResource(R.string.settings_google_connect))
              }
            }
          }
        }

        // Currency & Timezone Section
        item {
          AnimatedCardEntrance(
            delayMillis = 100,
            modifier = Modifier.widthIn(max = 680.dp),
          ) {
            SettingsSectionCard(
              title = stringResource(R.string.settings_section_currency_date),
            ) {
              SettingsInfoRow(
                icon = Icons.Outlined.CurrencyExchange,
                label = stringResource(R.string.settings_currency_label),
                value = stringResource(R.string.settings_currency_value),
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              SettingsInfoRow(
                icon = Icons.Outlined.Schedule,
                label = stringResource(R.string.settings_timezone_label),
                value = stringResource(R.string.settings_timezone_value),
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Column {
                    Text(
                      text = "Bill & Debt Reminders",
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text =
                        "${stringResource(R.string.settings_notifications_scheduled)}: ${data.scheduledNotificationsCount}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Switch(
                  checked = data.preferences.notificationsEnabled,
                  onCheckedChange = viewModel::setNotificationsEnabled,
                  modifier = Modifier.testTag("settings_notifications_switch"),
                )
              }
            }
          }
        }

        // Local Database & Privacy Section
        item {
          AnimatedCardEntrance(
            delayMillis = 140,
            modifier = Modifier.widthIn(max = 680.dp),
          ) {
            SettingsSectionCard(
              title = stringResource(R.string.settings_section_storage),
            ) {
              SettingsInfoRow(
                icon = Icons.Outlined.Storage,
                label = "Storage Engine",
                value = stringResource(R.string.settings_storage_status),
              )
              Text(
                text = stringResource(R.string.settings_privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

private data class ThemeOptionMeta(
  val mode: AppThemeMode,
  val title: String,
  val description: String,
  val swatchPrimary: Color,
  val swatchSecondary: Color,
  val swatchBackground: Color,
  val testTag: String,
)

@Composable
private fun ThemeOptionRow(
  option: ThemeOptionMeta,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val containerColor =
    if (selected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    }
  val borderColor =
    if (selected) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.outlineVariant
    }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = containerColor,
    border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .testTag(option.testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Mini Palette Swatch
        Box(
          modifier =
            Modifier.size(38.dp)
              .clip(CircleShape)
              .background(option.swatchBackground)
              .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(option.swatchPrimary))
            Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(option.swatchSecondary))
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = option.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = option.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      if (selected) {
        Icon(
          imageVector = Icons.Outlined.CheckCircle,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
      } else {
        RadioButton(selected = false, onClick = onClick)
      }
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (icon != null) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      content()
    }
  }
}

@Composable
private fun SettingsInfoRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
    )
    Column {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
