package com.nivi.app.ui.screens

import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ScanLine
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Wallet
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.ui.components.EmptyNote
import com.nivi.app.ui.components.RCard
import com.nivi.app.ui.components.SectionTitle
import com.nivi.app.ui.components.money
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.shell.introEnter
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private class MonthStats(data: BookData) {
  val now: LocalDate = LocalDate.now(zone)
  private val ym = YearMonth.from(now)
  val daysInMonth = ym.lengthOfMonth()
  private val thisMonth = data.spending.filter { YearMonth.from(it.spentAt.localDate()) == ym }
  private val lastMonth = data.spending.filter { YearMonth.from(it.spentAt.localDate()) == ym.minusMonths(1) }
  val spent = thisMonth.sumOf { it.amount }
  val today = thisMonth.filter { it.spentAt.localDate() == now }.sumOf { it.amount }
  val daily: List<Long> = (1..now.dayOfMonth).map { d -> thisMonth.filter { it.spentAt.localDate().dayOfMonth == d }.sumOf { it.amount } }
  val cumulative: List<Long> = daily.runningReduce { a, b -> a + b }
  // Last month's running total, used as the guide line when no budget is set.
  val lastCumulative: List<Long> = (1..ym.minusMonths(1).lengthOfMonth())
    .map { d -> lastMonth.filter { it.spentAt.localDate().dayOfMonth == d }.sumOf { it.amount } }.runningReduce { a, b -> a + b }
  val projected: Long = if (now.dayOfMonth == 0) 0 else spent * daysInMonth / now.dayOfMonth
  val byCategory = thisMonth.groupBy { it.categoryId }.mapValues { (_, v) -> v.sumOf { it.amount } }.entries.sortedByDescending { it.value }
  val trend: List<Pair<String, Long>> = (5 downTo 0).map { back ->
    val m = ym.minusMonths(back.toLong())
    m.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) to data.spending.filter { YearMonth.from(it.spentAt.localDate()) == m }.sumOf { it.amount }
  }

  // Patterns use the last 90 days, so one odd month does not decide them.
  private val recent = data.spending.filter { !it.spentAt.localDate().isBefore(now.minusDays(89)) }
  // Keyed by category id, so two categories with the same name never clash in the list.
  val bySourceInCategory: List<Triple<java.util.UUID, String, List<Pair<String, Long>>>> = recent.filter { it.sourceId != null }
    .groupBy { it.categoryId }.map { (catId, list) ->
      Triple(catId, data.category(catId)?.name ?: "Other", list.groupBy { data.source(it.sourceId)?.name ?: "Other" }
        .map { (n, v) -> n to v.sumOf { it.amount } }.sortedByDescending { it.second })
    }.sortedByDescending { it.third.sumOf { p -> p.second } }
  val byWeekday: List<Pair<String, Long>> = DayOfWeek.entries.map { d ->
    d.getDisplayName(TextStyle.SHORT, Locale.getDefault()) to recent.filter { it.spentAt.localDate().dayOfWeek == d }.sumOf { it.amount }
  }
  val byMode = recent.groupBy { data.mode(it.paymentModeId)?.name ?: "Not set" }.map { (k, v) -> k to v.sumOf { it.amount } }.sortedByDescending { it.second }
  val byAccount = recent.groupBy { data.account(it.accountId)?.name ?: "Not set" }.map { (k, v) -> k to v.sumOf { it.amount } }.sortedByDescending { it.second }
}

