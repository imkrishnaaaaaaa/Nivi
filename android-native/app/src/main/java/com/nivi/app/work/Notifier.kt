package com.nivi.app.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nivi.app.R

/** Shows phone notifications. Without the Android 13+ permission it quietly does nothing; the bell list still has the item. */
class Notifier(private val ctx: Context) {
  private val channel = "reminders"

  companion object {
    /** Set on the tap of an alert, so the app opens on the bell list where that alert is. */
    const val OPEN_INBOX = "open_inbox"
  }

  /** [link] opens that address on tap, otherwise the tap opens the app. False when notifications are not allowed. */
  fun show(title: String, body: String, link: android.net.Uri? = null): Boolean {
    if (Build.VERSION.SDK_INT >= 33 &&
      ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
    ctx.getSystemService(NotificationManager::class.java)
      .createNotificationChannel(NotificationChannel(channel, "Reminders and alerts", NotificationManager.IMPORTANCE_DEFAULT))
    val launch = if (link != null) android.content.Intent(android.content.Intent.ACTION_VIEW, link)
      else ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.putExtra(OPEN_INBOX, true)
    val tap = launch?.let { android.app.PendingIntent.getActivity(ctx, 0, it, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT) }
    val n = NotificationCompat.Builder(ctx, channel)
      .setSmallIcon(R.mipmap.ic_launcher).setContentTitle(title).setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setContentIntent(tap).setAutoCancel(true).build()
    NotificationManagerCompat.from(ctx).notify((title + body).hashCode(), n)
    return true
  }
}
