package com.nivi.app.ui.shell

import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Locks the app behind the phone's own screen lock: fingerprint, face, pattern, PIN or password.
 * Nivi never sees or stores any of them. The phone checks and only answers yes or no.
 */
object AppLock {
  const val AWAY_MS = 60_000L
  // Weak biometrics include most face unlock. The phone's pattern, PIN or password is the fallback.
  private const val AUTH = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

  private val _locked = MutableStateFlow(false)
  val locked: StateFlow<Boolean> = _locked
  // Process start counts as "away for long", so a fresh open always locks.
  private var hiddenAt: Long? = null
  // The unlock sheet hides the app on some phones. That must not count as leaving it.
  private var prompting = false

  fun shouldLock(enabled: Boolean, available: Boolean, hiddenAtMs: Long?, nowMs: Long) =
    enabled && available && (hiddenAtMs == null || nowMs - hiddenAtMs >= AWAY_MS)

  private fun prefs(ctx: Context) = ctx.getSharedPreferences("ui", Context.MODE_PRIVATE)
  fun enabled(ctx: Context) = prefs(ctx).getBoolean("app_lock", true)

  /** False when the phone has no screen lock set, so there is nothing to unlock with. */
  fun available(ctx: Context) = BiometricManager.from(ctx).canAuthenticate(AUTH) == BiometricManager.BIOMETRIC_SUCCESS

  fun setEnabled(activity: FragmentActivity, on: Boolean) {
    prefs(activity).edit().putBoolean("app_lock", on).apply()
    hideFromRecents(activity)
  }

  /** Keeps balances out of the Recent apps preview while the lock is on. Screenshots still work. */
  fun hideFromRecents(activity: FragmentActivity) {
    if (Build.VERSION.SDK_INT >= 33) activity.setRecentsScreenshotEnabled(!(enabled(activity) && available(activity)))
  }

  fun onStart(activity: FragmentActivity, signedIn: Boolean) {
    if (prompting) return
    if (_locked.value && !(enabled(activity) && available(activity))) _locked.value = false
    val lockNow = !_locked.value && signedIn &&
      shouldLock(enabled(activity), available(activity), hiddenAt, SystemClock.elapsedRealtime())
    if (lockNow) { _locked.value = true; unlock(activity) }
  }

  fun onStop() { if (!prompting) hiddenAt = SystemClock.elapsedRealtime() }

  fun unlock(activity: FragmentActivity) = prompt(activity, "Use your fingerprint, face, pattern or PIN") { _locked.value = false }

  /** Shows the phone's unlock sheet. [onOk] runs only after a real unlock. A cancel keeps things as they are. */
  fun prompt(activity: FragmentActivity, subtitle: String, onOk: () -> Unit) {
    if (prompting || activity.supportFragmentManager.isStateSaved) return
    prompting = true
    val callback = object : BiometricPrompt.AuthenticationCallback() {
      override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { prompting = false; onOk() }
      override fun onAuthenticationError(code: Int, msg: CharSequence) {
        prompting = false
        // The screen lock was removed while the sheet was up. Locking now would shut the owner out.
        if (!available(activity)) _locked.value = false
      }
    }
    BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback).authenticate(
      BiometricPrompt.PromptInfo.Builder().setTitle("Unlock Nivi").setSubtitle(subtitle).setAllowedAuthenticators(AUTH).build(),
    )
  }
}

/** Covers the app while locked. The app stays open under it, so a half typed entry is not lost. */
@Composable
fun LockScreen() {
  val c = nivi
  val activity = LocalContext.current as FragmentActivity
  // Back leaves the app instead of reaching the screens under the cover.
  androidx.activity.compose.BackHandler { activity.moveTaskToBack(true) }
  Column(
    Modifier.fillMaxSize().background(c.bg)
      // Eats every tap, so nothing under the cover can be pressed.
      .clickable(remember { MutableInteractionSource() }, indication = null) {}
      .padding(horizontal = Space.xl),
    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    NiviMark(72.dp, c.brand)
    Text("Nivi is locked", style = NiviType.title, color = c.text1, modifier = Modifier.padding(top = Space.xl))
    Text("Unlock with your fingerprint, face, pattern or PIN.", style = NiviType.body, color = c.text2, textAlign = TextAlign.Center,
      modifier = Modifier.padding(top = Space.sm))
    PrimaryButton("Unlock", { AppLock.unlock(activity) }, Modifier.fillMaxWidth().padding(top = Space.xl))
  }
}
