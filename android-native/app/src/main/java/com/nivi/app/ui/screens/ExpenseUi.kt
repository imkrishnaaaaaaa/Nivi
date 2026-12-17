package com.nivi.app.ui.screens

import com.nivi.app.ui.components.Feel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nivi.app.NiviApplication
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.ui.components.ChipRail
import com.nivi.app.ui.components.safeLaunch
import androidx.compose.runtime.saveable.rememberSaveable
import com.nivi.app.ui.components.FieldLabel
import com.nivi.app.ui.components.WhenPicker
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.money
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.launch
import java.math.BigDecimal

/** Swipe left to delete, with Undo in the toast. The row squeezes shut and lifts away first. Tap still opens the edit sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseRow(e: ExpenseEntity, data: BookData, onClick: () -> Unit, showDate: Boolean = true, modifier: Modifier = Modifier, tone: androidx.compose.ui.graphics.Color = nivi.bg) {
  val c = nivi
  val toast = com.nivi.app.ui.components.LocalToast.current ?: return ExpenseRowBody(e, data, onClick, showDate, modifier.background(tone))
  // Everything below belongs to this one expense. A plain list moves the next row into a deleted row's slot,
  // and a swipe box left from the deleted row crashes on its first drag.
  androidx.compose.runtime.key(e.id) {
  // Plain remember, not saved state. A list hands saved state back when the same row returns, so after
  // Undo the row would still read "swiped away" and delete itself again.
  val threshold = androidx.compose.material3.SwipeToDismissBoxDefaults.positionalThreshold
  val state = remember { androidx.compose.material3.SwipeToDismissBoxState(androidx.compose.material3.SwipeToDismissBoxValue.Settled, threshold) }
  val gone = remember { androidx.compose.animation.core.Animatable(0f) }
  LaunchedEffect(state.currentValue) {
    if (state.currentValue == androidx.compose.material3.SwipeToDismissBoxValue.EndToStart) {
      val f = NiviApplication.instance.container.finance
      gone.animateTo(1f, androidx.compose.animation.core.tween(340, easing = com.nivi.app.ui.theme.Motion.EaseOut))
      // The row leaves the list as soon as the delete is saved, and that cancels this effect. So the
      // delete and its Undo toast run on the app scope, or the toast with Undo would often never show.
      NiviApplication.scope.launch(kotlinx.coroutines.Dispatchers.Main) {
        runCatching { f.deleteExpense(e.id) }
          .onSuccess { toast.show("Deleted ${money(e.amount)}", "Undo" to { f.restoreExpense(e) }, feel = Feel.WARNING) }
          .onFailure { gone.snapTo(0f); state.reset(); toast.show(it.message ?: "Could not delete") }
      }
    }
  }
  androidx.compose.material3.SwipeToDismissBox(
    state, modifier = modifier.squeeze(gone.value), enableDismissFromStartToEnd = false,
    backgroundContent = {
      Box(Modifier.fillMaxSize().background(c.dangerTint).padding(horizontal = Space.xl), contentAlignment = Alignment.CenterEnd) {
        Text("Delete", style = NiviType.bodyStrong, color = c.danger)
      }
    },
  ) { ExpenseRowBody(e, data, onClick, showDate, Modifier.background(tone)) }
  }
}

/** Shrinks the height to nothing as [g] goes from 0 to 1, fading and lifting the row, so the rows below close the gap smoothly. */
private fun Modifier.squeeze(g: Float) = if (g == 0f) this else clipToBounds().layout { m, cons ->
  val p = m.measure(cons)
  layout(p.width, (p.height * (1f - g)).toInt()) { p.placeRelativeWithLayer(0, 0) { alpha = 1f - g; translationY = -p.height * 0.25f * g } }
}

