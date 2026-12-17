package com.nivi.app.ui.screens

import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Target
import com.composables.icons.lucide.Repeat
import com.composables.icons.lucide.Shapes
import com.composables.icons.lucide.BellRing
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Archive
import com.composables.icons.lucide.Vibrate
import com.composables.icons.lucide.Volume2
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.ScanLine
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.nivi.app.ui.components.RoundIcon
import com.nivi.app.ui.components.SlidingSwitch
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nivi.app.NiviApplication
import com.nivi.app.data.SyncState
import com.nivi.app.data.remote.str
import com.nivi.app.data.session.Session
import com.nivi.app.ui.components.BackBar
import com.nivi.app.ui.components.ChipRail
import com.nivi.app.ui.components.FieldLabel
import com.nivi.app.ui.components.IconButton
import com.nivi.app.ui.components.InputBox
import com.nivi.app.ui.components.NavRow
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.RCard
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.during
import com.nivi.app.ui.components.money
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.theme.Radius
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.ThemeMode
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.launch
import com.nivi.app.work.ReminderWorker
import java.util.UUID

private enum class Manager { BUDGETS, AUTOPAY, CATEGORIES, METHODS }

/** Same sections as the web app's Settings page, plus sync and appearance. */
@Composable
fun SettingsScreen(session: Session, data: BookData, theme: ThemeMode, onTheme: (ThemeMode) -> Unit, toast: ToastState, onBack: () -> Unit) {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val sync by f.syncState.collectAsStateWithLifecycle()
  val scope = rememberCoroutineScope()
  var open by remember { mutableStateOf<Manager?>(null) }
  var books by remember { mutableStateOf<List<Pair<UUID, String>>>(emptyList()) }
  var newBook by remember { mutableStateOf("") }
  LaunchedEffect(Unit) { books = runCatching { f.books() }.getOrDefault(emptyList()) }
  fun run(block: suspend () -> Unit) = scope.launch { runCatching { block() }.onFailure { toast.show(it.message ?: "Something went wrong") } }
  // Asked when the user turns on something that notifies, so the reason is clear. Android 13 and newer only.
  val context = androidx.compose.ui.platform.LocalContext.current
  val askNotify = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
  val ensureNotify = {
    if (android.os.Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
      askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
  }

  Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().verticalScroll(rememberScrollState())) {
    BackBar("Settings", onBack)
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(c.brandTint), contentAlignment = Alignment.Center) {
          Text((session.name ?: session.email).take(1).uppercase(), style = NiviType.title, color = c.brand)
        }
        Column(Modifier.padding(start = Space.lg)) {
          Text(session.name ?: "Your account", style = NiviType.bodyStrong, color = c.text1)
          Text(session.email, style = NiviType.caption, color = c.text2)
          when (session.provider) {
            "google" -> Text("Signed in with Google", style = NiviType.caption, color = c.text3)
            "email" -> Text("Signed in with email", style = NiviType.caption, color = c.text3)
          }
        }
      }
    }

    var update by remember { mutableStateOf(com.nivi.app.data.Updates.pending(com.nivi.app.data.Updates.saved(context))) }
    update?.let { r ->
      Spacer(Modifier.height(Space.lg))
      UpdateCard(r) { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(r.apkUrl))) }
    }

    FieldLabel("Books")
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
      ChipRail(books, { it.first.toString() == session.bookId }, { it.second }, { b -> run { f.switchBook(b.first); toast.show("Switched to ${b.second}") } }, edge = 0.dp)
      Row(Modifier.padding(top = Space.md), verticalAlignment = Alignment.CenterVertically) {
        InputBox(newBook, { newBook = it }, "New book name", Modifier.weight(1f))
        IconButton(Lucide.Plus, "Create book", {
          if (newBook.isNotBlank()) run { f.createBook(newBook); newBook = ""; books = f.books(); toast.show("Book created") }
        }, tint = c.brand)
      }
      Text("Categories belong to each book.", style = NiviType.caption, color = c.text3, modifier = Modifier.padding(top = Space.sm))
    }

    FieldLabel("Planning")
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth(), padding = PaddingValues(horizontal = Space.lg, vertical = Space.xs)) {
      NavRow("Budgets", "Monthly limit and per category limits", Lucide.Target) { open = Manager.BUDGETS }
      NavRow("Autopay", "Rent, SIPs and bills that repeat each month", Lucide.Repeat) { open = Manager.AUTOPAY }
      NavRow("Categories", "What the money was for, and the kinds inside", Lucide.Shapes) { open = Manager.CATEGORIES }
      // Payment methods are hidden: Add uses accounts instead (PRD_PLAN.md 13.24). MethodsSheet stays for SMS capture setup.
    }

    FieldLabel("Reminders")
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
      val money = NiviApplication.instance.container.money
      val flow = remember { money.settings() }
      val settings by flow.collectAsStateWithLifecycle(emptyList())
      val day = settings.firstOrNull { it.key == ReminderWorker.KEY_DAY }?.value?.toIntOrNull() ?: ReminderWorker.DEFAULT_DAY
      Row(Modifier.padding(bottom = Space.md), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(Lucide.BellRing, Modifier.padding(end = Space.md))
        Column {
          Text("Credit score check", style = NiviType.bodyStrong, color = c.text1)
          Text(if (day == 0) "Off. Pick a day to get a monthly reminder." else "On day $day of each month, a reminder to add your new score.",
            style = NiviType.caption, color = c.text2)
        }
      }
      // Bureaus now refresh several times a month, so one check a month is enough to see the trend.
      ChipRail(listOf(0, 1, 5, 10, 15, 20, 25), { it == day }, { if (it == 0) "Off" else it.toString() }, { d ->
        if (d != 0) ensureNotify()
        scope.launch { money.setSetting(ReminderWorker.KEY_DAY, d.toString()) }
      }, edge = 0.dp)
    }

    FieldLabel("Auto-capture")
    AutoCaptureCard()

    FieldLabel("Your data")
    // Backup is saved once a week on its own. The file is the escape hatch if the server data is ever lost.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var lastBackup by remember { mutableStateOf(com.nivi.app.data.Backup.last(ctx)) }
    var backingUp by remember { mutableStateOf(false) }
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth(), padding = PaddingValues(horizontal = Space.lg, vertical = Space.xs)) {
      NavRow(
        "Sync now",
        when (val s = sync) {
          SyncState.Idle -> "Not synced yet"
          SyncState.Running -> "Syncing…"
          is SyncState.Done -> "Synced at ${android.text.format.DateFormat.getTimeFormat(ctx).format(java.util.Date(s.at))}"
          is SyncState.Failed -> "Sync failed: ${s.message}"
        },
        Lucide.RefreshCw, chevron = false, hintColor = if (sync is SyncState.Failed) c.danger else c.text2,
      ) { if (sync !is SyncState.Running) scope.launch { toast.during("Syncing…", "Synced") { f.syncOrThrow() } } }
      NavRow(
        "Back up now",
        when {
          backingUp -> "Saving a backup…"
          lastBackup == null -> "No backup yet. One is saved each week."
          else -> "Last one ${java.text.DateFormat.getDateInstance().format(java.util.Date(lastBackup!!.first))}, in ${lastBackup!!.second}"
        },
        Lucide.Archive, chevron = false,
      ) {
        if (!backingUp) { backingUp = true; scope.launch {
          runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.nivi.app.data.Backup.run(ctx, com.nivi.app.NiviApplication.instance.container.localDatabase) } }
            .onSuccess { toast.show("Saved to $it"); lastBackup = com.nivi.app.data.Backup.last(ctx) }
            .onFailure { toast.show("Backup failed: ${it.message}") }
          backingUp = false
        } }
      }
    }

    FieldLabel("Security")
    val activity = androidx.activity.compose.LocalActivity.current as androidx.fragment.app.FragmentActivity
    val lockAvailable = remember { com.nivi.app.ui.shell.AppLock.available(context) }
    var lockOn by remember { mutableStateOf(lockAvailable && com.nivi.app.ui.shell.AppLock.enabled(context)) }
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth(), padding = PaddingValues(horizontal = Space.lg, vertical = Space.xs)) {
      SwitchRow(
        Lucide.Lock, "App lock",
        if (lockAvailable) "Asks for your fingerprint, face, pattern or PIN when you open Nivi, and after 1 minute away."
        else "Set a screen lock in your phone's settings first. Nivi uses that same lock.",
        lockOn,
      ) { want ->
        when {
          !lockAvailable -> toast.show("Set a screen lock in your phone's settings first")
          want -> { com.nivi.app.ui.shell.AppLock.setEnabled(activity, true); lockOn = true; toast.show("App lock is on") }
          // Turning it off needs an unlock, so someone holding an open phone cannot remove it.
          else -> com.nivi.app.ui.shell.AppLock.prompt(activity, "Unlock to turn off app lock") {
            com.nivi.app.ui.shell.AppLock.setEnabled(activity, false); lockOn = false; toast.show("App lock is off")
          }
        }
      }
    }

    FieldLabel("Appearance")
    SlidingSwitch(ThemeMode.entries, theme, { it.name.lowercase().replaceFirstChar(Char::uppercase) }, onTheme, Modifier.padding(horizontal = Space.lg))

    FieldLabel("Feedback")
    var haptics by remember { mutableStateOf(com.nivi.app.ui.components.Feedback.hapticsOn(context)) }
    var sounds by remember { mutableStateOf(com.nivi.app.ui.components.Feedback.soundsOn(context)) }
    val play = com.nivi.app.ui.components.rememberFeedback()
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth(), padding = PaddingValues(horizontal = Space.lg, vertical = Space.xs)) {
      SwitchRow(Lucide.Vibrate, "Haptics", "Small taps you feel on tabs, saves and deletes", haptics) {
        haptics = it; com.nivi.app.ui.components.Feedback.setHaptics(context, it)
        if (it) play(com.nivi.app.ui.components.Feel.TICK)
      }
      SwitchRow(Lucide.Volume2, "Sounds", "Soft sounds on save, delete and milestones. Silent when your phone is on silent or vibrate.", sounds) {
        sounds = it; com.nivi.app.ui.components.Feedback.setSounds(context, it)
        if (it) play(com.nivi.app.ui.components.Feel.SUCCESS)
      }
    }

    FieldLabel("About")
    var checking by remember { mutableStateOf(false) }
    var checkNote by remember { mutableStateOf<String?>(null) }
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth(), padding = PaddingValues(horizontal = Space.lg, vertical = Space.xs)) {
      NavRow(
        "Nivi ${com.nivi.app.BuildConfig.VERSION_NAME}",
        when {
          checking -> "Looking for updates…"
          checkNote != null -> checkNote!!
          update != null -> "Version ${update!!.version} is ready. See the top of this page."
          else -> "Tap to look for updates"
        },
        Lucide.Info, chevron = false,
      ) {
        if (!checking) { checking = true; scope.launch {
          checkNote = runCatching { com.nivi.app.data.Updates.check(context) }.fold(
            { update = com.nivi.app.data.Updates.pending(it); if (update == null) "You have the newest version" else null },
            { "Could not reach GitHub. Check your internet and try again." },
          )
          checking = false
        } }
      }
    }

    Spacer(Modifier.height(Space.xl))
    // Sign out wipes this phone, so it first uploads what it can and asks if anything is left.
    var leaving by remember { mutableStateOf(false) }
    var unsent by remember { mutableStateOf<Int?>(null) }
    RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth(), padding = PaddingValues(horizontal = Space.lg, vertical = Space.md), onClick = {
      if (!leaving) { leaving = true; scope.launch {
        val n = runCatching { f.unsentCount() }.getOrDefault(-1); leaving = false
        if (n == 0) { f.signOut(); onBack() } else unsent = n
      } }
    }) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(Lucide.LogOut, Modifier.padding(end = Space.md), tint = c.danger)
        Text("Sign out", style = NiviType.bodyStrong, color = c.danger, modifier = Modifier.weight(1f))
        if (leaving) com.nivi.app.ui.components.Spinner(c.danger, 16.dp)
      }
    }
    unsent?.let { n ->
      com.nivi.app.ui.components.ConfirmDialog(
        "Sign out and delete unsent items?",
        if (n > 0) "$n ${if (n == 1) "item on this phone is" else "items on this phone are"} not uploaded yet. Signing out deletes them for good."
        else "Could not check for items that are not uploaded yet. Signing out may delete some for good.",
        "Sign out anyway", { f.signOut(); onBack() }, { unsent = null },
      )
    }
    Spacer(Modifier.height(Space.lg).navigationBarsPadding())
  }

  when (open) {
    Manager.BUDGETS -> BudgetsSheet(data, toast, ensureNotify) { open = null }
    Manager.AUTOPAY -> AutopaySheet(data, toast) { open = null }
    Manager.CATEGORIES -> CategoriesSheet(data, toast) { open = null }
    Manager.METHODS -> MethodsSheet(data, toast) { open = null }
    null -> Unit
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Sheet(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
  val c = nivi
  com.nivi.app.ui.components.NiviSheet(onClose, rememberModalBottomSheetState(skipPartiallyExpanded = true)) { top, scroll ->
    Column(Modifier.navigationBarsPadding().imePadding().verticalScroll(scroll).padding(top = top).padding(bottom = Space.lg)) {
      Text(title, style = NiviType.sheetTitle, color = c.text1, modifier = Modifier.padding(horizontal = Space.lg))
      content()
    }
  }
}

@Composable
private fun BudgetsSheet(data: BookData, toast: ToastState, ensureNotify: () -> Unit, onClose: () -> Unit) {
  val f = NiviApplication.instance.container.finance
  val scope = rememberCoroutineScope()
  // Paise are kept, so a limit set on the web with paise is saved back unchanged.
  val drafts = remember { mutableStateMapOf<UUID?, String>().apply { put(null, amountText(data.overallBudget)); data.budgets.forEach { put(it.categoryId, amountText(it.monthlyLimit)) } } }
  var threshold by remember { mutableStateOf(data.budgets.firstOrNull()?.alertThresholdPct ?: 80) }
  var busy by remember { mutableStateOf(false) }
  Sheet("Budgets", onClose) {
    FieldLabel("Monthly limit for everything")
    InputBox(drafts[null] ?: "", { drafts[null] = cleanAmount(it, drafts[null] ?: "") }, "Like 40000", Modifier.padding(horizontal = Space.lg), number = true)
    FieldLabel("Alert me at")
    ChipRail(listOf(50, 70, 80, 90), { it == threshold }, { "$it%" }, { threshold = it })
    FieldLabel("Per category, leave empty for no limit")
    Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
      data.categories.forEach { cat ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(cat.name, style = NiviType.body, color = nivi.text1, modifier = Modifier.weight(1f))
          InputBox(drafts[cat.id] ?: "", { drafts[cat.id] = cleanAmount(it, drafts[cat.id] ?: "") }, "No limit", Modifier.weight(1f), number = true)
        }
      }
      Spacer(Modifier.height(Space.sm))
      PrimaryButton("Save budgets", enabled = !busy, loading = busy, onClick = {
        if (busy) return@PrimaryButton
        busy = true
        ensureNotify()
        scope.launch {
          runCatching { f.saveBudgets(drafts.mapValues { limitPaise(it.value) }, threshold) }
            .onSuccess { toast.show("Budgets saved"); onClose() }.onFailure { busy = false; toast.show(it.message ?: "Save failed") }
        }
      })
    }
  }
}

