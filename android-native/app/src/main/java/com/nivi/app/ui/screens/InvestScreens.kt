package com.nivi.app.ui.screens

import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Check
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.Offset
import com.nivi.app.ui.components.Feel
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TrendingDown
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.Wallet
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.PiggyBank
import com.composables.icons.lucide.ScrollText
import com.composables.icons.lucide.ChartLine
import com.nivi.app.ui.components.StepLine
import com.nivi.app.ui.components.StoryLoader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nivi.app.NiviApplication
import com.nivi.app.data.local.entity.HoldingEntity
import com.nivi.app.data.local.entity.HoldingTxnEntity
import com.nivi.app.finance.Holdings
import com.nivi.app.finance.Holdings.Kind
import com.nivi.app.finance.Nav
import com.nivi.app.ui.components.ChipRail
import com.nivi.app.ui.components.FieldLabel
import com.nivi.app.ui.components.IconButton
import com.nivi.app.ui.components.InputBox
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.RCard
import com.nivi.app.ui.components.SectionTitle
import com.nivi.app.ui.components.ToastHost
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.money
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.components.safeLaunch
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

private val dayFmt = DateTimeFormatter.ofPattern("d MMM yyyy")
private fun termsOf(h: HoldingEntity) = runCatching { Json.parseToJsonElement(h.terms).jsonObject }.getOrElse { JsonObject(emptyMap()) }
private fun navOf(t: JsonObject, funds: Map<String, Nav.Fund>) = t["scheme_code"]?.jsonPrimitive?.content?.let { funds[it]?.nav }
private fun gainText(g: Long, yearly: Double?) = (if (g >= 0) "Gain ${money(g)}" else "Down ${money(-g)}") +
  (yearly?.let { ", " + String.format(java.util.Locale.ROOT, "%.1f", it * 100) + "% a year" } ?: "")
// Rows that count as a payout received. Other types (invest, fee, value_update) may come from the web later.
private val PAYOUT_TYPES = setOf("interest_payout", "coupon", "principal_return")
private val UNITS = Regex("""^\d{0,9}(\.\d{0,6})?$""")

/** The Investments part of Money: totals, then one row per holding. */
@Composable
fun HoldingsCard(
  holdings: List<HoldingEntity>, onImport: () -> Unit = {}, morph: @Composable (HoldingEntity) -> Modifier = { Modifier }, onOpen: (HoldingEntity?) -> Unit,
) {
  val c = nivi
  val today = LocalDate.now()
  val nav = NiviApplication.instance.container.nav
  val funds by nav.funds.collectAsState()
  // The fund file is a few MB, so it only downloads for someone who owns a fund.
  val hasFund = holdings.any { it.type == Kind.MF.server }
  LaunchedEffect(hasFund) { if (hasFund) nav.refresh() }
  val views = holdings.mapNotNull { h -> Kind.of(h.type)?.let { k -> termsOf(h).let { t -> Triple(h, k, Holdings.view(k, t, today, navOf(t, funds))) } } }
  Row(Modifier.padding(top = Space.lg, end = Space.sm), verticalAlignment = Alignment.CenterVertically) {
    SectionTitle("Investments", Modifier.weight(1f))
    IconButton(Lucide.Plus, "Add investment", { onOpen(null) }, tint = c.brand)
  }
  if (views.isEmpty()) {
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
      Text("Add an FD, RD, bond or SIP", style = NiviType.bodyStrong, color = c.text1)
      Text("See what each one pays, when, and what it will be worth.", style = NiviType.caption, color = c.text2)
      ImportLink(onImport)
    }
    return
  }
  // Fund gain only counts funds. FDs and bonds show their maturity value, which is not a gain made yet.
  val fundGain = views.mapNotNull { it.third.gain }.takeIf { it.isNotEmpty() }?.sum()
  // Tiles share the tallest one's height, so a tile with a hint line does not stick out.
  Row(Modifier.padding(horizontal = Space.lg).fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
    StatTile(Lucide.PiggyBank, "Invested", money(views.sumOf { it.third.invested }, whole = true), Modifier.weight(1f))
    StatTile(Lucide.Wallet, "Worth", money(views.sumOf { it.third.value }, whole = true), Modifier.weight(1f), "at maturity or today")
    fundGain?.let {
      StatTile(if (it < 0) Lucide.TrendingDown else Lucide.TrendingUp, "Fund gain", (if (it < 0) "-" else "+") + money(kotlin.math.abs(it), whole = true), Modifier.weight(1f))
    }
  }
  // Only funds with a known value get the chart. Without one, worth today is just what went in.
  val fundViews = views.filter { it.second == Kind.MF }.map { it.third }
  val path = Holdings.fundPath(fundViews)
  if (path.size >= 2 && fundViews.any { it.gain != null }) FundGrowth(path, fundViews.sumOf { it.value }, today, Modifier.padding(horizontal = Space.lg, vertical = Space.md))
  else Spacer(Modifier.height(Space.md))
  views.forEachIndexed { i, (h, k, v) ->
    Column(Modifier.grouped(i, views.size).then(morph(h)).background(c.surface).pressable({ onOpen(h) }).padding(Space.lg)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        com.nivi.app.ui.components.RoundIcon(k.icon())
        Column(Modifier.weight(1f).padding(horizontal = Space.md)) {
          Text(h.name, style = NiviType.bodyStrong, color = c.text1)
          Text(listOfNotNull(k.label, h.institution).joinToString(", "), style = NiviType.caption, color = c.text2)
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(money(v.value), style = NiviType.money, color = c.text1)
          Text("${money(v.invested)} in", style = NiviType.caption, color = c.text3)
        }
      }
      val next = v.next?.let { "Next ${money(it.interestPaise + it.principalPaise)} on ${it.date.format(dayFmt)}" }
        ?: v.nextSip?.let { "Next SIP on ${it.format(dayFmt)}" }
      if (next != null) Text(next, style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.padding(top = Space.md))
      v.gain?.let { Text(gainText(it, v.yearlyReturn), style = NiviType.caption, color = c.text2) }
      // A window of the payout dates around today: the last few that are due by now, then the next ones.
      if (v.schedule.size > 1) {
        val due = v.schedule.count { !it.date.isAfter(today) }
        val from = (due - 3).coerceAtLeast(0)
        val to = (from + 8).coerceAtMost(v.schedule.size)
        StepLine(due - from, to - from, Modifier.padding(top = Space.md).semantics {
          contentDescription = "${v.schedule.size} payouts, $due of them dated today or earlier"
        })
      }
      // A fund's SIP has no end, so it shows the last few months paid, then the next one.
      if (v.schedule.isEmpty() && v.nextSip != null && v.steps.isNotEmpty()) {
        val paid = v.steps.size.coerceAtMost(5)
        StepLine(paid, paid + 1, Modifier.padding(top = Space.md).semantics {
          contentDescription = "${v.steps.size} SIPs paid, next on ${v.nextSip.format(dayFmt)}"
        })
      }
    }
  }
  ImportLink(onImport, Modifier.padding(horizontal = Space.lg))
}

