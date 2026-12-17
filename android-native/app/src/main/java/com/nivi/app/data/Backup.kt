package com.nivi.app.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.os.Build
import android.provider.MediaStore
import com.nivi.app.data.local.AppDatabase
import kotlinx.datetime.Clock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.io.File

/**
 * A full copy of the phone's data as one JSON file. Supabase free has no backups, so this is the escape hatch.
 * Every table is read by name, so a new table is backed up without changing this file.
 */
object Backup {
  private const val KEEP = 4
  private const val FOLDER = "Nivi"
  private val skip = setOf("android_metadata", "room_master_table", "sqlite_sequence")
  // The file goes to the public Downloads folder. Captured SMS and app alerts stay on the phone only.
  private val privateColumns = setOf("raw_text")

  fun kept(column: String) = column !in privateColumns

  fun dump(db: AppDatabase): String {
    val sql = db.openHelper.readableDatabase
    val names = sql.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { c ->
      buildList { while (c.moveToNext()) add(c.getString(0)) }
    }.filter { it !in skip }.sorted()
    return buildJsonObject {
      put("app", "Nivi"); put("format", 1); put("created_at", Clock.System.now().toString())
      putJsonObject("tables") {
        for (t in names) put(t, JsonArray(sql.query("SELECT * FROM `$t`").use { c -> buildList { while (c.moveToNext()) add(row(c)) } }))
      }
    }.toString()
  }

  private fun row(c: Cursor) = buildJsonObject {
    for (i in 0 until c.columnCount) if (kept(c.getColumnName(i))) put(c.getColumnName(i), when (c.getType(i)) {
      Cursor.FIELD_TYPE_NULL -> JsonNull
      Cursor.FIELD_TYPE_INTEGER -> JsonPrimitive(c.getLong(i))
      Cursor.FIELD_TYPE_FLOAT -> JsonPrimitive(c.getDouble(i))
      Cursor.FIELD_TYPE_BLOB -> JsonPrimitive(android.util.Base64.encodeToString(c.getBlob(i), android.util.Base64.NO_WRAP))
      else -> JsonPrimitive(c.getString(i))
    })
  }

  /** Writes the file, keeps the newest few, and returns where it went. Runs off the main thread. */
  fun run(ctx: Context, db: AppDatabase): String {
    // The time is in the name, so a second backup the same day never gets renamed by Android.
    val name = "nivi-backup-${java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss"))}.json"
    val bytes = dump(db).toByteArray()
    val where = if (Build.VERSION.SDK_INT >= 29) toDownloads(ctx, name, bytes) else toAppFolder(ctx, name, bytes)
    prefs(ctx).edit().putLong("last", System.currentTimeMillis()).putString("where", where).apply()
    return where
  }

  fun last(ctx: Context): Pair<Long, String>? =
    prefs(ctx).takeIf { it.contains("last") }?.let { it.getLong("last", 0) to (it.getString("where", "") ?: "") }

  private fun prefs(ctx: Context) = ctx.getSharedPreferences("backup", Context.MODE_PRIVATE)

  // Downloads survives uninstalling the app, which is the point of a backup. No permission is needed on Android 10+.
  @androidx.annotation.RequiresApi(29)
  private fun toDownloads(ctx: Context, name: String, bytes: ByteArray): String {
    val r = ctx.contentResolver
    val col = MediaStore.Downloads.EXTERNAL_CONTENT_URI
    val uri = r.insert(col, ContentValues().apply {
      put(MediaStore.Downloads.DISPLAY_NAME, name)
      put(MediaStore.Downloads.MIME_TYPE, "application/json")
      put(MediaStore.Downloads.RELATIVE_PATH, "Download/$FOLDER")
    }) ?: error("Could not create the backup file")
    r.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Could not write the backup file")
    // The app only sees files it made itself. Older ones from a previous install stay, which is harmless.
    r.query(col, arrayOf(MediaStore.Downloads._ID), "${MediaStore.Downloads.RELATIVE_PATH} = ?", arrayOf("Download/$FOLDER/"),
      "${MediaStore.Downloads.DATE_ADDED} DESC")?.use { c ->
      var n = 0
      while (c.moveToNext()) if (++n > KEEP) runCatching { r.delete(ContentUris.withAppendedId(col, c.getLong(0)), null, null) }
    }
    return "Downloads/$FOLDER/$name"
  }

  // Android 8 and 9 need a storage permission for Downloads, so the file stays in the app's own folder there.
  private fun toAppFolder(ctx: Context, name: String, bytes: ByteArray): String {
    val dir = ctx.getExternalFilesDir("backups") ?: File(ctx.filesDir, "backups").apply { mkdirs() }
    File(dir, name).writeBytes(bytes)
    dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(KEEP)?.forEach { it.delete() }
    return File(dir, name).path
  }
}
