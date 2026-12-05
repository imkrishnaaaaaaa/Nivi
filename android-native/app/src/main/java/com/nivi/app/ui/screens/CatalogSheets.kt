package com.nivi.app.ui.screens

import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.nivi.app.NiviApplication
import com.nivi.app.finance.Catalog
import com.nivi.app.ui.components.Chip
import com.nivi.app.ui.components.ChipRail
import com.nivi.app.ui.components.ConfirmDialog
import com.nivi.app.ui.components.FieldLabel
import com.nivi.app.ui.components.IconButton
import com.nivi.app.ui.components.InputBox
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.components.safeLaunch
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import java.util.UUID

/** One row the owner can rename or delete. categoryId is set for a subcategory. */
private data class Target(val table: String, val id: UUID, val name: String, val categoryId: UUID? = null)

// Income rows are payments received, so they are not called expenses.
private fun countLabel(n: Int, noun: String = "expense") = when (n) { 0 -> "No ${noun}s"; 1 -> "1 $noun"; else -> "$n ${noun}s" }

/** How many expenses use each category, subcategory and method id. */
private fun usesOf(data: BookData): Map<UUID, Int> = buildMap {
  data.expenses.forEach { e -> listOfNotNull(e.categoryId, e.sourceId, e.paymentModeId).forEach { merge(it, 1, Int::plus) } }
}

/**
 * One busy flag for the whole sheet: while a write runs, every control ignores taps,
 * so a double tap never adds, moves or deletes twice.
 */
private class Busy(private val toast: ToastState, private val scope: kotlinx.coroutines.CoroutineScope) {
  var on by mutableStateOf(false)
  fun run(done: String? = null, block: suspend () -> Unit) {
    if (on) return
    on = true
    scope.safeLaunch(toast, finally = { on = false }) { block(); done?.let { toast.show(it) } }
  }
}