/**
 * Money put into funds, one step per SIP, drawn from left to right. At today a bar rises from what went in
 * to what it is worth, and the dot pops. There is no price history on the phone, so nothing in between is guessed.
 */
@Composable
private fun FundGrowth(path: List<Pair<LocalDate, Long>>, worth: Long, today: LocalDate, modifier: Modifier = Modifier) {
  val c = nivi
  val drawn = remember { androidx.compose.animation.core.Animatable(0f) }
  LaunchedEffect(Unit) { drawn.animateTo(1f, androidx.compose.animation.core.tween(1680, 180, com.nivi.app.ui.theme.Motion.EaseOut)) }
  val putIn = path.last().second
  val gain = worth - putIn
  RCard(modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text("Your funds", style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.weight(1f))
      Text("Since ${path.first().first.format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy"))}", style = NiviType.caption, color = c.text2)
    }
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(132.dp).padding(top = Space.lg, bottom = Space.sm)
      .semantics { contentDescription = "Funds: ${money(putIn, whole = true)} put in, worth ${money(worth, whole = true)} today" }) {
      val first = path.first().first
      val days = java.time.temporal.ChronoUnit.DAYS.between(first, today).coerceAtLeast(1).toFloat()
      val top = maxOf(putIn, worth) * 1.08f
      val endX = size.width - 8.dp.toPx()
      fun x(d: LocalDate) = endX * java.time.temporal.ChronoUnit.DAYS.between(first, d) / days
      fun y(p: Long) = size.height * (1f - p / top)
      val stairs = androidx.compose.ui.graphics.Path().apply {
        moveTo(0f, y(path.first().second))
        path.zipWithNext().forEach { (a, b) -> lineTo(x(b.first), y(a.second)); lineTo(x(b.first), y(b.second)) }
        lineTo(endX, y(putIn))
      }
      val fill = androidx.compose.ui.graphics.Path().apply { addPath(stairs); lineTo(endX, size.height); lineTo(0f, size.height); close() }
      clipRect(right = size.width * drawn.value) {
        drawPath(fill, c.text1.copy(alpha = 0.06f))
        drawPath(stairs, c.text1, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f * density, cap = androidx.compose.ui.graphics.StrokeCap.Round,
          join = androidx.compose.ui.graphics.StrokeJoin.Round))
      }
      // The gain bar grows once the line reaches today.
      val rise = ((drawn.value - 0.85f) / 0.15f).coerceIn(0f, 1f)
      if (rise > 0f) {
        val from = y(putIn); val to = from + (y(worth) - from) * rise
        drawLine(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.chartTo, c.chartFrom), startY = minOf(from, to), endY = maxOf(from, to)),
          Offset(endX, from), Offset(endX, to), 10.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
      }
      val pop = com.nivi.app.ui.components.popScale(drawn.value, 0.97f, 0.03f)
      if (pop > 0f) { drawCircle(c.surface, 6.dp.toPx() * pop, Offset(endX, y(worth))); drawCircle(c.text1, 3.5f.dp.toPx() * pop, Offset(endX, y(worth))) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.lg)) {
      Legend(c.text1, "Put in ${money(putIn, whole = true)}")
      Legend(c.chartTo, (if (gain < 0) "Down " else "Up ") + money(kotlin.math.abs(gain), whole = true))
    }
  }
}

@Composable
private fun Legend(dot: androidx.compose.ui.graphics.Color, text: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
    Text(text, style = NiviType.caption, color = nivi.text2, modifier = Modifier.padding(start = Space.sm))
  }
}

/** A small grey tile with an icon, a label and one number. */
@Composable
private fun StatTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, modifier: Modifier = Modifier, hint: String? = null) {
  val c = nivi
  Column(modifier.fillMaxHeight().clip(RoundedCornerShape(Radius.control)).background(c.surface).padding(Space.md)) {
    Icon(icon, contentDescription = null, tint = c.text2, modifier = Modifier.padding(bottom = Space.xs).size(18.dp))
    Text(label, style = NiviType.caption, color = c.text2)
    com.nivi.app.ui.theme.FitText(value, NiviType.bodyStrong, c.text1)
    hint?.let { Text(it, style = NiviType.micro, color = c.text3, maxLines = 2) }
  }
}

private fun Kind.icon() = when (this) {
  Kind.FD -> Lucide.Landmark
  Kind.RD -> Lucide.PiggyBank
  Kind.BOND -> Lucide.ScrollText
  Kind.MF -> Lucide.ChartLine
}

