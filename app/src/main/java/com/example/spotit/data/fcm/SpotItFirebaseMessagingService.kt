package com.example.spotit.data.fcm

import android.util.Log
import com.example.spotit.R
import com.example.spotit.core.common.AppConstants
import com.example.spotit.core.utils.NotificationHelper
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import com.example.spotit.domain.repository.StorageBoxRepository
import com.example.spotit.domain.repository.SyncRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles optional Firebase Cloud Messaging push notifications for
 * remote sync completion or shared-storage updates.
 * Local WorkManager reminders continue to function completely independently of FCM.
 */
@AndroidEntryPoint
class SpotItFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var preferencesDataStore: UserPreferencesDataStore
    @Inject lateinit var syncRepository: SyncRepository
    @Inject lateinit var storageBoxRepository: StorageBoxRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM token refreshed")
        serviceScope.launch {
            preferencesDataStore.setFcmToken(token)
            val prefs = preferencesDataStore.getSnapshot()
            if (prefs.syncEnabled) {
                syncRepository.registerDeviceToken(token)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        notificationHelper.createNotificationChannels()

        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: return

        val itemId = message.data["itemId"]
        val boxId = message.data["boxId"]
        val boxQrId = message.data["qrCodeId"]

        serviceScope.launch {
            val resolvedBoxId = when {
                !boxId.isNullOrBlank() -> boxId
                !boxQrId.isNullOrBlank() -> storageBoxRepository.getBoxByQrCodeId(boxQrId)?.id
                else -> null
            }
            val deepLink = when {
                !itemId.isNullOrBlank() -> "${AppConstants.DEEP_LINK_ITEM_URI}$itemId"
                !resolvedBoxId.isNullOrBlank() -> "${AppConstants.DEEP_LINK_BOX_URI}$resolvedBoxId"
                else -> null
            }

            notificationHelper.showSyncNotification(
                notificationId = System.currentTimeMillis().toInt(),
                title = title,
                body = body,
                deepLink = deepLink
            )

            if (message.data["type"] == "sync_trigger") {
                val prefs = preferencesDataStore.getSnapshot()
                if (prefs.syncEnabled) {
                    syncRepository.syncPendingChanges()
                }
            }
        }
    }

    companion object {
        private const val TAG = "SpotItFCM"
    }
}
