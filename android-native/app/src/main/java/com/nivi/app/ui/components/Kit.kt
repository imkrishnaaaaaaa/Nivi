package com.nivi.app.ui.components

import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Plus
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

// Indian grouping: 1,07,713.59. Drops ".00" so whole amounts read cleanly.
// Grouped by hand: desktop Java's formatter does not know lakh grouping, so tests and phones would disagree.
fun money(paise: Long, sign: Boolean = false, whole: Boolean = false): String {
  val abs = kotlin.math.abs(paise)
  val rupees = if (whole) (abs + 50) / 100 else abs / 100
  val digits = rupees.toString()
  val grouped = if (digits.length <= 3) digits
    else digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed() + "," + digits.takeLast(3)
  val p = abs % 100
  val tail = if (whole || p == 0L) "" else "." + p.toString().padStart(2, '0')
  return (if (paise < 0) "-" else if (sign && paise > 0) "+" else "") + "₹" + grouped + tail
}

/** Scales down a little while pressed, like the web app's tap feedback. */
@Composable
fun Modifier.pressable(onClick: (() -> Unit)?, haptic: Boolean = false, role: androidx.compose.ui.semantics.Role? = androidx.compose.ui.semantics.Role.Button): Modifier {
  if (onClick == null) return this
  val source = remember { MutableInteractionSource() }
  val pressed by source.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.96f else 1f, Motion.press(), label = "press")
  val play = rememberFeedback()
  return this
    .graphicsLayer { scaleX = scale; scaleY = scale }
    // The role makes TalkBack say "button" (or "tab"), which a bare clickable does not.
    .clickable(interactionSource = source, indication = null, role = role) {
      if (haptic) play(Feel.TICK)
      onClick()
    }
}

@Composable
fun RCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  padding: PaddingValues = PaddingValues(Space.lg),
  tone: androidx.compose.ui.graphics.Color = nivi.surface,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(
    modifier
      .pressable(onClick)
      .clip(RoundedCornerShape(Radius.card))
      .background(tone)
      .padding(padding),
    content = content,
  )
}

/** Counts up from zero once when shown. The one self-running animation on a screen. */
@Composable
fun CountUpMoney(paise: Long, style: TextStyle, modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = nivi.text1) {
  // Animates a 0 to 1 fraction and does the money math in Long. A Float holding paise
  // is exact only up to about 1.67 lakh rupees, so big totals would land a rupee off.
  val anim = remember { Animatable(0f) }
  var from by remember { mutableStateOf(0L) }
  var to by remember { mutableStateOf(0L) }
  LaunchedEffect(paise) {
    from = from + ((to - from) * anim.value).toLong(); to = paise
    anim.snapTo(0f); anim.animateTo(1f, tween(Motion.PAGE + 300, easing = Motion.EaseOut))
  }
  val shown = from + ((to - from) * anim.value.toDouble()).toLong()
  // Whole rupees only, so the number does not jitter through paise while it counts.
  Text(money(shown, whole = true), style = style, color = color, modifier = modifier, maxLines = 1, softWrap = false)
}

/**
 * Money whose digits roll like a meter when the value changes: up when it grows, down when it shrinks.
 * Digits are keyed from the right, so ones stay ones when the number gets longer. Nunito digits are all one width, so nothing shifts.
 */
@Composable
fun RollingMoney(paise: Long, style: TextStyle, modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = nivi.text1, whole: Boolean = true) {
  val text = money(paise, whole = whole)
  var last by remember { mutableStateOf(paise) }
  val up = paise >= last
  LaunchedEffect(paise) { last = paise }
  // Read as one amount by screen readers, not as separate digits.
  Row(modifier.clearAndSetSemantics { contentDescription = text }) {
    text.forEachIndexed { i, ch ->
      androidx.compose.runtime.key(text.length - i) {
        androidx.compose.animation.AnimatedContent(ch, label = "digit", transitionSpec = {
          val dir = if (up) 1 else -1
          (slideInVertically(Motion.pill()) { it * dir } + fadeIn(tween(Motion.SMALL))) togetherWith
            (slideOutVertically(Motion.pill()) { -it * dir } + fadeOut(tween(Motion.PRESS)))
        }) { Text(it.toString(), style = style, color = color, maxLines = 1, softWrap = false) }
      }
    }
  }
}