@Composable
private fun ImportLink(onImport: () -> Unit, modifier: Modifier = Modifier) {
  com.nivi.app.ui.components.LinkText("Import funds from a CAS statement", onImport, modifier.padding(top = Space.xs))
}

private fun rupeeText(p: Long) = if (p <= 0) "" else BigDecimal.valueOf(p, 2).stripTrailingZeros().toPlainString()

/** Add or edit one holding. The preview at the top updates as you type, from the same math the list uses. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoldingSheet(existing: HoldingEntity?, toast: ToastState, onClose: () -> Unit) {
  val c = nivi
  val store = NiviApplication.instance.container.money
  val scope = rememberCoroutineScope()
  val t = existing?.let(::termsOf) ?: JsonObject(emptyMap())
  fun s(k: String) = t[k]?.jsonPrimitive?.content ?: ""
  fun p(k: String) = rupeeText(t[k]?.jsonPrimitive?.content?.toLongOrNull() ?: 0)
  var kind by rememberSaveable { mutableStateOf(Kind.of(existing?.type) ?: Kind.FD) }
  var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
  var place by rememberSaveable { mutableStateOf(existing?.institution ?: "") }
  var amount by rememberSaveable { mutableStateOf(p(when (kind) { Kind.FD -> "principal"; Kind.RD -> "instalment"; Kind.BOND -> "face_value"; Kind.MF -> "sip_amount" })) }
  var rate by rememberSaveable { mutableStateOf(p(if (kind == Kind.BOND) "coupon_bps" else "rate_bps")) }
  var start by rememberSaveable { mutableStateOf(s(when (kind) { Kind.BOND -> "first_coupon_date"; Kind.MF -> "sip_start_date"; else -> "start_date" })) }
  var end by rememberSaveable { mutableStateOf(s("maturity_date")) }
  var perYear by rememberSaveable { mutableStateOf((t[if (kind == Kind.BOND) "coupon_per_year" else "payout_per_year"]?.jsonPrimitive?.content?.toIntOrNull()) ?: if (kind == Kind.BOND) 12 else 0) }
  var count by rememberSaveable { mutableStateOf(s(if (kind == Kind.RD) "months" else "units")) }
  var extra by rememberSaveable { mutableStateOf(p(if (kind == Kind.BOND) "purchase_price" else "current_value")) }
  var scheme by rememberSaveable { mutableStateOf(s("scheme_code")) }
  var units by rememberSaveable { mutableStateOf(t["units_micro"]?.jsonPrimitive?.content?.toLongOrNull()?.takeIf { it > 0 }
    ?.let { BigDecimal.valueOf(it, 6).stripTrailingZeros().toPlainString() } ?: "") }
  val unitsAtOpen = rememberSaveable { units }
  var query by rememberSaveable { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  val newId = remember { UUID.randomUUID() }
  val nav = NiviApplication.instance.container.nav
  val funds by nav.funds.collectAsState()
  LaunchedEffect(kind) { if (kind == Kind.MF) nav.refresh() }

  fun terms() = buildJsonObject {
    put("version", 1)
    // The owner's own payout list has no box here. It is kept, and changed from "Edit payouts".
    if (kind != Kind.MF) t["payouts"]?.let { put("payouts", it) }
    val a = toPaise(amount); val r = toPaise(rate)
    when (kind) {
      Kind.FD -> { put("principal", a); put("rate_bps", r); put("compounding", 4); put("payout_per_year", perYear); put("start_date", start); put("maturity_date", end) }
      Kind.RD -> { put("instalment", a); put("rate_bps", r); put("start_date", start); put("months", count.toIntOrNull() ?: 0) }
      Kind.BOND -> {
        put("face_value", a); put("units", count.toIntOrNull() ?: 0); put("coupon_bps", r); put("coupon_per_year", perYear)
        put("first_coupon_date", start); put("maturity_date", end); if (toPaise(extra) > 0) put("purchase_price", toPaise(extra))
      }
      Kind.MF -> {
        // Money put in before the SIP, set by a CAS import. The form has no box for it, so it is carried over.
        t["invested_before"]?.let { put("invested_before", it) }
        put("sip_amount", a); if (start.isNotEmpty()) put("sip_start_date", start)
        start.takeIf { it.isNotEmpty() }?.let { put("sip_day", LocalDate.parse(it).dayOfMonth) }
        if (toPaise(extra) > 0) put("current_value", toPaise(extra))
        if (scheme.isNotEmpty()) put("scheme_code", scheme)
        units.toBigDecimalOrNull()?.movePointRight(6)?.toLong()?.takeIf { it > 0 }?.let {
          put("units_micro", it)
          // Units are true on the day they were typed. Later SIPs count at cost (Holdings.view).
          put("units_on", if (units == unitsAtOpen) s("units_on").ifEmpty { LocalDate.now().toString() } else LocalDate.now().toString())
        }
      }
    }
  }
  val problem = when {
    name.isBlank() -> "Enter a name"
    // A fund bought in one go (often from a CAS import) has units but no SIP.
    toPaise(amount) <= 0 && !(kind == Kind.MF && units.isNotBlank()) -> "Enter the amount"
    kind != Kind.MF && toPaise(rate) <= 0 -> "Enter the rate"
    start.isEmpty() && !(kind == Kind.MF && toPaise(amount) <= 0) -> "Pick the start date"
    (kind == Kind.FD || kind == Kind.BOND) && end.isEmpty() -> "Pick the maturity date"
    (kind == Kind.FD || kind == Kind.BOND) && end <= start -> "Maturity must be after the start"
    kind == Kind.RD && (count.toIntOrNull() ?: 0) <= 0 -> "Enter the months"
    kind == Kind.BOND && (count.toIntOrNull() ?: 0) <= 0 -> "Enter the units"
    else -> null
  }
  val today = LocalDate.now()
  val view = Holdings.view(kind, terms(), today, if (kind == Kind.MF) funds[scheme]?.nav else null)

  val startState = remember { listOf(kind, name, place, amount, rate, start, end, perYear, count, extra, scheme, units) }
  val dirty by rememberUpdatedState(listOf(kind, name, place, amount, rate, start, end, perYear, count, extra, scheme, units) != startState)
  var askDiscard by remember { mutableStateOf(false) }
  // Swipe down, a tap outside and Back all ask first when there are edits. Only "Discard" throws them away.
  val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { v ->
    if (v == SheetValue.Hidden && dirty) { askDiscard = true; false } else true
  })
  if (askDiscard) AlertDialog(
    onDismissRequest = { askDiscard = false; scope.launch { sheet.show() } }, containerColor = c.surface,
    title = { Text("Discard changes?", style = NiviType.title, color = c.text1) },
    text = { Text("Your edits will be lost.", style = NiviType.body, color = c.text2) },
    confirmButton = { TextButton({ askDiscard = false; onClose() }) { Text("Discard", color = c.danger) } },
    dismissButton = { TextButton({ askDiscard = false; scope.launch { sheet.show() } }) { Text("Keep editing", color = c.brand) } },
  )

  com.nivi.app.ui.components.NiviSheet({ if (dirty) askDiscard = true else onClose() }, sheet) { top, scroll ->
    Box(Modifier.fillMaxWidth()) {
      Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(scroll).padding(top = top).padding(bottom = Space.lg)) {
        Text(if (existing == null) "Add investment" else "Edit investment", style = NiviType.sheetTitle, color = c.text1, modifier = Modifier.padding(horizontal = Space.lg))
        if (existing == null) {
          FieldLabel("Type", required = true)
          ChipRail(Kind.entries, { it == kind }, { it.label }, { kind = it; perYear = if (it == Kind.BOND) 12 else 0 })
        }
        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
          // Preview first, so every change shows its effect right away.
          if (problem == null) RCard(Modifier.fillMaxWidth().padding(top = Space.md)) {
            Text("${money(view.invested)} in, worth ${money(view.value)}${if (kind == Kind.MF) " now" else " at maturity"}", style = NiviType.bodyStrong, color = c.text1)
            view.next?.let { Text("Next ${money(it.interestPaise + it.principalPaise)} on ${it.date.format(dayFmt)}", style = NiviType.caption, color = c.brand) }
            view.nextSip?.let { Text("Next SIP on ${it.format(dayFmt)}", style = NiviType.caption, color = c.brand) }
            view.gain?.let { Text(gainText(it, view.yearlyReturn), style = NiviType.caption, color = if (it >= 0) c.brand else c.danger) }
          }
          FieldLabel("Name", required = true, edge = 0.dp)
          InputBox(name, { name = it }, when (kind) { Kind.FD -> "Like HDFC 1 year FD"; Kind.RD -> "Like SBI RD"; Kind.BOND -> "Like Muthoot bond"; Kind.MF -> "Like Parag Parikh Flexi Cap" })
          InputBox(place, { place = it }, "Bank, fund house or platform (optional)")
          FieldLabel(when (kind) { Kind.FD -> "Amount deposited"; Kind.RD -> "Monthly instalment"; Kind.BOND -> "Face value of one unit"; Kind.MF -> "SIP amount each month" }, required = !(kind == Kind.MF && units.isNotBlank()), edge = 0.dp)
          InputBox(amount, { amount = cleanAmount(it, amount) }, "Rupees", number = true)
          if (kind != Kind.MF) InputBox(rate, { rate = cleanAmount(it, rate) }, if (kind == Kind.BOND) "Coupon rate, % a year" else "Interest rate, % a year", number = true)
          if (kind == Kind.RD) InputBox(count, { count = it.filter(Char::isDigit).take(3) }, "Number of months", number = true)
          if (kind == Kind.BOND) {
            InputBox(count, { count = it.filter(Char::isDigit).take(6) }, "Units bought", number = true)
            InputBox(extra, { extra = cleanAmount(it, extra) }, "Total price paid (optional)", number = true)
          }
          if (kind == Kind.MF) {
            FieldLabel("Find your fund", edge = 0.dp)
            val picked = funds[scheme]
            // A tap on the picked fund removes it.
            if (scheme.isNotEmpty()) Text(
              picked?.let { "${it.name}\nNAV ₹${it.nav.toPlainString()} on ${it.date.format(dayFmt)}. Tap to remove." }
                ?: "Fund picked. Its price shows once the fund list loads. Tap to remove.",
              style = NiviType.caption, color = c.text2, modifier = Modifier.fillMaxWidth().pressable({ scheme = "" }).padding(vertical = Space.xs),
            )
            InputBox(query, { query = it.take(60) }, if (funds.isEmpty()) "Fund list needs internet once a day" else "Type part of the fund name")
            val downloading by nav.downloading.collectAsState()
            if (downloading && funds.isEmpty()) StoryLoader("Getting fund prices", Modifier.padding(vertical = Space.md))
            val matches = remember(query, funds) { Nav.search(funds.values, query) }
            matches.forEach { f ->
              Text(f.name, style = NiviType.body, color = c.text1, modifier = Modifier.fillMaxWidth()
                .pressable({ scheme = f.code; if (name.isBlank()) name = f.name; query = "" }).padding(vertical = Space.sm))
            }
            InputBox(units, { if (UNITS.matches(it)) units = it }, "Units held today (optional)", number = true)
            InputBox(extra, { extra = cleanAmount(it, extra) }, "Current value, used when units or price are missing (optional)", number = true)
          }
        }
        DateField(if (kind == Kind.BOND) "First coupon date" else if (kind == Kind.MF) "First SIP date" else "Start date", start, required = !(kind == Kind.MF && toPaise(amount) <= 0)) { start = it }
        if (kind == Kind.FD || kind == Kind.BOND) DateField("Maturity date", end) { end = it }
        if (kind == Kind.FD) {
          FieldLabel("Interest paid")
          ChipRail(listOf(0, 12, 4, 1), { it == perYear }, { mapOf(0 to "At maturity", 12 to "Monthly", 4 to "Quarterly", 1 to "Yearly")[it]!! }, { perYear = it })
        }
        if (kind == Kind.BOND) {
          FieldLabel("Coupon paid")
          ChipRail(listOf(12, 4, 2, 1), { it == perYear }, { mapOf(12 to "Monthly", 4 to "Quarterly", 2 to "Half-yearly", 1 to "Yearly")[it]!! }, { perYear = it })
        }
        Spacer(Modifier.height(Space.md))
        Row(Modifier.padding(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.md), verticalAlignment = Alignment.CenterVertically) {
          if (existing != null) Text("Delete", style = NiviType.bodyStrong, color = c.danger, modifier = Modifier.pressable({
            scope.safeLaunch(toast) {
              val payouts = store.deleteHolding(existing)
              toast.show("Deleted ${existing.name}", "Undo" to { store.restoreHolding(existing, payouts); NiviApplication.instance.container.finance.syncInBackground() }, feel = Feel.WARNING)
              NiviApplication.instance.container.finance.syncInBackground()
              onClose()
            }
          }).padding(Space.md))
          PrimaryButton(problem ?: "Save", enabled = problem == null && !busy, loading = busy, modifier = Modifier.weight(1f), onClick = {
            if (busy) return@PrimaryButton
            busy = true
            scope.safeLaunch(toast, finally = { busy = false }) {
              val now = Clock.System.now()
              val base = existing ?: HoldingEntity(newId, UUID.randomUUID(), kind.server, "", createdAt = now, updatedAt = now)
              store.saveHolding(base.copy(type = kind.server, name = name.trim(), institution = place.trim().ifEmpty { null }, terms = terms().toString()))
              NiviApplication.instance.container.finance.syncInBackground()
              toast.show("Saved ${name.trim()}", feel = Feel.SUCCESS)
              onClose()
            }
          })
        }
      }
      // The app's own message line sits under this sheet's window, so errors while the sheet is open show here.
      ToastHost(toast, Modifier.align(Alignment.TopCenter))
    }
  }
}

/**
 * One holding on its own page. Its row on Money grows into the card at the top. Payouts are marked here,
 * the form to change the terms opens from the pinned button.
 */
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun HoldingPage(
  h: HoldingEntity, shared: androidx.compose.animation.SharedTransitionScope, scope: androidx.compose.animation.AnimatedVisibilityScope,
  toast: ToastState, contentPadding: androidx.compose.foundation.layout.PaddingValues, onEdit: (HoldingEntity) -> Unit, onClose: () -> Unit,
) {
  val c = nivi
  val today = LocalDate.now()
  val nav = NiviApplication.instance.container.nav
  val funds by nav.funds.collectAsState()
  val k = Kind.of(h.type) ?: return
  val t = termsOf(h)
  val v = Holdings.view(k, t, today, navOf(t, funds))
  var editPlan by rememberSaveable { mutableStateOf(false) }
  if (editPlan) PayoutPlanSheet(h, k, toast) { editPlan = false }
  androidx.activity.compose.BackHandler(enabled = com.nivi.app.ui.components.LocalTabActive.current, onBack = onClose)
  Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding())) {
    Row(Modifier.fillMaxWidth().padding(end = Space.lg), verticalAlignment = Alignment.CenterVertically) {
      IconButton(Lucide.ArrowLeft, "Back to Money", onClose)
      Text("Investments", style = NiviType.headline, color = c.text1, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
      Column(Modifier.padding(horizontal = Space.lg, vertical = Space.md).cardMorph(h.id, shared, scope).clip(RoundedCornerShape(Radius.card))
        .background(c.surface).padding(Space.xl).fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          com.nivi.app.ui.components.RoundIcon(k.icon())
          Column(Modifier.weight(1f).padding(start = Space.md)) {
            Text(h.name, style = NiviType.bodyStrong, color = c.text1)
            Text(listOfNotNull(k.label, h.institution).joinToString(", "), style = NiviType.caption, color = c.text2)
          }
        }
        com.nivi.app.ui.components.RollingMoney(v.value, NiviType.hero, Modifier.padding(top = Space.xl), whole = false)
        Text("${money(v.invested)} put in, ${if (k == Kind.MF) "worth today" else "worth at maturity"}", style = NiviType.caption, color = c.text2)
        val next = v.next?.let { "Next ${money(it.interestPaise + it.principalPaise)} on ${it.date.format(dayFmt)}" }
          ?: v.nextSip?.let { "Next SIP on ${it.format(dayFmt)}" }
        if (next != null) Text(next, style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.padding(top = Space.lg))
        v.gain?.let { Text(gainText(it, v.yearlyReturn), style = NiviType.caption, color = c.text2) }
      }
      if (k == Kind.MF && v.steps.size >= 2 && v.gain != null) FundGrowth(v.steps, v.value, today, Modifier.padding(horizontal = Space.lg, vertical = Space.sm))
      Payouts(h, k, v, toast)
      if (k != Kind.MF) com.nivi.app.ui.components.LinkText(
        if (Holdings.readPlan(t) != null) "Edit your payout list" else "Edit payouts", { editPlan = true },
        Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
      )
    }
    PrimaryButton("Edit investment", { onEdit(h) }, Modifier.padding(horizontal = Space.lg, vertical = Space.md))
  }
}

