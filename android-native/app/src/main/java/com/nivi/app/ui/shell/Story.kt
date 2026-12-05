package com.nivi.app.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.composables.icons.lucide.BellRing
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.TrendingUp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextAlign
import com.nivi.app.ui.components.popScale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ShieldCheck
import com.nivi.app.ui.components.CategoryBadge
import com.nivi.app.ui.components.Feel
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.components.rememberFeedback
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.reducedMotion
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private class Slide(val title: String, val text: String, val art: @Composable (Boolean) -> Unit)

// Each line must stay true to what the app does today. Split with friends joins once splits exist.
// These play on the sign in page, to show what the app is.
private val SLIDES = listOf(
  Slide("Every rupee, logged", "Add a spend in seconds. Your month adds itself up.") { LoggedArt(it) },
  Slide("Cards that pay you back", "See the rewards on each card and which card to use where.") { CardArt(it) },
  Slide("Watch your money grow", "SIPs, FDs and bonds in one place, with your gains worked out.") { GrowArt(it) },
  Slide("Private and synced", "Your data stays in your own account and syncs to every phone you sign in on.") { PrivateArt(it) },
)

// The steps to better money habits, shown once after the first sign in. Different from SLIDES, which the user already saw.
private val JOURNEY = listOf(
  Slide("Set a budget", "Pick a monthly limit. You get an alert before you cross it.") { BudgetArt(it) },
  Slide("See where it goes", "Spends sort into categories, so the big ones stand out.") { WhereArt(it) },
  Slide("Stay ahead of bills", "Add rent, SIPs and bills once. They are logged for you every month.") { BillsArt(it) },
  Slide("Grow your score", "A reminder each month to note your credit score, and a line to watch it climb.") { ScoreArt(it) },
)
private val JOURNEY_STEPS = listOf("Budget", "Track", "Bills", "Score")

/**
 * The welcome journey, shown once per phone after the first sign in. It sits on top of Home, so the last
 * button can open a hole that grows until Home is all that is left.
 */
@Composable
fun WelcomeStory(onDone: () -> Unit) {
  val c = nivi
  val pager = rememberPagerState { JOURNEY.size }
  val scope = rememberCoroutineScope()
  val play = rememberFeedback()
  val still = reducedMotion()
  val hole = remember { Animatable(0f) }
  var origin by remember { mutableStateOf(Offset.Zero) }
  val last = pager.currentPage == JOURNEY.lastIndex
  fun finish() {
    if (hole.value > 0f) return
    play(Feel.TICK)
    if (still) { onDone(); return }
    scope.launch {
      hole.snapTo(0.001f)
      hole.animateTo(1f, tween(740, easing = FastOutSlowInEasing))
      onDone()
    }
  }
  BackHandler(enabled = pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }

  Column(
    Modifier.fillMaxSize()
      .drawWithContent {
        if (hole.value <= 0f) drawContent()
        else {
          // Full size is the distance to the farthest corner, so the hole ends exactly as the story is gone.
          val far = listOf(Offset.Zero, Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height)).maxOf { (it - origin).getDistance() }
          clipPath(Path().apply { addOval(Rect(origin, far * hole.value)) }, ClipOp.Difference) { this@drawWithContent.drawContent() }
        }
      }
      // Home sits under the story, so stray taps must stop here.
      .pointerInput(Unit) { detectTapGestures { } }
      .background(c.bg).systemBarsPadding(),
  ) {
    Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = Space.xl), contentAlignment = Alignment.CenterEnd) {
      if (!last) Text("Skip", style = NiviType.bodyStrong, color = c.text2, modifier = Modifier.pressable({ finish() }).padding(Space.sm))
    }
    HorizontalPager(pager, Modifier.weight(1f)) { page ->
      val s = JOURNEY[page]
      // Once a slide has been seen it stays drawn, so swiping back does not replay it.
      var seen by remember { mutableStateOf(false) }
      LaunchedEffect(pager.settledPage) { if (pager.settledPage == page) seen = true }
      Column(Modifier.fillMaxSize().padding(horizontal = Space.xl)) {
        Box(Modifier.weight(1f).fillMaxWidth().fitHeight(), contentAlignment = Alignment.Center) { s.art(seen) }
        AnimatedVisibility(seen, enter = rise(0)) { Text(s.title, style = NiviType.headline, color = c.text1) }
        AnimatedVisibility(seen, enter = rise(1)) {
          Text(s.text, style = NiviType.body, color = c.text2, minLines = 2, modifier = Modifier.padding(top = Space.sm, bottom = Space.xl))
        }
      }
    }
    val at = pager.currentPage + pager.currentPageOffsetFraction
    PathDots(at, JOURNEY.size, Modifier.padding(horizontal = Space.xl).padding(top = Space.lg))
    // Step names under the dots, so the dots read as a road from budget to score.
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.xl).padding(top = Space.xs, bottom = Space.lg).clearAndSetSemantics {}) {
      JOURNEY_STEPS.forEachIndexed { i, name ->
        Text(name, style = NiviType.caption, color = if (i == Math.round(at)) c.text1 else c.text3,
          textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
      }
    }
    PrimaryButton(
      text = if (last) "Start" else "Next",
      modifier = Modifier.padding(horizontal = Space.xl).onGloballyPositioned { origin = it.boundsInRoot().center },
      // A tap while the page still moves is ignored, so a quick double tap never skips a step.
      onClick = { if (last) finish() else if (!pager.isScrollInProgress) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
    )
    Spacer(Modifier.height(Space.xl))
  }
}

