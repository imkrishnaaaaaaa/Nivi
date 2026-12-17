package com.nivi.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.finance.Cards
import com.nivi.app.ui.components.BankBadge
import com.nivi.app.ui.components.IconButton
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.RCard
import com.nivi.app.ui.components.SectionTitle
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.bankColor
import com.nivi.app.ui.components.money
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/** Start of the card's current bill cycle and what was spent on it since then. */
fun cycleUsed(card: AccountEntity, data: BookData, today: LocalDate): Pair<LocalDate, Long> {
  val start = card.billDay?.let { cycleStart(it, today) } ?: YearMonth.from(today).atDay(1)
  return start to data.spending.filter { it.accountId == card.id && !it.spentAt.localDate().isBefore(start) }.sumOf { it.amount }
}

/**
 * A credit card drawn like the real thing: dark face, bank badge, network, last four digits and this cycle's use.
 * The face stays dark in both themes, like a physical card does.
 */
@Composable
fun CardFace(card: AccountEntity, used: Long, network: String, modifier: Modifier = Modifier) {
  val white = Color(0xFFF5F5F7)
  val soft = white.copy(alpha = 0.72f)
  val shape = RoundedCornerShape(Radius.card)
  Box(
    modifier.aspectRatio(1.586f).clip(shape)
      .background(Brush.linearGradient(listOf(Color(0xFF2E2E33), Color(0xFF0A0A0A))))
      .border(1.dp, Color.White.copy(alpha = 0.08f), shape).padding(Space.lg),
  ) {
    BankBadge(card.name, card.bankName, 32.dp, Modifier.align(Alignment.TopStart))
    networkName(network)?.let { Text(it, style = NiviType.bodyStrong, color = white, modifier = Modifier.align(Alignment.TopEnd)) }
    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
      Text(card.name, style = NiviType.bodyStrong, color = white, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Row(verticalAlignment = Alignment.Bottom) {
        Text(card.number?.takeIf { it.isNotBlank() }?.let { "•••• " + it.takeLast(4) } ?: "", style = NiviType.caption, color = soft, modifier = Modifier.weight(1f))
        Text(money(used), style = NiviType.money, color = white)
      }
      card.creditLimit?.takeIf { it > 0 }?.let { limit ->
        Box(Modifier.padding(top = Space.sm).fillMaxWidth().height(4.dp).clip(CircleShape).background(white.copy(alpha = 0.18f))) {
          Box(Modifier.fillMaxHeight().fillMaxWidth((used.toFloat() / limit).coerceIn(0f, 1f)).clip(CircleShape).background(white))
        }
      }
    }
  }
}

