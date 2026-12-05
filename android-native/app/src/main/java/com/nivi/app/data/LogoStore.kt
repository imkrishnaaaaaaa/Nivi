package com.nivi.app.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.nivi.app.data.remote.Supabase
import com.nivi.app.data.session.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Bank logos from the private "logos" bucket, kept on the phone. Only signed-in users can read the
 * bucket, so demo mode never fetches. A logo missing from the bucket just means the colour badge.
 * Only missing files are fetched, so a changed logo needs the app's data cleared or a new file name.
 */
class LogoStore(context: Context, private val api: Supabase, private val store: SessionStore, private val keys: List<String>) {
  private val dir = File(context.filesDir, "logos")
  private val stamp = File(dir, "checked")
  private val lock = Mutex()
  private val _logos = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
  val logos: StateFlow<Map<String, ImageBitmap>> = _logos

  /** Shows the logos on the phone, then fetches missing ones at most once a week. Safe to call often. */
  suspend fun refresh() = lock.withLock {
    withContext(Dispatchers.IO) {
      if (_logos.value.isEmpty()) _logos.value = readAll()
      val token = store.session.value?.accessToken ?: return@withContext
      if (token == FinanceRepository.DEMO_TOKEN) return@withContext
      if (System.currentTimeMillis() - stamp.lastModified() < WEEK) return@withContext
      dir.mkdirs()
      var offline = false
      for (key in keys) {
        val file = File(dir, "$key.png")
        if (file.exists()) continue
        val bytes = runCatching { api.download("logos/$key.png") }.getOrElse { offline = true; null } ?: continue
        // Anything too big or not a picture is skipped, so a bad upload can't break the badge.
        if (bytes.size > MAX_BYTES || BitmapFactory.decodeByteArray(bytes, 0, bytes.size) == null) continue
        File(dir, "$key.png.part").apply { writeBytes(bytes); renameTo(file) }
      }
      // No internet means try again on the next start, not in a week.
      if (!offline) stamp.writeText("")
      _logos.value = readAll()
    }
  }

  private fun readAll(): Map<String, ImageBitmap> = keys.mapNotNull { key ->
    val f = File(dir, "$key.png")
    if (!f.exists()) null else BitmapFactory.decodeFile(f.path)?.let { key to it.asImageBitmap() }
  }.toMap()

  private companion object {
    const val WEEK = 7 * 24 * 60 * 60 * 1000L
    const val MAX_BYTES = 512 * 1024
  }
}
