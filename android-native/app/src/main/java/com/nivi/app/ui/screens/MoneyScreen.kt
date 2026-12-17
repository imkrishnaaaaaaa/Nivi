package com.nivi.app.ui.screens

import com.nivi.app.ui.components.Feel
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Banknote
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Wallet
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nivi.app.NiviApplication
import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.data.local.entity.CreditScoreEntity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.nivi.app.ui.theme.Motion
import com.nivi.app.domain.model.AccountType
import com.nivi.app.ui.components.ChipRail
import com.nivi.app.ui.components.EmptyNote
import com.nivi.app.ui.components.FieldLabel
import com.nivi.app.ui.components.IconButton
import com.nivi.app.ui.components.InputBox
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.RCard
import com.nivi.app.ui.components.SectionTitle
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.WhenPicker
import com.nivi.app.ui.components.money
import com.nivi.app.ui.components.safeLaunch
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import com.nivi.app.work.ReminderWorker
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID

private val TYPES = listOf(AccountType.BANK, AccountType.CREDIT_CARD, AccountType.WALLET, AccountType.CASH)
private fun AccountType.label() = when (this) {
  AccountType.BANK -> "Bank"; AccountType.CREDIT_CARD -> "Credit card"; AccountType.WALLET, AccountType.UPI -> "Wallet"
  AccountType.CASH -> "Cash in hand"; AccountType.OTHER -> "Other"
}
private fun AccountType.icon() = when (this) {
  AccountType.BANK -> Lucide.Landmark; AccountType.CREDIT_CARD -> Lucide.CreditCard
  AccountType.CASH -> Lucide.Banknote; else -> Lucide.Wallet
}
fun mask(n: String?): String? = n?.takeIf { it.isNotBlank() }?.let { "xx" + it.takeLast(4) }

/** Start of the current card bill cycle: the last bill day on or before today. */
fun cycleStart(billDay: Int, today: LocalDate): LocalDate {
  fun on(m: YearMonth) = m.atDay(minOf(billDay, m.lengthOfMonth()))
  val thisMonth = on(YearMonth.from(today))
  return if (today.isAfter(thisMonth)) thisMonth.plusDays(1) else on(YearMonth.from(today).minusMonths(1)).plusDays(1)
}