/** The payout dates of a saved holding. Tap one when the money arrives, tap again to undo. */
@Composable
private fun Payouts(existing: HoldingEntity, kind: Kind, view: Holdings.View, toast: ToastState) {
  val c = nivi
  val store = NiviApplication.instance.container.money
  val scope = rememberCoroutineScope()
  val today = LocalDate.now()
  var marking by remember { mutableStateOf(false) }
  val txns by remember { store.holdingTxns() }.collectAsState(emptyList())
  val mine = txns.filter { it.holdingId == existing.id && it.type in PAYOUT_TYPES }
  val received = mine.mapNotNull { e -> runCatching { Holdings.Received(e.id, LocalDate.parse(e.occurredOn), e.amount) }.getOrNull() }
  // Last month onward, so a payout that just arrived can still be marked. Older rows only add up in the total.
  val shown = Holdings.rows(view.schedule, received).filter { !it.date.isBefore(today.minusMonths(1)) }
  val got = received.sumOf { it.amountPaise }
  if (shown.isEmpty() && got <= 0) return
  FieldLabel("Payouts")
  RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = Space.lg, vertical = Space.md)) {
    if (got > 0) Text("Received so far ${money(got)}", style = NiviType.caption, color = c.text2, modifier = Modifier.padding(bottom = Space.xs))
    shown.take(12).forEach { r ->
      val entity = r.received?.let { rc -> mine.firstOrNull { it.id == rc.id } }
      val canMark = entity == null && !r.date.isAfter(today.plusDays(7))
      val tap: (() -> Unit)? = when {
        marking -> null
        entity != null -> { -> marking = true; scope.safeLaunch(toast, finally = { marking = false }) {
          store.unmarkReceived(entity)
          NiviApplication.instance.container.finance.syncInBackground()
          toast.show("Marked as not received", "Undo" to { store.markReceived(entity); NiviApplication.instance.container.finance.syncInBackground() })
        } }
        canMark -> { -> marking = true; scope.safeLaunch(toast, finally = { marking = false }) {
          val now = Clock.System.now()
          // The last payout carries the principal back. principal_return keeps it from counting as income.
          val principal = view.schedule.firstOrNull { it.date == r.date }?.principalPaise ?: 0
          val type = if (principal > 0) "principal_return" else if (kind == Kind.BOND) "coupon" else "interest_payout"
          val t = HoldingTxnEntity(UUID.randomUUID(), existing.bookId, existing.id, type, r.date.toString(), r.amountPaise, createdAt = now, updatedAt = now)
          store.markReceived(t)
          NiviApplication.instance.container.finance.syncInBackground()
          toast.show("Marked ${money(r.amountPaise)} as received", "Undo" to { store.unmarkReceived(t); NiviApplication.instance.container.finance.syncInBackground() })
        } }
        else -> null
      }
      Row(Modifier.fillMaxWidth().pressable(tap).padding(vertical = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
          Text(r.date.format(dayFmt), style = NiviType.body, color = c.text1)
          if (entity != null) Text("Received", style = NiviType.caption, color = c.text2)
          else if (canMark) Text("Tap when it arrives", style = NiviType.caption, color = c.text3)
        }
        if (entity != null) Icon(Lucide.Check, contentDescription = null, tint = c.text1, modifier = Modifier.padding(end = Space.sm).size(16.dp))
        Text(money(r.amountPaise), style = NiviType.bodyStrong, color = c.text1)
      }
    }
    if (shown.size > 12) Text("and ${shown.size - 12} more", style = NiviType.caption, color = c.text3)
  }
}

