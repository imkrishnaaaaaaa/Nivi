package com.nivi.app.ui.screens

import com.nivi.app.ui.components.Feel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.finance.Cards
import com.nivi.app.finance.Cards.Benefits
import com.nivi.app.ui.components.ChipRail
import com.nivi.app.ui.components.FieldLabel
import com.nivi.app.ui.components.InputBox
import com.nivi.app.ui.components.PrimaryButton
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
import java.math.BigDecimal
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val NETWORKS = listOf("rupay" to "RuPay", "visa" to "Visa", "mastercard" to "Mastercard", "amex" to "Amex", "diners" to "Diners")
fun networkName(server: String) = NETWORKS.firstOrNull { it.first == server }?.second
/** 500 basis points shows as 5%, 150 as 1.5%. */
fun pct(bps: Int): String = BigDecimal.valueOf(bps.toLong(), 2).stripTrailingZeros().toPlainString() + "%"
// Percent and rupee boxes both keep 2 decimals, so toPaise turns "5" into 500 basis points as well as 500 paise.
private fun twoPlaces(v: Long) = if (v <= 0) "" else BigDecimal.valueOf(v, 2).stripTrailingZeros().toPlainString()
private val dayFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

/** The benefit lines under one credit card in Money. Only what the owner filled in shows. */
@Composable
fun CardBenefitLines(card: AccountEntity, b: Benefits, yearSpend: Long, today: LocalDate, toast: ToastState, onEdit: () -> Unit) {
  val c = nivi
  val store = NiviApplication.instance.container.money
  val scope = rememberCoroutineScope()
  val lines = buildList {
    val rates = b.rewards.filter { it.what.isNotBlank() }.joinToString(", ") { "${pct(it.bps)} on ${it.what.trim()}" }
    val base = b.baseBps.takeIf { it > 0 }?.let { "${pct(it)} on ${if (rates.isEmpty()) "everything" else "the rest"}" }
    listOfNotNull(networkName(b.network), rates.ifEmpty { null }, base).takeIf { it.isNotEmpty() }?.let { add(it.joinToString(", ")) }
    if (b.points > 0) add("%,d points".format(Locale.ENGLISH, b.points) + (if (b.pointPaise > 0) ", worth ${money(b.points * b.pointPaise)}" else ""))
    Cards.waiver(b, yearSpend, today)?.let { w ->
      add(if (w.left == 0L) "Fee of ${money(b.fee, whole = true)} waived this card year"
        else "Spend ${money(w.left, whole = true)} more by ${w.by.format(dayFmt)} to skip the ${money(b.fee, whole = true)} fee")
    }
    Cards.nextMilestone(b, yearSpend)?.let { (m, left) -> add("${money(left, whole = true)} more this card year for ${m.reward}") }
  }
  lines.forEach { Text(it, style = NiviType.caption, color = c.text2, modifier = Modifier.padding(top = Space.xs)) }
  if (b.loungePerQuarter > 0) {
    val used = Cards.loungeUsed(b, today)
    val full = used >= b.loungePerQuarter
    Text(
      "Lounge: $used of ${b.loungePerQuarter} used this quarter" + if (full) "" else ". Tap after a visit.",
      style = NiviType.caption, color = if (full) c.text3 else c.brand,
      modifier = Modifier.fillMaxWidth().pressable(if (full) null else { -> scope.safeLaunch(toast) {
        store.setSetting(Cards.key(card.id), Cards.write(b.copy(loungeUsed = used + 1, loungeQuarter = Cards.quarter(today))))
        NiviApplication.instance.container.finance.syncInBackground()
        toast.show("Lounge visit added", "Undo" to {
          store.setSetting(Cards.key(card.id), Cards.write(b)); NiviApplication.instance.container.finance.syncInBackground()
        })
      } }).padding(vertical = Space.xs),
    )
  }
  com.nivi.app.ui.components.LinkText(if (lines.isEmpty() && b.loungePerQuarter == 0) "Add rewards, fee and lounge details" else "Edit benefits", onEdit)
}

