package com.nivi.app.work

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nivi.app.data.Updates

/** Looks for a newer Nivi release and announces each new version once. Settings shows it too. */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val latest = try {
      Updates.check(applicationContext)
    } catch (e: kotlinx.coroutines.CancellationException) {
      throw e
    } catch (e: Exception) {
      return if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
    val r = Updates.pending(latest) ?: return Result.success()
    if (!Updates.announced(applicationContext, r)) {
      val body = listOf("Version ${r.version} is ready. Tap to download it.", r.notes).filter { it.isNotBlank() }.joinToString("\n")
      // The tap downloads the APK right away. Android's installer then puts it over this app and keeps the data.
      if (Notifier(applicationContext).show("Nivi update", body, Uri.parse(r.apkUrl))) Updates.markAnnounced(applicationContext, r)
    }
    return Result.success()
  }
}