@Composable
fun CategoriesSheet(data: BookData, toast: ToastState, onClose: () -> Unit) {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val scope = rememberCoroutineScope()
  val busy = remember { Busy(toast, scope) }
  val uses = remember(data.expenses) { usesOf(data) }
  var newCat by remember { mutableStateOf("") }
  var addingTo by remember { mutableStateOf<UUID?>(null) }
  var newSub by remember { mutableStateOf("") }
  var editing by remember { mutableStateOf<Target?>(null) }
  var deleting by remember { mutableStateOf<Target?>(null) }
  // Spending and income categories share one name space on the server, so both count when checking a name.
  var kind by remember { mutableStateOf("expense") }
  val shown = if (kind == "income") data.incomeCategories else data.categories
  val catNames: Map<String, String?> = (data.categories + data.incomeCategories).associate { it.name.lowercase() to null }
  // The server keeps subcategory names unique in the whole book, so every category's names count.
  val subNames: Map<String, String?> = data.sources.associate { it.name.lowercase() to data.category(it.categoryId)?.name }

  Sheet("Categories", onClose) {
    ChipRail(listOf("expense", "income"), { it == kind }, { if (it == "income") "Income" else "Spending" }, { kind = it; addingTo = null; newCat = "" },
      Modifier.padding(top = Space.sm))
    Text(if (kind == "income") "Where money comes from, like Salary or Refund." else "Say what the money was for. Subcategories are optional.",
      style = NiviType.caption, color = c.text2, modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.sm))
    val catProblem = Catalog.nameProblem(newCat, catNames)
    Row(Modifier.padding(start = Space.lg, end = Space.sm, top = Space.sm), verticalAlignment = Alignment.CenterVertically) {
      InputBox(newCat, { newCat = it }, if (kind == "income") "New source, like Bonus" else "New category, like Travel", Modifier.weight(1f))
      IconButton(Lucide.Plus, "Add category", {
        if (catProblem == null) { val n = newCat.trim(); val k = kind; busy.run("Added $n") { f.addCatalog("categories", n, kind = k); newCat = "" } }
      }, tint = if (catProblem == null) c.brand else c.text3)
    }
    if (newCat.isNotBlank() && catProblem != null) Problem(catProblem)

    Catalog.byUse(shown, { it.id }, uses).forEach { cat ->
      Row(Modifier.fillMaxWidth().pressable({ editing = Target("categories", cat.id, cat.name) })
        .padding(start = Space.lg, end = Space.lg, top = Space.xl, bottom = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        Text(cat.name, style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.weight(1f))
        Text(countLabel(uses[cat.id] ?: 0, if (kind == "income") "payment" else "expense"), style = NiviType.caption, color = c.text2)
      }
      if (kind == "income") return@forEach
      val subs = Catalog.byUse(data.sources.filter { it.categoryId == cat.id }, { it.id }, uses)
      FlowRow(Modifier.padding(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        subs.forEach { s -> Chip(s.name, false) { editing = Target("sources", s.id, s.name, cat.id) } }
        Chip("+ Add", addingTo == cat.id) { addingTo = if (addingTo == cat.id) null else cat.id; newSub = "" }
      }
      if (addingTo == cat.id) {
        val subProblem = Catalog.nameProblem(newSub, subNames)
        fun add(name: String) = busy.run("Added $name") { f.addCatalog("sources", name, cat.id); newSub = "" }
        Row(Modifier.padding(start = Space.lg, end = Space.sm, top = Space.sm), verticalAlignment = Alignment.CenterVertically) {
          InputBox(newSub, { newSub = it }, "New subcategory in ${cat.name}", Modifier.weight(1f))
          IconButton(Lucide.Plus, "Add subcategory", { if (subProblem == null) add(newSub.trim()) },
            tint = if (subProblem == null) c.brand else c.text3)
        }
        if (newSub.isNotBlank() && subProblem != null) Problem(subProblem)
        val ideas = Catalog.suggestions(cat.name, subNames.keys)
        if (ideas.isNotEmpty()) FlowRow(Modifier.padding(horizontal = Space.lg, vertical = Space.sm),
          horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
          ideas.forEach { idea -> Chip("+ $idea", false) { add(idea) } }
        }
      }
    }
    // Old rows saved with no category show under every category on the Add screen.
    val loose = data.sources.filter { it.categoryId == null }
    if (kind == "expense" && loose.isNotEmpty()) {
      FieldLabel("In every category")
      FlowRow(Modifier.padding(horizontal = Space.lg), horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        loose.forEach { s -> Chip(s.name, false) { editing = Target("sources", s.id, s.name) } }
      }
    }
    Spacer(Modifier.height(Space.lg))
  }

  editing?.let { t ->
    NameDialog(
      title = if (t.table == "categories") "Category" else "Subcategory",
      initial = t.name,
      problem = { Catalog.nameProblem(it, if (t.table == "categories") catNames else subNames, self = t.name) },
      onSave = { n -> busy.run("Renamed to $n") { f.renameCatalog(t.table, t.id, n) } },
      onDelete = { deleting = t },
      onDismiss = { editing = null },
    )
  }
  deleting?.let { t ->
    // A category's expenses move only to one of the same kind, so income never turns into spending.
    val isIncome = data.incomeCategories.any { it.id == t.id }
    val sameKind = if (isIncome) data.incomeCategories else data.categories
    val targets: List<Pair<UUID?, String>> = if (t.table == "categories") sameKind.filter { it.id != t.id }.map { it.id to it.name }
      else data.sources.filter { it.categoryId == t.categoryId && it.id != t.id }.map<_, Pair<UUID?, String>> { it.id to it.name } + (null to "No subcategory")
    DeleteDialog(t, uses[t.id] ?: 0, targets, { to -> busy.run("Deleted ${t.name}") { f.moveAndDelete(t.table, t.id, to) } },
      noun = if (isIncome) "payment" else "expense") { deleting = null }
  }
}

@Composable
fun MethodsSheet(data: BookData, toast: ToastState, onClose: () -> Unit) {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val scope = rememberCoroutineScope()
  val busy = remember { Busy(toast, scope) }
  val uses = remember(data.expenses) { usesOf(data) }
  var deleting by remember { mutableStateOf<Target?>(null) }
  fun off(id: UUID, name: String) {
    // Nothing to move, so a switch acts at once. A used method asks where its expenses go.
    if ((uses[id] ?: 0) == 0) busy.run("$name switched off") { f.moveAndDelete("payment_modes", id, null) }
    else deleting = Target("payment_modes", id, name)
  }
  Sheet("Payment methods", onClose) {
    Text("How you paid. The account you paid from is picked on its own.", style = NiviType.caption, color = c.text2,
      modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.sm))
    Catalog.METHODS.forEach { name ->
      val row = data.modes.firstOrNull { it.name.equals(name, ignoreCase = true) }
      Row(Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.xs), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
          Text(name, style = NiviType.body, color = c.text1)
          if (row != null) Text(countLabel(uses[row.id] ?: 0), style = NiviType.caption, color = c.text3)
        }
        Switch(row != null, { on -> if (on) busy.run("$name switched on") { f.addCatalog("payment_modes", name) } else off(row!!.id, name) },
          enabled = !busy.on, colors = SwitchDefaults.colors(checkedTrackColor = c.brand, checkedThumbColor = c.onBrand))
      }
    }
    val older = data.modes.filter { m -> Catalog.METHODS.none { it.equals(m.name, ignoreCase = true) } }
    if (older.isNotEmpty()) {
      FieldLabel("Older methods")
      older.forEach { m ->
        Row(Modifier.fillMaxWidth().padding(start = Space.lg), verticalAlignment = Alignment.CenterVertically) {
          Text(m.name, style = NiviType.body, color = c.text1, modifier = Modifier.weight(1f))
          IconButton(Lucide.X, "Remove ${m.name}", { deleting = Target("payment_modes", m.id, m.name) }, tint = c.text3)
        }
      }
    }
    Spacer(Modifier.height(Space.lg))
  }
  deleting?.let { t ->
    val targets = data.modes.filter { it.id != t.id }.map<_, Pair<UUID?, String>> { it.id to it.name } + (null to "No method")
    DeleteDialog(t, uses[t.id] ?: 0, targets, { to -> busy.run("${t.name} removed") { f.moveAndDelete(t.table, t.id, to) } }) { deleting = null }
  }
}