@Composable
fun ProgressRing(fraction: Float, size: Dp, stroke: Dp = 10.dp, content: @Composable BoxScope.() -> Unit) {
  val c = nivi
  val target = fraction.coerceIn(0f, 1f)
  val anim = remember { Animatable(0f) }
  LaunchedEffect(target) { anim.animateTo(target, tween(Motion.PAGE + 300, easing = Motion.EaseOut)) }
  val color = when { fraction >= 1f -> c.danger; fraction >= 0.8f -> c.warning; else -> c.brand }
  Box(Modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(Modifier.size(size)) {
      val s = stroke.toPx()
      val arc = Size(this.size.width - s, this.size.height - s)
      val tl = Offset(s / 2, s / 2)
      drawArc(c.surface3, -90f, 360f, false, tl, arc, style = Stroke(s, cap = StrokeCap.Round))
      drawArc(color, -90f, 360f * anim.value, false, tl, arc, style = Stroke(s, cap = StrokeCap.Round))
    }
    content()
  }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
  val c = nivi
  val bg by androidx.compose.animation.animateColorAsState(if (selected) c.brand else c.surface2, tween(Motion.SMALL, easing = Motion.EaseOut), label = "chip")
  val fg by androidx.compose.animation.animateColorAsState(if (selected) c.onBrand else c.text1, tween(Motion.SMALL, easing = Motion.EaseOut), label = "chipText")
  Box(
    Modifier
      .pressable(onClick, haptic = true)
      .clip(CircleShape)
      .background(bg)
      .padding(horizontal = Space.lg, vertical = 10.dp),
  ) { Text(label, style = NiviType.caption, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
fun <T> ChipRail(items: List<T>, selected: (T) -> Boolean, label: (T) -> String, onPick: (T) -> Unit, modifier: Modifier = Modifier, edge: Dp = Space.lg) {
  LazyRow(
    modifier.fillMaxWidth(),
    contentPadding = PaddingValues(horizontal = edge),
    horizontalArrangement = Arrangement.spacedBy(Space.sm),
  ) { items(items) { Chip(label(it), selected(it)) { onPick(it) } } }
}

/** Square tiles with an icon over the name, for picking a category. Easier to spot by icon than a row of words. */
@Composable
fun <T> TileRail(items: List<T>, selected: (T) -> Boolean, label: (T) -> String, onPick: (T) -> Unit, modifier: Modifier = Modifier) {
  val c = nivi
  // Opens scrolled to the picked tile, so editing an expense shows its category without a swipe.
  val rail = androidx.compose.foundation.lazy.rememberLazyListState(items.indexOfFirst(selected).coerceAtLeast(0))
  LazyRow(modifier.fillMaxWidth(), state = rail, contentPadding = PaddingValues(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
    items(items) { item ->
      val on = selected(item)
      val bg by androidx.compose.animation.animateColorAsState(if (on) c.brand else c.surface2, tween(Motion.SMALL, easing = Motion.EaseOut), label = "tile")
      val fg by androidx.compose.animation.animateColorAsState(if (on) c.onBrand else c.text1, tween(Motion.SMALL, easing = Motion.EaseOut), label = "tileText")
      Column(
        // Square at normal text size. Large text widens it, so names stay readable.
        Modifier.widthIn(min = 68.dp, max = 128.dp).height(68.dp).pressable({ onPick(item) }, haptic = true).semantics { this.selected = on }
          .clip(RoundedCornerShape(Radius.control)).background(bg).padding(Space.xs),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
      ) {
        Icon(categoryIcon(label(item)), contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
        Text(label(item), style = NiviType.micro, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Space.xs, start = Space.xs, end = Space.xs))
      }
    }
  }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
  Text(text, style = NiviType.title, color = nivi.text1, modifier = modifier.padding(horizontal = Space.lg, vertical = Space.sm))
}

@Composable
fun EmptyNote(title: String, body: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
  Column(modifier.fillMaxWidth().padding(Space.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
    if (icon != null) RoundIcon(icon, Modifier.padding(bottom = Space.lg), tint = nivi.text2, size = 64.dp)
    Text(title, style = NiviType.title, color = nivi.text1)
    Text(body, style = NiviType.body, color = nivi.text2, modifier = Modifier.padding(top = Space.sm), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
  }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false) {
  val c = nivi
  Box(
    modifier
      .fillMaxWidth()
      .height(56.dp)
      .pressable(if (enabled && !loading) onClick else null, haptic = true)
      .clip(CircleShape)
      .background(if (enabled || loading) c.brand else c.surface3),
    contentAlignment = Alignment.Center,
  ) { if (loading) Spinner(c.onBrand) else Text(text, style = NiviType.bodyStrong, color = if (enabled) c.onBrand else c.text3) }
}

/** Small turning ring for "working on it". Used inside buttons and while a list loads. */
@Composable
fun Spinner(color: androidx.compose.ui.graphics.Color = nivi.brand, size: Dp = 22.dp) {
  androidx.compose.material3.CircularProgressIndicator(color = color, strokeWidth = 2.5.dp, modifier = Modifier.size(size))
}

/** Grey block that gently pulses while data loads, shaped like the content that will replace it. Still when the phone's animations are off. */
@Composable
fun Skeleton(height: Dp, modifier: Modifier = Modifier) {
  val c = nivi
  val still = com.nivi.app.ui.theme.reducedMotion()
  val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "skeleton")
  val a by pulse.animateFloat(0.45f, 1f, androidx.compose.animation.core.infiniteRepeatable(
    tween(900, easing = Motion.EaseOut), androidx.compose.animation.core.RepeatMode.Reverse), label = "alpha")
  Box(modifier.fillMaxWidth().height(height).graphicsLayer { alpha = if (still) 0.7f else a }.clip(RoundedCornerShape(Radius.card)).background(c.surface))
}

/**
 * For waits that can pass a second, like reading a statement or getting fund prices: a dotted path with a dot
 * walking along it, and a short line saying what is happening. Nothing shows for the first second, so a quick
 * answer never flashes it. With the phone's animations off the dot stays in the middle.
 */
@Composable
fun StoryLoader(line: String, modifier: Modifier = Modifier) {
  val c = nivi
  var show by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { kotlinx.coroutines.delay(1000); show = true }
  val still = com.nivi.app.ui.theme.reducedMotion()
  val walk = androidx.compose.animation.core.rememberInfiniteTransition(label = "story")
  val t by walk.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(
    tween(1400, easing = Motion.EaseOut), androidx.compose.animation.core.RepeatMode.Restart), label = "walk")
  AnimatedVisibility(show, modifier, enter = fadeIn(tween(Motion.SMALL)), exit = fadeOut(tween(Motion.PRESS))) {
    // Read once as the line, not as a drawing.
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
      horizontalAlignment = Alignment.CenterHorizontally) {
      Canvas(Modifier.size(120.dp, 12.dp)) {
        val dots = 7
        val gap = size.width / (dots - 1)
        val y = size.height / 2
        repeat(dots) { drawCircle(c.surface3, 2.dp.toPx(), Offset(it * gap, y)) }
        drawCircle(c.text1, 5.dp.toPx(), Offset(if (still) size.width / 2 else size.width * t, y))
      }
      androidx.compose.animation.AnimatedContent(line, label = "line") {
        Text(it, style = NiviType.caption, color = c.text2, modifier = Modifier.padding(top = Space.sm))
      }
    }
  }
}

// Actions run on the app scope, not the screen's. A sheet that shows "Undo" closes at once,
// and its own scope dies with it, which would make Undo do nothing.
/** The app's one toast, so any row can offer Undo without passing it down every screen. */
val LocalToast = androidx.compose.runtime.staticCompositionLocalOf<ToastState?> { null }

/**
 * True while this tab is the one on screen. The pager keeps the next tab alive off screen, and a Back handler
 * there would take the press, so the tab the person sees would not react.
 */
val LocalTabActive = androidx.compose.runtime.compositionLocalOf { true }

class ToastState(private val scope: kotlinx.coroutines.CoroutineScope = com.nivi.app.NiviApplication.scope) {
  var message by mutableStateOf<String?>(null); private set
  var action: Pair<String, () -> Unit>? = null; private set
  /** True while work is running: the capsule shows a spinner and does not hide by itself. */
  var busy by mutableStateOf(false); private set
  /** Whether the last finished message was a failure, so it shows an alert icon. */
  var failed by mutableStateOf(false); private set
  private var seq by mutableStateOf(0)
  /** Played by the toast host when the message shows. A failure always feels like a warning. */
  var feel: Feel? = null; private set
  fun show(text: String, action: Pair<String, suspend () -> Unit>? = null, failed: Boolean = false, feel: Feel? = null) {
    this.action = action?.let { (label, run) -> label to { scope.launch { run() }; Unit } }
    this.failed = failed
    this.feel = feel ?: if (failed) Feel.WARNING else null
    busy = false; message = text; seq++
  }
  fun working(text: String) { action = null; failed = false; feel = null; busy = true; message = text; seq++ }
  fun hide() { message = null }
  val key get() = seq
}

private class LastToast { var text = ""; var action: Pair<String, () -> Unit>? = null }

/**
 * A small capsule that drops from the top edge, only as wide as its words.
 * Uses the card colours of the current theme with a soft shadow and a thin edge, so it fits light and dark.
 */
@Composable
fun ToastHost(state: ToastState, modifier: Modifier = Modifier) {
  val c = nivi
  // Messages with an action (like Undo) stay longer, so there is time to tap it.
  val play = rememberFeedback()
  LaunchedEffect(state.key) {
    if (state.message != null && !state.busy) { state.feel?.let(play); delay(if (state.action != null) 5000 else 2600); state.hide() }
  }
  val drop = androidx.compose.animation.core.spring<IntOffset>(dampingRatio = 0.8f, stiffness = 300f)
  val grow = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.8f, stiffness = 300f)
  // Keeps the last text on screen while the capsule animates away.
  val last = remember { LastToast() }
  state.message?.let { last.text = it; last.action = state.action }
  val shown = last.text
  val shownAction = last.action
  Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
    AnimatedVisibility(
      visible = state.message != null,
      enter = slideInVertically(drop) { -it * 2 } + scaleIn(grow, initialScale = 0.6f) + fadeIn(tween(Motion.SMALL)),
      exit = slideOutVertically(tween(Motion.SMALL, easing = Motion.EaseOut)) { -it * 2 } + scaleOut(tween(Motion.SMALL), targetScale = 0.8f) + fadeOut(tween(Motion.SMALL)),
    ) {
      Row(
        Modifier.padding(horizontal = Space.xl)
          // The capsule grows or shrinks smoothly when "Syncing…" turns into "Synced".
          .animateContentSize(androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 400f))
          .shadow(12.dp, CircleShape, ambientColor = c.text1.copy(alpha = 0.25f), spotColor = c.text1.copy(alpha = 0.25f))
          .clip(CircleShape).background(if (c.isDark) c.surface3 else c.surface)
          .border(1.dp, c.lineStrong, CircleShape)
          .padding(start = Space.lg, end = if (shownAction == null) Space.lg else Space.sm, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // The icon says what happened: a check for a save, a bin for a delete, an alert for a failure. It pops in with a bounce.
        val icon = when {
          state.busy -> null
          state.failed -> Lucide.CircleAlert
          state.feel == Feel.WARNING -> Lucide.Trash2
          else -> Lucide.Check
        }
        androidx.compose.animation.AnimatedContent(state.busy to icon, label = "toastIcon",
          transitionSpec = { (fadeIn(tween(Motion.PRESS)) + scaleIn(Motion.bounce(), 0.3f)) togetherWith fadeOut(tween(Motion.PRESS)) },
        ) { (working, ic) ->
          if (working || ic == null) Spinner(c.brand, 14.dp)
          else Box(Modifier.size(22.dp).clip(CircleShape).background(c.brand), contentAlignment = Alignment.Center) {
            Icon(ic, contentDescription = null, tint = c.onBrand, modifier = Modifier.size(13.dp))
          }
        }
        androidx.compose.animation.AnimatedContent(shown, label = "toastText",
          transitionSpec = { (slideInVertically(tween(Motion.SMALL, easing = Motion.EaseOut)) { it / 2 } + fadeIn(tween(Motion.SMALL))) togetherWith
            (slideOutVertically(tween(Motion.PRESS)) { -it / 2 } + fadeOut(tween(Motion.PRESS))) },
        ) { text -> Text(text, style = NiviType.bodyStrong, color = c.text1, maxLines = 2, modifier = Modifier.padding(start = Space.sm)) }
        shownAction?.let { (label, run) ->
          Box(Modifier.padding(horizontal = Space.md).size(1.dp, 18.dp).background(c.lineStrong))
          Text(label, style = NiviType.bodyStrong, color = c.brand,
            modifier = Modifier.clip(CircleShape).pressable({ run(); state.hide() }).padding(horizontal = Space.sm, vertical = Space.xs))
        }
      }
    }
  }
}

/** Screen header with a back arrow icon. Extra icons go in actions on the right. */
@Composable
fun BackBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
  val c = nivi
  Row(Modifier.fillMaxWidth().padding(horizontal = Space.sm, vertical = Space.sm), verticalAlignment = Alignment.CenterVertically) {
    IconButton(Lucide.ArrowLeft, "Back", onBack)
    Text(title, style = NiviType.headline, color = c.text1, modifier = Modifier.weight(1f).padding(start = Space.xs), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    actions()
  }
}

@Composable
fun IconButton(icon: ImageVector, label: String, onClick: () -> Unit, tint: androidx.compose.ui.graphics.Color = nivi.text1) {
  // 48 dp is the smallest touch target Android's accessibility rules allow.
  Box(Modifier.size(48.dp).pressable(onClick).clip(CircleShape), contentAlignment = Alignment.Center) {
    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
  }
}

/** Small grey label above a field. A red star marks a field that must be filled before saving. */
@Composable
fun FieldLabel(text: String, required: Boolean = false, modifier: Modifier = Modifier, edge: Dp = Space.lg) {
  val c = nivi
  Row(modifier.padding(start = edge, top = Space.lg, bottom = Space.sm)) {
    Text(text, style = NiviType.caption, color = c.text2)
    if (required) Text(" *", style = NiviType.caption, color = c.danger)
  }
}

/** Plain text box in the app style, used by sheets and settings. */
@Composable
fun InputBox(
  value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier,
  number: Boolean = false, singleLine: Boolean = true, email: Boolean = false, password: Boolean = false,
) {
  val c = nivi
  var visible by remember { mutableStateOf(false) }
  Row(
    modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.control)).background(c.surface2)
      .padding(start = Space.lg, end = if (password) Space.xs else Space.lg, top = if (password) Space.xs else 14.dp, bottom = if (password) Space.xs else 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(Modifier.weight(1f)) {
      androidx.compose.foundation.text.BasicTextField(
        value, onChange, singleLine = singleLine, textStyle = NiviType.body.copy(color = c.text1),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(c.brand), modifier = Modifier.fillMaxWidth(),
        // The hint sits inside the field, so a screen reader reads it as the empty field's name.
        decorationBox = { field -> Box { if (value.isEmpty()) Text(hint, style = NiviType.body, color = c.text3); field() } },
        visualTransformation = if (password && !visible) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
          autoCorrectEnabled = !(email || password),
          keyboardType = when {
            password -> androidx.compose.ui.text.input.KeyboardType.Password
            email -> androidx.compose.ui.text.input.KeyboardType.Email
            number -> androidx.compose.ui.text.input.KeyboardType.Decimal
            else -> androidx.compose.ui.text.input.KeyboardType.Text
          }),
      )
    }
    if (password) IconButton(
      if (visible) Lucide.EyeOff else Lucide.Eye,
      if (visible) "Hide password" else "Show password", { visible = !visible }, tint = c.text2,
    )
  }
}

