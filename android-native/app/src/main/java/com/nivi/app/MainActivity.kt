package com.nivi.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.nivi.app.ui.screens.LoginScreen
import com.nivi.app.ui.shell.AppShell
import com.nivi.app.ui.theme.DarkColors
import com.nivi.app.ui.theme.LightColors
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.NiviTheme
import com.nivi.app.ui.theme.ThemeMode
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val container get() = NiviApplication.instance.container
  private var busy by mutableStateOf(false)
  private var error by mutableStateOf<String?>(null)
  private var theme by mutableStateOf(ThemeMode.SYSTEM)

  // Asks for the phone's fastest refresh rate (90 or 120 Hz) at the same resolution, so scrolling and
  // animations run as smooth as the screen allows. It costs some battery while the app is open.
  private fun useFastestScreenMode() {
    if (android.os.Build.VERSION.SDK_INT < 30) return
    val d = display ?: return
    val best = d.supportedModes.filter { it.physicalWidth == d.mode.physicalWidth && it.physicalHeight == d.mode.physicalHeight }
      .maxByOrNull { it.refreshRate } ?: return
    window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val prefs = getSharedPreferences("ui", MODE_PRIVATE)
    theme = ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name)!!)
    applyBars()
    useFastestScreenMode()
    // Only on a fresh start. After a rotation the same intent would send a used sign-in code again.
    if (savedInstanceState == null) handle(intent)
    if (container.sessionStore.session.value != null) container.finance.syncInBackground()
    setContent {
      NiviTheme(theme) {
        val session by container.sessionStore.session.collectAsStateWithLifecycle()
        com.nivi.app.ui.shell.Intro(signedIn = session?.bookId != null) {
        Crossfade(session?.bookId != null, animationSpec = tween(Motion.PAGE), label = "auth") { signedIn ->
          val s = session
          val newPassword by container.finance.needsNewPassword.collectAsStateWithLifecycle()
          if (signedIn && s != null && newPassword) {
            com.nivi.app.ui.screens.NewPasswordScreen()
          } else if (signedIn && s != null) {
            var storySeen by remember { mutableStateOf(prefs.getBoolean("story_seen", false)) }
            androidx.compose.foundation.layout.Box {
              // Hidden from screen readers while the story covers it, so they read only the story.
              androidx.compose.foundation.layout.Box(if (storySeen) Modifier else Modifier.clearAndSetSemantics {}) {
                AppShell(s, theme) { theme = it; prefs.edit().putString("theme", it.name).apply(); applyBars() }
              }
              if (!storySeen) com.nivi.app.ui.shell.WelcomeStory {
                prefs.edit().putBoolean("story_seen", true).apply()
                storySeen = true
              }
            }
          } else {
            val notice by container.finance.notice.collectAsStateWithLifecycle()
            LoginScreen(busy, error ?: notice) {
              error = null
              CustomTabsIntent.Builder().build().launchUrl(this, container.supabase.googleSignInUrl())
            }
          }
        }
        }
      }
    }
  }

  private fun applyBars() {
    val dark = when (theme) { ThemeMode.DARK -> true; ThemeMode.LIGHT -> false; ThemeMode.SYSTEM -> (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES }
    val bg = (if (dark) DarkColors else LightColors).bg.toArgb()
    val style = if (dark) SystemBarStyle.dark(bg) else SystemBarStyle.light(bg, bg)
    enableEdgeToEdge(style, style)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handle(intent)
  }

  private fun handle(intent: Intent?) {
    val data = intent?.data
    if (data != null && data.toString().startsWith(container.supabase.redirect)) {
      val code = data.getQueryParameter("code")
      val err = data.getQueryParameter("error_description")
      if (code == null) { error = err ?: "Sign-in was cancelled."; return }
      busy = true
      lifecycleScope.launch {
        runCatching { container.finance.completeSignIn(code) }.onFailure { error = it.message ?: "Sign-in failed" }
        busy = false
      }
      return
    }
  }
}