@Composable
fun StatsScreen(data: BookData, onOpen: (ExpenseEntity) -> Unit, onSearch: () -> Unit, toCheck: Int, onReview: () -> Unit, onAdd: () -> Unit, onMoney: () -> Unit, contentPadding: PaddingValues) {
  val c = nivi
  val s = remember(data) { MonthStats(data) }
  val inOut = remember(data) { com.nivi.app.finance.InOut.months(data.expenses, YearMonth.now(zone), 6, zone) }
  LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
    // Until the phone database answers, any number here would be a guess, so show placeholders.
    if (!data.loaded) {
      item { com.nivi.app.ui.components.Skeleton(250.dp, Modifier.padding(horizontal = Space.lg)) }
      item { com.nivi.app.ui.components.Skeleton(200.dp, Modifier.padding(start = Space.lg, end = Space.lg, top = Space.xl)) }
      return@LazyColumn
    }
    // Captured payments waiting for a tap. Kept apart from the bell, which holds budget and score alerts.
    if (toCheck > 0) item {
      RCard(Modifier.padding(horizontal = Space.lg).padding(bottom = Space.md).fillMaxWidth(), onClick = onReview) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          com.nivi.app.ui.components.RoundIcon(Lucide.ScanLine, Modifier.padding(end = Space.md))
          Column(Modifier.weight(1f)) {
            Text("$toCheck ${if (toCheck == 1) "payment" else "payments"} to check", style = NiviType.bodyStrong, color = c.text1)
            Text("Caught from SMS and payment apps", style = NiviType.caption, color = c.text2)
          }
          androidx.compose.material3.Icon(Lucide.ChevronRight, contentDescription = null, tint = c.text3)
        }
      }
    }
    // At app start the first blocks rise in one after another as the splash leaves. Later visits show them still.
    item { Box(Modifier.introEnter(0, quick = true)) { HeroCard(s, data.overallBudget, onAdd, onSearch, onMoney) } }
    // Shown only once some income exists, so people who track spending alone see no empty card.
    if (inOut.any { it.inPaise > 0 }) {
      item { SectionTitle("Money in and out", Modifier.introEnter(1, quick = true).padding(top = Space.lg)) }
      val ym = YearMonth.now(zone)
      val bySource = data.income.filter { YearMonth.from(it.spentAt.localDate()) == ym }
        .groupBy { data.category(it.categoryId)?.name ?: "Other" }.map { (n, v) -> n to v.sumOf { it.amount } }.sortedByDescending { it.second }
      item { RCard(Modifier.introEnter(1, quick = true).padding(horizontal = Space.lg).fillMaxWidth()) { InOutCard(inOut, bySource) } }
      val incomeRows = data.income.filter { YearMonth.from(it.spentAt.localDate()) == ym }
      item { Spacer(Modifier.height(Space.md)) }
      itemsIndexed(incomeRows, key = { _, e -> "in-" + e.id }) { i, e ->
        ExpenseRow(e, data, { onOpen(e) }, modifier = Modifier.animateItem().grouped(i, incomeRows.size), tone = c.surface)
      }
    }
    if (data.spending.isEmpty()) {
      if (data.loaded) item { EmptyNote("No expenses yet", "Open the Add tab to log your first one. It shows up here at once.") }
      return@LazyColumn
    }
    item { SectionTitle("Pace", Modifier.introEnter(2, quick = true).padding(top = Space.lg)) }
    item { RCard(Modifier.introEnter(2, quick = true).padding(horizontal = Space.lg).fillMaxWidth()) { PaceCard(s, data.overallBudget) } }
    item { SectionTitle("Where it went", Modifier.padding(top = Space.lg)) }
    item {
      RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
        val max = s.byCategory.firstOrNull()?.value ?: 1L
        s.byCategory.take(6).forEachIndexed { i, (catId, amt) ->
          val budget = data.budgets.firstOrNull { it.categoryId == catId }?.monthlyLimit
          Row(Modifier.fillMaxWidth().padding(top = if (i == 0) 0.dp else Space.md), verticalAlignment = Alignment.CenterVertically) {
            val name = data.category(catId)?.name ?: "Other"
            com.nivi.app.ui.components.CategoryBadge(name, 24.dp, Modifier.padding(end = Space.sm))
            Text(name, style = NiviType.body, color = c.text1, modifier = Modifier.weight(1f))
            Text(money(amt) + (budget?.let { " of ${money(it)}" } ?: ""), style = NiviType.money, color = c.text2)
          }
          GrowBar(amt.toFloat() / (budget ?: max).coerceAtLeast(1), over = budget != null && amt > budget)
        }
      }
    }
    item { SectionTitle("Last 6 months", Modifier.padding(top = Space.lg)) }
    item { RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) { TrendBars(s.trend) } }
    item { SectionTitle("Your patterns", Modifier.padding(top = Space.lg)) }
    item { Text("From the last 90 days", style = NiviType.caption, color = c.text3, modifier = Modifier.padding(horizontal = Space.lg)) }
    s.bySourceInCategory.take(4).forEach { (catId, cat, parts) ->
      item(key = "src-$catId") { PatternCard(cat, parts) }
    }
    item { RCard(Modifier.padding(start = Space.lg, end = Space.lg, top = Space.md).fillMaxWidth()) {
      Text("By day of week", style = NiviType.bodyStrong, color = c.text1)
      Spacer(Modifier.height(Space.md))
      TrendBars(s.byWeekday, highlightMax = true)
    } }
    item { PatternCard("Paid via", s.byMode) }
    if (data.accounts.isNotEmpty()) item { PatternCard("Paid from", s.byAccount) }
    item { SectionTitle("Recent", Modifier.padding(top = Space.lg)) }
    // Recent spends grouped under a day header with that day's total.
    data.spending.take(10).groupBy { it.spentAt.localDate() }.forEach { (day, list) ->
      item(key = "day-$day") {
        Row(Modifier.fillMaxWidth().padding(start = Space.lg, end = Space.lg, top = Space.md).animateItem()) {
          Text(dayLabel(day), style = NiviType.caption, color = c.text2, modifier = Modifier.weight(1f))
          Text(money(list.sumOf { it.amount }), style = NiviType.caption, color = c.text2)
        }
      }
      item(key = "gap-$day") { Spacer(Modifier.height(Space.sm)) }
      itemsIndexed(list, key = { _, e -> e.id }) { i, e ->
        ExpenseRow(e, data, { onOpen(e) }, showDate = false, modifier = Modifier.animateItem().grouped(i, list.size), tone = c.surface)
      }
    }
  }
}

