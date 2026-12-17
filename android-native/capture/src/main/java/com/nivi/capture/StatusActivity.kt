package com.nivi.capture

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateUtils
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** The helper's only screen: is it allowed to read, and when did it last catch something. */
class StatusActivity : Activity() {
  private lateinit var sms: TextView
  private lateinit var notes: TextView
  private lateinit var last: TextView
  private lateinit var smsButton: Button
  private lateinit var notesButton: Button

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val pad = (24 * resources.displayMetrics.density).toInt()
    fun text(size: Float) = TextView(this).apply { textSize = size; setPadding(0, pad / 2, 0, pad / 2) }
    sms = text(16f); notes = text(16f); last = text(14f)
    smsButton = Button(this).apply {
      text = "Allow SMS"
      setOnClickListener { requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS), 1) }
    }
    notesButton = Button(this).apply {
      text = "Open notification access"
      setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }
    setContentView(LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(pad, pad * 2, pad, pad)
      addView(text(22f).apply { text = "Nivi Capture" })
      addView(text(14f).apply { text = "Catches bank SMS and payment app alerts and passes them to Nivi. Nothing leaves this phone from here." })
      addView(sms); addView(smsButton); addView(notes); addView(notesButton); addView(last)
    })
  }

  override fun onResume() {
    super.onResume()
    val smsOn = checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
    // The system keeps allowed listeners in this setting. Reading it needs no permission.
    val notesOn = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty().contains(packageName)
    sms.text = if (smsOn) "SMS: allowed" else "SMS: not allowed yet"
    notes.text = if (notesOn) "Payment app alerts: allowed" else "Payment app alerts: not allowed yet"
    smsButton.visibility = if (smsOn) View.GONE else View.VISIBLE
    notesButton.visibility = if (notesOn) View.GONE else View.VISIBLE
    val at = CaptureStore.lastSaved(this)
    last.text = if (at == 0L) "Nothing caught yet." else "Last caught: " + DateUtils.getRelativeTimeSpanString(at)
  }

  override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    onResume()
  }
}
