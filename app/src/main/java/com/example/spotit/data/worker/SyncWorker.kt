package com.example.spotit.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.spotit.core.common.Resource
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import com.example.spotit.domain.repository.SyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncRepository: SyncRepository,
    private val preferencesDataStore: UserPreferencesDataStore
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = preferencesDataStore.getSnapshot()
        if (!prefs.syncEnabled) return Result.success()

        return when (syncRepository.syncPendingChanges()) {
            is Resource.Success -> Result.success()
            is Resource.Error -> if (runAttemptCount < 3) Result.retry() else Result.failure()
            is Resource.Loading -> Result.retry()
        }
    }
}
