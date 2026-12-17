package com.nivi.app.ui.screens

import com.nivi.app.ui.components.Feel
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Delete
import com.composables.icons.lucide.Lucide
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nivi.app.domain.model.AccountType
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nivi.app.NiviApplication
import com.nivi.app.ui.components.ChipRail
import com.nivi.app.ui.components.safeLaunch
import com.nivi.app.ui.components.FieldLabel
import com.nivi.app.ui.components.WhenPicker
import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.finance.DupFacts
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.money
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.launch
import java.util.UUID


/** Pure input rule, kept separate so it is easy to test: up to 7 rupee digits and 2 paise digits. */
fun typeKey(current: String, key: String): String = when (key) {
  "back" -> current.dropLast(1)
  "." -> if ('.' in current) current else (current.ifEmpty { "0" } + ".")
  else -> {
    val next = if (current == "0") key else current + key
    val (r, p) = next.split('.').let { it[0] to it.getOrNull(1) }
    if (r.length > 7 || (p != null && p.length > 2)) current else next
  }
}

/** Same rule as the keypad for typed amounts: up to 7 rupee digits and 2 paise digits, else keep the old text. */
fun cleanAmount(new: String, old: String): String = if (Regex("^\\d{0,7}(\\.\\d{0,2})?$").matches(new)) new else old

fun toPaise(text: String): Long = text.toBigDecimalOrNull()?.movePointRight(2)?.toLong() ?: 0L

/** Paise as text a field can show and give back unchanged: 4000050 is "40000.5", 4000000 is "40000". */
fun amountText(paise: Long?): String = paise?.let { java.math.BigDecimal.valueOf(it, 2).stripTrailingZeros().toPlainString() } ?: ""

/** A typed limit in paise. Empty or zero means no limit. */
fun limitPaise(text: String): Long? = toPaise(text).takeIf { it > 0 }

