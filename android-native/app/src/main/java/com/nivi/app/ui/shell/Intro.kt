package com.nivi.app.ui.shell

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChartColumnIncreasing
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.IndianRupee
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PiggyBank
import com.composables.icons.lucide.ReceiptIndianRupee
import com.composables.icons.lucide.Wallet
import com.nivi.app.ui.components.Feel
import com.nivi.app.ui.components.rememberFeedback
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.reducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalShared = staticCompositionLocalOf<SharedTransitionScope?> { null }
private val LocalIntro = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * The first frame after the splash leaves builds the next screen, and that frame can be slow. Every exit move
 * waits this long, so the slow frame lands while nothing moves yet, instead of making a move jump halfway.
 */
private const val HOLD = 120

// Eases in and out with no overshoot, so the mark settles into place instead of bouncing.
private val GLIDE = tween<Rect>(760, HOLD, CubicBezierEasing(0.65f, 0f, 0.35f, 1f))

// The page fades. The mark uses the same ones, so it never fades ahead of the page behind it:
// a black mark arriving early on the still black splash would vanish for a moment.
private val PAGE_IN = tween<Float>(500, 190 + HOLD)
private val PAGE_OUT = tween<Float>(620, HOLD)

/** Put on the page's own mark, so the splash mark glides into its place. Does nothing outside the intro. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.introMark(): Modifier {
  val shared = LocalShared.current ?: return this
  val scope = LocalIntro.current ?: return this
  return with(shared) {
    this@introMark.sharedBounds(rememberSharedContentState("nivi-mark"), scope, fadeIn(PAGE_IN), fadeOut(PAGE_OUT), boundsTransform = { _, _ -> GLIDE })
  }
}

/**
 * Slides a part of the page up as the splash leaves. Lower orders come first. Settled pages ignore it.
 * [quick] is for Home, which opens many times a day: a short rise of a fixed small distance, so tall cards do not travel far.
 */
@Composable
fun Modifier.introEnter(order: Int, quick: Boolean = false): Modifier {
  val scope = LocalIntro.current ?: return this
  val rise = with(androidx.compose.ui.platform.LocalDensity.current) { 24.dp.roundToPx() }
  return with(scope) {
    this@introEnter.animateEnterExit(
      enter = if (quick) {
        val wait = 280 + order * 50
        slideInVertically(tween(Motion.SMALL, wait, Motion.EaseOut)) { rise } + fadeIn(tween(200, wait))
      } else {
        val wait = 280 + order * 70
        slideInVertically(tween(580, wait, Motion.EaseOut)) { it / 2 } + fadeIn(tween(430, wait))
      },
      exit = ExitTransition.None,
    )
  }
}

internal data class SplashTiming(val tieMs: Int, val totalMs: Int, val light: Boolean)

/**
 * How long each part of the splash takes. Signed in people open the app many times a day, so theirs is short
 * and skips the light. With "Remove animations" on, the mark is shown still.
 */
internal fun splashTiming(signedIn: Boolean, reduced: Boolean) = when {
  reduced -> SplashTiming(0, 600, false)
  signedIn -> SplashTiming(600, 1000, false)
  else -> SplashTiming(1100, 2000, true)
}

/** How far the tie had got [elapsedMs] after the splash started. A still mark is always tied. */
internal fun tieAt(timing: SplashTiming, elapsedMs: Long): Float =
  if (timing.tieMs == 0) 1f else (elapsedMs.toFloat() / timing.tieMs).coerceIn(0f, 1f)

