package com.nivi.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nivi.app.NiviApplication
import java.time.LocalDate
import java.time.YearMonth

/** Runs once a day. On the chosen day of the month it reminds the user to log their credit score. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val money = NiviApplication.instance.container.money
    val day = money.setting(KEY_DAY)?.toIntOrNull() ?: DEFAULT_DAY
    if (day == 0) return Result.success()
    val today = LocalDate.now()
    val month = YearMonth.from(today)
    // Day 31 in a 30 day month fires on the last day instead of never.
    val due = today.dayOfMonth == minOf(day, month.lengthOfMonth())
    if (due && money.setting(KEY_DONE) != month.toString()) {
      money.notify("credit_reminder", "Time to check your credit score", "Open your CIBIL or bank app, then add the new score in Money.", push = true)
      money.setSetting(KEY_DONE, month.toString())
    }
    return Result.success()
  }

  companion object {
    const val KEY_DAY = "credit_reminder_day"
    const val KEY_DONE = "credit_reminded_month"
    const val DEFAULT_DAY = 1
  }
}
