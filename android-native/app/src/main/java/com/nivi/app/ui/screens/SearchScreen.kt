package com.nivi.app.ui.screens

import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.SearchX
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.ui.components.BackBar
import com.nivi.app.ui.components.Chip
import com.nivi.app.ui.components.EmptyNote
import com.nivi.app.ui.components.InputBox
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.money
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

enum class Range(val label: String) { MONTH("This month"), LAST("Last month"), THREE("3 months"), YEAR("This year"), ALL("All time"), CUSTOM("Pick dates") }

fun Range.contains(d: LocalDate, today: LocalDate, from: LocalDate? = null, to: LocalDate? = null): Boolean = when (this) {
  Range.MONTH -> d.year == today.year && d.month == today.month
  Range.LAST -> today.minusMonths(1).let { d.year == it.year && d.month == it.month }
  Range.THREE -> !d.isBefore(today.minusMonths(2).withDayOfMonth(1))
  Range.YEAR -> d.year == today.year
  Range.ALL -> true
  Range.CUSTOM -> (from == null || !d.isBefore(from)) && (to == null || !d.isAfter(to))
}

/**
 * Every filter the search popup can set. An empty set means "any".
 * Serializable, so the filters survive a rotation through rememberSaveable.
 */
data class SearchFilters(
  val range: Range = Range.MONTH,
  val from: LocalDate? = null,
  val to: LocalDate? = null,
  val categories: Set<UUID> = emptySet(),
  val sources: Set<UUID> = emptySet(),
  val modes: Set<UUID> = emptySet(),
  val accounts: Set<UUID> = emptySet(),
  val minPaise: Long? = null,
  val maxPaise: Long? = null,
) : java.io.Serializable {
  /** How many filters differ from the default, for the badge on the filter button. */
  val active: Int get() = listOf(range != Range.MONTH, categories.isNotEmpty(), sources.isNotEmpty(), modes.isNotEmpty(),
    accounts.isNotEmpty(), minPaise != null || maxPaise != null).count { it }

  fun matches(e: ExpenseEntity, day: LocalDate, today: LocalDate): Boolean =
    range.contains(day, today, from, to) &&
      (categories.isEmpty() || e.categoryId in categories) &&
      (sources.isEmpty() || e.sourceId in sources) &&
      (modes.isEmpty() || e.paymentModeId in modes) &&
      (accounts.isEmpty() || e.accountId in accounts) &&
      (minPaise == null || e.amount >= minPaise) && (maxPaise == null || e.amount <= maxPaise)
}