@Composable
private fun AutopaySheet(data: BookData, toast: ToastState, onClose: () -> Unit) {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val scope = rememberCoroutineScope()
  var items by remember { mutableStateOf<List<kotlinx.serialization.json.JsonObject>>(emptyList()) }
  var name by remember { mutableStateOf("") }
  var amount by remember { mutableStateOf("") }
  var cat by remember { mutableStateOf(data.categories.firstOrNull()?.id) }
  var day by remember { mutableStateOf("1") }
  var failed by remember { mutableStateOf(false) }
  var loading by remember { mutableStateOf(true) }
  var adding by remember { mutableStateOf(false) }
  var askDelete by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
  askDelete?.let { (what, go) -> com.nivi.app.ui.components.ConfirmDialog("Delete $what?", "It stops being logged each month. Expenses already logged stay.", "Delete", go) { askDelete = null } }
  suspend fun reload() { runCatching { f.autopay() }.onSuccess { items = it; failed = false }.onFailure { failed = true }; loading = false }
  LaunchedEffect(Unit) { reload() }
  fun run(block: suspend () -> Unit) = scope.launch { runCatching { block(); reload() }.onFailure { toast.show(it.message ?: "Needs internet") } }
  Sheet("Autopay", onClose) {
    Text("These are logged as expenses on their day each month, automatically.", style = NiviType.caption, color = c.text3, modifier = Modifier.padding(horizontal = Space.lg))
    if (loading) Box(Modifier.fillMaxWidth().padding(Space.xl), contentAlignment = Alignment.Center) { com.nivi.app.ui.components.Spinner() }
    if (failed) Text("Could not load autopay. It needs the internet. Close and open again to retry.", style = NiviType.body, color = c.danger, modifier = Modifier.padding(Space.lg))
    items.forEach { i ->
      val active = i.str("active") == "true"
      Row(Modifier.fillMaxWidth().padding(start = Space.lg, top = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).pressable({ run { f.saveAutopay(i.str("id"), i.str("name") ?: "", com.nivi.app.data.FinanceRepository.paise(i.str("amount")),
          UUID.fromString(i.str("category_id")), i.str("day_of_month")?.toIntOrNull() ?: 1, !active) } })) {
          Text(i.str("name") ?: "", style = NiviType.bodyStrong, color = if (active) c.text1 else c.text3)
          Text("${money(com.nivi.app.data.FinanceRepository.paise(i.str("amount")))} on day ${i.str("day_of_month")}, ${if (active) "on" else "paused, tap to resume"}",
            style = NiviType.caption, color = c.text2)
        }
        IconButton(Lucide.X, "Delete ${i.str("name")}", { askDelete = (i.str("name") ?: "this autopay") to { run { f.deleteAutopay(i.str("id")!!) } } }, tint = c.text3)
      }
    }
    FieldLabel("New autopay", required = true)
    Column(Modifier.padding(horizontal = Space.lg), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
      InputBox(name, { name = it }, "Name, like Rent")
      Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        // The keypad rule: 7 rupee digits and 2 paise digits, so "1.999" or a huge number never gets in.
        InputBox(amount, { amount = cleanAmount(it, amount) }, "Amount", Modifier.weight(1f), number = true)
        InputBox(day, { day = it.filter(Char::isDigit).take(2) }, "Day", Modifier.weight(1f), number = true)
      }
    }
    Spacer(Modifier.height(Space.sm))
    ChipRail(data.categories, { it.id == cat }, { it.name }, { cat = it.id })
    val paise = toPaise(amount)
    val d = day.toIntOrNull()?.takeIf { it in 1..28 }
    PrimaryButton(
      when { name.isBlank() -> "Enter a name"; paise <= 0 -> "Enter an amount"; d == null -> "Day must be 1 to 28"; else -> "Add autopay" },
      enabled = name.isNotBlank() && paise > 0 && d != null && cat != null, modifier = Modifier.padding(Space.lg),
      loading = adding,
      onClick = {
        // One tap is one autopay: a second tap while saving would log the bill twice a month.
        if (!adding) { adding = true; scope.launch {
          runCatching { f.saveAutopay(null, name, paise, cat!!, d!!, true); name = ""; amount = ""; reload(); toast.show("Autopay added") }
            .onFailure { toast.show(it.message ?: "Needs internet") }
          adding = false
        } }
      },
    )
  }
}