/**
 * The story pictures playing on their own, for the empty top of the sign in page. Each picture replays as it comes in.
 * Screen readers skip it, the page text already says the same. Hidden when the keyboard leaves no room.
 */
@Composable
fun StoryReel(modifier: Modifier = Modifier) {
  val c = nivi
  val still = reducedMotion()
  // A long run of pages that wraps, so the reel always moves forward instead of rewinding from the last slide.
  val pager = rememberPagerState(initialPage = 500 * SLIDES.size) { 1000 * SLIDES.size }
  LaunchedEffect(pager.settledPage, still) {
    if (still) return@LaunchedEffect
    delay(3800)
    pager.animateScrollToPage(pager.settledPage + 1, animationSpec = tween(840, easing = FastOutSlowInEasing))
  }
  BoxWithConstraints(modifier.fillMaxWidth().clearAndSetSemantics {}) {
    if (maxHeight < 220.dp) return@BoxWithConstraints
    Column {
      HorizontalPager(pager, Modifier.weight(1f)) { page ->
        val s = SLIDES[page % SLIDES.size]
        var seen by remember { mutableStateOf(false) }
        LaunchedEffect(pager.settledPage) { if (pager.settledPage == page) seen = true }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
          Box(Modifier.weight(1f).fillMaxWidth().fitHeight(), contentAlignment = Alignment.Center) { s.art(seen || still) }
          Text(s.title, style = NiviType.bodyStrong, color = c.text2, modifier = Modifier.padding(top = Space.md))
        }
      }
      PathDots(pager.currentPage % SLIDES.size + pager.currentPageOffsetFraction, SLIDES.size, Modifier.padding(vertical = Space.md))
    }
  }
}

/** Shrinks the content evenly when it is taller than the room it gets, so a picture is never cut. */
private fun Modifier.fitHeight() = layout { measurable, constraints ->
  val p = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
  val s = if (constraints.hasBoundedHeight && p.height > constraints.maxHeight) constraints.maxHeight.toFloat() / p.height else 1f
  val h = if (constraints.hasBoundedHeight) constraints.maxHeight else p.height
  layout(p.width, h) { p.placeWithLayer(0, (h - p.height) / 2) { scaleX = s; scaleY = s } }
}

private fun rise(order: Int) =slideInVertically(tween(580, 120 + order * 90, Motion.EaseOut)) { it / 2 } + fadeIn(tween(430, 120 + order * 90))

/** A dotted path with one dot per slide and a bigger dot that travels along it as you swipe. */
@Composable
private fun PathDots(at: Float, count: Int, modifier: Modifier = Modifier) {
  val c = nivi
  Canvas(modifier.fillMaxWidth().height(16.dp).semantics { contentDescription = "Slide ${Math.round(at) + 1} of $count" }) {
    val y = size.height / 2
    val stops = (0 until count).map { size.width * (0.5f + it) / count }
    var x = stops.first()
    while (x < stops.last()) { drawCircle(c.surface3, 1.5.dp.toPx(), Offset(x, y)); x += 8.dp.toPx() }
    stops.forEach { drawCircle(c.text3, 3.dp.toPx(), Offset(it, y)) }
    val i = at.toInt().coerceIn(0, count - 1)
    val next = (i + 1).coerceAtMost(count - 1)
    drawCircle(c.text1, 6.dp.toPx(), Offset(lerp(stops[i], stops[next], at - i), y))
  }
}