/** A tap opens a calendar. Dates are ISO text, the same as the terms store them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(label: String, iso: String, required: Boolean = true, onPick: (String) -> Unit) {
  val c = nivi
  var open by remember { mutableStateOf(false) }
  FieldLabel(label, required = required)
  Text(
    iso.takeIf { it.isNotEmpty() }?.let { LocalDate.parse(it).format(dayFmt) } ?: "Pick a date",
    style = NiviType.bodyStrong, color = if (iso.isEmpty()) c.text3 else c.text1,
    modifier = Modifier.padding(horizontal = Space.lg).fillMaxWidth().pressable({ open = true }).padding(vertical = Space.md),
  )
  if (open) {
    val state = rememberDatePickerState(initialSelectedDateMillis = iso.takeIf { it.isNotEmpty() }?.let {
      LocalDate.parse(it).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    })
    DatePickerDialog(
      onDismissRequest = { open = false },
      confirmButton = { TextButton({
        state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
        open = false
      }) { Text("Done") } },
      dismissButton = { TextButton({ open = false }) { Text("Cancel") } },
    ) { DatePicker(state) }
  }
}

/**
 * Reads a CAS PDF the owner picked and updates fund units. Only the detailed CAS from CAMS or KFintech works.
 * The password stays in memory, never saved, and the PDF is never copied or sent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CasImportSheet(uri: android.net.Uri, holdings: List<HoldingEntity>, toast: ToastState, onClose: () -> Unit) {
  val c = nivi
  val app = NiviApplication.instance.container
  val store = app.money
  val context = androidx.compose.ui.platform.LocalContext.current
  val scope = rememberCoroutineScope()
  var password by remember { mutableStateOf("") }
  var problem by remember { mutableStateOf<String?>(null) }
  var busy by remember { mutableStateOf(false) }
  var stage by remember { mutableStateOf("Reading your statement") }
  var found by remember { mutableStateOf<Pair<LocalDate, List<com.nivi.app.finance.Cas.Match>>?>(null) }
  val funds = holdings.filter { Kind.of(it.type) == Kind.MF }
  val byId = funds.associateBy { it.id }
  // A statement older than the units already saved must not roll them back.
  fun newer(m: com.nivi.app.finance.Cas.Match, asOf: LocalDate) = m.holdingId?.let { byId[it] }?.let(::termsOf)
    ?.get("units_on")?.jsonPrimitive?.content?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.isAfter(asOf) == true
  fun status(m: com.nivi.app.finance.Cas.Match, asOf: LocalDate) = when {
    m.code == null -> "Not in the AMFI fund list, skipped"
    m.holdingId == null -> "Adds a new fund"
    newer(m, asOf) -> "Your saved units are newer, kept"
    else -> "Updates your holding"
  }

  fun read() {
    if (busy) return
    busy = true; problem = null; stage = "Reading your statement"
    scope.launch {
      try {
        // Read the PDF first, so a wrong password shows at once instead of after the fund list download.
        val s = com.nivi.app.finance.Cas.parse(com.nivi.app.data.CasReader.text(context, uri, password))
        if (s.funds.isNotEmpty()) { stage = "Getting fund prices"; app.nav.refresh() }
        val navFunds = app.nav.funds.value
        problem = when {
          s.funds.isEmpty() -> "No funds found. Ask CAMS or KFintech for the Detailed statement, not the Summary."
          navFunds.isEmpty() -> "Connect to the internet once, so Nivi can match your funds."
          else -> { found = (s.asOf ?: LocalDate.now()) to com.nivi.app.finance.Cas.match(s, navFunds.values, funds.map { it.id to termsOf(it) }); null }
        }
      } catch (e: com.nivi.app.data.CasReader.WrongPassword) { problem = "Wrong password. Try again."
      } catch (e: kotlinx.coroutines.CancellationException) { throw e
      } catch (e: Exception) { problem = "Could not read this file. Pick the CAS PDF from your email."
      } finally { busy = false }
    }
  }

  fun save(asOf: LocalDate, matches: List<com.nivi.app.finance.Cas.Match>) {
    if (busy) return
    busy = true
    scope.safeLaunch(toast, finally = { busy = false }) {
      val now = Clock.System.now()
      val old = mutableListOf<HoldingEntity>(); val added = mutableListOf<HoldingEntity>()
      matches.filter { it.code != null && !newer(it, asOf) }.forEach { m ->
        val h = m.holdingId?.let { byId[it] }
        if (h != null) {
          old += h
          store.saveHolding(h.copy(terms = com.nivi.app.finance.Cas.terms(termsOf(h), m, asOf, false).toString()))
        } else {
          val n = HoldingEntity(UUID.randomUUID(), UUID.randomUUID(), Kind.MF.server, m.name, createdAt = now, updatedAt = now,
            terms = com.nivi.app.finance.Cas.terms(JsonObject(mapOf("version" to kotlinx.serialization.json.JsonPrimitive(1))), m, asOf, true).toString())
          store.saveHolding(n); added += n
        }
      }
      app.finance.syncInBackground()
      fun n(k: Int) = if (k == 1) "1 fund" else "$k funds"
      val said = listOfNotNull(old.size.takeIf { it > 0 }?.let { "Updated ${n(it)}" }, added.size.takeIf { it > 0 }?.let { "Added ${n(it)}" }).joinToString(", ")
      toast.show(said, "Undo" to {
        old.forEach { store.saveHolding(it) }
        added.forEach { store.deleteHolding(it) }
        app.finance.syncInBackground()
      })
      onClose()
    }
  }

  com.nivi.app.ui.components.NiviSheet(onClose, rememberModalBottomSheetState(skipPartiallyExpanded = true)) { top, scroll ->
    Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(scroll).padding(top = top).padding(horizontal = Space.lg).padding(bottom = Space.lg)) {
      Text("Import from CAS", style = NiviType.sheetTitle, color = c.text1)
      val f = found
      if (f == null) {
        Text("Type the password you set when you asked CAMS or KFintech for the statement. It is not saved.",
          style = NiviType.caption, color = c.text2, modifier = Modifier.padding(top = Space.xs, bottom = Space.md))
        InputBox(password, { password = it; problem = null }, "Statement password", password = true)
        problem?.let { Text(it, style = NiviType.caption, color = c.danger, modifier = Modifier.padding(top = Space.sm)) }
        Spacer(Modifier.height(Space.md))
        PrimaryButton(if (busy) "Reading" else "Read statement", { read() }, Modifier.fillMaxWidth(), enabled = password.isNotEmpty() && !busy, loading = busy)
        if (busy) StoryLoader(stage, Modifier.padding(top = Space.lg))
      } else {
        val (asOf, matches) = f
        Text("Units on ${asOf.format(dayFmt)}", style = NiviType.caption, color = c.text2, modifier = Modifier.padding(top = Space.xs, bottom = Space.sm))
        matches.forEach { m ->
          val st = status(m, asOf)
          Column(Modifier.fillMaxWidth().padding(vertical = Space.sm)) {
            Text(m.name, style = NiviType.body, color = c.text1)
            Text("${m.fund.units.stripTrailingZeros().toPlainString()} units, cost ${money(m.fund.costPaise)}", style = NiviType.caption, color = c.text2)
            Text(st, style = NiviType.caption, color = if (st.startsWith("Updates") || st.startsWith("Adds")) c.brand else c.text3)
          }
        }
        val useful = matches.count { it.code != null && !newer(it, asOf) }
        Spacer(Modifier.height(Space.md))
        PrimaryButton(if (useful == 0) "Nothing to import" else "Save $useful " + if (useful == 1) "fund" else "funds",
          { save(asOf, matches) }, Modifier.fillMaxWidth(), enabled = useful > 0 && !busy, loading = busy)
      }
    }
  }
}


/** One payout row while it is being edited. Amounts are typed text, interest empty means auto. */
private data class PlanDraft(val date: String, val principal: String, val interest: String)

