package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.AccentColor
import com.example.data.local.ThemeMode

private data class AccentTokens(
  val primary: Color,
  val onPrimary: Color,
  val primaryContainer: Color,
  val onPrimaryContainer: Color,
  val secondary: Color,
  val secondaryContainer: Color,
  val onSecondaryContainer: Color,
  val tertiary: Color,
  val tertiaryContainer: Color,
  val onTertiaryContainer: Color,
)

private fun accentTokensFor(accent: AccentColor, isDark: Boolean): AccentTokens {
  return if (isDark) {
    when (accent) {
      AccentColor.MONOCHROME ->
        AccentTokens(
          primary = AccentMonoDark,
          onPrimary = Color(0xFF09090B),
          primaryContainer = AccentMonoDarkContainer,
          onPrimaryContainer = Color(0xFFFAFAFA),
          secondary = Color(0xFFD4D4D8),
          secondaryContainer = Color(0xFF27272A),
          onSecondaryContainer = Color(0xFFF4F4F5),
          tertiary = Color(0xFFA1A1AA),
          tertiaryContainer = Color(0xFF222226),
          onTertiaryContainer = Color(0xFFE4E4E7),
        )
      AccentColor.EMERALD ->
        AccentTokens(
          primary = AccentEmerald,
          onPrimary = Color(0xFF022C22),
          primaryContainer = AccentEmeraldDarkContainer,
          onPrimaryContainer = Color(0xFFD1FAE5),
          secondary = Color(0xFF6EE7B7),
          secondaryContainer = Color(0xFF064E3B),
          onSecondaryContainer = Color(0xFFD1FAE5),
          tertiary = AccentAmber,
          tertiaryContainer = AccentAmberDarkContainer,
          onTertiaryContainer = Color(0xFFFEF3C7),
        )
      AccentColor.AMBER ->
        AccentTokens(
          primary = AccentAmber,
          onPrimary = Color(0xFF291400),
          primaryContainer = AccentAmberDarkContainer,
          onPrimaryContainer = Color(0xFFFEF3C7),
          secondary = Color(0xFFFCD34D),
          secondaryContainer = Color(0xFF452305),
          onSecondaryContainer = Color(0xFFFEF3C7),
          tertiary = AccentEmerald,
          tertiaryContainer = AccentEmeraldDarkContainer,
          onTertiaryContainer = Color(0xFFD1FAE5),
        )
      AccentColor.CRIMSON ->
        AccentTokens(
          primary = AccentCrimson,
          onPrimary = Color(0xFFFFFFFF),
          primaryContainer = AccentCrimsonDarkContainer,
          onPrimaryContainer = Color(0xFFFEE2E2),
          secondary = Color(0xFFFCA5A5),
          secondaryContainer = Color(0xFF4C1111),
          onSecondaryContainer = Color(0xFFFEE2E2),
          tertiary = AccentAmber,
          tertiaryContainer = AccentAmberDarkContainer,
          onTertiaryContainer = Color(0xFFFEF3C7),
        )
    }
  } else {
    when (accent) {
      AccentColor.MONOCHROME ->
        AccentTokens(
          primary = AccentMonoLight,
          onPrimary = Color.White,
          primaryContainer = AccentMonoLightContainer,
          onPrimaryContainer = Color(0xFF09090B),
          secondary = Color(0xFF3F3F46),
          secondaryContainer = Color(0xFFF4F4F5),
          onSecondaryContainer = Color(0xFF18181B),
          tertiary = Color(0xFF52525B),
          tertiaryContainer = Color(0xFFE4E4E7),
          onTertiaryContainer = Color(0xFF18181B),
        )
      AccentColor.EMERALD ->
        AccentTokens(
          primary = AccentEmeraldDark,
          onPrimary = Color.White,
          primaryContainer = AccentEmeraldLightContainer,
          onPrimaryContainer = Color(0xFF064E3B),
          secondary = Color(0xFF047857),
          secondaryContainer = Color(0xFFECFDF5),
          onSecondaryContainer = Color(0xFF065F46),
          tertiary = AccentAmberDark,
          tertiaryContainer = AccentAmberLightContainer,
          onTertiaryContainer = Color(0xFF78350F),
        )
      AccentColor.AMBER ->
        AccentTokens(
          primary = AccentAmberDark,
          onPrimary = Color.White,
          primaryContainer = AccentAmberLightContainer,
          onPrimaryContainer = Color(0xFF451A03),
          secondary = Color(0xFFB45309),
          secondaryContainer = Color(0xFFFFFBEB),
          onSecondaryContainer = Color(0xFF78350F),
          tertiary = AccentEmeraldDark,
          tertiaryContainer = AccentEmeraldLightContainer,
          onTertiaryContainer = Color(0xFF064E3B),
        )
      AccentColor.CRIMSON ->
        AccentTokens(
          primary = AccentCrimsonDark,
          onPrimary = Color.White,
          primaryContainer = AccentCrimsonLightContainer,
          onPrimaryContainer = Color(0xFF7F1D1D),
          secondary = Color(0xFFB91C1C),
          secondaryContainer = Color(0xFFFEF2F2),
          onSecondaryContainer = Color(0xFF7F1D1D),
          tertiary = AccentAmberDark,
          tertiaryContainer = AccentAmberLightContainer,
          onTertiaryContainer = Color(0xFF78350F),
        )
    }
  }
}