/** Quieter button for the second choice on a screen, like "Continue with Google" under "Sign in". */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false) {
  val c = nivi
  Box(
    modifier.fillMaxWidth().height(56.dp).pressable(if (enabled && !loading) onClick else null, haptic = true)
      .clip(CircleShape).background(c.surface).border(1.dp, c.lineStrong, CircleShape),
    contentAlignment = Alignment.Center,
  ) { if (loading) Spinner() else Text(text, style = NiviType.bodyStrong, color = if (enabled) c.text1 else c.text3) }
}

/** One tappable row in a settings list: title, grey hint, and a chevron. */
@Composable
fun NavRow(
  title: String, hint: String?, icon: ImageVector? = null, chevron: Boolean = true,
  hintColor: androidx.compose.ui.graphics.Color = nivi.text2, onClick: () -> Unit,
) {
  val c = nivi
  Row(Modifier.fillMaxWidth().pressable(onClick).padding(vertical = Space.md), verticalAlignment = Alignment.CenterVertically) {
    if (icon != null) RoundIcon(icon, Modifier.padding(end = Space.md))
    Column(Modifier.weight(1f)) {
      Text(title, style = NiviType.bodyStrong, color = c.text1)
      if (hint != null) Text(hint, style = NiviType.caption, color = hintColor)
    }
    if (chevron) Icon(Lucide.ChevronRight, contentDescription = null, tint = c.text3)
  }
}

