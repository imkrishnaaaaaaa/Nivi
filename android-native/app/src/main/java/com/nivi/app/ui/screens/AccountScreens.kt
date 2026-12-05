package com.nivi.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.LockOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MailCheck
import com.nivi.app.BuildConfig
import com.nivi.app.NiviApplication
import com.nivi.app.ui.components.Feel
import com.nivi.app.ui.components.IconButton
import com.nivi.app.ui.components.InputBox
import com.nivi.app.ui.components.PrimaryButton
import com.nivi.app.ui.components.SecondaryButton
import com.nivi.app.ui.components.pressable
import com.nivi.app.ui.components.rememberFeedback
import com.nivi.app.ui.shell.NiviMark
import com.nivi.app.ui.shell.StoryReel
import com.nivi.app.ui.shell.introEnter
import com.nivi.app.ui.shell.introMark
import com.nivi.app.ui.theme.Motion
import com.nivi.app.ui.theme.NiviType
import com.nivi.app.ui.theme.Space
import com.nivi.app.ui.theme.reducedMotion
import com.nivi.app.ui.theme.nivi
import kotlinx.coroutines.launch

private enum class AuthMode { SIGN_IN, SIGN_UP, FORGOT }

private fun validEmail(e: String) = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(e.trim())

/**
 * Sign in, create account and forgot password, all on one screen with the text at the bottom.
 * Switching mode keeps the email box in place and slides the other boxes in or out, so it reads as one page changing shape.
 * Google sign-in opens a browser tab. Email sign-in talks to Supabase directly.
 */