@Composable
fun AddScreen(data: BookData, toast: ToastState, contentPadding: PaddingValues, onAddAccount: () -> Unit) {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val scope = rememberCoroutineScope()
  var amount by rememberSaveable { mutableStateOf("") }
  // Saveable, so a rotation never files the amount under a reset category.
  var cat by rememberSaveable { mutableStateOf<UUID?>(null) }
  var src by rememberSaveable { mutableStateOf<UUID?>(null) }
  var mode by rememberSaveable { mutableStateOf<UUID?>(null) }
  var acct by rememberSaveable { mutableStateOf<UUID?>(null) }
  var note by rememberSaveable { mutableStateOf("") }
  var tags by rememberSaveable { mutableStateOf(listOf<String>()) }
  // "expense", "income" or "move". Income uses its own sources. A move goes between two of the owner's accounts.
  var kind by rememberSaveable { mutableStateOf("expense") }
  val income = kind == "income"
  val moving = kind == "move"
  var toAcct by rememberSaveable { mutableStateOf<UUID?>(null) }
  // Starts on the account used last, so the usual case needs no tap. Only once, so a cleared choice stays cleared.
  var acctPicked by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(data.loaded) {
    if (data.loaded && !acctPicked) { acctPicked = true; if (acct == null) acct = data.spending.firstOrNull { it.accountId != null }?.accountId }
  }
  var addingSources by remember { mutableStateOf(false) }
  // null means "now", read fresh at save time so an idle screen never saves an old clock.
  var whenMs by rememberSaveable { mutableStateOf<Long?>(null) }
  // Blocks a second tap while the first save is still running, so one tap is one expense.
  var saving by remember { mutableStateOf(false) }
  var copy by remember { mutableStateOf<Pair<ExpenseEntity, Int>?>(null) }
  var savedTick by remember { mutableStateOf(0) }
  var showCheck by remember { mutableStateOf(false) }
  LaunchedEffect(savedTick) { if (savedTick > 0) { showCheck = true; kotlinx.coroutines.delay(900); showCheck = false } }
  val cats = if (income) data.incomeCategories else data.categories
  // Keyed on the mode too: Move and Expense share one list, so a switch back must pick again.
  LaunchedEffect(cats, kind) { if (cat == null || cats.none { it.id == cat }) cat = cats.firstOrNull()?.id }
  val sources = data.sources.filter { it.categoryId == null || it.categoryId == cat }
  val paise = toPaise(amount)
  // Only amount and category are needed. Subcategory, account and method are extra detail.
  val blocker = when {
    paise <= 0 -> "Enter an amount"
    moving -> com.nivi.app.finance.Balances.moveProblem(acct, toAcct)
    cat == null -> if (income) "Pick a source" else "Pick a category"
    else -> null
  }
  val tagChoices = remember(data.expenses) { com.nivi.app.finance.Catalog.tagChoices(data.expenses) }
  val settingsFlow = remember { NiviApplication.instance.container.money.settings() }
  val settings by settingsFlow.collectAsStateWithLifecycle(emptyList())
  val cards = remember(settings, data.accounts) {
    data.accounts.filter { it.type == AccountType.CREDIT_CARD }
      .map { a -> a.id to com.nivi.app.finance.Cards.parse(settings.firstOrNull { it.key == com.nivi.app.finance.Cards.key(a.id) }?.value) }
  }
  // Shop words usually sit in the subcategory or the note, so all three are matched against the card rewards.
  val spendText = listOfNotNull(data.category(cat)?.name, data.source(src)?.name, note).joinToString(" ")
  val picked = cards.firstOrNull { it.first == acct }?.second?.let { com.nivi.app.finance.Cards.rate(it, spendText) } ?: 0
  // From a bank or wallet, only a shop reward is worth a tip. Any card's base rate beats a bank, which would show on every spend.
  val pickedIsCard = cards.any { it.first == acct }
  val tip = if (kind == "expense") com.nivi.app.finance.Cards.best(cards, spendText)?.takeIf { (id, bps) ->
    id != acct && bps > picked && (pickedIsCard || cards.first { it.first == id }.second.let { bps > it.baseBps })
  } else null

  fun save() {
    if (saving || blocker != null) return
    saving = true
    val at = whenMs ?: System.currentTimeMillis()
    scope.safeLaunch(toast, finally = { saving = false }) {
      if (moving) {
        f.saveMove(null, acct!!, toAcct!!, paise, note, kotlinx.datetime.Instant.fromEpochMilliseconds(at))
        val moved = money(paise)
        amount = ""; note = ""; whenMs = null
        toast.show("Moved $moved", feel = Feel.SUCCESS); savedTick++
        return@safeLaunch
      }
      run {
        val type = if (income) com.nivi.app.domain.model.TransactionType.INCOME else com.nivi.app.domain.model.TransactionType.EXPENSE
        val id = f.saveExpense(null, paise, cat!!, src.takeUnless { income }, mode.takeUnless { income }, note,
          kotlinx.datetime.Instant.fromEpochMilliseconds(at), acct, extraTags = tags, type = type)
        val saved = (if (income) "+" else "") + money(paise)
        amount = ""; note = ""; tags = emptyList(); whenMs = null; copy = null
        toast.show("Saved $saved", "Undo" to { f.deleteExpense(id) }, feel = Feel.SUCCESS); savedTick++
      }
    }
  }

  // Three parts: the amount stays fixed on top, only the options scroll, the keypad stays at the bottom.
  Column(Modifier.fillMaxSize().padding(contentPadding)) {
      com.nivi.app.ui.components.SlidingSwitch(listOf("expense", "income", "move"), kind, { it.replaceFirstChar(Char::uppercase) }, {
        if (it != kind && !saving) { kind = it; cat = null; src = null; mode = null; toAcct = null }
      }, Modifier.padding(horizontal = Space.lg))
      // After a save the amount gives way to a check for a moment, so the save is felt even with the toast out of view.
      AnimatedContent(
        savedTick > 0 && showCheck, label = "amount", modifier = Modifier.fillMaxWidth().height(72.dp),
        transitionSpec = { (scaleIn(Motion.bounce(), 0.4f) + fadeIn(tween(Motion.PRESS))) togetherWith fadeOut(tween(Motion.PRESS)) },
      ) { check ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          if (check) Box(Modifier.size(64.dp).clip(CircleShape).background(c.brand), contentAlignment = Alignment.Center) {
            Icon(Lucide.Check, contentDescription = "Saved", tint = c.onBrand, modifier = Modifier.size(32.dp))
          } else AmountText((if (income) "+₹" else "₹") + amount.ifEmpty { "0" }, if (amount.isEmpty()) c.text3 else c.text1)
        }
      }
    Box(Modifier.weight(1f)) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
      if (moving) {
        LabelWithTime("From", whenMs) { whenMs = it }
        ChipRail(data.accounts.map<AccountEntity, AccountEntity?> { it } + null, { it != null && it.id == acct }, { it?.name ?: "+ Add account" }, {
          if (it == null) onAddAccount() else acct = it.id
        })
        FieldLabel("To", required = true)
        ChipRail(data.accounts, { it.id == toAcct }, { it.name }, { toAcct = it.id })
        Text("Like cash from the ATM, or paying your card bill. It never counts as spending or income.",
          style = NiviType.caption, color = c.text3, modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.sm))
      } else {
      LabelWithTime(if (income) "Source" else "Category", whenMs) { whenMs = it }
      if (income && cats.isEmpty()) {
        // Created only on this tap, so the owner sees what gets added.
        ChipRail(listOf("Add the usual income sources"), { false }, { if (addingSources) "Adding…" else it }, {
          if (!addingSources) { addingSources = true; scope.safeLaunch(toast, finally = { addingSources = false }) { f.addIncomeDefaults() } }
        })
      } else com.nivi.app.ui.components.TileRail(cats, { it.id == cat }, { it.name }, { cat = it.id; src = null })
      if (!income && sources.isNotEmpty()) {
        FieldLabel("Subcategory")
        ChipRail(sources, { it.id == src }, { it.name }, { src = if (src == it.id) null else it.id })
      }
      FieldLabel(if (income) "Received into" else "Paid from")
      ChipRail(data.accounts.map<AccountEntity, AccountEntity?> { it } + null, { it != null && it.id == acct }, { it?.name ?: "+ Add account" }, {
        if (it == null) onAddAccount() else acct = if (acct == it.id) null else it.id
      })
      tip?.let { (id, bps) ->
        Text("Best here: ${data.account(id)?.name}, ${pct(bps)} back. Tap to use it.", style = NiviType.caption, color = c.brand,
          modifier = Modifier.fillMaxWidth().pressable({ acct = id }).padding(horizontal = Space.lg, vertical = Space.xs))
      }
      FieldLabel("Tags")
      ChipRail(tagChoices, { it in tags }, { it }, { t -> tags = if (t in tags) tags - t else tags + t })
      }
      Box(Modifier.padding(Space.lg).fillMaxWidth().clip(RoundedCornerShape(Radius.control)).background(c.surface).padding(Space.lg)) {
        BasicTextField(note, { note = it }, textStyle = NiviType.body.copy(color = c.text1), cursorBrush = SolidColor(c.brand), modifier = Modifier.fillMaxWidth(),
          decorationBox = { field -> Box { if (note.isEmpty()) Text("Add a note. #word also adds a tag", style = NiviType.body, color = c.text3); field() } })
      }
    }
    }
    Keypad { amount = typeKey(amount, it) }
    PrimaryButton(
      blocker ?: if (moving) "Move ${money(paise)}" else "Save ${if (income) "+" else ""}${money(paise)}",
      enabled = blocker == null && !saving, loading = saving,
      modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
      onClick = {
        if (saving) return@PrimaryButton
        if (moving) { save(); return@PrimaryButton }
        saving = true
        val at = whenMs ?: System.currentTimeMillis()
        scope.safeLaunch(toast) {
          // Unlock only around the check. save() locks again for the real write.
          val found = try { f.likelyCopy(DupFacts(paise, at, cat, mode, src, acct, income), null) } finally { saving = false }
          if (found == null) save() else copy = found
        }
      },
    )
  }
  copy?.let { (e, score) -> DuplicateDialog(e, score, data, onSave = { save() }, onCancel = { copy = null }) }
}

