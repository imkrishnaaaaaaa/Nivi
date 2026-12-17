package com.nivi.capture

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** The helper's own small database: raw messages waiting for Nivi, and the list of apps to watch. */
internal class CaptureDb(ctx: Context) : SQLiteOpenHelper(ctx, "captures.db", null, 1) {
  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      "CREATE TABLE captures (_id INTEGER PRIMARY KEY AUTOINCREMENT, channel TEXT NOT NULL, sender TEXT NOT NULL, " +
        "title TEXT, body TEXT NOT NULL, posted_at INTEGER NOT NULL, minute INTEGER NOT NULL, read_at INTEGER)",
    )
    // Apps repost the same notification as it updates. Same text in the same minute is one message.
    db.execSQL("CREATE UNIQUE INDEX captures_once ON captures (channel, sender, body, minute)")
    db.execSQL("CREATE TABLE watch (pattern TEXT PRIMARY KEY, channel TEXT NOT NULL, enabled INTEGER NOT NULL DEFAULT 1)")
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}

object CaptureStore {
  const val AUTHORITY = "com.nivi.capture.provider"
  const val PERMISSION = "com.nivi.permission.READ_CAPTURES"
  const val ACTION_NEW = "com.nivi.capture.NEW"
  private const val NIVI = "com.nivi.app"
  // Rows Nivi has read are kept a month, so a missed sync on Nivi's side can still be looked into.
  private const val KEEP_READ_MS = 30L * 24 * 60 * 60 * 1000

  @Volatile private var helper: CaptureDb? = null

  internal fun db(ctx: Context): CaptureDb =
    helper ?: synchronized(this) { helper ?: CaptureDb(ctx.applicationContext).also { helper = it } }

  /** Saves one kept message and tells Nivi. False when the same message was already saved. */
  fun save(ctx: Context, channel: String, sender: String, title: String?, body: String, postedAt: Long): Boolean {
    val db = db(ctx).writableDatabase
    db.delete("captures", "read_at IS NOT NULL AND read_at < ?", arrayOf((System.currentTimeMillis() - KEEP_READ_MS).toString()))
    val row = ContentValues().apply {
      put("channel", channel); put("sender", sender); put("title", title); put("body", body)
      put("posted_at", postedAt); put("minute", postedAt / 60_000)
    }
    if (db.insertWithOnConflict("captures", null, row, SQLiteDatabase.CONFLICT_IGNORE) == -1L) return false
    ctx.getSharedPreferences("status", Context.MODE_PRIVATE).edit().putLong("last_saved", System.currentTimeMillis()).apply()
    // Only Nivi gets this, and only if it carries the same signature.
    ctx.sendBroadcast(Intent(ACTION_NEW).setPackage(NIVI), PERMISSION)
    return true
  }

  /** Nivi's list when it has sent one, else the built in list. */
  fun watchedApps(ctx: Context): Set<String> {
    val db = db(ctx).readableDatabase
    val total = db.rawQuery("SELECT COUNT(*) FROM watch WHERE channel = 'notification'", null).use { it.moveToFirst(); it.getInt(0) }
    // Debug builds also watch the shell, so "adb shell cmd notification post" can test the listener.
    val test = if (BuildConfig.DEBUG) setOf("com.android.shell") else emptySet()
    if (total == 0) return CaptureFilter.DEFAULT_APPS + test
    return test + db.rawQuery("SELECT pattern FROM watch WHERE channel = 'notification' AND enabled = 1", null).use { c ->
      buildSet { while (c.moveToNext()) add(c.getString(0)) }
    }
  }

  fun lastSaved(ctx: Context): Long = ctx.getSharedPreferences("status", Context.MODE_PRIVATE).getLong("last_saved", 0L)
}