private fun inr(n: Int) = "₹" + NumberFormat.getIntegerInstance(Locale("en", "IN")).format(n)

/** Three spends drop in one by one and the month total counts up to their sum. */
@Composable
private fun LoggedArt(play: Boolean) {
  val c = nivi
  val rows = listOf(Triple("Coffee", "Blue Tokai", 180), Triple("Groceries", "Big Basket", 1240), Triple("Fuel", "Indian Oil", 2000))
  val total by animateIntAsState(if (play) rows.sumOf { it.third } else 0, tween(1080, 540, Motion.EaseOut), label = "total")
  Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
    Text("This month", style = NiviType.caption, color = c.text2)
    Text(inr(total), style = NiviType.hero, color = c.text1, modifier = Modifier.padding(bottom = Space.md))
    rows.forEachIndexed { i, (cat, shop, amt) ->
      AnimatedVisibility(play, enter = slideInVertically(Motion.bounce()) { -it } + fadeIn(tween(Motion.SMALL, i * 140))) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.control)).background(c.surface).padding(Space.md),
          verticalAlignment = Alignment.CenterVertically) {
          CategoryBadge(cat, 36.dp)
          Column(Modifier.weight(1f).padding(horizontal = Space.md)) {
            Text(shop, style = NiviType.bodyStrong, color = c.text1)
            Text(cat, style = NiviType.caption, color = c.text2)
          }
          Text(inr(amt), style = NiviType.money, color = c.text1)
        }
      }
    }
  }
}

/** A dark card with a band of light sliding across it, then the reward lines. */
@Composable
private fun CardArt(play: Boolean) {
  val c = nivi
  val shine = rememberInfiniteTransition(label = "shine")
  val sweep by shine.animateFloat(-0.6f, 1.6f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "sweep")
  Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.md)) {
    Box(
      Modifier.fillMaxWidth().aspectRatio(1.586f).clip(RoundedCornerShape(Radius.card))
        .background(Brush.linearGradient(listOf(Color(0xFF2A2A2E), Color(0xFF0A0A0A))))
        .drawWithContent {
          drawContent()
          val x = size.width * sweep
          drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
            start = Offset(x - size.width * 0.3f, 0f), end = Offset(x + size.width * 0.3f, size.height)))
        }
        .padding(Space.xl),
    ) {
      NiviMark(32.dp, Color.White, Modifier.align(Alignment.TopStart))
      Text("Rewards card", style = NiviType.bodyStrong, color = Color.White, modifier = Modifier.align(Alignment.TopEnd))
      Text("••••  4821", style = NiviType.title, color = Color.White, modifier = Modifier.align(Alignment.BottomStart))
    }
    listOf("5% back on food orders", "1% back on everything else").forEachIndexed { i, line ->
      AnimatedVisibility(play, enter = slideInVertically(tween(500, 300 + i * 150, Motion.EaseOut)) { it } + fadeIn(tween(360, 300 + i * 150))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(Modifier.size(24.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
            Icon(Lucide.Check, contentDescription = null, tint = c.text1, modifier = Modifier.size(14.dp))
          }
          Text(line, style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.padding(start = Space.md))
        }
      }
    }
  }
}

