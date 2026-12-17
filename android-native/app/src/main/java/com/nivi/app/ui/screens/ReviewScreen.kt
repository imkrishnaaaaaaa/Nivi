package com.nivi.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nivi.app.NiviApplication
import com.nivi.app.automation.sms.Direction
import com.nivi.app.capture.Draft
import com.nivi.app.capture.Drafts
import com.nivi.app.capture.PaymentApps
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.domain.model.SyncStatus
import com.nivi.app.domain.model.TransactionType
import com.nivi.app.ui.components.BackBar
import com.nivi.app.ui.components.CategoryBadge
import com.nivi.app.ui.components.Chip
import com.nivi.app.ui.components.EmptyNote
import com.nivi.app.ui.components.Feel
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.RCard
import com.nivi.app.ui.components.SecondaryButton
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.money
import com.nivi.app.ui.components.safeLaunch
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import java.util.UUID

/** How a draft will be saved. Money in has two kinds, so the person picks one each time. */
enum class DraftKind(val label: String) { EXPENSE("Expense"), INCOME("Income"), PAID_BACK("Paid back"), MOVE("Move") }

/** Payments caught from bank SMS and payment app alerts, waiting for a tap before they count. */
@Composable
fun ReviewScreen(data: BookData, toast: ToastState, onEdit: (ExpenseEntity, Draft) -> Unit, onBack: () -> Unit) {
  val c = nivi
  val captures = NiviApplication.instance.container.captures
  val flow = remember { captures.pending() }
  val pending by flow.collectAsStateWithLifecycle(emptyList())
  var learned by remember { mutableStateOf(emptyMap<String, com.nivi.app.data.local.entity.MerchantRuleEntity>()) }
  var appAccounts by remember { mutableStateOf(emptyMap<String, UUID>()) }
  // Read again whenever the list changes, because a confirm just taught a new rule.
  LaunchedEffect(pending) { learned = captures.learned(); appAccounts = captures.appAccounts() }
  // Readable drafts first, newest first. The ones Nivi could not read wait at the end.
  val drafts = remember(pending) { pending.map(Drafts::of).sortedWith(compareBy<Draft> { !Drafts.readable(it) }.thenByDescending { it.at }) }

  LazyColumn(Modifier.fillMaxSize().background(c.bg).statusBarsPadding(), contentPadding = PaddingValues(bottom = Space.xxl)) {
    item {
      BackBar("Payments to check", onBack)
      Text("Caught from bank SMS and payment app alerts. Nothing counts until you confirm it.",
        style = NiviType.caption, color = c.text2, modifier = Modifier.padding(horizontal = Space.lg).padding(bottom = Space.md))
    }
    if (drafts.isEmpty()) item { EmptyNote("All checked", "New payments show up here a few seconds after they happen.") }
    items(drafts, key = { it.id }) { d ->
      val acct = Drafts.account(d.last4, data.accounts, d.sender?.let(appAccounts::get))
      DraftCard(d, data, acct, learned, Modifier.animateItem().padding(horizontal = Space.lg, vertical = Space.sm), toast, onEdit)
    }
  }
}