/** The first label of the options, with the time pill on its right, so the pill never covers an option. */
@Composable
private fun LabelWithTime(text: String, whenMs: Long?, onPick: (Long?) -> Unit) {
  Row(verticalAlignment = Alignment.Bottom) {
    FieldLabel(text, required = true, modifier = Modifier.weight(1f))
    WhenPicker(whenMs, onPick, Modifier.padding(end = Space.lg, top = Space.sm), floating = true)
  }
}

/** Shown when a new expense looks like one already saved. The user decides, the app never blocks. */
@Composable
fun DuplicateDialog(e: ExpenseEntity, score: Int, data: BookData, onSave: () -> Unit, onCancel: () -> Unit) {
  val c = nivi
  androidx.compose.material3.AlertDialog(
    onDismissRequest = onCancel, containerColor = c.surface,
    title = { Text("This looks like a copy", style = NiviType.title, color = c.text1) },
    text = {
      Column {
        Text("$score% match with an expense you already saved:", style = NiviType.body, color = c.text2)
        Spacer(Modifier.height(Space.md))
        Text("${money(e.amount)} on ${data.category(e.categoryId)?.name ?: "Other"}", style = NiviType.bodyStrong, color = c.text1)
        Text(com.nivi.app.ui.components.whenLabel(e.spentAt.toEpochMilliseconds()) +
          listOfNotNull(data.source(e.sourceId)?.name, data.mode(e.paymentModeId)?.name).joinToString("") { ", $it" },
          style = NiviType.caption, color = c.text2)
      }
    },
    confirmButton = { androidx.compose.material3.TextButton(onSave) { Text("Save anyway", color = c.brand) } },
    dismissButton = { androidx.compose.material3.TextButton(onCancel) { Text("Don't save", color = c.text2) } },
  )
}

