package com.example.spotit

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.spotit.core.utils.NetworkMonitor
import com.example.spotit.core.utils.NotificationHelper
import com.example.spotit.data.local.database.DatabaseSeeder
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import com.example.spotit.data.worker.SyncScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class SpotItApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var databaseSeeder: DatabaseSeeder
    @Inject lateinit var networkMonitor: NetworkMonitor
    @Inject lateinit var preferencesDataStore: UserPreferencesDataStore
    @Inject lateinit var syncScheduler: SyncScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        notificationHelper.createNotificationChannels()

        appScope.launch {
            databaseSeeder.seedIfNeeded()
        }

        // Automatically trigger background sync when connectivity returns (if user enabled cloud sync)
        appScope.launch {
            networkMonitor.isOnlineFlow
                .distinctUntilChanged()
                .collect { online ->
                    if (online && preferencesDataStore.getSnapshot().syncEnabled) {
                        syncScheduler.enqueueSyncWhenOnline()
                    }
                }
        }
    }
}