/** Running total this month against a straight line to the budget, or against last month when no budget is set. */
@Composable
private fun PaceCard(s: MonthStats, budget: Long?) {
  val c = nivi
  val guide: (Int) -> Long = if (budget != null && budget > 0) { d -> budget * d / s.daysInMonth }
    else { d -> s.lastCumulative.getOrElse(d - 1) { s.lastCumulative.lastOrNull() ?: 0 } }
  val guideEnd = guide(s.daysInMonth)
  val top = maxOf(guideEnd, s.projected, s.cumulative.lastOrNull() ?: 0).coerceAtLeast(1)
  val anim = remember { Animatable(0f) }
  LaunchedEffect(s.cumulative) { anim.animateTo(1f, tween(Motion.PAGE + 500, easing = Motion.EaseOut)) }
  val ahead = (s.cumulative.lastOrNull() ?: 0) - guide(s.now.dayOfMonth)
  Text(
    if (ahead > 0) "${money(ahead, whole = true)} ahead of ${if (budget != null) "budget pace" else "last month"}"
    else "${money(-ahead, whole = true)} under ${if (budget != null) "budget pace" else "last month"}",
    style = NiviType.bodyStrong, color = if (ahead > 0) c.warning else c.brand,
  )
  Text("On pace for ${money(s.projected, whole = true)} by month end", style = NiviType.caption, color = c.text2)
  Spacer(Modifier.height(Space.md))
  Canvas(Modifier.fillMaxWidth().height(120.dp)) {
    val w = size.width; val h = size.height
    fun x(day: Int) = w * day / s.daysInMonth
    fun y(v: Long) = h - h * v / top
    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
    val g = Path().apply { moveTo(0f, h); (1..s.daysInMonth).forEach { lineTo(x(it), y(guide(it)).toFloat()) } }
    drawPath(g, c.text3, style = Stroke(3f, pathEffect = dash))
    val last = s.cumulative.size
    if (last > 0) {
      drawLine(c.brand.copy(alpha = 0.4f), Offset(x(last), y(s.cumulative.last()).toFloat()), Offset(x(s.daysInMonth), y(s.projected).toFloat()), 3f, pathEffect = dash)
      val shown = (last * anim.value).toInt().coerceAtLeast(1)
      val p = Path().apply { moveTo(0f, h); s.cumulative.take(shown).forEachIndexed { i, v -> lineTo(x(i + 1), y(v).toFloat()) } }
      drawPath(p, c.brand, style = Stroke(6f, cap = StrokeCap.Round))
      // Today's dot pops once the line reaches it.
      val k = com.nivi.app.ui.components.popScale(anim.value, 0.9f, 0.1f)
      if (k > 0f) {
        val o = Offset(x(last), y(s.cumulative.last()).toFloat())
        drawCircle(c.bg, 9.dp.toPx() * k, o); drawCircle(c.brand, 6.dp.toPx() * k, o)
      }
    }
  }
  Row(Modifier.padding(top = Space.sm)) {
    Legend(c.brand, "You"); Spacer(Modifier.width(Space.lg))
    Legend(c.text3, if (budget != null) "Budget pace" else "Last month")
  }
}

