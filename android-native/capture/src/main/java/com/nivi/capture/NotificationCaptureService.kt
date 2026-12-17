package com.nivi.capture

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Keeps payment notifications from watched apps. Every other app's notifications are ignored without being stored. */
class NotificationCaptureService : NotificationListenerService() {
  override fun onNotificationPosted(sbn: StatusBarNotification) {
    val n = sbn.notification
    // Ongoing ones are progress bars and music players. Group summaries repeat their children.
    if (n.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_GROUP_SUMMARY) != 0) return
    val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
    val text = (n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: n.extras.getCharSequence(Notification.EXTRA_TEXT))?.toString() ?: return
    val all = listOfNotNull(title, text).joinToString(" ")
    // The cheap check first, so most notifications never touch the database.
    if (!CaptureFilter.hasAmount(all)) return
    if (CaptureFilter.keepNotification(sbn.packageName, all, CaptureStore.watchedApps(this))) {
      CaptureStore.save(this, "notification", sbn.packageName, title, text, sbn.postTime)
    }
  }
}