@Composable
private fun ExpenseRowBody(e: ExpenseEntity, data: BookData, onClick: () -> Unit, showDate: Boolean, modifier: Modifier) {
  val c = nivi
  val isMove = e.type == com.nivi.app.domain.model.TransactionType.TRANSFER
  // A move shows where the money went, like "HDFC Savings to Cash in hand".
  val cat = if (isMove) "${data.account(e.accountId)?.name ?: "Account"} to ${data.account(e.toAccountId)?.name ?: "account"}" else data.category(e.categoryId)?.name ?: "Other"
  val sub = if (isMove) e.notes else listOfNotNull(data.source(e.sourceId)?.name, data.mode(e.paymentModeId)?.name, e.notes.takeIf { it.isNotBlank() }).joinToString(", ")
  Row(
    modifier.fillMaxWidth().pressable(onClick).padding(horizontal = Space.lg, vertical = Space.md),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    com.nivi.app.ui.components.CategoryBadge(if (isMove) "Move" else cat)
    Column(Modifier.weight(1f).padding(horizontal = Space.md)) {
      Text(cat, style = NiviType.bodyStrong, color = c.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
      if (sub.isNotEmpty()) Text(sub, style = NiviType.caption, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Column(horizontalAlignment = Alignment.End) {
      val isIncome = e.type == com.nivi.app.domain.model.TransactionType.INCOME
      Text((if (isIncome) "+" else "") + money(e.amount), style = NiviType.money, color = if (isIncome) c.brand else c.text1)
      if (showDate) Text(dayLabel(e.spentAt.localDate()), style = NiviType.caption, color = c.text3)
    }
  }
}

/** Edit or delete one expense. Opens from any list. With a draft, it checks a captured payment before it is saved. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseSheet(e: ExpenseEntity, data: BookData, toast: ToastState, draft: com.nivi.app.capture.Draft? = null, onClose: () -> Unit) {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val scope = rememberCoroutineScope()
  // rememberSaveable keeps the edit through a rotation or when Android stops the app in the background.
  var amount by rememberSaveable { mutableStateOf(BigDecimal.valueOf(e.amount, 2).stripTrailingZeros().toPlainString()) }
  var cat by rememberSaveable { mutableStateOf(e.categoryId) }
  var mode by rememberSaveable { mutableStateOf(e.paymentModeId) }
  var src by rememberSaveable { mutableStateOf(e.sourceId) }
  var acct by rememberSaveable { mutableStateOf(e.accountId) }
  var whenMs by rememberSaveable { mutableStateOf<Long?>(e.spentAt.toEpochMilliseconds()) }
  var notes by rememberSaveable { mutableStateOf(e.notes) }
  // Starts with every tag the expense has, minus the ones its note makes, so an edit never drops a tag silently.
  var tags by rememberSaveable { mutableStateOf(com.nivi.app.finance.Catalog.keptTags(e.tags, e.notes)) }
  val tagChoices = remember(data.expenses) { com.nivi.app.finance.Catalog.tagChoices(data.expenses) }
  // An edit never turns income into spending or back.
  val isIncome = e.type == com.nivi.app.domain.model.TransactionType.INCOME
  val isMove = e.type == com.nivi.app.domain.model.TransactionType.TRANSFER
  var toAcct by rememberSaveable { mutableStateOf(e.toAccountId) }
  val cats = if (isIncome) data.incomeCategories else data.categories
  val paise = toPaise(amount)
  val start = remember { listOf(amount, cat, src, acct, toAcct, whenMs, notes, tags) }
  val dirty by androidx.compose.runtime.rememberUpdatedState(listOf(amount, cat, src, acct, toAcct, whenMs, notes, tags) != start)
  var askDiscard by remember { mutableStateOf(false) }
  // Swipe down, a tap outside and Back all ask first when there are edits. Only "Discard" throws them away.
  val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { v ->
    if (v == androidx.compose.material3.SheetValue.Hidden && dirty) { askDiscard = true; false } else true
  })
  if (askDiscard) androidx.compose.material3.AlertDialog(
    onDismissRequest = { askDiscard = false; scope.launch { sheet.show() } },
    containerColor = c.surface,
    title = { Text("Discard changes?", style = NiviType.title, color = c.text1) },
    text = { Text("Your edits will be lost.", style = NiviType.body, color = c.text2) },
    confirmButton = { androidx.compose.material3.TextButton({ askDiscard = false; onClose() }) { Text("Discard", color = c.danger) } },
    // Back can hide the sheet before asking, so Keep editing brings it back up.
    dismissButton = { androidx.compose.material3.TextButton({ askDiscard = false; scope.launch { sheet.show() } }) { Text("Keep editing", color = c.brand) } },
  )
  com.nivi.app.ui.components.NiviSheet({ if (dirty) askDiscard = true else onClose() }, sheet) { top, scroll ->
    Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(scroll).padding(top = top).padding(bottom = Space.lg)) {
      Text(when { draft != null -> "Check payment"; isMove -> "Edit move"; isIncome -> "Edit income"; else -> "Edit expense" }, style = NiviType.sheetTitle, color = c.text1, modifier = Modifier.padding(horizontal = Space.lg))
      val fieldColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.brand, unfocusedBorderColor = c.line, cursorColor = c.brand)
      OutlinedTextField(
        amount, { amount = cleanAmount(it, amount) }, label = { Text("Amount") },
        textStyle = NiviType.amount, singleLine = true, colors = fieldColors,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().padding(Space.lg),
      )
      WhenPicker(whenMs, { whenMs = it ?: System.currentTimeMillis() })
      if (isMove) {
        FieldLabel("From", required = true)
        ChipRail(data.accounts, { it.id == acct }, { it.name }, { acct = it.id })
        FieldLabel("To", required = true)
        ChipRail(data.accounts, { it.id == toAcct }, { it.name }, { toAcct = it.id })
      } else {
      FieldLabel(if (isIncome) "Source" else "Category", required = true)
      com.nivi.app.ui.components.TileRail(cats, { it.id == cat }, { it.name }, { cat = it.id; src = null })
      val sources = data.sources.filter { it.categoryId == null || it.categoryId == cat }
      if (!isIncome && sources.isNotEmpty()) {
        FieldLabel("Subcategory")
        ChipRail(sources, { it.id == src }, { it.name }, { src = if (src == it.id) null else it.id })
      }
      if (data.accounts.isNotEmpty()) {
        FieldLabel(if (isIncome) "Received into" else "Paid from")
        ChipRail(data.accounts, { it.id == acct }, { it.name }, { acct = if (acct == it.id) null else it.id })
      }
      FieldLabel("Tags")
      ChipRail(tagChoices, { it in tags }, { it }, { t -> tags = if (t in tags) tags - t else tags + t })
      }
      OutlinedTextField(
        notes, { notes = it }, label = { Text("Note") }, colors = fieldColors, textStyle = NiviType.body,
        modifier = Modifier.fillMaxWidth().padding(Space.lg),
      )
      Row(Modifier.padding(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.md), verticalAlignment = Alignment.CenterVertically) {
        // A draft is not saved yet, so there is nothing to delete. Skip lives in the review list.
        if (draft == null) Text(
          "Delete", style = NiviType.bodyStrong, color = c.danger,
          modifier = Modifier.pressable({
            scope.safeLaunch(toast) {
              f.deleteExpense(e.id)
              toast.show("Deleted ${money(e.amount)}", "Undo" to { f.restoreExpense(e) }, feel = Feel.WARNING)
              onClose()
            }
          }).clip(RoundedCornerShape(Radius.control)).background(c.dangerTint).padding(horizontal = Space.xl, vertical = 18.dp),
        )
        val moveIssue = if (isMove) com.nivi.app.finance.Balances.moveProblem(acct, toAcct) else null
        // A draft can start without a category, so one has to be picked before it saves.
        val catIssue = if (!isMove && data.category(cat) == null) (if (isIncome) "Pick a source" else "Pick a category") else null
        PrimaryButton(moveIssue ?: catIssue ?: if (draft != null) "Save" else "Save changes", enabled = paise > 0 && moveIssue == null && catIssue == null, modifier = Modifier.weight(1f), onClick = {
          scope.safeLaunch(toast) {
            val at = whenMs?.let { kotlinx.datetime.Instant.fromEpochMilliseconds(it) } ?: e.spentAt
            if (isMove) f.saveMove(e.id, acct!!, toAcct!!, paise, notes, at, draft?.id)
            else f.saveExpense(e.id, paise, cat, src, mode, notes, at, acct, extraTags = tags, type = e.type, captureEventId = draft?.id)
            if (draft != null) NiviApplication.instance.container.captures.saved(draft, e.type, if (isMove) null else cat, acct,
              if (com.nivi.app.capture.Captures.PAID_BACK_TAG in tags) "Paid back" else "")
            toast.show(if (draft != null) "Saved ${money(paise)}" else "Saved changes", feel = Feel.SUCCESS)
            onClose()
          }
        })
      }
    }
  }
}