@Composable
private fun Keypad(onKey: (String) -> Unit) {
  val c = nivi
  val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(".", "0", "back"))
  // A gap on top, so the fields scrolling above do not touch the first row of keys.
  // Keys are 48 dp, the smallest safe touch size, so the options above get as much room as possible.
  Column(Modifier.padding(horizontal = Space.lg).padding(top = Space.sm), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    rows.forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        row.forEach { k ->
          Box(
            Modifier.weight(1f).height(48.dp).pressable({ onKey(k) }, haptic = true)
              .clip(CircleShape).background(c.surface),
            contentAlignment = Alignment.Center,
          ) {
            if (k == "back") Icon(Lucide.Delete, contentDescription = "Delete last digit", tint = c.text1, modifier = Modifier.size(24.dp))
            else Text(k, style = NiviType.keypad, color = c.text1)
          }
        }
      }
    }
  }
}

/** The typed amount, one character at a time. A new or changed digit pops in with a small bounce, the rest stay still. */
@Composable
private fun AmountText(text: String, color: androidx.compose.ui.graphics.Color) {
  val still = com.nivi.app.ui.theme.reducedMotion()
  Row(Modifier.clearAndSetSemantics { contentDescription = text }) {
    text.forEachIndexed { i, ch ->
      key(i, ch) {
        val pop = remember { androidx.compose.animation.core.Animatable(if (still) 1f else 0.5f) }
        LaunchedEffect(Unit) { pop.animateTo(1f, Motion.bounce()) }
        Text(ch.toString(), style = NiviType.entry, color = color, modifier = Modifier.graphicsLayer {
          scaleX = pop.value; scaleY = pop.value; alpha = pop.value.coerceIn(0f, 1f)
          translationY = (1f - pop.value) * 24.dp.toPx()
        })
      }
    }
  }
}