/** Edit one card's benefits. The owner types them from the bank's page. Saved as one settings row, so it syncs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardBenefitsSheet(card: AccountEntity, start: Benefits, toast: ToastState, onClose: () -> Unit) {
  val c = nivi
  val store = NiviApplication.instance.container.money
  val scope = rememberCoroutineScope()
  var network by rememberSaveable { mutableStateOf(start.network) }
  var base by rememberSaveable { mutableStateOf(twoPlaces(start.baseBps.toLong())) }
  var points by rememberSaveable { mutableStateOf(start.points.takeIf { it > 0 }?.toString() ?: "") }
  var pointValue by rememberSaveable { mutableStateOf(twoPlaces(start.pointPaise)) }
  var fee by rememberSaveable { mutableStateOf(twoPlaces(start.fee)) }
  var waiver by rememberSaveable { mutableStateOf(twoPlaces(start.waiverSpend)) }
  var renewal by rememberSaveable { mutableStateOf(start.renewalMonth) }
  var lounge by rememberSaveable { mutableStateOf(start.loungePerQuarter.takeIf { it > 0 }?.toString() ?: "") }
  val today = LocalDate.now()
  val usedAtOpen = Cards.loungeUsed(start, today)
  // Lets the owner fix a wrong "Tap after a visit" once its Undo has gone.
  var used by rememberSaveable { mutableStateOf(usedAtOpen.takeIf { it > 0 }?.toString() ?: "") }
  // Lists keep plain remember: a rotation loses them, the same known gap as the other sheets' Discard check.
  var rewards by remember { mutableStateOf(start.rewards.map { it.what to twoPlaces(it.bps.toLong()) }.ifEmpty { listOf("" to "") }) }
  var milestones by remember { mutableStateOf(start.milestones.map { twoPlaces(it.spend) to it.reward }.ifEmpty { listOf("" to "") }) }
  var busy by remember { mutableStateOf(false) }

  // Empty rows are left out, so a half filled row never saves as a 0% reward.
  fun built() = start.copy(
    network = network, baseBps = toPaise(base).toInt(),
    rewards = rewards.filter { it.first.isNotBlank() && toPaise(it.second) > 0 }.map { Cards.Reward(it.first.trim(), toPaise(it.second).toInt()) },
    points = points.toLongOrNull() ?: 0, pointPaise = toPaise(pointValue), fee = toPaise(fee), waiverSpend = toPaise(waiver),
    renewalMonth = renewal, loungePerQuarter = lounge.toIntOrNull() ?: 0,
    loungeUsed = if ((used.toIntOrNull() ?: 0) == usedAtOpen) start.loungeUsed else used.toIntOrNull() ?: 0,
    loungeQuarter = if ((used.toIntOrNull() ?: 0) == usedAtOpen) start.loungeQuarter else Cards.quarter(today),
    milestones = milestones.filter { toPaise(it.first) > 0 && it.second.isNotBlank() }.map { Cards.Milestone(toPaise(it.first), it.second.trim()) },
  )
  val dirty by rememberUpdatedState(built() != start)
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

  ModalBottomSheet({ if (dirty) askDiscard = true else onClose() }, sheetState = sheet, containerColor = c.surface,
    shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet)) {
    Box(Modifier.fillMaxWidth()) {
      Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(bottom = Space.lg)) {
        Text("${card.name} benefits", style = NiviType.title, color = c.text1, modifier = Modifier.padding(horizontal = Space.lg))
        Text("Copy them from your bank's card page. Banks change offers often, so check once in a while.",
          style = NiviType.caption, color = c.text2, modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.xs))
        FieldLabel("Network")
        // Only RuPay credit cards can pay a UPI QR, so QR pay reads this later.
        ChipRail(NETWORKS, { it.first == network }, { it.second }, { network = if (network == it.first) "" else it.first })
        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
          FieldLabel("Shop and % back", edge = 0.dp)
          rewards.forEachIndexed { i, (what, rate) ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
              InputBox(what, { v -> rewards = rewards.toMutableList().also { it[i] = v.take(40) to rate } }, "Shop or category, like Swiggy", Modifier.weight(2f))
              InputBox(rate, { v -> rewards = rewards.toMutableList().also { it[i] = what to cleanAmount(v, rate) } }, "% back", Modifier.weight(1f), number = true)
            }
          }
          com.nivi.app.ui.components.LinkText("Add another shop", { rewards = rewards + ("" to "") }, adds = true)
          FieldLabel("% back on everything else", edge = 0.dp)
          InputBox(base, { base = cleanAmount(it, base) }, "Like 1", number = true)
          FieldLabel("Points now and ₹ per point", edge = 0.dp)
          Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            InputBox(points, { points = it.filter(Char::isDigit).take(9) }, "Points now", Modifier.weight(1f), number = true)
            InputBox(pointValue, { pointValue = cleanAmount(it, pointValue) }, "₹ per point", Modifier.weight(1f), number = true)
          }
          FieldLabel("Yearly fee and spend to skip it", edge = 0.dp)
          Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            InputBox(fee, { fee = cleanAmount(it, fee) }, "Fee in ₹", Modifier.weight(1f), number = true)
            InputBox(waiver, { waiver = cleanAmount(it, waiver) }, "Spend to skip it", Modifier.weight(1f), number = true)
          }
        }
        FieldLabel("Card year starts in")
        ChipRail((1..12).toList(), { it == renewal }, { Month.of(it).getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }, { renewal = it })
        Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
          FieldLabel("Free lounge visits each quarter, and used so far", edge = 0.dp)
          Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            InputBox(lounge, { lounge = it.filter(Char::isDigit).take(2) }, "Free visits", Modifier.weight(1f), number = true)
            InputBox(used, { used = it.filter(Char::isDigit).take(2) }, "Used", Modifier.weight(1f), number = true)
          }
          FieldLabel("Spend ₹ and what you get", edge = 0.dp)
          milestones.forEachIndexed { i, (spend, reward) ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
              InputBox(spend, { v -> milestones = milestones.toMutableList().also { it[i] = cleanAmount(v, spend) to reward } }, "Spend ₹", Modifier.weight(1f), number = true)
              InputBox(reward, { v -> milestones = milestones.toMutableList().also { it[i] = spend to v.take(40) } }, "You get, like a voucher", Modifier.weight(2f))
            }
          }
          com.nivi.app.ui.components.LinkText("Add another milestone", { milestones = milestones + ("" to "") }, adds = true)
        }
        Spacer(Modifier.height(Space.md))
        PrimaryButton("Save", enabled = !busy, loading = busy, modifier = Modifier.padding(horizontal = Space.lg).fillMaxWidth(), onClick = {
          if (busy) return@PrimaryButton
          busy = true
          scope.safeLaunch(toast, finally = { busy = false }) {
            store.setSetting(Cards.key(card.id), Cards.write(built()))
            NiviApplication.instance.container.finance.syncInBackground()
            toast.show("Saved ${card.name} benefits", feel = Feel.SUCCESS)
            onClose()
          }
        })
      }
      ToastHost(toast, Modifier.align(Alignment.TopCenter))
    }
  }
}
