package com.nivi.app.ui.components

import androidx.compose.ui.unit.dp
import com.nivi.app.ui.theme.NiviColors
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint

/**
 * Frosted glass: blur what is behind, then a light tint so text on top stays readable.
 * Real blur needs Android 12. Older phones get the fallback tint, solid enough to read on.
 * base is the tint colour. The page colour makes glass that is invisible until something scrolls under it.
 */
fun glassStyle(c: NiviColors, base: androidx.compose.ui.graphics.Color = c.surface) = HazeStyle(
  backgroundColor = c.bg,
  tint = HazeTint(base.copy(alpha = if (base == c.bg) 0.72f else if (c.isDark) 0.55f else 0.6f)),
  blurRadius = 24.dp,
  noiseFactor = 0.06f,
  fallbackTint = HazeTint(base.copy(alpha = 0.94f)),
)
