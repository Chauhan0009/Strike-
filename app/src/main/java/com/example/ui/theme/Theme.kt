package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StrideColorScheme = darkColorScheme(
  primary = SolarAmber,
  onPrimary = DeepNavySurface,
  primaryContainer = ColorTokens.SolarAmberContainer,
  onPrimaryContainer = SkySunGold,
  secondary = ElectricCyan,
  onSecondary = DeepNavySurface,
  secondaryContainer = ColorTokens.CyanContainer,
  onSecondaryContainer = ElectricCyan,
  tertiary = PlasmaMint,
  onTertiary = DeepNavySurface,
  background = SkyZenith,
  onBackground = PureFrost,
  surface = DeepNavySurface,
  onSurface = PureFrost,
  surfaceVariant = PanelNavy,
  onSurfaceVariant = SoftSlate,
  surfaceContainer = PanelNavy,
  surfaceContainerHigh = PanelNavyElevated,
  outline = OutlineSteel,
  outlineVariant = TrackDeckLight,
  error = SolarCoral,
  onError = PureFrost,
)

private object ColorTokens {
  val SolarAmberContainer = androidx.compose.ui.graphics.Color(0xFF47300A)
  val CyanContainer = androidx.compose.ui.graphics.Color(0xFF0A394C)
}

val StrideShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun StrideTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = StrideColorScheme,
    typography = StrideTypography,
    shapes = StrideShapes,
    content = content,
  )
}
