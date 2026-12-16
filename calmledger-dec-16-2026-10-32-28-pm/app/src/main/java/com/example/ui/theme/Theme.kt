package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.settings.AppThemeMode

private val MintIvoryColorScheme =
  lightColorScheme(
    primary = MintIvoryPrimary,
    onPrimary = MintIvoryOnPrimary,
    primaryContainer = MintIvoryPrimaryContainer,
    onPrimaryContainer = MintIvoryOnPrimaryContainer,
    secondary = MintIvorySecondary,
    onSecondary = MintIvoryOnSecondary,
    secondaryContainer = MintIvorySecondaryContainer,
    onSecondaryContainer = MintIvoryOnSecondaryContainer,
    tertiary = MintIvoryTertiary,
    onTertiary = MintIvoryOnTertiary,
    tertiaryContainer = MintIvoryTertiaryContainer,
    onTertiaryContainer = MintIvoryOnTertiaryContainer,
    background = MintIvoryBackground,
    onBackground = MintIvoryOnBackground,
    surface = MintIvorySurface,
    onSurface = MintIvoryOnSurface,
    surfaceVariant = MintIvorySurfaceMedium,
    onSurfaceVariant = MintIvoryOnSurfaceVariant,
    surfaceContainerLowest = MintIvorySurface,
    surfaceContainerLow = MintIvorySurfaceLow,
    surfaceContainer = MintIvorySurfaceMedium,
    surfaceContainerHigh = MintIvorySurfaceHigh,
    outline = MintIvoryOutline,
    outlineVariant = MintIvoryOutlineVariant,
    error = MintIvoryError,
    onError = MintIvoryOnError,
    errorContainer = MintIvoryErrorContainer,
    onErrorContainer = MintIvoryOnErrorContainer,
  )

private val SlateMidnightColorScheme =
  darkColorScheme(
    primary = SlateMidnightPrimary,
    onPrimary = SlateMidnightOnPrimary,
    primaryContainer = SlateMidnightPrimaryContainer,
    onPrimaryContainer = SlateMidnightOnPrimaryContainer,
    secondary = SlateMidnightSecondary,
    onSecondary = SlateMidnightOnSecondary,
    secondaryContainer = SlateMidnightSecondaryContainer,
    onSecondaryContainer = SlateMidnightOnSecondaryContainer,
    tertiary = SlateMidnightTertiary,
    onTertiary = SlateMidnightOnTertiary,
    tertiaryContainer = SlateMidnightTertiaryContainer,
    onTertiaryContainer = SlateMidnightOnTertiaryContainer,
    background = SlateMidnightBackground,
    onBackground = SlateMidnightOnBackground,
    surface = SlateMidnightSurface,
    onSurface = SlateMidnightOnSurface,
    surfaceVariant = SlateMidnightSurfaceMedium,
    onSurfaceVariant = SlateMidnightOnSurfaceVariant,
    surfaceContainerLowest = SlateMidnightSurfaceLow,
    surfaceContainerLow = SlateMidnightSurface,
    surfaceContainer = SlateMidnightSurfaceMedium,
    surfaceContainerHigh = SlateMidnightSurfaceHigh,
    outline = SlateMidnightOutline,
    outlineVariant = SlateMidnightOutlineVariant,
    error = SlateMidnightError,
    onError = SlateMidnightOnError,
    errorContainer = SlateMidnightErrorContainer,
    onErrorContainer = SlateMidnightOnErrorContainer,
  )

private val OceanMistColorScheme =
  lightColorScheme(
    primary = OceanMistPrimary,
    onPrimary = OceanMistOnPrimary,
    primaryContainer = OceanMistPrimaryContainer,
    onPrimaryContainer = OceanMistOnPrimaryContainer,
    secondary = OceanMistSecondary,
    onSecondary = OceanMistOnSecondary,
    secondaryContainer = OceanMistSecondaryContainer,
    onSecondaryContainer = OceanMistOnSecondaryContainer,
    tertiary = OceanMistTertiary,
    onTertiary = OceanMistOnTertiary,
    tertiaryContainer = OceanMistTertiaryContainer,
    onTertiaryContainer = OceanMistOnTertiaryContainer,
    background = OceanMistBackground,
    onBackground = OceanMistOnBackground,
    surface = OceanMistSurface,
    onSurface = OceanMistOnSurface,
    surfaceVariant = OceanMistSurfaceMedium,
    onSurfaceVariant = OceanMistOnSurfaceVariant,
    surfaceContainerLowest = OceanMistSurface,
    surfaceContainerLow = OceanMistSurfaceLow,
    surfaceContainer = OceanMistSurfaceMedium,
    surfaceContainerHigh = OceanMistSurfaceHigh,
    outline = OceanMistOutline,
    outlineVariant = OceanMistOutlineVariant,
    error = OceanMistError,
    onError = OceanMistOnError,
    errorContainer = OceanMistErrorContainer,
    onErrorContainer = OceanMistOnErrorContainer,
  )