/** A setting that is on or off. The whole row is the tap target, so the small switch is not the only way in. */
@Composable
private fun SwitchRow(icon: ImageVector, title: String, hint: String, on: Boolean, onChange: (Boolean) -> Unit) {
  val c = nivi
  Row(
    Modifier.fillMaxWidth().pressable({ onChange(!on) }, role = androidx.compose.ui.semantics.Role.Switch)
      .padding(vertical = Space.md),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    RoundIcon(icon, Modifier.padding(end = Space.md))
    Column(Modifier.weight(1f).padding(end = Space.md)) {
      Text(title, style = NiviType.bodyStrong, color = c.text1)
      Text(hint, style = NiviType.caption, color = c.text2)
    }
    androidx.compose.material3.Switch(
      on, null,
      colors = androidx.compose.material3.SwitchDefaults.colors(
        checkedTrackColor = c.brand, checkedThumbColor = c.onBrand, checkedBorderColor = c.brand,
        uncheckedTrackColor = c.surface3, uncheckedThumbColor = c.text2, uncheckedBorderColor = c.lineStrong,
      ),
    )
  }
}

/**
 * The one coloured card in Settings, so a waiting update is hard to miss. It borrows the chart colours,
 * the only colours the app uses outside logos. White text passes 4.5 to 1 on both ends of the blend.
 */
