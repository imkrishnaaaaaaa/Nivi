package com.nivi.app.ui.shell

import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.CirclePlus
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Wallet
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import com.nivi.app.ui.components.glassStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nivi.app.NiviApplication
import com.nivi.app.data.SyncState
import com.nivi.app.data.local.entity.AccountEntity
import com.nivi.app.data.local.entity.ExpenseEntity
import com.nivi.app.data.session.Session
import com.nivi.app.ui.components.IconButton
import com.nivi.app.ui.components.ToastHost
import com.nivi.app.ui.components.ToastState
import com.nivi.app.ui.components.during
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.screens.AccountSheet
import com.nivi.app.ui.screens.AddScreen
import com.nivi.app.ui.screens.ExpenseSheet
import com.nivi.app.ui.screens.InboxScreen
import com.nivi.app.ui.screens.MoneyScreen
import com.nivi.app.ui.screens.ScoreSheet
import com.nivi.app.ui.screens.SearchScreen
import com.nivi.app.ui.screens.ReviewScreen
import com.nivi.app.ui.screens.SettingsScreen
import com.nivi.app.ui.screens.StatsScreen
import com.nivi.app.ui.screens.rememberBookData
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.ThemeMode
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.launch

private data class Tab(val label: String, val icon: ImageVector)
// Add sits in the middle so the most used action stays under the thumb. Khata and Ask AI join only once they exist.
private val TABS = listOf(Tab("Home", Lucide.House), Tab("Add", Lucide.CirclePlus), Tab("Money", Lucide.Wallet))
private const val ADD_TAB = 1
private enum class Overlay { SETTINGS, INBOX, SEARCH, REVIEW }

/** A full screen panel over the pages. It takes every touch, so a tap on its empty space never reaches the page below. */
@Composable
private fun Panel(content: @Composable () -> Unit) =
  Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }) { content() }

