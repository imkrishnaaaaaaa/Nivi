package com.nivi.capture

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri

/**
 * The only way out of the helper. The manifest locks it with a signature permission, so only Nivi can read
 * messages, mark them read, or change the watch list.
 */
class CaptureProvider : ContentProvider() {
  private val match = UriMatcher(UriMatcher.NO_MATCH).apply {
    addURI(CaptureStore.AUTHORITY, "captures", CAPTURES)
    addURI(CaptureStore.AUTHORITY, "watch", WATCH)
    addURI(CaptureStore.AUTHORITY, "status", STATUS)
  }

  override fun onCreate() = true

  private fun table(uri: Uri) = when (match.match(uri)) {
    CAPTURES -> "captures"
    WATCH -> "watch"
    else -> throw IllegalArgumentException("Unknown uri $uri")
  }

  private fun db() = CaptureStore.db(requireNotNull(context))

  override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor =
    if (match.match(uri) == STATUS) status() else db().readableDatabase.query(table(uri), projection, selection, args, null, null, sort ?: if (table(uri) == "captures") "_id" else null)

  // Nivi only sets read_at on captures. Messages themselves come in through the receiver and listener, never from outside.
  override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int {
    if (table(uri) == "captures" && values?.keySet()?.all { it == "read_at" } != true) return 0
    return db().writableDatabase.update(table(uri), values, selection, args)
  }

  override fun insert(uri: Uri, values: ContentValues?): Uri? {
    if (table(uri) != "watch") return null
    db().writableDatabase.insertWithOnConflict("watch", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    return uri
  }

  override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int =
    if (table(uri) == "watch") db().writableDatabase.delete("watch", selection, args) else 0

  override fun getType(uri: Uri): String? = null

  // One row for Nivi's Settings: is SMS allowed, is notification access on, when was the last message caught.
  private fun status(): Cursor {
    val ctx = requireNotNull(context)
    val sms = ctx.checkSelfPermission(android.Manifest.permission.RECEIVE_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val notes = android.provider.Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners").orEmpty().contains(ctx.packageName)
    return android.database.MatrixCursor(arrayOf("sms", "notifications", "last_saved", "version")).apply {
      addRow(arrayOf<Any>(if (sms) 1 else 0, if (notes) 1 else 0, CaptureStore.lastSaved(ctx), BuildConfig.VERSION_NAME))
    }
  }

  private companion object {
    const val CAPTURES = 1
    const val WATCH = 2
    const val STATUS = 3
  }
}