@Composable
fun MoneyScreen(
  data: BookData, contentPadding: PaddingValues, onEditAccount: (AccountEntity?) -> Unit, onEditScore: (CreditScoreEntity?) -> Unit,
  toast: com.nivi.app.ui.components.ToastState, onOpen: (com.nivi.app.data.local.entity.ExpenseEntity) -> Unit,
) {
  val c = nivi
  val money = NiviApplication.instance.container.money
  val scoresFlow = remember { money.scores() }
  val scoresLoaded by scoresFlow.collectAsStateWithLifecycle(null)
  val scores = scoresLoaded ?: emptyList()
  val settingsFlow = remember { money.settings() }
  val settings by settingsFlow.collectAsStateWithLifecycle(emptyList())
  val scope = rememberCoroutineScope()
  val today = LocalDate.now(zone)
  val month = YearMonth.from(today)
  // Which account's balance is being counted or set. A new Cash in hand uses a fresh account with no id saved yet.
  var balanceFor by remember { mutableStateOf<AccountEntity?>(null) }
  var addingCash by remember { mutableStateOf(false) }
  var allMoves by remember { mutableStateOf(false) }
  // Keyed by book, so a book switch shows that book's holdings. Pair(null, Unit) means a new holding.
  val bookId = NiviApplication.instance.container.finance.session.collectAsStateWithLifecycle().value?.bookId
  val holdingsFlow = remember(bookId) { money.holdings() }
  val holdings by holdingsFlow.collectAsStateWithLifecycle(emptyList())
  var holdingFor by remember { mutableStateOf<Pair<com.nivi.app.data.local.entity.HoldingEntity?, Unit>?>(null) }
  holdingFor?.let { (h, _) -> HoldingSheet(h, toast) { holdingFor = null } }
  var casUri by remember { mutableStateOf<android.net.Uri?>(null) }
  casUri?.let { u -> androidx.compose.runtime.key(u) { CasImportSheet(u, holdings, toast) { casUri = null } } }
  val pickCas = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { casUri = it }
  balanceFor?.let { a -> BalanceDialog(a, data, toast) { balanceFor = null } }
  fun benefitsOf(a: AccountEntity) = com.nivi.app.finance.Cards.parse(settings.firstOrNull { it.key == com.nivi.app.finance.Cards.key(a.id) }?.value)
  var benefitsFor by remember { mutableStateOf<AccountEntity?>(null) }
  // Keyed on the card, so opening another card never shows the last card's draft.
  benefitsFor?.let { a -> androidx.compose.runtime.key(a.id) { CardBenefitsSheet(a, benefitsOf(a), toast) { benefitsFor = null } } }
  if (addingCash) NewCashDialog(toast) { addingCash = false }
  val cards = data.accounts.filter { it.type == AccountType.CREDIT_CARD }
  // Which page is open, "card:<id>" or "holding:<id>". Saved as text so a rotation keeps the page.
  var openPage by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
  // A page whose card or holding is gone (deleted, or another book) falls back to the list.
  val shownPage = openPage?.takeIf { p -> cards.any { "card:${it.id}" == p } || holdings.any { "holding:${it.id}" == p } }
  // Kept outside the page switch, so closing a card returns to the same scroll spot.
  val listState = androidx.compose.foundation.lazy.rememberLazyListState()

  androidx.compose.animation.SharedTransitionLayout {
  androidx.compose.animation.AnimatedContent(shownPage, label = "pages",
    transitionSpec = { androidx.compose.animation.fadeIn(tween(Motion.PAGE)) togetherWith androidx.compose.animation.fadeOut(tween(Motion.SMALL)) },
  ) { page ->
  if (page != null) {
    val id = java.util.UUID.fromString(page.substringAfter(':'))
    if (page.startsWith("card:")) CardsPage(cards, id, data, ::benefitsOf, this@SharedTransitionLayout, this@AnimatedContent, toast, contentPadding,
      onOpen, onEditCard = { onEditAccount(it) }, onEditBenefits = { benefitsFor = it }) { openPage = null }
    else holdings.firstOrNull { it.id == id }?.let { h ->
      HoldingPage(h, this@SharedTransitionLayout, this@AnimatedContent, toast, contentPadding, onEdit = { holdingFor = it to Unit }) { openPage = null }
    }
    return@AnimatedContent
  }
  LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = contentPadding) {
    if (!data.loaded || scoresLoaded == null) {
      item { com.nivi.app.ui.components.Skeleton(220.dp, Modifier.padding(start = Space.lg, end = Space.lg, top = Space.lg)) }
      item { com.nivi.app.ui.components.Skeleton(160.dp, Modifier.padding(start = Space.lg, end = Space.lg, top = Space.xl)) }
      return@LazyColumn
    }
    item {
      Row(Modifier.padding(end = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle("Accounts", Modifier.weight(1f))
        IconButton(Lucide.Plus, "Add account", { onEditAccount(null) }, tint = c.brand)
      }
    }
    if (data.accounts.isEmpty()) item { EmptyNote("No accounts yet", "Add your bank accounts, cards and wallets. Then each expense can say where the money came from.") }
    item {
      if (data.accounts.isNotEmpty()) RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth(), padding = PaddingValues(vertical = Space.sm)) {
        data.accounts.forEach { a ->
          val spent = data.spending.filter { it.accountId == a.id && YearMonth.from(it.spentAt.localDate()) == month }.sumOf { it.amount }
          val balance = com.nivi.app.finance.Balances.of(a, data.expenses)
          val isCard = a.type == AccountType.CREDIT_CARD
          Row(Modifier.fillMaxWidth().pressable({ onEditAccount(a) }).padding(horizontal = Space.lg, vertical = Space.md), verticalAlignment = Alignment.CenterVertically) {
            // Cash has no bank, so it keeps its icon. Every other account gets its bank's colour badge.
            if (a.type == AccountType.CASH) Box(Modifier.size(40.dp).clip(CircleShape).background(c.brandTint), contentAlignment = Alignment.Center) {
              Icon(a.type.icon(), contentDescription = a.type.label(), tint = c.brand, modifier = Modifier.size(20.dp))
            } else com.nivi.app.ui.components.BankBadge(a.name, a.bankName)
            Column(Modifier.weight(1f).padding(horizontal = Space.md)) {
              Text(a.name, style = NiviType.bodyStrong, color = c.text1)
              Text(listOfNotNull(a.type.label(), a.bankName, mask(a.number)).joinToString(", "), style = NiviType.caption, color = c.text2)
              Text("${money(spent)} spent this month", style = NiviType.caption, color = c.text3)
            }
            // Its own tap target, so the row still opens the account details.
            // Capped, so with large text the account name keeps its room instead of wrapping letter by letter.
            Column(Modifier.widthIn(max = 140.dp).pressable({ balanceFor = a }).padding(Space.xs), horizontalAlignment = Alignment.End) {
              // Never set: the starting amount is unknown, so any number shown would be a guess.
              if (a.balanceAt == null && a.openingBalance == 0L) {
                com.nivi.app.ui.components.ActionPill(if (isCard) "Set amount owed" else "Set balance")
              } else {
                val ink = if (!isCard && balance < 0) c.danger else c.text1
                // Rolls when a save changes it. Rolling digits cannot shrink, so with large text the amount shrinks to fit instead.
                if (androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.3f) com.nivi.app.ui.components.RollingMoney(balance, NiviType.money, color = ink, whole = false)
                else com.nivi.app.ui.theme.FitText(money(balance), NiviType.money, ink)
                Text(if (isCard) "owed, update" else "balance, update", style = NiviType.caption, color = c.text2)
              }
            }
          }
        }
      }
    }

    if (data.accounts.none { it.type == AccountType.CASH }) item {
      com.nivi.app.ui.components.SecondaryButton("Add cash in hand", { addingCash = true }, Modifier.padding(start = Space.lg, end = Space.lg, top = Space.md))
    }
    if (data.moves.isNotEmpty()) {
      item { SectionTitle("Recent moves", Modifier.padding(top = Space.lg)) }
      // Every move stays reachable here, since Home and Search list spending only.
      items(if (allMoves) data.moves else data.moves.take(5), key = { "mv-" + it.id }) { ExpenseRow(it, data, { onOpen(it) }) }
      if (data.moves.size > 5 && !allMoves) item {
        com.nivi.app.ui.components.LinkText("Show all ${data.moves.size} moves", { allMoves = true }, Modifier.padding(horizontal = Space.lg, vertical = Space.xs))
      }
    }

    if (cards.isNotEmpty()) {
      item { SectionTitle("Credit cards", Modifier.padding(top = Space.lg)) }
      // One card fills the width. Two or more sit in a row of tiles. A tap grows the tile into the card's own page.
      if (cards.size == 1) item {
        val card = cards.first()
        CardFace(card, cycleUsed(card, data, today).second, benefitsOf(card).network,
          Modifier.padding(horizontal = Space.lg).fillMaxWidth().cardMorph(card.id, this@SharedTransitionLayout, this@AnimatedContent)
            .pressable({ openPage = "card:${card.id}" }))
      } else item {
        androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = Space.lg),
          horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Space.md)) {
          items(cards, key = { it.id }) { card ->
            CardFace(card, cycleUsed(card, data, today).second, benefitsOf(card).network,
              Modifier.width(260.dp).cardMorph(card.id, this@SharedTransitionLayout, this@AnimatedContent)
                .pressable({ openPage = "card:${card.id}" }))
          }
        }
      }
    }

    item {
      Row(Modifier.padding(top = Space.lg, end = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle("Credit score", Modifier.weight(1f))
        IconButton(Lucide.Plus, "Add score", { onEditScore(null) }, tint = c.brand)
      }
    }
    item {
      RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
        val latest = scores.firstOrNull()
        if (latest == null) {
          Text("No score yet", style = NiviType.bodyStrong, color = c.text1)
          Text("Tap + to add your CIBIL score. The app keeps the history and draws your trend.", style = NiviType.caption, color = c.text2)
        } else {
          val change = scores.getOrNull(1)?.let { latest.score - it.score }
          Row(verticalAlignment = Alignment.Bottom) {
            Text(latest.score.toString(), style = NiviType.hero, color = c.text1)
            change?.let { Text((if (it >= 0) " +$it" else " $it"), style = NiviType.bodyStrong, color = c.text2, modifier = Modifier.padding(bottom = Space.sm)) }
          }
          Text("${latest.bureau}, ${latest.checkedAt.localDate().format(DateTimeFormatter.ofPattern("d MMM yyyy"))}", style = NiviType.caption, color = c.text2)
          ScoreChart(scores.reversed())
          // The graph tells the story. The list is for editing a reading, so it waits behind a tap.
          var showHistory by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
          Row(
            Modifier.padding(top = Space.md).clip(CircleShape).background(c.brandTint)
              .pressable({ showHistory = !showHistory }).padding(horizontal = Space.lg, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(if (showHistory) "Hide history" else "Show history (${scores.size})", style = NiviType.bodyStrong, color = c.text1)
            val turn by androidx.compose.animation.core.animateFloatAsState(if (showHistory) 180f else 0f, Motion.pill(), label = "chevron")
            Icon(Lucide.ChevronDown, null, tint = c.text1, modifier = Modifier.padding(start = Space.xs).size(20.dp).graphicsLayer { rotationZ = turn })
          }
          androidx.compose.animation.AnimatedVisibility(
            showHistory,
            enter = androidx.compose.animation.expandVertically(Motion.pill()) + androidx.compose.animation.fadeIn(tween(Motion.SMALL)),
            exit = androidx.compose.animation.shrinkVertically(Motion.pill()) + androidx.compose.animation.fadeOut(tween(Motion.PRESS)),
          ) {
            Column(Modifier.padding(top = Space.sm)) {
              scores.forEachIndexed { i, sc ->
                val diff = scores.getOrNull(i + 1)?.let { sc.score - it.score }
                Row(Modifier.fillMaxWidth().pressable({ onEditScore(sc) }).padding(vertical = Space.sm), verticalAlignment = Alignment.CenterVertically) {
                  Column(Modifier.weight(1f)) {
                    Text(sc.checkedAt.localDate().format(DateTimeFormatter.ofPattern("d MMM yyyy")), style = NiviType.body, color = c.text1)
                    Text(sc.bureau + (sc.note.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""), style = NiviType.caption, color = c.text3)
                  }
                  diff?.takeIf { it != 0 }?.let { Text(if (it > 0) "+$it" else "$it", style = NiviType.caption, color = c.text2, modifier = Modifier.padding(end = Space.md)) }
                  Text(sc.score.toString(), style = NiviType.bodyStrong, color = c.text1)
                }
              }
            }
          }
        }
      }
    }

    item {
      HoldingsCard(holdings, onImport = { pickCas.launch(arrayOf("application/pdf")) },
        morph = { h -> Modifier.cardMorph(h.id, this@SharedTransitionLayout, this@AnimatedContent) },
      ) { h -> if (h == null) holdingFor = null to Unit else openPage = "holding:${h.id}" }
    }
  }
  }
  }
}