@Composable
fun SearchScreen(data: BookData, onOpen: (ExpenseEntity) -> Unit, onBack: () -> Unit) {
  val focus = remember { FocusRequester() }
  androidx.compose.runtime.LaunchedEffect(Unit) { focus.requestFocus() }
  val c = nivi
  var q by rememberSaveable { mutableStateOf("") }
  var filters by rememberSaveable { mutableStateOf(SearchFilters()) }
  var showFilters by rememberSaveable { mutableStateOf(false) }
  val today = LocalDate.now(zone)
  val results = remember(data, q, filters) {
    val needle = q.trim().lowercase()
    data.spending.filter { e ->
      filters.matches(e, e.spentAt.localDate(), today) &&
        (needle.isEmpty() || listOfNotNull(e.notes, data.category(e.categoryId)?.name, data.source(e.sourceId)?.name,
          data.mode(e.paymentModeId)?.name, data.account(e.accountId)?.name).plus(e.tags).any { it.lowercase().contains(needle) })
    }
  }
  val total = results.sumOf { it.amount }

  LazyColumn(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().imePadding(), contentPadding = PaddingValues(bottom = Space.xxl)) {
    item {
      BackBar("Search", onBack)
      Row(Modifier.padding(horizontal = Space.lg), verticalAlignment = Alignment.CenterVertically) {
        Row(
          // A pill, so it pairs with the round filter button beside it.
          Modifier.weight(1f).clip(RoundedCornerShape(percent = 50)).background(c.surface).padding(horizontal = Space.lg, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Lucide.Search, contentDescription = null, tint = c.text2, modifier = Modifier.size(20.dp))
          Box(Modifier.weight(1f).padding(start = Space.md)) {
            // The hint sits inside the field, so a screen reader reads it as the empty field's name.
            BasicTextField(q, { q = it }, singleLine = true, textStyle = NiviType.body.copy(color = c.text1),
              cursorBrush = SolidColor(c.brand), modifier = Modifier.fillMaxWidth().focusRequester(focus),
              decorationBox = { field -> Box { if (q.isEmpty()) Text("Notes, places, tags, accounts", style = NiviType.body, color = c.text3); field() } })
          }
        }
        // A round ink button at the end of the field, with a count of the filters that are on.
        Box(Modifier.padding(start = Space.sm).size(52.dp).pressable({ showFilters = true }).clip(CircleShape).background(c.brand),
          contentAlignment = Alignment.Center) {
          Icon(Lucide.SlidersHorizontal, contentDescription = if (filters.active > 0) "Filters, ${filters.active} on" else "Filters", tint = c.onBrand)
          if (filters.active > 0) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp).clip(CircleShape).background(c.bg), contentAlignment = Alignment.Center) {
            Text(filters.active.toString(), style = NiviType.micro, color = c.text1)
          }
        }
      }
      // One line saying what is applied, so the list never looks wrong for a hidden reason.
      Row(Modifier.padding(start = Space.lg, end = Space.sm, top = Space.md), verticalAlignment = Alignment.CenterVertically) {
        Text(summary(filters, data), style = NiviType.caption, color = c.text2, modifier = Modifier.weight(1f))
        if (filters != SearchFilters()) Text("Clear", style = NiviType.bodyStrong, color = c.brand,
          modifier = Modifier.pressable({ filters = SearchFilters() }).padding(Space.sm))
      }
      com.nivi.app.ui.components.RCard(Modifier.padding(Space.lg).fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
          Stat("Total", money(total), Modifier.weight(1f))
          Stat("Entries", results.size.toString(), Modifier.weight(1f))
          Stat("Average", money(if (results.isEmpty()) 0 else total / results.size), Modifier.weight(1f))
        }
      }
    }
    if (results.isEmpty()) item { EmptyNote("Nothing here", "Try another word, or change the filters.", icon = Lucide.SearchX) }
    itemsIndexed(results, key = { _, e -> e.id }) { i, e ->
      ExpenseRow(e, data, { onOpen(e) }, modifier = Modifier.animateItem().grouped(i, results.size), tone = c.surface)
    }
  }

  if (showFilters) FilterDialog(filters, data, today, onApply = { filters = it; showFilters = false }, onDismiss = { showFilters = false })
}

private val dayFmt = DateTimeFormatter.ofPattern("d MMM yyyy")

// Two categories can each have an "Online" source, so a repeated name gets its category added.
private fun sourceLabel(id: UUID, data: BookData): String? {
  val s = data.source(id) ?: return null
  val repeated = data.sources.count { it.name.equals(s.name, ignoreCase = true) } > 1
  return data.category(s.categoryId)?.name?.takeIf { repeated }?.let { "${s.name} ($it)" } ?: s.name
}

private fun summary(f: SearchFilters, data: BookData): String {
  val parts = mutableListOf(
    if (f.range == Range.CUSTOM) "${f.from?.format(dayFmt) ?: "Start"} to ${f.to?.format(dayFmt) ?: "today"}" else f.range.label,
  )
  fun names(ids: Set<UUID>, name: (UUID) -> String?) = ids.mapNotNull(name).let { if (it.size > 2) "${it.size} picked" else it.joinToString(" or ") }
  if (f.categories.isNotEmpty()) parts += names(f.categories) { data.category(it)?.name }
  if (f.sources.isNotEmpty()) parts += names(f.sources) { sourceLabel(it, data) }
  if (f.modes.isNotEmpty()) parts += names(f.modes) { data.mode(it)?.name }
  if (f.accounts.isNotEmpty()) parts += names(f.accounts) { data.account(it)?.name }
  if (f.minPaise != null || f.maxPaise != null) parts += "${f.minPaise?.let { money(it) } ?: "₹0"} to ${f.maxPaise?.let { money(it) } ?: "any"}"
  return parts.joinToString(", ")
}