@Composable
fun LoginScreen(googleBusy: Boolean, googleError: String?, onGoogle: () -> Unit) {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val scope = rememberCoroutineScope()
  val play = rememberFeedback()
  var mode by rememberSaveable { mutableStateOf(AuthMode.SIGN_IN) }
  var email by rememberSaveable { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirm by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }
  var info by remember { mutableStateOf<String?>(null) }
  var sent by remember { mutableStateOf(false) }
  var fails by remember { mutableIntStateOf(0) }
  val shownError = error ?: googleError
  fun go(m: AuthMode) { mode = m; error = null; info = null; sent = false; password = ""; confirm = "" }
  fun run(block: suspend () -> Unit) {
    if (busy) return
    busy = true; error = null; info = null
    scope.launch {
      runCatching { block() }.onFailure { error = it.message ?: "Something went wrong"; fails++; play(Feel.WARNING) }
      busy = false
    }
  }
  val blocker = when {
    !validEmail(email) -> "Enter your email"
    mode == AuthMode.SIGN_IN && password.isEmpty() -> "Enter your password"
    mode == AuthMode.SIGN_UP && password.length < 8 -> "Password needs 8 or more characters"
    mode == AuthMode.SIGN_UP && password != confirm -> "Passwords do not match"
    else -> null
  }

  Column(
    Modifier.fillMaxSize().background(c.bg).systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = Space.xl),
    verticalArrangement = Arrangement.Bottom,
  ) {
    StoryReel(Modifier.weight(1f).padding(top = Space.lg, bottom = Space.xl))
    AnimatedVisibility(mode == AuthMode.FORGOT, enter = morphIn(), exit = morphOut()) {
      IconButton(Lucide.ArrowLeft, "Back to sign in", { go(AuthMode.SIGN_IN) })
    }
    NiviMark(52.dp, c.text1, Modifier.padding(bottom = Space.lg).introMark())
    Text("Nivi", style = NiviType.hero, color = c.text1, modifier = Modifier.introEnter(0).then(if (BuildConfig.DEBUG)
      Modifier.pressable({ scope.launch { f.startDemo() } }) else Modifier))
    AnimatedContent(mode, Modifier.introEnter(1).padding(top = Space.sm, bottom = Space.xl), label = "subtitle",
      transitionSpec = { fadeIn(tween(Motion.SMALL, Motion.PRESS)) togetherWith fadeOut(tween(Motion.PRESS)) },
    ) { m ->
      Text(
        when (m) {
          AuthMode.SIGN_IN -> "Every rupee, logged and understood."
          AuthMode.SIGN_UP -> "Create your account. Your data stays safe in it."
          AuthMode.FORGOT -> "We will email you a link to set a new password. Open it on this phone."
        },
        style = NiviType.body, color = c.text2,
      )
    }
    Column(Modifier.introEnter(2).shake(fails)) {
      InputBox(email, { email = it.trim() }, "Email", email = true)
      AnimatedVisibility(mode != AuthMode.FORGOT, enter = morphIn(), exit = morphOut()) {
        InputBox(password, { password = it }, if (mode == AuthMode.SIGN_UP) "Password, 8 or more characters" else "Password",
          Modifier.padding(top = Space.sm), password = true)
      }
      AnimatedVisibility(mode == AuthMode.SIGN_UP, enter = morphIn(), exit = morphOut()) {
        InputBox(confirm, { confirm = it }, "Type the password again", Modifier.padding(top = Space.sm), password = true)
      }
      AnimatedVisibility(mode == AuthMode.SIGN_IN, Modifier.align(Alignment.End), enter = morphIn(), exit = morphOut()) {
        Text("Forgot password?", style = NiviType.bodyStrong, color = c.text1,
          modifier = Modifier.padding(top = Space.sm).pressable({ go(AuthMode.FORGOT) }).padding(vertical = Space.sm))
      }
    }
    Spacer(Modifier.height(Space.md))
    shownError?.let { ErrorLine(it) }
    // The envelope flies up from the button that sent it, so the eye follows it to the message.
    AnimatedVisibility(sent, enter = slideInVertically(Motion.bounce()) { it * 2 } + scaleIn(Motion.bounce(), 0.5f) + fadeIn(tween(Motion.SMALL))) {
      Badge(Lucide.MailCheck, Modifier.padding(bottom = Space.md))
    }
    info?.let { Text(it, style = NiviType.bodyStrong, color = c.text1, modifier = Modifier.padding(bottom = Space.md).semantics { liveRegion = LiveRegionMode.Polite }) }
    PrimaryButton(
      modifier = Modifier.introEnter(3),
      text = when {
        blocker != null -> blocker
        mode == AuthMode.SIGN_IN -> "Sign in"
        mode == AuthMode.SIGN_UP -> "Create account"
        else -> "Send reset link"
      },
      enabled = blocker == null && !busy, loading = busy,
      onClick = {
        when (mode) {
          AuthMode.SIGN_IN -> run { f.signInWithPassword(email, password) }
          AuthMode.SIGN_UP -> run {
            if (!f.signUp(email, password)) { go(AuthMode.SIGN_IN); info = "Check your inbox and open the link to confirm. Then sign in here." }
          }
          AuthMode.FORGOT -> run {
            f.sendPasswordReset(email)
            info = "If an account exists for $email, a reset link is on its way."
            sent = true; play(Feel.SUCCESS)
          }
        }
      },
    )
    AnimatedVisibility(mode != AuthMode.FORGOT, enter = morphIn(), exit = morphOut()) {
      Column {
        Spacer(Modifier.height(Space.md))
        SecondaryButton("Continue with Google", onGoogle, Modifier.introEnter(4), enabled = !busy, loading = googleBusy)
        Row(Modifier.introEnter(5).fillMaxWidth().padding(vertical = Space.lg), horizontalArrangement = Arrangement.Center) {
          Text(if (mode == AuthMode.SIGN_IN) "New here? " else "Have an account? ", style = NiviType.body, color = c.text2)
          Text(if (mode == AuthMode.SIGN_IN) "Create an account" else "Sign in", style = NiviType.bodyStrong, color = c.text1,
            modifier = Modifier.pressable({ go(if (mode == AuthMode.SIGN_IN) AuthMode.SIGN_UP else AuthMode.SIGN_IN) }))
        }
      }
    }
    if (mode == AuthMode.FORGOT) Spacer(Modifier.height(Space.xxl))
  }
}