@Composable
private fun UpdateCard(r: com.nivi.app.data.Release, onDownload: () -> Unit) {
  val from = androidx.compose.ui.graphics.Color(0xFF2F6BFF)
  val to = androidx.compose.ui.graphics.Color(0xFF8A4DFF)
  val white = androidx.compose.ui.graphics.Color.White
  Column(
    Modifier.padding(horizontal = Space.lg).fillMaxWidth().clip(RoundedCornerShape(Radius.card))
      .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(from, to))).padding(Space.lg),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(Modifier.size(40.dp).clip(CircleShape).background(white.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(Lucide.Download, null, tint = white, modifier = Modifier.size(20.dp))
      }
      Column(Modifier.padding(start = Space.md)) {
        Text("Nivi ${r.version} is ready", style = NiviType.title, color = white)
        Text("You have ${com.nivi.app.BuildConfig.VERSION_NAME}", style = NiviType.caption, color = white)
      }
    }
    if (r.notes.isNotBlank()) Text(r.notes, style = NiviType.body, color = white, modifier = Modifier.padding(top = Space.md))
    Box(
      Modifier.padding(top = Space.lg).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(Radius.control)).background(white)
        .pressable(onDownload, role = androidx.compose.ui.semantics.Role.Button),
      contentAlignment = Alignment.Center,
    ) { Text("Download update", style = NiviType.bodyStrong, color = from) }
    Text("Android installs it over this app. Your data stays.", style = NiviType.caption, color = white,
      modifier = Modifier.padding(top = Space.sm).fillMaxWidth(), textAlign = TextAlign.Center)
  }
}