@Composable
private fun Problem(text: String) {
  Text(text, style = NiviType.caption, color = nivi.danger, modifier = Modifier.padding(horizontal = Space.lg, vertical = Space.xs))
}

@Composable
private fun NameDialog(title: String, initial: String, problem: (String) -> String?, onSave: (String) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
  val c = nivi
  var name by remember { mutableStateOf(initial) }
  val issue = problem(name)
  val changed = name.trim() != initial
  AlertDialog(
    onDismissRequest = onDismiss, containerColor = c.surface,
    title = { Text(title, style = NiviType.title, color = c.text1) },
    text = {
      Column {
        Text("Old entries follow the new name.", style = NiviType.caption, color = c.text2, modifier = Modifier.padding(bottom = Space.sm))
        InputBox(name, { name = it }, "Name")
        if (issue != null) Text(issue, style = NiviType.caption, color = c.danger, modifier = Modifier.padding(top = Space.xs))
        Text("Delete", style = NiviType.bodyStrong, color = c.danger,
          modifier = Modifier.padding(top = Space.lg).pressable({ onDismiss(); onDelete() }).padding(vertical = Space.sm))
      }
    },
    confirmButton = {
      TextButton({ onDismiss(); onSave(name.trim()) }, enabled = changed && issue == null) {
        Text("Save", color = if (changed && issue == null) c.brand else c.text3)
      }
    },
    dismissButton = { TextButton(onDismiss) { Text("Cancel", color = c.text2) } },
  )
}

/** With no expenses a plain confirm. Otherwise the owner picks where the expenses go, so none is left without a label. */
@Composable
private fun DeleteDialog(t: Target, count: Int, targets: List<Pair<UUID?, String>>, onDelete: (UUID?) -> Unit, noun: String = "expense", onDismiss: () -> Unit) {
  if (count == 0) {
    ConfirmDialog("Delete ${t.name}?", "No ${noun}s use it.", "Delete", { onDelete(null) }, onDismiss)
    return
  }
  val c = nivi
  var picked by remember { mutableStateOf<Pair<UUID?, String>?>(null) }
  AlertDialog(
    onDismissRequest = onDismiss, containerColor = c.surface,
    title = { Text("${countLabel(count, noun)} use ${t.name}", style = NiviType.title, color = c.text1) },
    text = {
      Column {
        Text(if (targets.isEmpty()) "Add another category first, then move them there." else "Move them to:", style = NiviType.body, color = c.text2,
          modifier = Modifier.padding(bottom = Space.md))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
          targets.forEach { p -> Chip(p.second, picked == p) { picked = p } }
        }
      }
    },
    confirmButton = {
      TextButton({ picked?.let { p -> onDismiss(); onDelete(p.first) } }, enabled = picked != null) {
        Text("Move and delete", color = if (picked != null) c.danger else c.text3)
      }
    },
    dismissButton = { TextButton(onDismiss) { Text("Cancel", color = c.text2) } },
  )
}
