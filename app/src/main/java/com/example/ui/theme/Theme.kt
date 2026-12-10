package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode

private val ElectroDarkColorScheme =
  darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF002B36),
    primaryContainer = ElectricCyanDarkContainer,
    onPrimaryContainer = OnElectricCyanDarkContainer,
    secondary = TealAccentDark,
    onSecondary = Color(0xFF003731),
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = OnTealContainerDark,
    tertiary = AmberDark,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    background = DeepSlateBackgroundDark,
    onBackground = DeepSlateOnSurfaceDark,
    surface = DeepSlateSurfaceDark,
    onSurface = DeepSlateOnSurfaceDark,
    surfaceVariant = DeepSlateSurfaceVariantDark,
    onSurfaceVariant = DeepSlateOnSurfaceVariantDark,
    outline = DeepSlateOutlineDark,
    outlineVariant = DeepSlateOutlineDark.copy(alpha = 0.55f),
  )

private val ElectroLightColorScheme =
  lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricCyanLightContainer,
    onPrimaryContainer = OnElectricCyanLightContainer,
    secondary = TealAccentLight,
    onSecondary = Color.White,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = OnTealContainerLight,
    tertiary = AmberLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = OnAmberContainerLight,
    background = CrispBackgroundLight,
    onBackground = CrispOnSurfaceLight,
    surface = CrispSurfaceLight,
    onSurface = CrispOnSurfaceLight,
    surfaceVariant = CrispSurfaceVariantLight,
    onSurfaceVariant = CrispOnSurfaceVariantLight,
    outline = CrispOutlineLight,
    outlineVariant = CrispOutlineLight.copy(alpha = 0.6f),
  )

val ElectroShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun ElectroHuntTheme(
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
    shapes = ElectroShapes,
    content = content,
  )
}