@Composable
private fun DraftCard(
  d: Draft, data: BookData, acct: UUID?, learned: Map<String, com.nivi.app.data.local.entity.MerchantRuleEntity>,
  modifier: Modifier, toast: ToastState, onEdit: (ExpenseEntity, Draft) -> Unit,
) {
  val c = nivi
  val captures = NiviApplication.instance.container.captures
  val scope = rememberCoroutineScope()
  val readable = Drafts.readable(d)
  // Money out starts as an expense. Money in waits for the person to say income or paid back.
  var kind by rememberSaveable(d.id) { mutableStateOf(if (d.direction == Direction.DEBIT) DraftKind.EXPENSE else null) }
  val rule = d.party?.let { learned[Drafts.merchantKey(it)] }
  val ruleType = when (kind) { DraftKind.EXPENSE -> "expense"; DraftKind.INCOME -> "income"; else -> null }
  val cat = rule?.categoryId?.takeIf { rule.type == ruleType && data.category(it) != null }
  val copy = remember(d, acct, data.expenses) { Drafts.alreadyLogged(d, acct, data.expenses) }
  var busy by remember { mutableStateOf(false) }

  fun asEntity(): ExpenseEntity {
    val at = Instant.fromEpochMilliseconds(d.at)
    val type = when (kind) { DraftKind.INCOME, DraftKind.PAID_BACK -> TransactionType.INCOME; DraftKind.MOVE -> TransactionType.TRANSFER; else -> TransactionType.EXPENSE }
    val book = NiviApplication.instance.container.sessionStore.session.value?.bookId?.let(UUID::fromString) ?: UUID.randomUUID()
    // No category yet is a made-up id that matches nothing, so the sheet asks for one.
    return ExpenseEntity(UUID.randomUUID(), book, d.amount ?: 0, type, cat ?: UUID(0, 0), null, null, acct, d.party.orEmpty(),
      if (kind == DraftKind.PAID_BACK) listOf(com.nivi.app.capture.Captures.PAID_BACK_TAG) else emptyList(), at, Clock.System.now(), Clock.System.now(), null, SyncStatus.LOCAL)
  }

  fun skip() = scope.safeLaunch(toast) {
    captures.skip(d.id)
    toast.show("Skipped", "Undo" to { captures.unskip(d.id) })
  }

  RCard(modifier.fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      CategoryBadge(data.category(cat)?.name ?: d.party)
      Column(Modifier.weight(1f).padding(horizontal = Space.md)) {
        Text(if (readable) d.party ?: "Unknown" else "Can't read this yet", style = NiviType.bodyStrong, color = c.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(listOf(from(d), whenLabel(d.at)).joinToString(", "), style = NiviType.caption, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      if (d.amount != null) Text((if (d.direction == Direction.CREDIT) "+" else "") + money(d.amount), style = NiviType.money, color = if (d.direction == Direction.CREDIT) c.brand else c.text1)
    }
    if (!readable) {
      // Shown here only. The text never leaves the phone.
      Text(d.raw, style = NiviType.caption, color = c.text2, maxLines = 6, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Space.md))
      Row(Modifier.padding(top = Space.md), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        SecondaryButton("Skip", { skip() }, Modifier.weight(1f))
        PrimaryButton("Add by hand", { onEdit(asEntity(), d) }, Modifier.weight(1f))
      }
      return@RCard
    }
    val kinds = if (d.direction == Direction.DEBIT) listOf(DraftKind.EXPENSE, DraftKind.MOVE) else listOf(DraftKind.INCOME, DraftKind.PAID_BACK, DraftKind.MOVE)
    Row(Modifier.padding(top = Space.md), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
      kinds.forEach { k -> Chip(k.label, kind == k) { kind = k } }
    }
    val guess = listOfNotNull(
      when (kind) { DraftKind.MOVE -> "Pick both accounts in Edit"; DraftKind.PAID_BACK -> "Kept out of income totals"; null -> null
        else -> data.category(cat)?.name ?: "No category yet" },
      data.account(acct)?.name?.let { if (d.direction == Direction.CREDIT) "into $it" else "from $it" },
    ).joinToString(", ")
    if (guess.isNotEmpty()) Text(guess, style = NiviType.caption, color = c.text2, modifier = Modifier.padding(top = Space.sm))
    if (copy != null) Text("Probably already logged: ${listOfNotNull(money(copy.amount), data.category(copy.categoryId)?.name).joinToString(" ")} (${dayLabel(copy.spentAt.localDate())})",
      style = NiviType.caption, color = c.warning, modifier = Modifier.padding(top = Space.sm))
    Spacer(Modifier.height(Space.md))
    // A confirm needs everything the row will hold. Anything missing goes through Edit instead.
    val ready = when (kind) { null, DraftKind.MOVE -> false; DraftKind.PAID_BACK -> true; else -> cat != null }
    val confirm = {
      if (!ready || kind == null) { if (kind != null) onEdit(asEntity(), d) }
      else if (!busy) { busy = true; scope.safeLaunch(toast, { busy = false }) {
        val type = if (kind == DraftKind.EXPENSE) TransactionType.EXPENSE else TransactionType.INCOME
        captures.confirm(d, type, kind == DraftKind.PAID_BACK, cat, acct)
        toast.show("Saved ${money(d.amount ?: 0)}", feel = Feel.SUCCESS)
      } }
    }
    val confirmLabel = when { kind == null -> "Pick a type"; ready -> "Confirm"; else -> "Fill in" }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
      // When it looks like a copy, skipping is the likely answer, so Skip takes the main button.
      if (copy != null) {
        SecondaryButton(confirmLabel, confirm, Modifier.weight(1f), enabled = kind != null)
        PrimaryButton("Skip", { skip() }, Modifier.weight(1f))
      } else {
        SecondaryButton("Skip", { skip() }, Modifier.weight(1f))
        // Edit only when Confirm would save at once. Otherwise the main button already opens the sheet.
        if (ready) SecondaryButton("Edit", { onEdit(asEntity(), d) }, Modifier.weight(1f))
        PrimaryButton(confirmLabel, confirm, Modifier.weight(1f), enabled = kind != null, loading = busy)
      }
    }
  }
}

private fun from(d: Draft): String = if (d.channel == "notification") PaymentApps.name(d.sender) ?: "App alert"
  // "AD-HDFCBK-S" reads as HDFCBK. The other parts are network and message type codes, not the bank's name.
  else "SMS from " + (d.sender?.split('-')?.maxByOrNull { it.length } ?: "bank")

private fun whenLabel(at: Long): String {
  val t = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault())
  val time = t.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("h:mm a"))
  return if (t.toLocalDate() == java.time.LocalDate.now()) time else "${dayLabel(t.toLocalDate())} $time"
}
