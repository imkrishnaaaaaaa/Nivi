package com.nivi.app

import android.content.Intent
import android.os.Bundle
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
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.nivi.app.ui.shell.AppLock
import com.nivi.app.ui.screens.LoginScreen
import com.nivi.app.ui.shell.AppShell
import com.nivi.app.ui.theme.DarkColors
import com.nivi.app.ui.theme.LightColors
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.NiviTheme
import com.nivi.app.ui.theme.ThemeMode
import kotlinx.coroutines.launch

// A FragmentActivity because the phone's unlock sheet is built on fragments.
class MainActivity : FragmentActivity() {
  private val container get() = NiviApplication.instance.container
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
    AppLock.hideFromRecents(this)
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
            val locked by AppLock.locked.collectAsStateWithLifecycle()
            // Asked once, after the welcome story, so update and reminder alerts can reach the owner. Android 13 and newer.
            val askNotify = androidx.activity.compose.rememberLauncherForActivityResult(
              androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
            androidx.compose.runtime.LaunchedEffect(storySeen, locked) {
              if (storySeen && !locked && android.os.Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("notify_asked", false) &&
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                prefs.edit().putBoolean("notify_asked", true).apply()
                askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
              }
            }
            androidx.compose.foundation.layout.Box {
              // Hidden from screen readers while the story or the lock covers it, so they read only what is on top.
              androidx.compose.foundation.layout.Box(if (storySeen && !locked) Modifier else Modifier.clearAndSetSemantics {}) {
                AppShell(s, theme) { theme = it; prefs.edit().putString("theme", it.name).apply(); applyBars() }
              }
              if (!storySeen) androidx.compose.foundation.layout.Box(if (locked) Modifier.clearAndSetSemantics {} else Modifier) {
                com.nivi.app.ui.shell.WelcomeStory {
                  prefs.edit().putBoolean("story_seen", true).apply()
                  storySeen = true
                }
              }
              if (locked) com.nivi.app.ui.shell.LockScreen()
            }
          } else {
            val notice by container.finance.notice.collectAsStateWithLifecycle()
            LoginScreen(busy, error ?: notice) { if (!busy) { error = null; lifecycleScope.launch { googleSignIn() } } }
          }
        }
        }
      }
    }
  }

  // The phone's own Google account sheet first. The browser page is the fallback when the phone has no Google
  // services, or when this app is not yet registered with Google (an Android OAuth client with its SHA-1).
  private suspend fun googleSignIn() {
    val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
    if (clientId.isBlank()) return browserSignIn()
    val (raw, hashed) = container.supabase.newNonce()
    val option = com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption.Builder(clientId).setNonce(hashed).build()
    busy = true
    // The account sheet belongs to this screen, so it runs here. The server step after it does not.
    val token = try {
      val cred = androidx.credentials.CredentialManager.create(this)
        .getCredential(this, androidx.credentials.GetCredentialRequest.Builder().addCredentialOption(option).build()).credential
      val google = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
      if (cred !is androidx.credentials.CustomCredential || cred.type != google.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) return browserSignIn()
      google.createFrom(cred.data).idToken
    } catch (e: androidx.credentials.exceptions.GetCredentialCancellationException) {
      // Closed the sheet on purpose. Nothing to say.
      busy = false; return
    } catch (e: androidx.credentials.exceptions.GetCredentialException) {
      android.util.Log.w("Nivi", "Google sheet failed, using the browser: ${e.type}")
      return browserSignIn()
    } catch (e: kotlinx.coroutines.CancellationException) {
      busy = false; throw e
    } catch (e: Exception) {
      error = e.message ?: "Sign-in failed"; busy = false; return
    }
    exchange { container.finance.signInWithGoogleToken(token, raw) }
  }

  // Runs on the app's scope, not this screen's. Turning the phone rebuilds the screen, and a cancel after the
  // one-time code was used would leave the person signed out with a code that no longer works.
  private fun exchange(block: suspend () -> Unit) {
    busy = true
    NiviApplication.scope.launch {
      runCatching { block() }.onFailure { if (it !is kotlinx.coroutines.CancellationException) error = it.message ?: "Sign-in failed" }
      busy = false
    }
  }

  private fun browserSignIn() {
    busy = false
    CustomTabsIntent.Builder().build().launchUrl(this, container.supabase.googleSignInUrl())
  }

  override fun onStart() {
    super.onStart()
    AppLock.onStart(this, signedIn = container.sessionStore.session.value?.bookId != null)
  }

  override fun onStop() {
    super.onStop()
    AppLock.onStop()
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
    // Opening from Recent apps replays the first tap's intent, so only a fresh tap opens the bell.
    val fromRecents = (intent?.flags ?: 0) and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
    if (!fromRecents && intent?.getBooleanExtra(com.nivi.app.work.Notifier.OPEN_INBOX, false) == true) {
      // Used once, so a later rotation or return to the app does not open the bell again.
      intent.removeExtra(com.nivi.app.work.Notifier.OPEN_INBOX)
      com.nivi.app.ui.shell.openInbox.value = true
    }
    val data = intent?.data
    if (data != null && data.toString().startsWith(container.supabase.redirect)) {
      val code = data.getQueryParameter("code")
      val err = data.getQueryParameter("error_description")
      if (code == null) { error = err ?: "Sign-in was cancelled."; return }
      exchange { container.finance.completeSignIn(code) }
      return
    }
  }

  private companion object {
    // Kept outside the screen, so a sign-in that is running still shows after the phone turns.
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
  }
}
