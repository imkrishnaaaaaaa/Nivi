package com.nivi.app.ui.components

import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.X
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** "Today, 11:50 am" style label for a moment in local time. */
fun whenLabel(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String {
  val t = Instant.ofEpochMilli(ms).atZone(zone)
  val today = LocalDate.now(zone)
  val day = when (t.toLocalDate()) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> t.format(DateTimeFormatter.ofPattern(if (t.year == today.year) "EEE, d MMM" else "d MMM yyyy"))
  }
  return day + ", " + t.format(DateTimeFormatter.ofPattern("h:mm a")).lowercase()
}

/**
 * Tap to pick a date, then a time. Future dates are blocked, since an expense cannot happen later.
 * ms is null while the user has not picked, which means "now" at save time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhenPicker(ms: Long?, onPick: (Long?) -> Unit, modifier: Modifier = Modifier, floating: Boolean = false) {
  val c = nivi
  val zone = ZoneId.systemDefault()
  var step by remember { mutableStateOf(0) } // 0 closed, 1 date, 2 time
  var pickedDay by remember { mutableStateOf<LocalDate?>(null) }
  val shown = ms ?: System.currentTimeMillis()

  if (floating) Row(
    // Small pill that floats over the options, so the time is always one tap away.
    modifier.shadow(6.dp, CircleShape).clip(CircleShape).background(c.surface).pressable({ step = 1 })
      .padding(start = Space.md, end = if (ms == null) Space.md else Space.xs, top = Space.sm, bottom = Space.sm),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(Lucide.Clock, contentDescription = "Change date and time", tint = c.brand, modifier = Modifier.size(18.dp))
    Text(if (ms == null) "Now" else whenLabel(ms), style = NiviType.caption, color = c.text1, modifier = Modifier.padding(start = Space.xs))
    if (ms != null) Icon(Lucide.X, contentDescription = "Back to now", tint = c.text3,
      modifier = Modifier.padding(start = Space.xs).size(40.dp).clip(CircleShape).pressable({ onPick(null) }).padding(11.dp))
  } else Row(
    modifier.padding(horizontal = Space.lg).fillMaxWidth().pressable({ step = 1 }).clip(RoundedCornerShape(Radius.control))
      .background(c.surface).padding(horizontal = Space.lg, vertical = Space.md),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(Lucide.CalendarDays, contentDescription = null, tint = c.brand, modifier = Modifier.size(20.dp))
    Text(if (ms == null) "Now" else whenLabel(ms), style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.weight(1f).padding(start = Space.md))
    if (ms != null) Text("Reset", style = NiviType.caption, color = c.brand, modifier = Modifier.pressable({ onPick(null) }).padding(Space.xs))
  }

  if (step == 1) {
    val todayUtc = LocalDate.now(zone).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    val state = rememberDatePickerState(
      initialSelectedDateMillis = Instant.ofEpochMilli(shown).atZone(zone).toLocalDate().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
      selectableDates = object : SelectableDates { override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayUtc },
    )
    DatePickerDialog(
      onDismissRequest = { step = 0 },
      confirmButton = { TextButton({ pickedDay = state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }; step = 2 }) { Text("Next") } },
      dismissButton = { TextButton({ step = 0 }) { Text("Cancel") } },
    ) { DatePicker(state) }
  }
  if (step == 2) {
    val now = Instant.ofEpochMilli(shown).atZone(zone)
    val state = rememberTimePickerState(now.hour, now.minute, is24Hour = false)
    AlertDialog(
      onDismissRequest = { step = 0 },
      confirmButton = {
        TextButton({
          val day = pickedDay ?: LocalDate.now(zone)
          val picked = LocalDateTime.of(day, java.time.LocalTime.of(state.hour, state.minute)).atZone(zone).toInstant().toEpochMilli()
          // A time later than now on today's date is clamped to now.
          onPick(minOf(picked, System.currentTimeMillis()))
          step = 0
        }) { Text("Done") }
      },
      dismissButton = { TextButton({ step = 0 }) { Text("Cancel") } },
      text = { TimePicker(state) },
    )
  }
}
