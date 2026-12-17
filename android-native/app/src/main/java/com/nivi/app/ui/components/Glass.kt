package com.nivi.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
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

/**
 * The bottom sheet used across the app: round top corners, a grab handle, and a glass strip at the top
 * that the form blurs under as it scrolls. [content] gets the strip height, to pad the top of its scroll area,
 * and the scroll state to use, so the glass turns on only once the form has moved.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
fun NiviSheet(
  onDismiss: () -> Unit,
  sheetState: androidx.compose.material3.SheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
  content: @androidx.compose.runtime.Composable (top: androidx.compose.ui.unit.Dp, scroll: androidx.compose.foundation.ScrollState) -> Unit,
) {
  val c = com.nivi.app.ui.theme.nivi
  val glass = androidx.compose.runtime.remember { dev.chrisbanes.haze.HazeState() }
  val top = 40.dp
  val scroll = androidx.compose.foundation.rememberScrollState()
  // At rest the strip is plain, because blur would smear the title just below it.
  val scrolled by androidx.compose.runtime.remember { androidx.compose.runtime.derivedStateOf { scroll.value > 0 } }
  androidx.compose.material3.ModalBottomSheet(
    onDismiss, sheetState = sheetState, containerColor = c.surface, dragHandle = null,
    shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = com.nivi.app.ui.theme.Radius.sheet, topEnd = com.nivi.app.ui.theme.Radius.sheet),
  ) {
    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxWidth()) {
      androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.hazeSource(glass)) { content(top, scroll) }
      androidx.compose.foundation.layout.Box(
        androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.TopCenter).fillMaxWidth().height(top)
          .then(if (scrolled) androidx.compose.ui.Modifier.hazeEffect(glass, glassStyle(c)) else androidx.compose.ui.Modifier.background(c.surface))
          // The default handle had these, so screen reader users can still close the sheet from the top.
          .semantics { contentDescription = "Drag handle"; onClick("Close") { onDismiss(); true } },
        contentAlignment = androidx.compose.ui.Alignment.Center,
      ) {
        androidx.compose.foundation.layout.Box(
          androidx.compose.ui.Modifier.width(36.dp).height(4.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.text3.copy(alpha = 0.4f)),
        )
      }
    }
  }
}