@Composable
private fun Legend(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(label, style = NiviType.caption, color = nivi.text2, modifier = Modifier.padding(start = Space.xs))
  }
}

/** One stacked bar with a legend: how a total splits, like Food into Online and Offline. */
@Composable
private fun PatternCard(title: String, parts: List<Pair<String, Long>>) {
  val c = nivi
  val total = parts.sumOf { it.second }.coerceAtLeast(1)
  // One accent colour at falling strength, so the biggest part reads first.
  val shades = listOf(1f, 0.65f, 0.4f, 0.22f)
  val shown = parts.take(3) + if (parts.size > 3) listOf("Rest" to parts.drop(3).sumOf { it.second }) else emptyList()
  RCard(Modifier.padding(start = Space.lg, end = Space.lg, top = Space.md).fillMaxWidth()) {
    Row { Text(title, style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.weight(1f)); Text(money(total, whole = true), style = NiviType.money, color = c.text2) }
    Row(Modifier.padding(vertical = Space.md).fillMaxWidth().height(10.dp).clip(CircleShape)) {
      shown.forEachIndexed { i, (_, v) -> Box(Modifier.weight(v.toFloat().coerceAtLeast(1f)).fillMaxHeight().background(c.brand.copy(alpha = shades[i]))) }
    }
    shown.forEachIndexed { i, (name, v) ->
      Row(Modifier.fillMaxWidth().padding(top = Space.xs), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c.brand.copy(alpha = shades[i])))
        Text(name, style = NiviType.body, color = c.text1, modifier = Modifier.weight(1f).padding(start = Space.sm))
        Text("${v * 100 / total}%", style = NiviType.money, color = c.text2)
      }
    }
  }
}

@Composable
private fun GrowBar(fraction: Float, over: Boolean) {
  val c = nivi
  val anim = remember { Animatable(0f) }
  LaunchedEffect(fraction) { anim.animateTo(fraction.coerceIn(0f, 1f), tween(Motion.PAGE + 300, easing = Motion.EaseOut)) }
  Box(Modifier.padding(top = Space.sm).fillMaxWidth().height(6.dp).clip(CircleShape).background(c.surface3)) {
    Box(Modifier.fillMaxHeight().fillMaxWidth(anim.value).clip(CircleShape).background(if (over) c.danger else c.brand))
  }
}

@Composable
private fun DailyBars(days: List<Long>, color: Color = nivi.brand) {
  val max = (days.maxOrNull() ?: 0L).coerceAtLeast(1)
  val anim = remember { Animatable(0f) }
  LaunchedEffect(days) { anim.animateTo(1f, tween(Motion.PAGE + 300, easing = Motion.EaseOut)) }
  Canvas(Modifier.fillMaxWidth().height(48.dp)) {
    val slots = 31
    val w = size.width / slots
    days.forEachIndexed { i, v ->
      val h = (v.toFloat() / max) * size.height * anim.value
      val isToday = i == days.lastIndex
      drawRoundRect(
        if (isToday) color else color.copy(alpha = 0.35f),
        Offset(i * w + w * 0.2f, size.height - h.coerceAtLeast(2f)), Size(w * 0.6f, h.coerceAtLeast(2f)), CornerRadius(w * 0.3f),
      )
    }
  }
}