/** Set when an alert's notification is tapped. The shell opens the bell list and clears it. */
val openInbox = kotlinx.coroutines.flow.MutableStateFlow(false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(session: Session, theme: ThemeMode, onTheme: (ThemeMode) -> Unit) {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val money = NiviApplication.instance.container.money
  val data = rememberBookData(session.bookId)
  val pager = rememberPagerState { TABS.size }
  val still = com.nivi.app.ui.theme.reducedMotion()
  val scope = rememberCoroutineScope()
  val toast = remember { ToastState() }
  var editing by remember { mutableStateOf<ExpenseEntity?>(null) }
  // Set when the sheet checks a captured payment instead of editing a saved row.
  var editingDraft by remember { mutableStateOf<com.nivi.app.capture.Draft?>(null) }
  val pendingFlow = remember(session.bookId) { NiviApplication.instance.container.captures.pending() }
  val pendingDrafts by pendingFlow.collectAsStateWithLifecycle(emptyList())
  // Wrapped so "new account" (null inside) is different from "sheet closed" (null outside).
  var account by remember { mutableStateOf<Pair<AccountEntity?, Unit>?>(null) }
  // Same wrapping as account: Pair(null, Unit) means a new score, null means closed.
  var score by remember { mutableStateOf<Pair<com.nivi.app.data.local.entity.CreditScoreEntity?, Unit>?>(null) }
  var overlay by remember { mutableStateOf<Overlay?>(null) }
  val wantInbox by openInbox.collectAsStateWithLifecycle()
  LaunchedEffect(wantInbox) { if (wantInbox) { overlay = Overlay.INBOX; openInbox.value = false } }
  val sync by f.syncState.collectAsStateWithLifecycle()
  val notesFlow = remember(session.bookId) { money.notes() }
  val notes by notesFlow.collectAsStateWithLifecycle(emptyList())
  val unread = notes.count { it.readAt == null }
  val open: (ExpenseEntity) -> Unit = { editing = it; editingDraft = null }
  // Reads the bank logos saved on the phone, then fetches missing ones from the private bucket.
  LaunchedEffect(Unit) { NiviApplication.instance.container.logos.refresh() }
  val glass = remember { HazeState() }
  val density = androidx.compose.ui.platform.LocalDensity.current
  var navHeight by remember { mutableStateOf(88.dp) }
  var headerHeight by remember { mutableStateOf(64.dp) }
  // Home greets by first name. The email is never shown here, so a sign in without a name keeps the app name.
  val greeting = session.name?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }?.let { "Hi, $it" } ?: "Nivi"


  androidx.compose.runtime.CompositionLocalProvider(com.nivi.app.ui.components.LocalToast provides toast) {
  Box(Modifier.fillMaxSize().background(c.bg)) {
    // The bars float over the pages so lists scroll under their glass. Pages pad their top and end by the bars' heights.
    // While a panel covers the pages, screen readers skip them, so focus can not wander behind the panel.
    Box(Modifier.fillMaxSize().then(if (overlay != null) Modifier.clearAndSetSemantics {} else Modifier)) {
      HorizontalPager(pager, Modifier.fillMaxSize().hazeSource(glass), beyondViewportPageCount = 1) { page ->
        val pad = PaddingValues(top = headerHeight, bottom = navHeight + Space.lg)
        // Swiping or tapping to another tab: the page leaving shrinks a little and fades, the one arriving fades in.
        // Read in the draw phase, so the swipe never recomposes the pages.
        Box(Modifier.graphicsLayer {
          if (still) return@graphicsLayer
          val away = kotlin.math.abs(pager.currentPage - page + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
          alpha = 1f - 0.5f * away
          scaleX = 1f - 0.06f * away
          scaleY = scaleX
        }) {
          androidx.compose.runtime.CompositionLocalProvider(com.nivi.app.ui.components.LocalTabActive provides (pager.currentPage == page)) {
          when (page) {
            1 -> AddScreen(data, toast, pad) { account = null to Unit }
            2 -> MoneyScreen(data, pad, { account = it to Unit }, { score = it to Unit }, toast, open)
            else -> {
              val pull = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
              PullToRefreshBox(
                isRefreshing = sync is SyncState.Running,
                onRefresh = { scope.launch { toast.during("Syncing…", "Synced") { f.syncOrThrow() } } },
                state = pull,
                // The spinner starts below the header, not hidden under it.
                indicator = {
                  androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(pull, sync is SyncState.Running,
                    Modifier.align(Alignment.TopCenter).padding(top = headerHeight))
                },
              ) {
                StatsScreen(data, open, { overlay = Overlay.SEARCH }, pendingDrafts.size, { overlay = Overlay.REVIEW },
                  { scope.launch { pager.animateScrollToPage(ADD_TAB, animationSpec = Motion.pill()) } },
                  { scope.launch { pager.animateScrollToPage(2, animationSpec = Motion.pill()) } }, pad)
              }
            }
          }
          }
        }
      }
      // The header floats too. Its glass has the page colour, so it looks plain until a list scrolls under it.
      Row(Modifier.align(Alignment.TopCenter).hazeEffect(glass, glassStyle(c, c.bg)).onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
        .statusBarsPadding().fillMaxWidth().padding(start = Space.lg, end = Space.sm, top = Space.sm, bottom = Space.sm), verticalAlignment = Alignment.CenterVertically) {
        Text(if (pager.currentPage == 0) greeting else TABS[pager.currentPage].label, style = NiviType.headline, color = c.text1, modifier = Modifier.weight(1f))
        Box {
          IconButton(Lucide.Bell, if (unread > 0) "$unread unread ${if (unread == 1) "notification" else "notifications"}" else "Notifications", { overlay = Overlay.INBOX })
          if (unread > 0) Box(
            Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(18.dp).clip(CircleShape).background(c.danger),
            contentAlignment = Alignment.Center,
          ) { Text(if (unread > 9) "9+" else unread.toString(), style = NiviType.micro, color = c.bg) }
        }
        // 48 dp touch area around a 36 dp avatar.
        Box(Modifier.size(48.dp).pressable({ overlay = Overlay.SETTINGS }).semantics { contentDescription = "Settings" }, contentAlignment = Alignment.Center) {
          Box(Modifier.size(36.dp).clip(CircleShape).background(c.brandTint), contentAlignment = Alignment.Center) {
            Text((session.name ?: session.email).take(1).uppercase(), style = NiviType.bodyStrong, color = c.brand)
          }
        }
      }
      BottomNav(
        pager.currentPage + pager.currentPageOffsetFraction, glass,
        Modifier.align(Alignment.BottomCenter).onSizeChanged { navHeight = with(density) { it.height.toDp() } },
      ) { i -> scope.launch { pager.animateScrollToPage(i, animationSpec = Motion.pill()) } }
    }

    AnimatedVisibility(
      overlay == Overlay.SEARCH,
      enter = slideInVertically(tween(Motion.PAGE, easing = Motion.EaseOut)) { it / 6 } + fadeIn(tween(Motion.SMALL)),
      exit = slideOutVertically(tween(Motion.SMALL)) { it / 6 } + fadeOut(tween(Motion.SMALL)),
    ) { Panel { SearchScreen(data, open) { overlay = null } } }
    AnimatedVisibility(
      overlay == Overlay.REVIEW,
      enter = slideInVertically(tween(Motion.PAGE, easing = Motion.EaseOut)) { it / 6 } + fadeIn(tween(Motion.SMALL)),
      exit = slideOutVertically(tween(Motion.SMALL)) { it / 6 } + fadeOut(tween(Motion.SMALL)),
    ) { Panel { ReviewScreen(data, toast, { e, d -> editing = e; editingDraft = d }) { overlay = null } } }
    AnimatedVisibility(
      overlay == Overlay.SETTINGS || overlay == Overlay.INBOX,
      enter = slideInHorizontally(tween(Motion.PAGE, easing = Motion.EaseOut)) { it },
      exit = slideOutHorizontally(tween(Motion.SMALL)) { it },
    ) {
      Panel {
        if (overlay == Overlay.INBOX) InboxScreen(toast) { overlay = null }
        else SettingsScreen(session, data, theme, onTheme, toast) { overlay = null }
      }
    }
    if (overlay != null) BackHandler { overlay = null }
    // Last in the box so the capsule shows above Settings, Search and the bell list too.
    ToastHost(toast, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = Space.sm))
  }
  editing?.let { e -> ExpenseSheet(e, data, toast, editingDraft) { editing = null; editingDraft = null } }
  account?.let { (a, _) -> AccountSheet(a, toast) { account = null } }
  score?.let { (s, _) -> ScoreSheet(s, toast) { score = null } }
  }
}