/**
 * Score over time, oldest on the left. Tap or slide to see one reading: a bubble shows its
 * score, date, change and note. Readings with a note have a ring, so they invite a tap.
 */
@Composable
private fun ScoreChart(scores: List<CreditScoreEntity>) {
  val c = nivi
  val tm = rememberTextMeasurer()
  val density = androidx.compose.ui.platform.LocalDensity.current
  val vals = scores.map { it.score }
  // Round the range out to tens so the side labels read cleanly, like 740 and 780.
  val lo = (vals.min() - 5) / 10 * 10
  val hi = ((vals.max() + 14) / 10 * 10).coerceAtLeast(lo + 20)
  val label = NiviType.micro.copy(color = c.text3)
  val fmt = DateTimeFormatter.ofPattern("MMM ''yy")
  val anim = remember { Animatable(0f) }
  LaunchedEffect(vals) { anim.snapTo(0f); anim.animateTo(1f, tween(Motion.PAGE + 500, easing = Motion.EaseOut)) }
  var selected by remember(scores) { mutableStateOf<Int?>(null) }
  var widthPx by remember { mutableStateOf(0f) }
  // Bubble on top, plot below it. Same numbers are used for drawing and for finding the touched point.
  val bubbleSpace = 76.dp
  val left = with(density) { 36.dp.toPx() }; val right = with(density) { 12.dp.toPx() }
  fun xOf(i: Int): Float { val w = widthPx - left - right; return left + if (vals.size == 1) w / 2 else w * i / (vals.size - 1) }
  fun nearest(x: Float) = vals.indices.minBy { kotlin.math.abs(xOf(it) - x) }

  val glass = remember { dev.chrisbanes.haze.HazeState() }
  androidx.compose.foundation.layout.BoxWithConstraints(Modifier.padding(top = Space.md).fillMaxWidth()) {
    // One canvas under the bubble and the plot, so the glass bubble has the colour glow to blur.
    Canvas(
      Modifier.fillMaxWidth().height(bubbleSpace + 150.dp).hazeSource(glass)
        .onSizeChanged { widthPx = it.width.toFloat() }
        .pointerInput(scores) { detectTapGestures { o -> selected = nearest(o.x).takeIf { it != selected } } }
        .pointerInput(scores) {
          detectHorizontalDragGestures(onDragStart = { selected = nearest(it.x) }) { change, _ -> change.consume(); selected = nearest(change.position.x) }
        },
    ) {
      val glowA = 0.30f * anim.value
      listOf(Offset(size.width * 0.22f, bubbleSpace.toPx() * 0.55f) to c.chartFrom, Offset(size.width * 0.78f, bubbleSpace.toPx() * 0.9f) to c.chartTo).forEach { (o, col) ->
        val r = size.width * 0.32f
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = glowA), Color.Transparent), o, r), r, o)
      }
      val top = bubbleSpace.toPx() + 8.dp.toPx(); val bottom = 24.dp.toPx(); val h = size.height - top - bottom
      fun y(v: Int) = top + h - h * (v - lo) / (hi - lo).toFloat()
      listOf(lo, (lo + hi) / 2, hi).forEach { g ->
        drawLine(c.line, Offset(left, y(g)), Offset(size.width - right, y(g)), 2f)
        val t = tm.measure(g.toString(), label)
        drawText(t, topLeft = Offset(0f, y(g) - t.size.height / 2))
      }
      val pts = vals.indices.map { Offset(xOf(it), y(vals[it])) }
      selected?.let { i -> drawLine(c.text3, Offset(pts[i].x, top), Offset(pts[i].x, size.height - bottom), 2f,
        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 6f))) }
      val across = Brush.horizontalGradient(listOf(c.chartFrom, c.chartTo), startX = left, endX = size.width - right)
      if (pts.size > 1) {
        val p = Path().apply { pts.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) } }
        val fill = Path().apply { addPath(p); lineTo(pts.last().x, size.height - bottom); lineTo(pts.first().x, size.height - bottom); close() }
        clipRect(right = left + (size.width - left - right) * anim.value + 1f) {
          drawPath(fill, Brush.verticalGradient(listOf(c.chartFrom.copy(alpha = 0.28f), c.chartTo.copy(alpha = 0f)), startY = top, endY = size.height - bottom))
          drawPath(p, across, style = Stroke(6f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
      }
      pts.forEachIndexed { i, o ->
        val big = i == selected || (selected == null && i == pts.lastIndex)
        val dot = androidx.compose.ui.graphics.lerp(c.chartFrom, c.chartTo, if (pts.size == 1) 1f else i / pts.lastIndex.toFloat())
        // Each dot pops as the drawing line reaches it.
        val k = com.nivi.app.ui.components.popScale(anim.value, (o.x - left) / (size.width - left - right) * 0.9f)
        if (k <= 0f) return@forEachIndexed
        if (scores[i].note.isNotBlank()) drawCircle(dot, (if (big) 17f else 12f) * k, o, style = Stroke(2.5f))
        drawCircle(c.surface, (if (big) 11f else 8f) * k, o)
        drawCircle(dot, (if (big) 8f else 5f) * k, o)
      }
      // Dates under the first, middle and last points, so long histories stay readable.
      // Dates fade in once the line is nearly drawn.
      val labelAlpha = ((anim.value - 0.75f) / 0.25f).coerceIn(0f, 1f)
      vals.indices.filter { it == 0 || it == vals.lastIndex || it == vals.lastIndex / 2 }.distinct().forEach { i ->
        val t = tm.measure(scores[i].checkedAt.localDate().format(fmt), label.copy(color = label.color.copy(alpha = label.color.alpha * labelAlpha)))
        val tx = (pts[i].x - t.size.width / 2).coerceIn(left - 8.dp.toPx(), size.width - t.size.width)
        drawText(t, topLeft = Offset(tx, size.height - t.size.height))
      }
    }

    val i = selected
    if (i == null) {
      Text("Tap or slide on the chart to see each reading and its note.", style = NiviType.caption, color = c.text3,
        modifier = Modifier.padding(top = Space.lg, end = Space.lg))
    } else {
      val sc = scores[i]
      val diff = scores.getOrNull(i - 1)?.let { sc.score - it.score }
      val bubbleW = 200.dp
      val x = with(density) { xOf(i).toDp() } - bubbleW / 2
      Column(
        Modifier.offset(x = x.coerceIn(0.dp, (maxWidth - bubbleW).coerceAtLeast(0.dp))).width(bubbleW)
          .clip(RoundedCornerShape(Radius.control)).hazeEffect(glass, com.nivi.app.ui.components.glassStyle(c))
          .border(1.dp, c.lineStrong, RoundedCornerShape(Radius.control)).padding(horizontal = Space.md, vertical = Space.sm),
      ) {
        Row(verticalAlignment = Alignment.Bottom) {
          Text(sc.score.toString(), style = NiviType.title, color = c.text1)
          diff?.takeIf { it != 0 }?.let { Text(if (it > 0) "  +$it" else "  $it", style = NiviType.caption, color = c.text2) }
        }
        Text("${sc.bureau}, ${sc.checkedAt.localDate().format(DateTimeFormatter.ofPattern("d MMM yyyy"))}", style = NiviType.caption, color = c.text2)
        if (sc.note.isNotBlank()) Text(sc.note, style = NiviType.caption, color = c.text1, maxLines = 2,
          overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = Space.xs))
      }
    }
  }
}