/** A growth line that draws itself from left to right, with the two holdings it adds up. */
@Composable
private fun GrowArt(play: Boolean) {
  val c = nivi
  val drawn = remember { Animatable(0f) }
  LaunchedEffect(play) { if (play) drawn.animateTo(1f, tween(1560, 240, Motion.EaseOut)) }
  // Points as share of width and height, rising with small dips like a real fund.
  val pts = listOf(0f to 0.92f, 0.16f to 0.8f, 0.3f to 0.84f, 0.46f to 0.6f, 0.6f to 0.64f, 0.76f to 0.36f, 0.88f to 0.3f, 1f to 0.08f)
  Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.md)) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
      listOf("SIP" to 240000, "FD" to 100000).forEachIndexed { i, (k, v) ->
        AnimatedVisibility(play, enter = scaleIn(Motion.bounce(), 0.7f) + fadeIn(tween(Motion.SMALL, 900 + i * 120))) {
          Column(Modifier.clip(RoundedCornerShape(Radius.control)).background(c.surface).padding(horizontal = Space.lg, vertical = Space.md)) {
            Text(k, style = NiviType.caption, color = c.text2)
            Text(inr(v), style = NiviType.money, color = c.text1)
          }
        }
      }
    }
    // Inset so the round line ends are not cut at the edges.
    Canvas(Modifier.fillMaxWidth().height(180.dp).padding(horizontal = 4.dp, vertical = 4.dp)) {
      val line = Path()
      pts.forEachIndexed { i, (x, y) -> if (i == 0) line.moveTo(x * size.width, y * size.height) else line.lineTo(x * size.width, y * size.height) }
      val fill = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
      // Revealing a fixed path with a clip keeps the shape still while it draws, instead of the line bending as it grows.
      clipRect(right = size.width * drawn.value) {
        drawPath(fill, Brush.verticalGradient(listOf(c.chartTo.copy(alpha = 0.28f), Color.Transparent)))
        drawPath(line, Brush.horizontalGradient(listOf(c.chartFrom, c.chartTo)), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
      }
    }
  }
}

/** A lock that turns into a shield with a check, once the slide is in view. */
@Composable
private fun PrivateArt(play: Boolean) {
  val c = nivi
  var safe by remember { mutableStateOf(false) }
  LaunchedEffect(play) { if (play) { delay(700); safe = true } }
  Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.lg)) {
    Box(Modifier.size(132.dp).clip(CircleShape).background(c.surface), contentAlignment = Alignment.Center) {
      AnimatedContent(safe, label = "safe",
        transitionSpec = { (scaleIn(Motion.bounce(), 0.5f) + fadeIn(tween(Motion.PRESS))) togetherWith fadeOut(tween(Motion.PRESS)) },
      ) { ok -> StoryIcon(if (ok) Lucide.ShieldCheck else Lucide.Lock) }
    }
    listOf("Only you can see it", "Same data on every phone").forEachIndexed { i, line ->
      AnimatedVisibility(safe, enter = fadeIn(tween(360, 200 + i * 150)) + slideInVertically(tween(500, 200 + i * 150, Motion.EaseOut)) { it }) {
        Text(line, style = NiviType.bodyStrong, color = c.text1)
      }
    }
  }
}

@Composable
private fun StoryIcon(icon: ImageVector) = Icon(icon, contentDescription = null, tint = nivi.text1, modifier = Modifier.size(56.dp))

/** A small grey pill with an icon, the payoff line under a journey picture. It keeps its space while hidden, so the picture never jumps. */
@Composable
private fun Chip(icon: ImageVector, text: String, shown: Float) {
  val c = nivi
  Row(Modifier.graphicsLayer { scaleX = 0.6f + 0.4f * shown; scaleY = 0.6f + 0.4f * shown; alpha = shown.coerceIn(0f, 1f) }.clip(CircleShape).background(c.surface).padding(horizontal = Space.lg, vertical = Space.sm), verticalAlignment = Alignment.CenterVertically) {
    Icon(icon, contentDescription = null, tint = c.text1, modifier = Modifier.size(16.dp))
    Text(text, style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.padding(start = Space.sm))
  }
}

