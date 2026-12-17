package com.nivi.app.capture

import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri

/** What Nivi knows about the capture helper on this phone. */
data class HelperStatus(
  val installed: Boolean,
  val version: String? = null,
  // False when the helper is installed but signed with another key, so Nivi may not read it.
  val readable: Boolean = false,
  val sms: Boolean = false,
  val notifications: Boolean = false,
  val lastSaved: Long = 0L,
)

/** Talks to the helper app through its locked provider. */
object Helper {
  const val PACKAGE = "com.nivi.capture"
  private val STATUS: Uri = Uri.parse("content://com.nivi.capture.provider/status")
  private val WATCH: Uri = Uri.parse("content://com.nivi.capture.provider/watch")

  fun status(ctx: Context): HelperStatus {
    val version = try {
      ctx.packageManager.getPackageInfo(PACKAGE, 0).versionName
    } catch (_: PackageManager.NameNotFoundException) {
      return HelperStatus(installed = false)
    }
    val row = runCatching {
      ctx.contentResolver.query(STATUS, null, null, null, null)?.use { c ->
        if (!c.moveToFirst()) null else HelperStatus(true, version, true, c.getInt(0) == 1, c.getInt(1) == 1, c.getLong(2))
      }
    }.getOrNull()
    return row ?: HelperStatus(installed = true, version = version, readable = false)
  }

  /** Replaces the helper's watch list. Every known app is written, on or off, so a switched off app stays off. */
  fun writeWatchList(ctx: Context, enabled: Map<String, Boolean>) {
    runCatching {
      val r = ctx.contentResolver
      r.delete(WATCH, "channel = 'notification'", null)
      enabled.forEach { (pkg, on) ->
        r.insert(WATCH, ContentValues().apply { put("pattern", pkg); put("channel", "notification"); put("enabled", if (on) 1 else 0) })
      }
    }
  }
}