/** The round grey icon at the start of a row, the same on every screen. */
@Composable
fun RoundIcon(icon: ImageVector, modifier: Modifier = Modifier, tint: androidx.compose.ui.graphics.Color = nivi.text1, size: Dp = 40.dp) {
  Box(modifier.size(size).clip(CircleShape).background(nivi.surface2), contentAlignment = Alignment.Center) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size / 2))
  }
}

/** Asks before something that cannot be undone. Dismissing the dialog keeps everything as it was. */
@Composable
fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
  val c = nivi
  androidx.compose.material3.AlertDialog(
    onDismissRequest = onDismiss, containerColor = c.surface,
    title = { Text(title, style = NiviType.title, color = c.text1) },
    text = { Text(body, style = NiviType.body, color = c.text2) },
    confirmButton = { androidx.compose.material3.TextButton({ onConfirm(); onDismiss() }) { Text(confirm, color = c.danger) } },
    dismissButton = { androidx.compose.material3.TextButton(onDismiss) { Text("Cancel", color = c.text2) } },
  )
}

/**
 * Runs a save or delete and turns a failure into a message instead of a crash.
 * An exception thrown inside a plain launch closes the whole app.
 */
fun kotlinx.coroutines.CoroutineScope.safeLaunch(toast: ToastState, finally: () -> Unit = {}, block: suspend () -> Unit) =
  launch {
    try { block() }
    catch (e: kotlinx.coroutines.CancellationException) { throw e }
    catch (e: Exception) { toast.show(e.message ?: "Something went wrong. Try again.") }
    finally { finally() }
  }