/** A frosted glass pill: the page shows through, blurred. The pill follows the pager while swiping. */
@Composable
private fun BottomNav(position: Float, glass: HazeState, modifier: Modifier, onTab: (Int) -> Unit) {
  val c = nivi
  // A soft fade under the pill, so page text never shows sharp in the strip below it.
  val fade = androidx.compose.ui.graphics.Brush.verticalGradient(0f to Color.Transparent, 0.55f to c.bg.copy(alpha = 0.85f), 1f to c.bg)
  Box(modifier.fillMaxWidth().background(fade).navigationBarsPadding().padding(horizontal = Space.md, vertical = Space.sm)) {
    // Grows with large text, so the tab names never touch the edge.
    BoxWithConstraints(
      Modifier.fillMaxWidth().heightIn(min = 64.dp).shadow(16.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f))
        .clip(CircleShape).hazeEffect(glass, glassStyle(c)).border(1.dp, c.lineStrong, CircleShape),
    ) {
      val w = maxWidth / TABS.size
      // The ink pill follows the pager while swiping. Only the tab under it shows its name, like sample 1 in docs/UI_REVAMP.md.
      Box(Modifier.matchParentSize()) {
        Box(Modifier.offset(x = w * position).width(w).fillMaxHeight().padding(6.dp).clip(CircleShape).background(c.brand))
      }
      Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = Space.xs), verticalAlignment = Alignment.CenterVertically) {
        TABS.forEachIndexed { i, t ->
          val active = kotlin.math.abs(position - i) < 0.5f
          val tint by androidx.compose.animation.animateColorAsState(
            when { active -> c.onBrand; i == ADD_TAB -> c.text1; else -> c.text2 }, tween(Motion.PRESS), label = "tabTint")
          Row(
            Modifier.weight(1f).heightIn(min = 52.dp).pressable({ onTab(i) }, haptic = true, role = androidx.compose.ui.semantics.Role.Tab)
              .clearAndSetSemantics { contentDescription = t.label; selected = active },
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
          ) {
            // Add is a bit bigger, so it reads as the main action on every tab.
            Icon(t.icon, contentDescription = null, tint = tint, modifier = Modifier.size(if (i == ADD_TAB) 26.dp else 22.dp))
            AnimatedVisibility(
              active,
              enter = androidx.compose.animation.expandHorizontally(Motion.pill()) + fadeIn(tween(Motion.SMALL)),
              exit = androidx.compose.animation.shrinkHorizontally(Motion.pill()) + fadeOut(tween(Motion.PRESS)),
            ) {
              Text(t.label, style = NiviType.bodyStrong, color = tint, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = Space.sm))
            }
          }
        }
      }
    }
  }
}