/**
 * The owner's own payout list for a bond, FD or RD that does not pay the textbook way.
 * It starts from the calculated list. Saving the calculated list unchanged stores nothing, so Reset is a plain way back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PayoutPlanSheet(h: HoldingEntity, kind: Kind, toast: ToastState, onClose: () -> Unit) {
  val c = nivi
  val store = NiviApplication.instance.container.money
  val scope = rememberCoroutineScope()
  val today = LocalDate.now()
  val t = termsOf(h)
  val calc = Holdings.view(kind, JsonObject(t - "payouts"), today).schedule
  fun draftsOf(rows: List<Holdings.PlanRow>) = rows.map { PlanDraft(it.date.toString(), rupeeText(it.principalPaise), it.interestPaise?.let { p -> BigDecimal.valueOf(p, 2).stripTrailingZeros().toPlainString() } ?: "") }
  // Saved as text, so a rotation keeps the edits.
  val saver = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<PlanDraft>, String>(
    save = { l -> l.flatMap { listOf(it.date, it.principal, it.interest) } },
    restore = { f -> androidx.compose.runtime.mutableStateListOf(*f.chunked(3).map { PlanDraft(it[0], it[1], it[2]) }.toTypedArray()) },
  )
  val start = remember { draftsOf(Holdings.readPlan(t) ?: Holdings.startPlan(calc)) }
  val rows = rememberSaveable(saver = saver) { androidx.compose.runtime.mutableStateListOf(*start.toTypedArray()) }
  var busy by remember { mutableStateOf(false) }
  val plan = rows.map { Holdings.PlanRow(LocalDate.parse(it.date), toPaise(it.principal), it.interest.takeIf(String::isNotEmpty)?.let(::toPaise)) }
  val worked = Holdings.planned(plan, calc.firstOrNull()?.interestPaise ?: 0, calc.sumOf { it.principalPaise })
  val problem = Holdings.planProblem(plan)
  val dirty by rememberUpdatedState(rows.toList() != start)
  var askDiscard by remember { mutableStateOf(false) }
  val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { v ->
    if (v == SheetValue.Hidden && dirty) { askDiscard = true; false } else true
  })
  if (askDiscard) AlertDialog(
    onDismissRequest = { askDiscard = false; scope.launch { sheet.show() } }, containerColor = c.surface,
    title = { Text("Discard changes?", style = NiviType.title, color = c.text1) },
    text = { Text("Your edits will be lost.", style = NiviType.body, color = c.text2) },
    confirmButton = { TextButton({ askDiscard = false; onClose() }) { Text("Discard", color = c.danger) } },
    dismissButton = { TextButton({ askDiscard = false; scope.launch { sheet.show() } }) { Text("Keep editing", color = c.brand) } },
  )
  com.nivi.app.ui.components.NiviSheet({ if (dirty) askDiscard = true else onClose() }, sheet) { top, scroll ->
    Box(Modifier.fillMaxWidth()) {
      Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(scroll).padding(top = top).padding(bottom = Space.lg)) {
        Text("Payouts of ${h.name}", style = NiviType.sheetTitle, color = c.text1, modifier = Modifier.padding(horizontal = Space.lg))
        Text("Set each date and amount the way your bond or deposit really pays. Leave interest empty and it is worked out from the principal still owed.",
          style = NiviType.caption, color = c.text2, modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.xs))
        // Sorted by date on screen too, so the auto interest reads top to bottom.
        // The worked list is sorted the same stable way, so place n here is place n there, even for two rows on one day.
        rows.withIndex().sortedBy { it.value.date }.forEachIndexed { n, (i, r) ->
          val auto = worked.getOrNull(n)?.interestPaise ?: 0
          Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { DateField("Payout ${n + 1}", r.date, required = false) { rows[i] = r.copy(date = it) } }
            IconButton(Lucide.X, "Remove payout ${n + 1}", { rows.removeAt(i) }, tint = c.text2)
          }
          Row(Modifier.padding(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            InputBox(r.interest, { rows[i] = r.copy(interest = cleanAmount(it, r.interest)) }, "Interest, auto ${money(auto)}", Modifier.weight(1f), number = true)
            InputBox(r.principal, { rows[i] = r.copy(principal = cleanAmount(it, r.principal)) }, "Principal back", Modifier.weight(1f), number = true)
          }
        }
        Row(Modifier.padding(horizontal = Space.lg, vertical = Space.sm), horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
          com.nivi.app.ui.components.LinkText("Add a payout", {
            // A month after the last one, the usual gap. The owner changes it in the calendar.
            val last = rows.maxOfOrNull { it.date }?.let(LocalDate::parse) ?: today
            rows.add(PlanDraft(last.plusMonths(1).toString(), "", ""))
          }, adds = true)
          if (calc.isNotEmpty()) com.nivi.app.ui.components.LinkText("Reset to calculated", { rows.clear(); rows.addAll(draftsOf(Holdings.startPlan(calc))) })
        }
        val total = worked.sumOf { it.interestPaise + it.principalPaise }
        if (problem == null) Text("In all ${money(total)} over ${worked.size} ${if (worked.size == 1) "payout" else "payouts"}",
          style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.sm))
        PrimaryButton(problem ?: "Save payouts", enabled = problem == null && !busy, loading = busy,
          modifier = Modifier.padding(horizontal = Space.lg).fillMaxWidth(), onClick = {
            if (busy) return@PrimaryButton
            busy = true
            scope.safeLaunch(toast, finally = { busy = false }) {
              // The calculated list saved unchanged is no list of its own, so later term edits still flow through.
              val own = plan.sortedBy { it.date } != Holdings.startPlan(calc)
              val terms = if (own) JsonObject(t + ("payouts" to Holdings.planJson(plan))) else JsonObject(t - "payouts")
              store.saveHolding(h.copy(terms = terms.toString()))
              NiviApplication.instance.container.finance.syncInBackground()
              toast.show(if (own) "Saved your payouts" else "Using the calculated payouts", "Undo" to {
                store.saveHolding(h); NiviApplication.instance.container.finance.syncInBackground()
              }, feel = Feel.SUCCESS)
              onClose()
            }
          })
      }
      ToastHost(toast, Modifier.align(Alignment.TopCenter))
    }
  }
}