/**
 * Shows "Syncing…" while the work runs, then turns the same capsule into the result.
 * Stays at least 700 ms, so a fast answer does not flash by unread.
 */
suspend fun ToastState.during(workingText: String, doneText: String, block: suspend () -> Unit) {
  working(workingText)
  val start = System.currentTimeMillis()
  val result = runCatching { block() }
  delay((700 - (System.currentTimeMillis() - start)).coerceAtLeast(0))
  result.onSuccess { show(doneText) }.onFailure { show(it.message ?: "Something went wrong", failed = true) }
}

/**
 * A small grey pill for an action inside a row, like "Set balance", in the style of the App Store's Get button.
 * Without onClick it only looks like a pill, for rows where the parent already handles the tap.
 */
@Composable
fun ActionPill(text: String, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier) {
  val c = nivi
  Text(
    text, style = NiviType.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight(700)), color = c.text1, maxLines = 1,
    modifier = modifier.clip(CircleShape).background(c.surface3).then(if (onClick != null) Modifier.pressable(onClick) else Modifier)
      .padding(horizontal = Space.md, vertical = 6.dp),
  )
}

/** A text action. Links are ink like body text, so the chevron (or a plus, for adding) is what marks them as tappable. */
@Composable
fun LinkText(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, adds: Boolean = false) {
  val c = nivi
  Row(modifier.pressable(onClick).padding(vertical = Space.sm), verticalAlignment = Alignment.CenterVertically) {
    if (adds) Icon(Lucide.Plus, null, tint = c.text1, modifier = Modifier.padding(end = Space.xs).size(18.dp))
    Text(text, style = NiviType.bodyStrong, color = c.text1)
    if (!adds) Icon(Lucide.ChevronRight, null, tint = c.text2, modifier = Modifier.padding(start = 2.dp).size(20.dp))
  }
}