/** Short money for chart labels: 12.4k, 1.2L. */
private fun short(paise: Long): String {
  val r = paise / 100.0
  return when { r >= 100_000 -> "%.1fL".format(r / 100_000); r >= 1_000 -> "%.1fk".format(r / 1_000); else -> "%.0f".format(r) }
}

@Composable
private fun InOutCard(months: List<com.nivi.app.finance.MonthInOut>, bySource: List<Pair<String, Long>>) {
  val c = nivi
  val m = months.last()
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
    listOf(Triple("In", "+" + money(m.inPaise), c.brand), Triple("Out", money(m.outPaise), c.text1),
      Triple("Saved", (if (m.saved < 0) "-" else "") + money(kotlin.math.abs(m.saved)), if (m.saved < 0) c.danger else c.text1)).forEach { (label, value, color) ->
      Column(Modifier.weight(1f)) {
        Text(label, style = NiviType.caption, color = c.text2)
        com.nivi.app.ui.theme.FitText(value, NiviType.money, color)
      }
    }
  }
  Text(
    when (val r = m.rate) { null -> "No income yet this month"; in 0..100 -> "$r% of this month's income saved"; else -> "Spent more than came in this month" },
    style = NiviType.caption, color = c.text2, modifier = Modifier.padding(top = Space.sm, bottom = Space.lg),
  )
  bySource.forEach { (name, paise) ->
    Row(Modifier.fillMaxWidth().padding(bottom = Space.sm)) {
      Text(name, style = NiviType.body, color = c.text1, modifier = Modifier.weight(1f))
      Text("+" + money(paise), style = NiviType.money, color = c.brand)
    }
  }
  if (bySource.isNotEmpty()) Spacer(Modifier.height(Space.md))
  // Two bars a month: money in in the brand colour, money out in grey.
  val max = months.maxOf { maxOf(it.inPaise, it.outPaise) }.coerceAtLeast(1)
  Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
    months.forEachIndexed { i, mo ->
      val grow = remember { Animatable(0f) }
      LaunchedEffect(mo) { kotlinx.coroutines.delay(i * 60L); grow.animateTo(1f, Motion.bounce()) }
      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          listOf(mo.inPaise to c.brand, mo.outPaise to c.surface3).forEach { (v, col) ->
            Box(Modifier.width(10.dp).height((90f * v / max * grow.value).coerceAtLeast(2f).dp).clip(RoundedCornerShape(Radius.control / 2)).background(col))
          }
        }
        Text(mo.month.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()), style = NiviType.caption, color = c.text3, modifier = Modifier.padding(top = Space.sm))
      }
    }
  }
}

@Composable
private fun TrendBars(bars: List<Pair<String, Long>>, highlightMax: Boolean = false) {
  val c = nivi
  val max = (bars.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1)
  val hi = if (highlightMax) bars.indexOfFirst { it.second == max } else bars.lastIndex
  Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
    bars.forEachIndexed { i, (label, v) ->
      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        val target = v.toFloat() / max
        val anim = remember { Animatable(0f) }
        // Bars rise one after another with a small bounce. The value shows once its bar has landed.
        LaunchedEffect(v) { kotlinx.coroutines.delay(i * 60L); anim.animateTo(target, Motion.bounce()) }
        val landed = if (target <= 0f) 1f else ((anim.value / target - 0.7f) / 0.3f).coerceIn(0f, 1f)
        Text(short(v), style = NiviType.caption, color = if (i == hi) c.text1 else c.text3, modifier = Modifier.padding(bottom = Space.xs).graphicsLayer { alpha = landed })
        Box(Modifier.width(22.dp).height((90 * anim.value).coerceAtLeast(2f).dp).clip(RoundedCornerShape(Radius.control / 2))
          .background(if (i == hi) c.brand else c.surface3))
        Text(label, style = NiviType.caption, color = c.text3, modifier = Modifier.padding(top = Space.sm))
      }
    }
  }
}