/** Add or edit one account. Bank fields show for banks, limit and bill days for cards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(existing: AccountEntity?, toast: ToastState, onClose: () -> Unit) {
  val c = nivi
  val money = NiviApplication.instance.container.money
  val scope = rememberCoroutineScope()
  val a = existing
  var type by remember { mutableStateOf(a?.type ?: AccountType.BANK) }
  var name by remember { mutableStateOf(a?.name ?: "") }
  var bank by remember { mutableStateOf(a?.bankName ?: "") }
  var number by remember { mutableStateOf(a?.number ?: "") }
  var ifsc by remember { mutableStateOf(a?.ifsc ?: "") }
  var customer by remember { mutableStateOf(a?.customerId ?: "") }
  var limit by remember { mutableStateOf(a?.creditLimit?.let { (it / 100).toString() } ?: "") }
  var bill by remember { mutableStateOf(a?.billDay?.toString() ?: "") }
  var due by remember { mutableStateOf(a?.dueDay?.toString() ?: "") }
  fun day(s: String) = s.toIntOrNull()?.takeIf { it in 1..31 }
  // One id per sheet, so a double tap on Save updates one account instead of making two.
  val newId = remember { UUID.randomUUID() }
  var busy by remember { mutableStateOf(false) }

  com.nivi.app.ui.components.NiviSheet(onClose, rememberModalBottomSheetState(skipPartiallyExpanded = true)) { top, scroll ->
    Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(scroll).padding(top = top).padding(bottom = Space.lg)) {
      Text(if (a == null) "Add account" else "Edit account", style = NiviType.sheetTitle, color = c.text1, modifier = Modifier.padding(horizontal = Space.lg))
      FieldLabel("Type", required = true)
      ChipRail(TYPES, { it == type }, { it.label() }, { type = it })
      Text(
        when (type) {
          AccountType.BANK -> "A savings or salary account. Money leaves it by UPI, debit card or transfer."
          AccountType.CREDIT_CARD -> "A credit card. Spends here are paid later through the card bill."
          AccountType.CASH -> "The notes and coins in your wallet. Pick it as Paid from when you pay in cash."
          else -> "App balances like Paytm, Amazon Pay or a metro card."
        },
        style = NiviType.caption, color = c.text2, modifier = Modifier.padding(start = Space.lg, end = Space.lg, top = Space.sm),
      )
      Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        FieldLabel("Name", required = true, edge = 0.dp)
        InputBox(name, { name = it }, when (type) {
          AccountType.BANK -> "Like HDFC Savings"
          AccountType.CREDIT_CARD -> "Like HDFC Millennia card"
          AccountType.CASH -> "Like Personal wallet"
          else -> "Like Paytm or Amazon Pay"
        })
        if (type == AccountType.BANK || type == AccountType.CREDIT_CARD) {
          InputBox(bank, { bank = it }, "Bank name")
          // A card keeps only its last 4 digits, so a full card number is never stored or synced.
          InputBox(number, { number = if (type == AccountType.BANK) it.filter(Char::isLetterOrDigit) else it.filter(Char::isDigit).takeLast(4) },
            if (type == AccountType.BANK) "Account number" else "Card last 4 digits", number = true)
        }
        if (type == AccountType.BANK) {
          InputBox(ifsc, { ifsc = it.uppercase().take(11) }, "IFSC code")
          InputBox(customer, { customer = it }, "Customer ID")
        }
        if (type == AccountType.CREDIT_CARD) {
          InputBox(limit, { limit = it.filter(Char::isDigit) }, "Credit limit in rupees", number = true)
          Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            InputBox(bill, { bill = it.filter(Char::isDigit).take(2) }, "Bill day", Modifier.weight(1f), number = true)
            InputBox(due, { due = it.filter(Char::isDigit).take(2) }, "Due day", Modifier.weight(1f), number = true)
          }
        }
        Spacer(Modifier.height(Space.sm))
        PrimaryButton(if (name.isBlank()) "Enter a name" else "Save account", enabled = name.isNotBlank() && !busy, loading = busy, onClick = {
          if (busy) return@PrimaryButton
          busy = true
          scope.safeLaunch(toast, finally = { busy = false }) {
            val now = Clock.System.now()
            val base = a ?: AccountEntity(newId, UUID.randomUUID(), "", type, "INR", 0, false, now, now, null)
            money.saveAccount(base.copy(
              name = name.trim(), type = type, bankName = bank.trim().ifEmpty { null }, number = (if (type == AccountType.CREDIT_CARD) number.filter(Char::isDigit).takeLast(4) else number).ifEmpty { null },
              ifsc = ifsc.ifEmpty { null }, customerId = customer.trim().ifEmpty { null },
              creditLimit = limit.toLongOrNull()?.takeIf { it > 0 }?.times(100), billDay = day(bill), dueDay = day(due),
            ))
            toast.show("Saved ${name.trim()}", feel = Feel.SUCCESS)
            onClose()
          }
        })
        var askDelete by remember { mutableStateOf(false) }
        if (a != null) Text("Delete account", style = NiviType.bodyStrong, color = c.danger,
          modifier = Modifier.pressable({ askDelete = true }).padding(vertical = Space.md))
        if (askDelete && a != null) com.nivi.app.ui.components.ConfirmDialog(
          "Delete ${a.name}?", "Expenses paid from it stay, without an account.", "Delete",
          { scope.safeLaunch(toast) { money.deleteAccount(a); toast.show("Deleted ${a.name}", feel = Feel.WARNING); onClose() } }, { askDelete = false })
      }
    }
  }
}

/** Add one credit score reading. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreSheet(existing: CreditScoreEntity?, toast: ToastState, onClose: () -> Unit) {
  val c = nivi
  val money = NiviApplication.instance.container.money
  val scope = rememberCoroutineScope()
  var score by remember { mutableStateOf(existing?.score?.toString() ?: "") }
  var bureau by remember { mutableStateOf(existing?.bureau ?: "CIBIL") }
  var at by remember { mutableStateOf(existing?.checkedAt?.toEpochMilliseconds()) }
  var note by remember { mutableStateOf(existing?.note ?: "") }
  val n = score.toIntOrNull()
  val ok = n != null && n in 300..900
  var busy by remember { mutableStateOf(false) }
  com.nivi.app.ui.components.NiviSheet(onClose, rememberModalBottomSheetState(skipPartiallyExpanded = true)) { top, _ ->
    Column(Modifier.navigationBarsPadding().imePadding().padding(top = top).padding(bottom = Space.lg)) {
      Text(if (existing == null) "Add credit score" else "Edit credit score", style = NiviType.sheetTitle, color = c.text1, modifier = Modifier.padding(horizontal = Space.lg))
      FieldLabel("Score", required = true)
      InputBox(score, { score = it.filter(Char::isDigit).take(3) }, "Between 300 and 900", Modifier.padding(horizontal = Space.lg), number = true)
      FieldLabel("Bureau")
      ChipRail(listOf("CIBIL", "Experian", "Equifax", "CRIF"), { it == bureau }, { it }, { bureau = it })
      FieldLabel("Checked on")
      WhenPicker(at, { at = it })
      Text("For an older score, tap the date. Tap the month name at the top of the calendar to jump to another year.",
        style = NiviType.caption, color = c.text3, modifier = Modifier.padding(start = Space.lg, end = Space.lg, top = Space.sm))
      FieldLabel("Note")
      InputBox(note, { note = it }, "Like: after closing old card", Modifier.padding(horizontal = Space.lg))
      Text("CIBIL gives one free full report a year on cibil.com. Many bank and credit apps show a free score more often.",
        style = NiviType.caption, color = c.text3, modifier = Modifier.padding(Space.lg))
      PrimaryButton(if (ok) "Save score" else "Enter a score from 300 to 900", enabled = ok && !busy, loading = busy, modifier = Modifier.padding(horizontal = Space.lg), onClick = {
        if (busy) return@PrimaryButton
        busy = true
        scope.safeLaunch(toast, finally = { busy = false }) {
          val whenAt = Instant.fromEpochMilliseconds(at ?: System.currentTimeMillis())
          if (existing == null) money.addScore(n!!, bureau, whenAt, note.trim())
          else money.updateScore(existing.copy(score = n!!, bureau = bureau, checkedAt = whenAt, note = note.trim()))
          toast.show("Saved score $n", feel = Feel.SUCCESS); onClose()
        }
      })
      if (existing != null) Text("Delete this reading", style = NiviType.bodyStrong, color = c.danger,
        modifier = Modifier.padding(horizontal = Space.lg).pressable({
          scope.launch {
            money.deleteScore(existing)
            toast.show("Deleted score ${existing.score}", "Undo" to { money.restoreScore(existing) }, feel = Feel.WARNING)
            onClose()
          }
        }).padding(vertical = Space.md))
    }
  }
}

/** Count my cash for Cash in hand, Set balance for others. The typed amount becomes the truth from now on. */
@Composable
private fun BalanceDialog(a: AccountEntity, data: BookData, toast: com.nivi.app.ui.components.ToastState, onClose: () -> Unit) {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val m = NiviApplication.instance.container.money
  val scope = rememberCoroutineScope()
  val isCash = a.type == AccountType.CASH
  val isCard = a.type == AccountType.CREDIT_CARD
  val shown = com.nivi.app.finance.Balances.of(a, data.expenses)
  var text by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  val paise = toPaise(text)
  androidx.compose.material3.AlertDialog(
    onDismissRequest = onClose, containerColor = c.surface,
    title = { Text(when { isCash -> "Count my cash"; isCard -> "Set amount owed"; else -> "Set balance" }, style = NiviType.title, color = c.text1) },
    text = {
      Column {
        Text("${a.name} shows ${money(shown)} now.", style = NiviType.body, color = c.text2)
        Text(if (isCash) "Type what is really in your wallet. Missing money is logged as cash you forgot to log." else "Type the real amount. Older entries stop changing it.",
          style = NiviType.caption, color = c.text3, modifier = Modifier.padding(top = Space.xs, bottom = Space.md))
        InputBox(text, { text = cleanAmount(it, text) }, "Amount", number = true)
      }
    },
    confirmButton = {
      androidx.compose.material3.TextButton({
        if (busy || text.isEmpty()) return@TextButton
        busy = true
        scope.safeLaunch(toast, finally = { busy = false }) {
          if (isCash) {
            val gap = com.nivi.app.finance.Balances.countGap(shown, paise)
            f.countCash(a, paise)
            toast.show(if (gap > 0) "Logged ${money(gap)} you forgot" else "Cash set to ${money(paise)}")
          } else { m.setBalance(a, paise); toast.show("${a.name} set to ${money(paise)}") }
          onClose()
        }
      }, enabled = text.isNotEmpty() && !busy) { Text("Save", color = if (text.isNotEmpty()) c.brand else c.text3) }
    },
    dismissButton = { androidx.compose.material3.TextButton(onClose) { Text("Cancel", color = c.text2) } },
  )
}