/**
 * A row of choices inside one grey capsule, with an ink pill that slides to the picked one.
 * For two to four short options that switch the whole form, like Expense, Income and Move.
 */
@Composable
fun <T> SlidingSwitch(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
  val c = nivi
  val index = options.indexOf(selected).coerceAtLeast(0)
  val at by animateFloatAsState(index.toFloat(), Motion.pill(), label = "switch")
  androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(c.surface).padding(4.dp)) {
    val w = maxWidth / options.size
    Box(Modifier.offset { IntOffset((w * at).roundToPx(), 0) }.width(w).fillMaxHeight().clip(CircleShape).background(c.brand))
    Row(Modifier.fillMaxSize()) {
      options.forEachIndexed { i, o ->
        val on = i == index
        val tint by androidx.compose.animation.animateColorAsState(if (on) c.onBrand else c.text2, tween(Motion.PRESS), label = "switchTint")
        Box(
          Modifier.weight(1f).fillMaxHeight().pressable({ onSelect(o) }, haptic = true, role = androidx.compose.ui.semantics.Role.Tab)
            .semantics { this.selected = on },
          contentAlignment = Alignment.Center,
        ) { Text(label(o), style = NiviType.bodyStrong, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis) }
      }
    }
  }
}

/**
 * Size of a chart dot while its line draws in. 0 until the line reaches [at] (0 to 1 across the chart),
 * then it grows past full size and settles back, like a spring. Pure math, so a Canvas can call it every frame.
 */