private fun buildColorScheme(themeMode: ThemeMode, accent: AccentColor): ColorScheme {
  val tokens = accentTokensFor(accent, isDark = themeMode.isDark)
  return when (themeMode) {
    ThemeMode.PURE_OLED ->
      darkColorScheme(
        primary = tokens.primary,
        onPrimary = tokens.onPrimary,
        primaryContainer = tokens.primaryContainer,
        onPrimaryContainer = tokens.onPrimaryContainer,
        secondary = tokens.secondary,
        onSecondary = Color(0xFF09090B),
        secondaryContainer = tokens.secondaryContainer,
        onSecondaryContainer = tokens.onSecondaryContainer,
        tertiary = tokens.tertiary,
        onTertiary = Color(0xFF09090B),
        tertiaryContainer = tokens.tertiaryContainer,
        onTertiaryContainer = tokens.onTertiaryContainer,
        background = OledBackground,
        onBackground = OledOnSurface,
        surface = OledSurface,
        onSurface = OledOnSurface,
        surfaceVariant = OledSurfaceVariant,
        onSurfaceVariant = OledOnSurfaceVariant,
        outline = OledOutline,
        outlineVariant = OledOutline,
        error = AccentCrimson,
        onError = Color.White,
      )
    ThemeMode.CARBON_MATTE ->
      darkColorScheme(
        primary = tokens.primary,
        onPrimary = tokens.onPrimary,
        primaryContainer = tokens.primaryContainer,
        onPrimaryContainer = tokens.onPrimaryContainer,
        secondary = tokens.secondary,
        onSecondary = Color(0xFF0D0D0F),
        secondaryContainer = tokens.secondaryContainer,
        onSecondaryContainer = tokens.onSecondaryContainer,
        tertiary = tokens.tertiary,
        onTertiary = Color(0xFF0D0D0F),
        tertiaryContainer = tokens.tertiaryContainer,
        onTertiaryContainer = tokens.onTertiaryContainer,
        background = CarbonBackground,
        onBackground = CarbonOnSurface,
        surface = CarbonSurface,
        onSurface = CarbonOnSurface,
        surfaceVariant = CarbonSurfaceVariant,
        onSurfaceVariant = CarbonOnSurfaceVariant,
        outline = CarbonOutline,
        outlineVariant = CarbonOutline,
        error = AccentCrimson,
        onError = Color.White,
      )
    ThemeMode.GRAPHITE_DARK ->
      darkColorScheme(
        primary = tokens.primary,
        onPrimary = tokens.onPrimary,
        primaryContainer = tokens.primaryContainer,
        onPrimaryContainer = tokens.onPrimaryContainer,
        secondary = tokens.secondary,
        onSecondary = Color(0xFF18181B),
        secondaryContainer = tokens.secondaryContainer,
        onSecondaryContainer = tokens.onSecondaryContainer,
        tertiary = tokens.tertiary,
        onTertiary = Color(0xFF18181B),
        tertiaryContainer = tokens.tertiaryContainer,
        onTertiaryContainer = tokens.onTertiaryContainer,
        background = GraphiteBackground,
        onBackground = GraphiteOnSurface,
        surface = GraphiteSurface,
        onSurface = GraphiteOnSurface,
        surfaceVariant = GraphiteSurfaceVariant,
        onSurfaceVariant = GraphiteOnSurfaceVariant,
        outline = GraphiteOutline,
        outlineVariant = GraphiteOutline,
        error = AccentCrimson,
        onError = Color.White,
      )
    ThemeMode.CRISP_LIGHT ->
      lightColorScheme(
        primary = tokens.primary,
        onPrimary = tokens.onPrimary,
        primaryContainer = tokens.primaryContainer,
        onPrimaryContainer = tokens.onPrimaryContainer,
        secondary = tokens.secondary,
        onSecondary = Color.White,
        secondaryContainer = tokens.secondaryContainer,
        onSecondaryContainer = tokens.onSecondaryContainer,
        tertiary = tokens.tertiary,
        onTertiary = Color.White,
        tertiaryContainer = tokens.tertiaryContainer,
        onTertiaryContainer = tokens.onTertiaryContainer,
        background = CrispLightBackground,
        onBackground = CrispLightOnSurface,
        surface = CrispLightSurface,
        onSurface = CrispLightOnSurface,
        surfaceVariant = CrispLightSurfaceVariant,
        onSurfaceVariant = CrispLightOnSurfaceVariant,
        outline = CrispLightOutline,
        outlineVariant = CrispLightOutline,
        error = AccentCrimsonDark,
        onError = Color.White,
      )
  }
}

val ElectroShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun ElectroHuntTheme(
  themeMode: ThemeMode = ThemeMode.PURE_OLED,
  accentColor: AccentColor = AccentColor.MONOCHROME,
  isArabic: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = buildColorScheme(themeMode, accentColor)

  MaterialTheme(
    colorScheme = colorScheme,
    typography = electroTypography(isArabic),
    shapes = ElectroShapes,
    content = content,
  )
}