/** The popup in the middle of the screen. Changes apply only on "Show", so Cancel keeps the old filters. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterDialog(start: SearchFilters, data: BookData, today: LocalDate, onApply: (SearchFilters) -> Unit, onDismiss: () -> Unit) {
  val c = nivi
  var f by remember { mutableStateOf(start) }
  var min by remember { mutableStateOf(start.minPaise?.let { (it / 100).toString() } ?: "") }
  var max by remember { mutableStateOf(start.maxPaise?.let { (it / 100).toString() } ?: "") }
  var pickDates by remember { mutableStateOf(false) }
  val draft = f.copy(minPaise = min.toLongOrNull()?.times(100), maxPaise = max.toLongOrNull()?.times(100))
  val count = data.spending.count { draft.matches(it, it.spentAt.localDate(), today) }

  Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
    Column(Modifier.padding(Space.lg).fillMaxWidth().heightIn(max = 640.dp).clip(RoundedCornerShape(Radius.sheet)).background(c.surface)) {
      Row(Modifier.padding(start = Space.xl, end = Space.sm, top = Space.lg), verticalAlignment = Alignment.CenterVertically) {
        Text("Filters", style = NiviType.sheetTitle, color = c.text1, modifier = Modifier.weight(1f))
        Text("Reset", style = NiviType.bodyStrong, color = c.brand, modifier = Modifier.pressable({ f = SearchFilters(); min = ""; max = "" }).padding(Space.md))
      }
      Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = Space.xl)) {
        Section("Dates")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
          Range.entries.forEach { r -> Chip(if (r == Range.CUSTOM && f.range == Range.CUSTOM) summary(SearchFilters(range = r, from = f.from, to = f.to), data) else r.label, f.range == r) {
            if (r == Range.CUSTOM) pickDates = true else f = f.copy(range = r, from = null, to = null)
          } }
        }
        MultiPick("Category", data.categories.map { it.id to it.name }, f.categories) { f = f.copy(categories = it) }
        val srcs = data.sources.filter { s -> f.categories.isEmpty() || s.categoryId == null || s.categoryId in f.categories }
        MultiPick("Where", srcs.map { it.id to (sourceLabel(it.id, data) ?: it.name) }, f.sources) { f = f.copy(sources = it) }
        MultiPick("Paid via", data.modes.map { it.id to it.name }, f.modes) { f = f.copy(modes = it) }
        MultiPick("Paid from", data.accounts.map { it.id to it.name }, f.accounts) { f = f.copy(accounts = it) }
        Section("Amount in rupees")
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
          InputBox(min, { min = it.filter(Char::isDigit).take(8) }, "From", Modifier.weight(1f), number = true)
          InputBox(max, { max = it.filter(Char::isDigit).take(8) }, "To", Modifier.weight(1f), number = true)
        }
        Spacer(Modifier.height(Space.lg))
      }
      Row(Modifier.padding(Space.lg), verticalAlignment = Alignment.CenterVertically) {
        Text("Cancel", style = NiviType.bodyStrong, color = c.text2, modifier = Modifier.pressable(onDismiss).padding(horizontal = Space.lg, vertical = Space.md))
        PrimaryButton(if (count == 1) "Show 1 expense" else "Show $count expenses", { onApply(draft) }, Modifier.weight(1f))
      }
    }
  }

  if (pickDates) {
    val utc = { d: LocalDate? -> d?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli() }
    val todayUtc = utc(today)!!
    val state = rememberDateRangePickerState(initialSelectedStartDateMillis = utc(f.from), initialSelectedEndDateMillis = utc(f.to),
      selectableDates = object : androidx.compose.material3.SelectableDates { override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayUtc })
    DatePickerDialog(
      onDismissRequest = { pickDates = false },
      confirmButton = { TextButton({
        val day = { ms: Long? -> ms?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() } }
        f = f.copy(range = Range.CUSTOM, from = day(state.selectedStartDateMillis), to = day(state.selectedEndDateMillis))
        pickDates = false
      }, enabled = state.selectedStartDateMillis != null) { Text("Done") } },
      dismissButton = { TextButton({ pickDates = false }) { Text("Cancel") } },
    ) { DateRangePicker(state, Modifier.heightIn(max = 520.dp), title = { Text("From and to", style = NiviType.title, modifier = Modifier.padding(start = Space.xl, top = Space.lg)) }) }
  }
}

@Composable
private fun Section(text: String) {
  Text(text, style = NiviType.caption, color = nivi.text2, modifier = Modifier.padding(top = Space.lg, bottom = Space.sm))
}

/** Chips that can each be on or off. None picked means "any". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiPick(title: String, options: List<Pair<UUID, String>>, picked: Set<UUID>, onChange: (Set<UUID>) -> Unit) {
  if (options.isEmpty()) return
  Section(if (picked.isEmpty()) "$title, any" else "$title, ${picked.size} picked")
  FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
    options.forEach { (id, name) -> Chip(name, id in picked) { onChange(if (id in picked) picked - id else picked + id) } }
  }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
  Column(modifier) {
    Text(label, style = NiviType.caption, color = nivi.text2)
    com.nivi.app.ui.theme.FitText(value, NiviType.title, nivi.text1)
  }
}
