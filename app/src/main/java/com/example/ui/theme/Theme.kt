package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TabletopColorScheme = darkColorScheme(
  primary = BurnishedGold,
  onPrimary = EmeraldDeep,
  primaryContainer = BurnishedGoldDark,
  onPrimaryContainer = WarmIvory,
  secondary = MahoganyRich,
  onSecondary = WarmIvory,
  secondaryContainer = EmeraldSurfaceElevated,
  onSecondaryContainer = WarmIvory,
  tertiary = RubyAccent,
  onTertiary = WarmIvory,
  background = EmeraldDeep,
  onBackground = WarmIvory,
  surface = EmeraldSurface,
  onSurface = WarmIvory,
  surfaceVariant = EmeraldSurfaceElevated,
  onSurfaceVariant = MutedSage,
  outline = BurnishedGoldDark,
  outlineVariant = EmeraldFeltHighlight,
)

@Composable
fun ZarAtTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = TabletopColorScheme,
    typography = AppTypography,
    content = content,
  )
}
