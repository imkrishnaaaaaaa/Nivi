package com.nivi.app.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.nivi.app.R

/** What the phone should feel like for an action. Sounds play only for the last three, never on every tap. */
enum class Feel { TICK, CLICK, SUCCESS, WARNING, CELEBRATE }

/**
 * Haptics and sounds in one place, so the Settings switches cover every screen.
 * Haptics go through the view, which needs no vibrate permission and follows the phone's own touch feedback setting.
 */
object Feedback {
  private const val PREFS = "ui"
  private var pool: SoundPool? = null
  private val ids = mutableMapOf<Feel, Int>()

  fun hapticsOn(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("haptics", true)
  fun soundsOn(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("sounds", true)
  fun setHaptics(ctx: Context, on: Boolean) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("haptics", on).apply()
  fun setSounds(ctx: Context, on: Boolean) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("sounds", on).apply()

  /** Loads the sounds once. Loading is quick but not instant, so this runs when the first screen draws, not on the first save. */
  fun warmUp(ctx: Context) {
    if (pool != null) return
    val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    val p = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attrs).build()
    ids[Feel.SUCCESS] = p.load(ctx.applicationContext, R.raw.feel_success, 1)
    ids[Feel.WARNING] = p.load(ctx.applicationContext, R.raw.feel_warning, 1)
    ids[Feel.CELEBRATE] = p.load(ctx.applicationContext, R.raw.feel_celebrate, 1)
    pool = p
  }

  fun play(view: View, feel: Feel) {
    val ctx = view.context
    if (hapticsOn(ctx)) haptic(view, feel)
    if (soundsOn(ctx)) sound(ctx, feel)
  }

  private fun haptic(view: View, feel: Feel) {
    val newer = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    val c = when (feel) {
      Feel.TICK -> HapticFeedbackConstants.CLOCK_TICK
      Feel.CLICK -> HapticFeedbackConstants.VIRTUAL_KEY
      Feel.SUCCESS, Feel.CELEBRATE -> if (newer) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
      Feel.WARNING -> if (newer) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
    }
    view.performHapticFeedback(c)
    // A second beat makes an achievement feel bigger than a normal save.
    if (feel == Feel.CELEBRATE) view.postDelayed({ view.performHapticFeedback(c) }, 140)
  }

  private fun sound(ctx: Context, feel: Feel) {
    val id = ids[feel] ?: return
    // Silent and vibrate modes mean the person asked for no sound.
    val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
    pool?.play(id, 0.7f, 0.7f, 1, 0, 1f)
  }
}

/** Returns a function that plays a feel from the current screen. */
@Composable
fun rememberFeedback(): (Feel) -> Unit {
  val view = LocalView.current
  return remember(view) { Feedback.warmUp(view.context); { feel: Feel -> Feedback.play(view, feel) } }
}
