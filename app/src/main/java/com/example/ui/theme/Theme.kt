package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = CoralPrimaryDark,
  onPrimary = OnCoralPrimaryDark,
  primaryContainer = CoralContainerDark,
  onPrimaryContainer = OnCoralContainerDark,
  secondary = IndigoSecondaryDark,
  onSecondary = OnIndigoSecondaryDark,
  secondaryContainer = IndigoContainerDark,
  onSecondaryContainer = OnIndigoContainerDark,
  tertiary = MintTertiaryDark,
  onTertiary = OnMintTertiaryDark,
  tertiaryContainer = MintContainerDark,
  onTertiaryContainer = OnMintContainerDark,
  background = BackgroundDark,
  onBackground = OnBackgroundDark,
  surface = SurfaceDark,
  onSurface = OnSurfaceDark,
  surfaceVariant = SurfaceVariantDark,
  onSurfaceVariant = OnSurfaceVariantDark,
  outline = OutlineDark,
  outlineVariant = OutlineVariantDark,
)

private val LightColorScheme = lightColorScheme(
  primary = CoralPrimaryLight,
  onPrimary = OnCoralPrimaryLight,
  primaryContainer = CoralContainerLight,
  onPrimaryContainer = OnCoralContainerLight,
  secondary = IndigoSecondaryLight,
  onSecondary = OnIndigoSecondaryLight,
  secondaryContainer = IndigoContainerLight,
  onSecondaryContainer = OnIndigoContainerLight,
  tertiary = MintTertiaryLight,
  onTertiary = OnMintTertiaryLight,
  tertiaryContainer = MintContainerLight,
  onTertiaryContainer = OnMintContainerLight,
  background = BackgroundLight,
  onBackground = OnBackgroundLight,
  surface = SurfaceLight,
  onSurface = OnSurfaceLight,
  surfaceVariant = SurfaceVariantLight,
  onSurfaceVariant = OnSurfaceVariantLight,
  outline = OutlineLight,
  outlineVariant = OutlineVariantLight,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = AppShapes,
    content = content,
  )
}