/** Rows of one list sit on one grey card: the first row rounds the top, the last rounds the bottom. */
fun Modifier.grouped(i: Int, n: Int): Modifier {
  val r = Radius.card
  return padding(horizontal = Space.lg).clip(RoundedCornerShape(topStart = if (i == 0) r else 0.dp, topEnd = if (i == 0) r else 0.dp,
    bottomStart = if (i == n - 1) r else 0.dp, bottomEnd = if (i == n - 1) r else 0.dp))
}

/**
 * The month at a glance on a black card, like a bank card: spend, what is left, the daily bars and the main actions.
 * It stays black in dark mode too (a lifted grey), so it never turns into a bright white slab at night.
 */
@Composable
private fun HeroCard(s: MonthStats, budget: Long?, onAdd: () -> Unit, onSearch: () -> Unit, onMoney: () -> Unit) {
  val c = nivi
  val bg = if (c.isDark) c.surface2 else Color(0xFF0A0A0A)
  val ink = Color(0xFFF5F5F7)
  val soft = ink.copy(alpha = 0.72f)
  val left = budget?.let { it - s.spent }
  Column(Modifier.padding(horizontal = Space.lg).fillMaxWidth().clip(RoundedCornerShape(Radius.card)).background(bg).padding(Space.xl)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text("Spent in " + s.now.month.getDisplayName(TextStyle.FULL, Locale.getDefault()), style = NiviType.caption, color = soft, modifier = Modifier.weight(1f))
      if (budget != null && budget > 0) Text("${s.spent * 100 / budget}% of budget", style = NiviType.caption, color = soft)
    }
    com.nivi.app.ui.components.RollingMoney(s.spent, NiviType.hero, Modifier.padding(top = Space.xs), color = ink)
    if (budget != null && budget > 0) {
      val over = left != null && left < 0
      Row(Modifier.padding(top = Space.xs), verticalAlignment = Alignment.CenterVertically) {
        // Over budget is bold with an icon, not red, so the card stays black and white.
        if (over) Icon(Lucide.TriangleAlert, contentDescription = null, tint = ink, modifier = Modifier.padding(end = Space.xs).size(14.dp))
        Text(if (over) "${money(-left!!)} over budget" else "${money(left ?: 0)} left of ${money(budget)}",
          style = if (over) NiviType.bodyStrong else NiviType.caption, color = if (over) ink else soft)
      }
      HeroBar(s.spent.toFloat() / budget, ink)
    } else Text("Today ${money(s.today)}", style = NiviType.caption, color = soft, modifier = Modifier.padding(top = Space.xs))
    Spacer(Modifier.height(Space.lg))
    DailyBars(s.daily, ink)
    Spacer(Modifier.height(Space.xl))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
      HeroAction(Lucide.Plus, "Add", ink, bg, onAdd)
      HeroAction(Lucide.Search, "Search", ink, bg, onSearch)
      HeroAction(Lucide.Wallet, "Money", ink, bg, onMoney)
    }
  }
}

@Composable
private fun HeroBar(fraction: Float, ink: Color) {
  val anim = remember { Animatable(0f) }
  LaunchedEffect(fraction) { anim.animateTo(fraction.coerceIn(0f, 1f), tween(Motion.PAGE + 300, easing = Motion.EaseOut)) }
  Box(Modifier.padding(top = Space.md).fillMaxWidth().height(6.dp).clip(CircleShape).background(ink.copy(alpha = 0.18f))) {
    Box(Modifier.fillMaxHeight().fillMaxWidth(anim.value).clip(CircleShape).background(ink))
  }
}

/** A round white button with its name under it, like the quick actions on a bank card. */
@Composable
private fun HeroAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, ink: Color, bg: Color, onClick: () -> Unit) {
  Column(Modifier.pressable(onClick).padding(Space.xs), horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.size(52.dp).clip(CircleShape).background(ink), contentAlignment = Alignment.Center) {
      Icon(icon, contentDescription = null, tint = bg, modifier = Modifier.size(22.dp))
    }
    Text(label, style = NiviType.caption, color = ink, modifier = Modifier.padding(top = Space.sm))
  }
}
