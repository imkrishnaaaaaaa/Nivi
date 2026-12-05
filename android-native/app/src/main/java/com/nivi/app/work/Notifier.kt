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

  fun show(title: String, body: String) {
    if (Build.VERSION.SDK_INT >= 33 &&
      ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
    ctx.getSystemService(NotificationManager::class.java)
      .createNotificationChannel(NotificationChannel(channel, "Reminders and alerts", NotificationManager.IMPORTANCE_DEFAULT))
    val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
    val tap = launch?.let { android.app.PendingIntent.getActivity(ctx, 0, it, android.app.PendingIntent.FLAG_IMMUTABLE) }
    val n = NotificationCompat.Builder(ctx, channel)
      .setSmallIcon(R.mipmap.ic_launcher).setContentTitle(title).setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setContentIntent(tap).setAutoCancel(true).build()
    NotificationManagerCompat.from(ctx).notify((title + body).hashCode(), n)
  }
}