@Immutable
data class CalmLedgerExtendedColors(
  val heroCardTop: Color,
  val heroCardBottom: Color,
  val heroCardOnSurface: Color,
  val heroCardOnMuted: Color,
  val heroTopHighlight: Color,
  val heroBottomShadow: Color,
  val progressTrack: Color,
  val progressTrackBorder: Color,
  val progressFillStart: Color,
  val progressFillEnd: Color,
  val progressSpecular: Color,
  val positiveContainer: Color,
  val onPositiveContainer: Color,
  val warningContainer: Color,
  val onWarningContainer: Color,
  val isDark: Boolean,
)

private val MintIvoryExtendedColors =
  CalmLedgerExtendedColors(
    heroCardTop = Color(0xFF175B49),
    heroCardBottom = Color(0xFF0E392E),
    heroCardOnSurface = Color(0xFFF8FAF8),
    heroCardOnMuted = Color(0xFFCDE2D9),
    heroTopHighlight = Color(0x45FFFFFF),
    heroBottomShadow = Color(0x30072019),
    progressTrack = Color(0xFFE0EBE5),
    progressTrackBorder = Color(0xFFC7D8CF),
    progressFillStart = Color(0xFF1A6854),
    progressFillEnd = Color(0xFF42A586),
    progressSpecular = Color(0x40FFFFFF),
    positiveContainer = Color(0xFFD8EFE4),
    onPositiveContainer = Color(0xFF0E3D2E),
    warningContainer = Color(0xFFF6E7CE),
    onWarningContainer = Color(0xFF53360B),
    isDark = false,
  )

private val SlateMidnightExtendedColors =
  CalmLedgerExtendedColors(
    heroCardTop = Color(0xFF1E2D3D),
    heroCardBottom = Color(0xFF141E2A),
    heroCardOnSurface = Color(0xFFF0F5FA),
    heroCardOnMuted = Color(0xFFA7B8CA),
    heroTopHighlight = Color(0x28FFFFFF),
    heroBottomShadow = Color(0x5504080D),
    progressTrack = Color(0xFF1F2B38),
    progressTrackBorder = Color(0xFF334354),
    progressFillStart = Color(0xFF3E9C7E),
    progressFillEnd = Color(0xFF7AE0BC),
    progressSpecular = Color(0x35FFFFFF),
    positiveContainer = Color(0xFF1A3F34),
    onPositiveContainer = Color(0xFFB7EEDB),
    warningContainer = Color(0xFF493617),
    onWarningContainer = Color(0xFFF6D9A0),
    isDark = true,
  )

private val OceanMistExtendedColors =
  CalmLedgerExtendedColors(
    heroCardTop = Color(0xFF13687B),
    heroCardBottom = Color(0xFF0B4654),
    heroCardOnSurface = Color(0xFFF5FBFB),
    heroCardOnMuted = Color(0xFFC6E4EA),
    heroTopHighlight = Color(0x45FFFFFF),
    heroBottomShadow = Color(0x3005252D),
    progressTrack = Color(0xFFD5E8EC),
    progressTrackBorder = Color(0xFFB8D4DA),
    progressFillStart = Color(0xFF126A7D),
    progressFillEnd = Color(0xFF38A6A1),
    progressSpecular = Color(0x42FFFFFF),
    positiveContainer = Color(0xFFD2ECEA),
    onPositiveContainer = Color(0xFF0C3E3B),
    warningContainer = Color(0xFFF5E6D3),
    onWarningContainer = Color(0xFF4F2F0E),
    isDark = false,
  )

val LocalCalmLedgerColors = staticCompositionLocalOf { MintIvoryExtendedColors }

val CalmLedgerShapes =
  Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

data class ResolvedCalmLedgerPalette(
  val colorScheme: ColorScheme,
  val extended: CalmLedgerExtendedColors,
)

fun resolveCalmLedgerPalette(
  themeMode: AppThemeMode,
  systemInDarkTheme: Boolean,
): ResolvedCalmLedgerPalette {
  return when (themeMode) {
    AppThemeMode.MINT_IVORY ->
      ResolvedCalmLedgerPalette(MintIvoryColorScheme, MintIvoryExtendedColors)
    AppThemeMode.SLATE_MIDNIGHT ->
      ResolvedCalmLedgerPalette(SlateMidnightColorScheme, SlateMidnightExtendedColors)
    AppThemeMode.OCEAN_MIST ->
      ResolvedCalmLedgerPalette(OceanMistColorScheme, OceanMistExtendedColors)
    AppThemeMode.SYSTEM_DEFAULT ->
      if (systemInDarkTheme) {
        ResolvedCalmLedgerPalette(SlateMidnightColorScheme, SlateMidnightExtendedColors)
      } else {
        ResolvedCalmLedgerPalette(MintIvoryColorScheme, MintIvoryExtendedColors)
      }
  }
}

object CalmLedgerThemeTokens {
  val extendedColors: CalmLedgerExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCalmLedgerColors.current
}

@Composable
fun CalmLedgerTheme(
  themeMode: AppThemeMode = AppThemeMode.SYSTEM_DEFAULT,
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val resolved = resolveCalmLedgerPalette(themeMode = themeMode, systemInDarkTheme = darkTheme)

  CompositionLocalProvider(LocalCalmLedgerColors provides resolved.extended) {
    MaterialTheme(
      colorScheme = resolved.colorScheme,
      typography = CalmLedgerTypography,
      shapes = CalmLedgerShapes,
      content = content,
    )
  }
}
