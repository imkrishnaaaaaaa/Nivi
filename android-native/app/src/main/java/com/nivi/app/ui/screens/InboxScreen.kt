package com.nivi.app.ui.screens

import com.nivi.app.ui.components.Feel
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.CheckCheck
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Bell
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nivi.app.NiviApplication
import com.nivi.app.ui.components.BackBar
import com.nivi.app.ui.components.EmptyNote
import com.nivi.app.ui.components.IconButton
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.components.whenLabel
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.launch

/** The bell list: tap to mark read, the cross deletes with Undo, the double tick marks all read. */
@Composable
fun InboxScreen(toast: ToastState, onBack: () -> Unit) {
  val c = nivi
  val money = NiviApplication.instance.container.money
  val flow = remember { money.notes() }
  val loaded by flow.collectAsStateWithLifecycle(null)
  val notes = loaded ?: emptyList()
  val scope = rememberCoroutineScope()
  Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
    BackBar("Notifications", onBack) {
      if (notes.any { it.readAt == null }) IconButton(Lucide.CheckCheck, "Mark all read", { scope.launch { money.readAll() } }, tint = c.brand)
    }
    if (loaded == null) Box(Modifier.fillMaxWidth().padding(Space.xxl), contentAlignment = Alignment.Center) { com.nivi.app.ui.components.Spinner() }
    else if (notes.isEmpty()) EmptyNote("All clear", "Budget alerts and credit score reminders show up here.", icon = Lucide.Bell)
    LazyColumn(contentPadding = PaddingValues(bottom = Space.xxl)) {
      itemsIndexed(notes, key = { _, n -> n.id }) { i, n ->
        val unread = n.readAt == null
        Row(
          Modifier.animateItem().fillMaxWidth().grouped(i, notes.size).pressable({ if (unread) scope.launch { money.markRead(n) } })
            .background(c.surface).padding(start = Space.lg, top = Space.md, bottom = Space.md),
          verticalAlignment = Alignment.Top,
        ) {
          Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(if (unread) c.brand else c.surface))
          Column(Modifier.weight(1f).padding(horizontal = Space.md)) {
            Text(n.title, style = if (unread) NiviType.bodyStrong else NiviType.body, color = c.text1)
            if (n.body.isNotBlank()) Text(n.body, style = NiviType.body, color = c.text2)
            Text(whenLabel(n.createdAt.toEpochMilliseconds()), style = NiviType.caption, color = c.text3, modifier = Modifier.padding(top = Space.xs))
          }
          IconButton(Lucide.X, "Delete", {
            scope.launch {
              money.deleteNote(n)
              toast.show("Deleted", "Undo" to { money.restoreNote(n) }, feel = Feel.WARNING)
            }
          }, tint = c.text3)
        }
      }
    }
  }
}
