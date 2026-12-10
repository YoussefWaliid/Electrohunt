package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.local.ThemeMode

private val ElectroDarkColorScheme =
  darkColorScheme(
    primary = CircuitCyanDark,
    onPrimary = OnCircuitCyanDark,
    primaryContainer = CircuitCyanContainerDark,
    onPrimaryContainer = OnCircuitCyanContainerDark,
    secondary = PcbTealDark,
    onSecondary = Color(0xFF003731),
    secondaryContainer = PcbTealContainerDark,
    onSecondaryContainer = OnPcbTealContainerDark,
    tertiary = CopperAmberDark,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = CopperAmberContainerDark,
    onTertiaryContainer = OnCopperAmberContainerDark,
    background = SlateBackgroundDark,
    onBackground = SlateOnSurfaceDark,
    surface = SlateSurfaceDark,
    onSurface = SlateOnSurfaceDark,
    surfaceVariant = SlateSurfaceVariantDark,
    onSurfaceVariant = SlateOnSurfaceVariantDark,
    outline = SlateOutlineDark,
    outlineVariant = Color(0xFF1E293B),
  )

private val ElectroLightColorScheme =
  lightColorScheme(
    primary = CircuitBlueLight,
    onPrimary = Color.White,
    primaryContainer = CircuitBlueContainerLight,
    onPrimaryContainer = OnCircuitBlueContainerLight,
    secondary = PcbTealLight,
    onSecondary = Color.White,
    secondaryContainer = PcbTealContainerLight,
    onSecondaryContainer = OnPcbTealContainerLight,
    tertiary = CopperAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = CopperAmberContainerLight,
    onTertiaryContainer = OnCopperAmberContainerLight,
    background = LabBackgroundLight,
    onBackground = LabOnSurfaceLight,
    surface = LabSurfaceLight,
    onSurface = LabOnSurfaceLight,
    surfaceVariant = LabSurfaceVariantLight,
    onSurfaceVariant = LabOnSurfaceVariantLight,
    outline = LabOutlineLight,
    outlineVariant = Color(0xFFE2E8F0),
  )

@Composable
fun ElectroCompareTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  isArabic: Boolean = false,
  content: @Composable () -> Unit,
) {
  val darkTheme =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val colorScheme = if (darkTheme) ElectroDarkColorScheme else ElectroLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = electroTypography(isArabic),
    content = content,
  )
}