/** The tile grows into the card on its page and shrinks back on close. Outside the morph it does nothing. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.cardMorph(id: java.util.UUID, shared: SharedTransitionScope, scope: AnimatedVisibilityScope): Modifier = with(shared) {
  this@cardMorph.sharedBounds(
    rememberSharedContentState("card-$id"), scope,
    boundsTransform = { _, _ -> Motion.pill() },
    clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(Radius.card)),
  )
}

/**
 * All credit cards on one page. Swipe or tap a tab to move between them. The details below crossfade to the
 * card in front, and a soft glow in the bank's colour sits behind it. Edit stays pinned above the tab bar.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CardsPage(
  cards: List<AccountEntity>, startId: java.util.UUID, data: BookData, benefitsOf: (AccountEntity) -> Cards.Benefits,
  shared: SharedTransitionScope, scope: AnimatedVisibilityScope, toast: ToastState, contentPadding: PaddingValues,
  onOpen: (com.nivi.app.data.local.entity.ExpenseEntity) -> Unit, onEditCard: (AccountEntity) -> Unit,
  onEditBenefits: (AccountEntity) -> Unit, onClose: () -> Unit,
) {
  val c = nivi
  val today = LocalDate.now(zone)
  val pager = rememberPagerState(initialPage = cards.indexOfFirst { it.id == startId }.coerceAtLeast(0)) { cards.size }
  val co = rememberCoroutineScope()
  BackHandler(enabled = com.nivi.app.ui.components.LocalTabActive.current, onBack = onClose)
  val front = cards[pager.currentPage.coerceIn(0, cards.lastIndex)]
  val glow by animateColorAsState(bankColor(front.name, front.bankName) ?: c.chartFrom, tween(Motion.PAGE + 200), label = "glow")

  Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding())) {
    Row(Modifier.fillMaxWidth().padding(end = Space.lg), verticalAlignment = Alignment.CenterVertically) {
      IconButton(Lucide.ArrowLeft, "Back to Money", onClose)
      Text("Credit cards", style = NiviType.headline, color = c.text1, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
    if (cards.size > 1) LazyRow(contentPadding = PaddingValues(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
      itemsIndexed(cards, key = { _, k -> k.id }) { i, k ->
        val on = i == pager.currentPage
        val bg by animateColorAsState(if (on) c.brand else c.surface, tween(Motion.PRESS), label = "tab")
        val fg by animateColorAsState(if (on) c.onBrand else c.text2, tween(Motion.PRESS), label = "tabText")
        Text(k.name, style = NiviType.bodyStrong, color = fg, maxLines = 1,
          modifier = Modifier.clip(CircleShape).background(bg).pressable({ co.launch { pager.animateScrollToPage(i) } }, role = androidx.compose.ui.semantics.Role.Tab)
            .semantics { selected = on }.padding(horizontal = Space.lg, vertical = Space.sm))
      }
    }
    Box(Modifier.fillMaxWidth().padding(top = Space.md)) {
      Canvas(Modifier.matchParentSize()) {
        val o = Offset(size.width / 2, size.height / 2)
        drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = if (c.isDark) 0.45f else 0.30f), Color.Transparent), o, size.width * 0.55f), size.width * 0.55f, o)
      }
      HorizontalPager(
        pager, contentPadding = PaddingValues(horizontal = Space.xxl), pageSpacing = Space.md,
        // A springy snap, so the card settles with a little give instead of stopping dead.
        flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = Motion.bounce()),
      ) { i ->
        val card = cards[i]
        val off = abs(pager.currentPage - i + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
        CardFace(
          card, cycleUsed(card, data, today).second, benefitsOf(card).network,
          Modifier.fillMaxWidth().padding(vertical = Space.lg)
            .then(if (i == pager.currentPage) Modifier.cardMorph(card.id, shared, scope) else Modifier)
            .graphicsLayer { val s = lerp(1f, 0.9f, off); scaleX = s; scaleY = s },
        )
      }
    }
    AnimatedContent(front, Modifier.weight(1f), label = "cardDetails",
      transitionSpec = { (fadeIn(tween(Motion.SMALL, Motion.PRESS)) + slideInVertically(tween(Motion.PAGE, easing = Motion.EaseOut)) { it / 12 }) togetherWith fadeOut(tween(Motion.PRESS)) },
    ) { card -> CardDetails(card, data, benefitsOf(card), today, toast, onOpen) { onEditBenefits(card) } }
    PrimaryButton("Edit card", { onEditCard(front) }, Modifier.padding(horizontal = Space.lg, vertical = Space.md))
  }
}

@Composable
private fun CardDetails(
  card: AccountEntity, data: BookData, b: Cards.Benefits, today: LocalDate, toast: ToastState,
  onOpen: (com.nivi.app.data.local.entity.ExpenseEntity) -> Unit, onEditBenefits: () -> Unit,
) {
  val c = nivi
  val (start, used) = cycleUsed(card, data, today)
  val recent = data.spending.filter { it.accountId == card.id }.take(5)
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
      Text("This cycle", style = NiviType.caption, color = c.text2)
      Row {
        com.nivi.app.ui.components.RollingMoney(used, NiviType.title, whole = false)
        card.creditLimit?.let { Text(" of ${money(it, whole = true)}", style = NiviType.title, color = c.text1) }
      }
      card.creditLimit?.takeIf { it > 0 }?.let { limit ->
        val pctUsed = (used * 100 / limit).toInt()
        // Bureaus read under 30 percent use as healthy. Above it the line turns bold with an icon instead of red.
        val high = pctUsed >= 30
        Row(Modifier.padding(top = Space.xs), verticalAlignment = Alignment.CenterVertically) {
          if (high) Icon(Lucide.TriangleAlert, contentDescription = null, tint = c.text1, modifier = Modifier.padding(end = Space.xs).size(14.dp))
          Text("$pctUsed% used. Under 30% helps your credit score.", style = if (high) NiviType.bodyStrong else NiviType.caption, color = if (high) c.text1 else c.text2)
        }
      }
      Text(
        listOfNotNull("Cycle from ${start.format(DateTimeFormatter.ofPattern("d MMM"))}", card.billDay?.let { "bill on day $it" }, card.dueDay?.let { "due on day $it" })
          .joinToString(", "),
        style = NiviType.caption, color = c.text3, modifier = Modifier.padding(top = Space.xs),
      )
    }
    SectionTitle("Benefits", Modifier.padding(top = Space.lg))
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
      val yearStart = Cards.yearStart(b.renewalMonth, today)
      val yearSpend = data.spending.filter { it.accountId == card.id && !it.spentAt.localDate().isBefore(yearStart) }.sumOf { it.amount }
      CardBenefitLines(card, b, yearSpend, today, toast, onEditBenefits)
    }
    if (recent.isNotEmpty()) {
      SectionTitle("Recent on this card", Modifier.padding(top = Space.lg))
      recent.forEachIndexed { i, e -> ExpenseRow(e, data, { onOpen(e) }, tone = c.surface, modifier = Modifier.grouped(i, recent.size)) }
    }
    Spacer(Modifier.height(Space.lg))
  }
}