fun popScale(progress: Float, at: Float, span: Float = 0.18f): Float {
  val t = ((progress - at) / span).coerceIn(0f, 1f) - 1f
  // Ease out back: overshoots about 10 percent before resting at 1.
  return 1f + 2.70158f * t * t * t + 1.70158f * t * t
}

/**
 * Dots joined by a line, for things that happen in steps like FD payouts or SIP months.
 * The first [done] dots are filled ink with a check, the rest are small and hollow. The line between done dots is ink too.
 */
@Composable
fun StepLine(done: Int, total: Int, modifier: Modifier = Modifier) {
  val c = nivi
  Canvas(modifier.fillMaxWidth().height(16.dp)) {
    if (total < 2) return@Canvas
    val r = 7.dp.toPx(); val small = 4.dp.toPx(); val y = size.height / 2
    val step = (size.width - 2 * r) / (total - 1)
    for (i in 0 until total - 1) {
      drawLine(if (i < done - 1) c.text1 else c.surface3, Offset(r + i * step, y), Offset(r + (i + 1) * step, y), 2.dp.toPx())
    }
    val tick = 1.5.dp.toPx()
    for (i in 0 until total) {
      val o = Offset(r + i * step, y)
      if (i < done) {
        drawCircle(c.text1, r, o)
        // A small check drawn as two strokes, in the page colour so it shows on the ink dot.
        val a = o + Offset(-0.42f * r, 0.02f * r); val b = o + Offset(-0.1f * r, 0.34f * r); val e = o + Offset(0.44f * r, -0.3f * r)
        drawLine(c.bg, a, b, tick, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(c.bg, b, e, tick, cap = androidx.compose.ui.graphics.StrokeCap.Round)
      } else { drawCircle(c.surface, small, o); drawCircle(c.surface3, small - 1.dp.toPx(), o, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())) }
    }
  }
}
