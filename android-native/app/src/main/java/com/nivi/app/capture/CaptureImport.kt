package com.nivi.app.capture

import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nivi.app.NiviApplication
import java.util.UUID

private const val TAG = "NiviCapture"
private val CAPTURES: Uri = Uri.parse("content://com.nivi.capture.provider/captures")

/** Starts an import. Unique, so a burst of messages runs one import after another, never two at once. */
fun importCaptures(context: Context) {
  WorkManager.getInstance(context).enqueueUniqueWork(
    "capture_import", ExistingWorkPolicy.APPEND_OR_REPLACE, OneTimeWorkRequestBuilder<CaptureImportWorker>().build(),
  )
}

/** The helper's "new message" signal. The manifest lets only apps with the same signature send it. */
class CaptureSignalReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) = importCaptures(context)
}

/**
 * Reads messages the helper has not handed over yet and saves each as a pending capture event.
 * A row is marked read only after it is saved, so a crash in between means a retry, not a lost payment.
 */
class CaptureImportWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val c = NiviApplication.instance.container
    // Not signed in yet: rows wait in the helper and come in after sign in, on the next app start.
    val book = c.sessionStore.session.value?.bookId?.let(UUID::fromString) ?: return Result.success()
    val dao = c.localDatabase.captureEventDao()
    val resolver = applicationContext.contentResolver
    val cursor = try {
      resolver.query(CAPTURES, arrayOf("_id", "channel", "sender", "title", "body", "posted_at"), "read_at IS NULL", null, "_id")
    } catch (e: SecurityException) {
      // Signed with a different key than the helper, like a debug Nivi with a release helper.
      Log.w(TAG, "Not allowed to read the capture helper", e); null
    } ?: return Result.success() // No helper installed.
    var saved = 0
    cursor.use { r ->
      while (r.moveToNext()) {
        val id = r.getLong(0)
        val event = toCaptureEvent(book, r.getString(1), r.getString(2), r.getString(3), r.getString(4), r.getLong(5))
        try {
          // A repeat of an earlier message has the same hash and is skipped by the table's unique index.
          if (dao.insert(event) != -1L) { saved++; mergeTwin(dao, event) }
        } catch (e: Exception) {
          // Usually the book is not on the phone yet. Leave the row unread and try on the next import.
          Log.w(TAG, "Could not save a capture", e); continue
        }
        resolver.update(CAPTURES, ContentValues().apply { put("read_at", System.currentTimeMillis()) }, "_id = ?", arrayOf(id.toString()))
      }
    }
    Log.i(TAG, "Imported $saved captures")
    return Result.success()
  }

  // The bank SMS and the app alert for one payment become one draft. The newer row is kept as a duplicate,
  // so its hash still stops the same message coming in again.
  private suspend fun mergeTwin(dao: com.nivi.app.data.local.dao.CaptureEventDao, event: com.nivi.app.data.local.entity.CaptureEventEntity) {
    val d = Drafts.of(event)
    if (!Drafts.readable(d)) return
    val since = kotlinx.datetime.Instant.fromEpochMilliseconds(d.at - 10 * 60_000L)
    val twin = Drafts.twin(d, dao.pendingSince(event.bookId, since).filter { it.id != event.id }.map(Drafts::of)) ?: return
    val kept = dao.getById(twin.id) ?: return
    dao.update(kept.copy(parsed = Drafts.parsed(Drafts.merged(twin, d)), rawText = kept.rawText + "\n\n" + event.rawText,
      syncStatus = com.nivi.app.domain.model.SyncStatus.PENDING))
    dao.update(event.copy(status = "duplicate", syncStatus = com.nivi.app.domain.model.SyncStatus.PENDING))
    Log.i(TAG, "Merged an SMS and an app alert for one payment")
  }
}