/** Shown after a reset link signs the user in. The app opens only once a new password is saved. */
@Composable
fun NewPasswordScreen() {
  val c = nivi
  val f = NiviApplication.instance.container.finance
  val scope = rememberCoroutineScope()
  val play = rememberFeedback()
  var password by remember { mutableStateOf("") }
  var confirm by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }
  var fails by remember { mutableIntStateOf(0) }
  // Closes on tap and opens again if the save fails, so the lock always shows what really happened.
  var shut by remember { mutableStateOf(false) }
  val blocker = when { password.length < 8 -> "Password needs 8 or more characters"; password != confirm -> "Passwords do not match"; else -> null }
  Column(
    Modifier.fillMaxSize().background(c.bg).systemBarsPadding().imePadding().padding(horizontal = Space.xl),
    verticalArrangement = Arrangement.Bottom,
  ) {
    AnimatedContent(shut, Modifier.padding(bottom = Space.lg), label = "lock",
      transitionSpec = { (scaleIn(Motion.bounce(), 0.6f) + fadeIn(tween(Motion.PRESS))) togetherWith fadeOut(tween(Motion.PRESS)) },
    ) { s -> Badge(if (s) Lucide.Lock else Lucide.LockOpen) }
    Text("Set a new password", style = NiviType.amount, color = c.text1)
    Text("You opened a reset link. Pick a password you have not used here before.", style = NiviType.body, color = c.text2,
      modifier = Modifier.padding(top = Space.sm, bottom = Space.xl))
    Column(Modifier.shake(fails)) {
      InputBox(password, { password = it }, "New password, 8 or more characters", password = true)
      Spacer(Modifier.height(Space.sm))
      InputBox(confirm, { confirm = it }, "Type it again", password = true)
    }
    Spacer(Modifier.height(Space.md))
    error?.let { ErrorLine(it) }
    PrimaryButton(blocker ?: "Save password", enabled = blocker == null && !busy, loading = busy, onClick = {
      if (busy) return@PrimaryButton
      busy = true; error = null; shut = true; play(Feel.TICK)
      scope.launch {
        runCatching { f.setNewPassword(password) }
          .onSuccess { play(Feel.SUCCESS) }
          .onFailure { error = it.message ?: "Could not save"; shut = false; fails++; play(Feel.WARNING) }
        busy = false
      }
    })
    Text("Sign out", style = NiviType.bodyStrong, color = c.text2,
      modifier = Modifier.align(Alignment.CenterHorizontally).pressable({ f.signOut() }).padding(Space.lg))
    Spacer(Modifier.height(Space.lg))
  }
}

private fun morphIn() = expandVertically(Motion.pill()) + fadeIn(tween(Motion.SMALL, Motion.PRESS))
private fun morphOut() = shrinkVertically(Motion.pill()) + fadeOut(tween(Motion.PRESS))

/** A round grey badge with one line icon, for the envelope and the lock. */
@Composable
private fun Badge(icon: ImageVector, modifier: Modifier = Modifier) {
  Box(modifier.size(64.dp).clip(CircleShape).background(nivi.surface2), contentAlignment = Alignment.Center) {
    Icon(icon, contentDescription = null, tint = nivi.text1, modifier = Modifier.size(28.dp))
  }
}

/** Errors use bold ink and an icon instead of red, so the app stays black and white and the message still stands out. */
@Composable
private fun ErrorLine(text: String) {
  Row(Modifier.padding(bottom = Space.md).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
    Icon(Lucide.CircleAlert, contentDescription = null, tint = nivi.text1, modifier = Modifier.size(16.dp))
    Spacer(Modifier.width(Space.sm))
    Text(text, style = NiviType.caption.copy(fontWeight = FontWeight.Bold), color = nivi.text1)
  }
}

/** Shakes side to side each time [count] goes up, like a head saying no. Still with "Remove animations" on. */
@Composable
private fun Modifier.shake(count: Int): Modifier {
  val x = remember { Animatable(0f) }
  val still = reducedMotion()
  LaunchedEffect(count) {
    if (count == 0 || still) return@LaunchedEffect
    for (to in listOf(14f, -11f, 8f, -5f, 2f, 0f)) x.animateTo(to, tween(50))
  }
  return graphicsLayer { translationX = x.value * density }
}