/**
 * Captured payments need the separate Nivi Capture app (PRD_PLAN.md 13.4). This shows whether it works,
 * the steps this phone still needs, and which apps it watches. Steps come from the phone itself.
 */
@Composable
private fun AutoCaptureCard() {
  val c = nivi
  val context = androidx.compose.ui.platform.LocalContext.current
  val scope = rememberCoroutineScope()
  val captures = NiviApplication.instance.container.captures
  var helper by remember { mutableStateOf(com.nivi.app.capture.Helper.status(context)) }
  // Coming back from the helper or from system settings is when something changed, so read again then.
  androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
    helper = com.nivi.app.capture.Helper.status(context)
    // A helper installed again starts with every app on, so it gets this book's switches back.
    if (helper.readable) scope.launch { captures.pushWatchList() }
    onPauseOrDispose { }
  }
  val steps = com.nivi.app.capture.SetupSteps.steps(android.os.Build.MANUFACTURER, android.os.Build.VERSION.SDK_INT, helper)
  val release = remember { com.nivi.app.data.Updates.saved(context) }
  val day = 24 * 60 * 60 * 1000L
  val quietDays = if (helper.lastSaved > 0) ((System.currentTimeMillis() - helper.lastSaved) / day).toInt() else 0
  fun open(url: String) = runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) }

  RCard(Modifier.padding(horizontal = Space.lg).fillMaxWidth()) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      RoundIcon(Lucide.ScanLine, Modifier.padding(end = Space.md))
      Column(Modifier.weight(1f)) {
        Text("Payments from SMS and apps", style = NiviType.bodyStrong, color = c.text1)
        Text(when {
          !helper.installed -> "Needs the Nivi Capture app. The steps are below."
          !helper.readable -> "Nivi Capture can not talk to this Nivi."
          steps.isNotEmpty() -> "Almost ready. ${steps.size} ${if (steps.size == 1) "step" else "steps"} left."
          helper.lastSaved == 0L -> "On. Nothing caught yet."
          else -> "On. Last payment caught " + android.text.format.DateUtils.getRelativeTimeSpanString(helper.lastSaved) + "."
        }, style = NiviType.caption, color = c.text2)
      }
    }
    // A phone that stops background apps can quietly stop the helper. Days of silence are the only sign.
    if (steps.isEmpty() && quietDays >= 3) Text(
      "Nothing caught for $quietDays days. If you paid since, a battery setting may have stopped Nivi Capture. Set its battery use to \"No restrictions\".",
      style = NiviType.caption, color = c.warning, modifier = Modifier.padding(top = Space.md),
    )
    steps.forEachIndexed { i, step ->
      Row(Modifier.padding(top = Space.md)) {
        Text("${i + 1}.", style = NiviType.bodyStrong, color = c.text2, modifier = Modifier.padding(end = Space.sm))
        Text(step, style = NiviType.body, color = c.text1)
      }
    }
    val newer = helper.installed && release?.helperVersion != null &&
      com.nivi.app.data.Updates.isNewer(release.helperVersion, helper.version ?: "0.0.0")
    if (newer) Text("Nivi Capture ${release!!.helperVersion} is out. Install it over this one.", style = NiviType.caption, color = c.text2, modifier = Modifier.padding(top = Space.md))
    val url = release?.helperUrl
    Row(Modifier.padding(top = Space.md), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
      if ((!helper.installed || newer) && url != null) PrimaryButton("Get Nivi Capture", { open(url) }, Modifier.weight(1f))
      if (helper.installed) com.nivi.app.ui.components.SecondaryButton("Open Nivi Capture", {
        context.packageManager.getLaunchIntentForPackage(com.nivi.app.capture.Helper.PACKAGE)?.let(context::startActivity)
      }, Modifier.weight(1f))
    }
    if (!helper.installed && url == null) Text("The download link shows here after Nivi checks for updates in About.",
      style = NiviType.caption, color = c.text3, modifier = Modifier.padding(top = Space.sm))

    // The switches live in Nivi, so the helper never needs an update to watch a new app.
    val flow = remember { captures.sources() }
    val sources by flow.collectAsStateWithLifecycle(emptyList())
    val on = sources.filter { it.channel == "notification" }.associate { it.pattern to it.enabled }
    val apps = com.nivi.app.capture.PaymentApps.all
    var showApps by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = Space.md).pressable({ showApps = !showApps }).padding(vertical = Space.sm), verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text("Apps to watch", style = NiviType.bodyStrong, color = c.text1)
        Text("${apps.count { on[it.first] ?: true }} of ${apps.size} on", style = NiviType.caption, color = c.text2)
      }
      androidx.compose.material3.Icon(if (showApps) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = if (showApps) "Hide apps" else "Show apps", tint = c.text3)
    }
    if (showApps) apps.forEach { (pkg, name) ->
      val enabled = on[pkg] ?: true
      Row(
        Modifier.fillMaxWidth().pressable({ scope.launch { captures.setWatched(pkg, !enabled) } }, role = androidx.compose.ui.semantics.Role.Switch).padding(vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(name, style = NiviType.body, color = c.text1, modifier = Modifier.weight(1f))
        androidx.compose.material3.Switch(
          enabled, null,
          colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedTrackColor = c.brand, checkedThumbColor = c.onBrand, checkedBorderColor = c.brand,
            uncheckedTrackColor = c.surface3, uncheckedThumbColor = c.text2, uncheckedBorderColor = c.lineStrong,
          ),
        )
      }
    }
  }
}