/** Plays the splash once per app start, then shows [content]. A rotation does not replay it. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Intro(signedIn: Boolean, content: @Composable () -> Unit) {
  val reduced = reducedMotion()
  var playing by rememberSaveable { mutableStateOf(true) }
  SharedTransitionLayout {
    AnimatedContent(
      playing,
      transitionSpec = { fadeIn(PAGE_IN) togetherWith fadeOut(PAGE_OUT) using SizeTransform(clip = false) },
      label = "intro",
    ) { show ->
      CompositionLocalProvider(LocalShared provides this@SharedTransitionLayout, LocalIntro provides this) {
        if (show) Splash(splashTiming(signedIn, reduced)) { playing = false } else content()
      }
    }
  }
}

private class Tile(val icon: ImageVector, val tint: Color, val x: Float, val y: Float, val turn: Float)

// Things from a money app, each in its own colour. Colour is allowed here because these are content, not app chrome.
private val TILES = listOf(
  Tile(Lucide.IndianRupee, Color(0xFFFFC145), -0.70f, -0.62f, -10f),
  Tile(Lucide.CreditCard, Color(0xFF6E9BFF), 0.72f, -0.48f, 12f),
  Tile(Lucide.ReceiptIndianRupee, Color(0xFFFF7EB0), -0.78f, 0.10f, 8f),
  Tile(Lucide.ChartColumnIncreasing, Color(0xFF4FD9C5), 0.80f, 0.22f, -8f),
  Tile(Lucide.PiggyBank, Color(0xFFFF9A5C), -0.42f, 0.70f, -14f),
  Tile(Lucide.Wallet, Color(0xFFB98CFF), 0.46f, 0.76f, 10f),
)

@Composable
private fun AnimatedVisibilityScope.Splash(timing: SplashTiming, onDone: () -> Unit) {
  val play = rememberFeedback()
  val still = timing.tieMs == 0
  // A rotation rebuilds the splash. Remembering when it started lets it carry on instead of starting over.
  val started = rememberSaveable { SystemClock.uptimeMillis() }
  val elapsed = remember { SystemClock.uptimeMillis() - started }
  val tie = remember { Animatable(tieAt(timing, elapsed)) }
  val light = remember { Animatable(-1f) }
  // Saved as true once shown, so after a rotation the tiles are already in place and do not pop again.
  var restored by rememberSaveable { mutableStateOf(false) }
  val shown = remember { TILES.map { Animatable(if (restored) 1f else 0f) } }
  SideEffect { restored = true }
  LaunchedEffect(Unit) {
    if (!still) {
      shown.forEachIndexed { i, a -> if (a.value < 1f) launch { delay(i * 70L); a.animateTo(1f, Motion.bounce()) } }
      launch {
        // The ease lives in the knot's own maths, so the tip moves at an even pace here.
        tie.animateTo(1f, tween(((1f - tie.value) * timing.tieMs).toInt(), easing = LinearEasing))
        // The light starts where the line closed, then runs round and round: no start, no end.
        while (timing.light) {
          light.snapTo(0f)
          light.animateTo(1f, tween(1600, easing = LinearEasing))
        }
      }
    }
    delay((timing.totalMs - elapsed).coerceAtLeast(0))
    play(Feel.TICK)
    onDone()
  }
  val float = rememberInfiniteTransition(label = "float")
  // Kept as a state and read only inside graphicsLayer, so the drift redraws the tiles without rebuilding the screen.
  val drift = float.animateFloat(0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "drift")
  Box(Modifier.fillMaxSize().background(Color.Black)) {
    if (!still) TILES.forEachIndexed { i, t ->
      Box(
        Modifier.align(Alignment.Center).offset(x = (t.x * 150).dp, y = (t.y * 230).dp)
          .animateEnterExit(
            exit = slideOut(tween(620, HOLD, Motion.EaseOut)) { IntOffset((t.x * it.width * 3).toInt(), (t.y * it.height * 3).toInt()) } +
              scaleOut(tween(620, HOLD), targetScale = 1.5f) + fadeOut(tween(460, HOLD)),
          )
          .graphicsLayer {
            val s = shown[i].value
            scaleX = s; scaleY = s; alpha = s.coerceIn(0f, 1f); rotationZ = t.turn
            // Neighbours drift in opposite directions, so the group feels alive instead of moving as one block.
            translationY = -(if (i % 2 == 0) drift.value else 1f - drift.value) * 6.dp.toPx()
          }
          .size(68.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF1C1C1F)),
        contentAlignment = Alignment.Center,
      ) { Icon(t.icon, contentDescription = null, tint = t.tint, modifier = Modifier.size(32.dp)) }
    }
    NiviMark(104.dp, Color.White, Modifier.align(Alignment.Center).introMark(), tie = { tie.value }, light = { light.value })
  }
}
