package com.example.spotit.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.spotit.core.utils.NotificationHelper
import com.example.spotit.data.local.dao.ReminderDao
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val reminderDao: ReminderDao,
    private val notificationHelper: NotificationHelper,
    private val preferencesDataStore: UserPreferencesDataStore
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getString(KEY_REMINDER_ID) ?: return Result.failure()
        val prefs = preferencesDataStore.getSnapshot()
        if (!prefs.notificationsEnabled) return Result.success()

        val reminder = reminderDao.getById(reminderId) ?: return Result.success()
        if (reminder.isCompleted || reminder.isDismissed) return Result.success()

        notificationHelper.createNotificationChannels()
        notificationHelper.showReminderNotification(
            notificationId = reminder.id.hashCode(),
            title = reminder.title,
            body = reminder.reminderType.replace("_", " ").lowercase()
                .replaceFirstChar { it.uppercase() },
            itemId = reminder.itemId
        )
        return Result.success()
    }

    companion object {
        const val KEY_REMINDER_ID = "reminder_id"
    }
}
