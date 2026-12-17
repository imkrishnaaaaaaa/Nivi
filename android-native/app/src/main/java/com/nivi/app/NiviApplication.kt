package com.nivi.app

import android.app.Application
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.nivi.app.di.AppContainer
import com.nivi.app.work.SyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.concurrent.TimeUnit

class NiviApplication : Application() {

  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    instance = this
    container = AppContainer(this)
    schedulePeriodicSync()
    // Picks up anything the capture helper caught while Nivi was closed or a signal was missed.
    com.nivi.app.capture.importCaptures(this)
  }

  private fun schedulePeriodicSync() {
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()

    val request = PeriodicWorkRequestBuilder<SyncWorker>(30, TimeUnit.MINUTES)
      .setConstraints(constraints)
      .build()

    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
      "nivi_reminders", ExistingPeriodicWorkPolicy.KEEP,
      PeriodicWorkRequestBuilder<com.nivi.app.work.ReminderWorker>(1, TimeUnit.DAYS).build(),
    )
    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
      "nivi_backup", ExistingPeriodicWorkPolicy.KEEP,
      PeriodicWorkRequestBuilder<com.nivi.app.work.BackupWorker>(7, TimeUnit.DAYS).build(),
    )
    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
      "nivi_updates", ExistingPeriodicWorkPolicy.KEEP,
      PeriodicWorkRequestBuilder<com.nivi.app.work.UpdateWorker>(1, TimeUnit.DAYS).setConstraints(constraints).build(),
    )
    // Also on app open, so a new release shows the same day. Skipped when the last look was recent.
    if (System.currentTimeMillis() - com.nivi.app.data.Updates.checkedAt(this) > TimeUnit.HOURS.toMillis(6)) {
      WorkManager.getInstance(this).enqueueUniqueWork(
        "nivi_update_now", androidx.work.ExistingWorkPolicy.KEEP,
        androidx.work.OneTimeWorkRequestBuilder<com.nivi.app.work.UpdateWorker>().setConstraints(constraints).build(),
      )
    }
    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
      "nivi_sync",
      ExistingPeriodicWorkPolicy.KEEP,
      request
    )
  }

  companion object {
    @JvmStatic
    lateinit var instance: NiviApplication
      private set

    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  }
}