/** A ring fills to 72 percent of the limit while the amount counts up, then the 80 percent alert mark pops on. */
@Composable
private fun BudgetArt(play: Boolean) {
  val c = nivi
  val limit = 40000
  val fill = remember { Animatable(0f) }
  var alert by remember { mutableStateOf(false) }
  LaunchedEffect(play) { if (play) { fill.animateTo(0.72f, tween(1440, 240, Motion.EaseOut)); alert = true } }
  val mark by animateFloatAsState(if (alert) 1f else 0f, Motion.bounce(), label = "mark")
  Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xl)) {
    Box(Modifier.size(208.dp), contentAlignment = Alignment.Center) {
      Canvas(Modifier.fillMaxSize()) {
        val w = 16.dp.toPx()
        val box = Size(size.width - w, size.height - w)
        val tl = Offset(w / 2, w / 2)
        drawArc(c.surface2, -90f, 360f, false, tl, box, style = Stroke(w))
        drawArc(c.text1, -90f, 360f * fill.value, false, tl, box, style = Stroke(w, cap = StrokeCap.Round))
        // The alert mark sits where 80 percent of the limit is.
        val a = Math.toRadians(-90.0 + 360 * 0.8)
        val r = box.width / 2
        val p = Offset(size.width / 2 + r * cos(a).toFloat(), size.height / 2 + r * sin(a).toFloat())
        drawCircle(c.bg, w * 0.7f * mark, p)
        drawCircle(c.text2, w * 0.35f * mark, p)
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(inr((limit * fill.value).roundToInt()), style = NiviType.headline, color = c.text1)
        Text("of ${inr(limit)}", style = NiviType.caption, color = c.text2)
      }
    }
    Chip(Lucide.BellRing, "Alert at 80%", mark)
  }
}

/** A donut draws its category slices one after another, then the legend comes in below. */
@Composable
private fun WhereArt(play: Boolean) {
  val c = nivi
  val parts = listOf("Food" to 38, "Shopping" to 24, "Bills" to 22, "Travel" to 16)
  // Chart colour is allowed in content. The two chart colours, then each one faded toward the page, stay apart in both themes.
  val colors = listOf(c.chartFrom, c.chartTo, androidx.compose.ui.graphics.lerp(c.chartFrom, c.bg, 0.5f), androidx.compose.ui.graphics.lerp(c.chartTo, c.bg, 0.5f))
  val drawn = remember { Animatable(0f) }
  LaunchedEffect(play) { if (play) drawn.animateTo(1f, tween(1560, 240, Motion.EaseOut)) }
  Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xl)) {
    Box(Modifier.size(208.dp), contentAlignment = Alignment.Center) {
      Canvas(Modifier.fillMaxSize()) {
        val w = 24.dp.toPx()
        val box = Size(size.width - w, size.height - w)
        val tl = Offset(w / 2, w / 2)
        val gap = 3f
        var start = 0f
        parts.forEachIndexed { i, (_, pct) ->
          val sweep = 360f * pct / 100
          val shown = (360f * drawn.value - start).coerceIn(0f, sweep - gap)
          if (shown > 0f) drawArc(colors[i], start - 90f + gap / 2, shown, false, tl, box, style = Stroke(w))
          start += sweep
        }
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(inr((18450 * drawn.value).roundToInt()), style = NiviType.headline, color = c.text1)
        Text("spent this month", style = NiviType.caption, color = c.text2)
      }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
      parts.chunked(2).forEachIndexed { r, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
          pair.forEachIndexed { k, (name, pct) ->
            val i = r * 2 + k
            AnimatedVisibility(play, Modifier.weight(1f),
              enter = fadeIn(tween(360, 900 + i * 120)) + slideInVertically(tween(500, 900 + i * 120, Motion.EaseOut)) { it / 2 }) {
              Row(Modifier.clip(RoundedCornerShape(Radius.control)).background(c.surface).padding(horizontal = Space.md, vertical = Space.sm),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(colors[i]))
                Text(name, style = NiviType.body, color = c.text1, modifier = Modifier.weight(1f).padding(start = Space.sm))
                Text("$pct%", style = NiviType.bodyStrong, color = c.text1)
              }
            }
          }
        }
      }
    }
  }
}