/** Asks how much cash there is now, then adds the Cash in hand account. */
@Composable
private fun NewCashDialog(toast: com.nivi.app.ui.components.ToastState, onClose: () -> Unit) {
  val c = nivi
  val m = NiviApplication.instance.container.money
  val scope = rememberCoroutineScope()
  var text by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  // The id is made once, when the dialog opens, so a double tap can never add two accounts.
  val id = remember { java.util.UUID.randomUUID() }
  androidx.compose.material3.AlertDialog(
    onDismissRequest = onClose, containerColor = c.surface,
    title = { Text("Add cash in hand", style = NiviType.title, color = c.text1) },
    text = {
      Column {
        Text("How much cash do you have now?", style = NiviType.body, color = c.text2, modifier = Modifier.padding(bottom = Space.md))
        InputBox(text, { text = cleanAmount(it, text) }, "Amount, like 500", number = true)
      }
    },
    confirmButton = {
      androidx.compose.material3.TextButton({
        if (busy) return@TextButton
        busy = true
        scope.safeLaunch(toast, finally = { busy = false }) {
          val now = kotlinx.datetime.Clock.System.now()
          m.saveAccount(AccountEntity(id, id, "Cash in hand", AccountType.CASH, "INR", toPaise(text), false, now, now, null))
          toast.show("Cash in hand added")
          onClose()
        }
      }, enabled = !busy) { Text("Add", color = c.brand) }
    },
    dismissButton = { androidx.compose.material3.TextButton(onClose) { Text("Cancel", color = c.text2) } },
  )
}
