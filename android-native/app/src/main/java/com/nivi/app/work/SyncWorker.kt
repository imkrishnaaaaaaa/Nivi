package com.nivi.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nivi.app.NiviApplication

/**
 * Runs a full sync (push local outbox, then pull remote changes) in the
 * background. Scheduled periodically and after each local write.
 */
class SyncWorker(
  context: Context,
  params: WorkerParameters
) : CoroutineWorker(context, params) {

  override suspend fun doWork(): Result {
    return try {
      NiviApplication.instance.container.finance.sync()
      Result.success()
    } catch (e: kotlinx.coroutines.CancellationException) {
      // WorkManager stopped the job. Let it stop instead of asking for a retry.
      throw e
    } catch (e: Exception) {
      if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
  }
}
