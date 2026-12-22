package com.example.spotit.data.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.spotit.domain.model.Reminder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    fun schedule(reminder: Reminder) {
        if (reminder.isCompleted || reminder.isDismissed) {
            cancel(reminder.id)
            return
        }
        val delayMs = (reminder.reminderDate - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val inputData = Data.Builder()
            .putString(ReminderWorker.KEY_REMINDER_ID, reminder.id)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(inputData)
            .addTag(workNameFor(reminder.id))
            .build()

        workManager.enqueueUniqueWork(
            workNameFor(reminder.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(reminderId: String) {
        workManager.cancelUniqueWork(workNameFor(reminderId))
    }

    private fun workNameFor(reminderId: String): String = "spotit_reminder_$reminderId"
}