/** A line walks down the month's bills. Each paid one gets a check as the line reaches it, the next one pulses. */
@Composable
private fun BillsArt(play: Boolean) {
  val c = nivi
  val bills = listOf(Triple("Rent", "1 Dec", 22000), Triple("SIP", "5 Dec", 10000), Triple("Card bill", "15 Dec", 8240))
  val walk = remember { Animatable(0f) }
  LaunchedEffect(play) { if (play) walk.animateTo(1f, tween(1920, 480, LinearEasing)) }
  val pulse = rememberInfiniteTransition(label = "pulse")
  val ring by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = Motion.EaseOut), RepeatMode.Restart), label = "ring")
  val rowH = 68.dp
  val node = 32.dp
  Box(Modifier.fillMaxWidth()) {
    // The road runs between the first and the last node centres, behind the nodes.
    Canvas(Modifier.matchParentSize()) {
      val x = node.toPx() / 2
      val top = rowH.toPx() / 2
      val bottom = top + (rowH + Space.md).toPx() * (bills.size - 1)
      drawLine(c.surface3, Offset(x, top), Offset(x, bottom), 2.dp.toPx())
      drawLine(c.text1, Offset(x, top), Offset(x, top + (bottom - top) * walk.value), 2.dp.toPx(), StrokeCap.Round)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
      bills.forEachIndexed { i, (name, day, amount) ->
        val paid = i < bills.lastIndex
        AnimatedVisibility(play, enter = fadeIn(tween(360, i * 120)) + slideInVertically(tween(500, i * 120, Motion.EaseOut)) { it / 2 }) {
          Row(Modifier.fillMaxWidth().height(rowH), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(node), contentAlignment = Alignment.Center) {
              if (paid) {
                val pop = popScale(walk.value, i / (bills.size - 1f), 0.14f)
                Box(Modifier.fillMaxSize().clip(CircleShape).background(c.surface2))
                Box(Modifier.fillMaxSize().graphicsLayer { scaleX = pop; scaleY = pop }.clip(CircleShape).background(c.text1), contentAlignment = Alignment.Center) {
                  Icon(Lucide.Check, contentDescription = null, tint = c.bg, modifier = Modifier.size(16.dp))
                }
              } else {
                val live = walk.value >= 1f
                if (live) Box(Modifier.fillMaxSize().graphicsLayer { scaleX = 1f + ring * 0.7f; scaleY = 1f + ring * 0.7f; alpha = 1f - ring }
                  .clip(CircleShape).background(c.text1.copy(alpha = 0.35f)))
                Box(Modifier.fillMaxSize().clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
                  Box(Modifier.size(10.dp).clip(CircleShape).background(if (live) c.text1 else c.text3))
                }
              }
            }
            Row(Modifier.weight(1f).fillMaxHeight().padding(start = Space.md).clip(RoundedCornerShape(Radius.control)).background(c.surface)
              .padding(horizontal = Space.lg), verticalAlignment = Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) {
                Text(name, style = NiviType.bodyStrong, color = c.text1)
                Text(if (paid) "Logged on $day" else "Due on $day", style = NiviType.caption, color = c.text2)
              }
              Text(inr(amount), style = NiviType.money, color = c.text1)
            }
          }
        }
      }
    }
  }
}

/** A half gauge sweeps to last month's score, waits, then springs up to this month's while the number counts. */
@Composable
private fun ScoreArt(play: Boolean) {
  val c = nivi
  // Scores run from 300 to 900. 690 then 762, a believable year of paying on time.
  val frac = remember { Animatable(0f) }
  var up by remember { mutableStateOf(false) }
  val pop by animateFloatAsState(if (up) 1f else 0f, Motion.bounce(), label = "pop")
  LaunchedEffect(play) {
    if (play) { frac.animateTo(0.65f, tween(1080, 240, Motion.EaseOut)); delay(300); frac.animateTo(0.77f, Motion.bounce()); up = true }
  }
  Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xl)) {
    Box(Modifier.fillMaxWidth(0.86f).aspectRatio(2f), contentAlignment = Alignment.BottomCenter) {
      Canvas(Modifier.fillMaxSize()) {
        val w = 16.dp.toPx()
        val d = size.width - w
        val tl = Offset(w / 2, w / 2)
        drawArc(c.surface2, 180f, 180f, false, tl, Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
        drawArc(Brush.horizontalGradient(listOf(c.chartFrom, c.chartTo)), 180f, 180f * frac.value, false, tl, Size(d, d),
          style = Stroke(w, cap = StrokeCap.Round))
        val a = Math.toRadians(180.0 + 180 * frac.value)
        val p = Offset(w / 2 + d / 2 + d / 2 * cos(a).toFloat(), w / 2 + d / 2 + d / 2 * sin(a).toFloat())
        drawCircle(c.bg, w * 0.8f, p)
        drawCircle(c.text1, w * 0.45f, p)
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text((300 + 600 * frac.value).roundToInt().toString(), style = NiviType.hero, color = c.text1)
        Text("Credit score", style = NiviType.caption, color = c.text2)
      }
    }
    Chip(Lucide.TrendingUp, "Up 72 points this year", pop)
  }
}
