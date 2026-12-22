package com.example.spotit.data.repository

import com.example.spotit.core.common.Resource
import com.example.spotit.core.utils.NetworkMonitor
import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.dao.LocationDao
import com.example.spotit.data.local.entities.ItemEntity
import com.example.spotit.data.local.entities.LocationEntity
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import com.example.spotit.data.mapper.decodeStringList
import com.example.spotit.data.mapper.encodeStringList
import com.example.spotit.data.remote.api.SpotItApiService
import com.example.spotit.data.remote.dto.DeviceRegistrationRequestDto
import com.example.spotit.data.remote.dto.RemoteItemDto
import com.example.spotit.data.remote.dto.RemoteLocationDto
import com.example.spotit.data.remote.dto.SyncItemsRequestDto
import com.example.spotit.data.remote.dto.SyncLocationsRequestDto
import com.example.spotit.domain.model.SyncResultSummary
import com.example.spotit.domain.model.SyncStatus
import com.example.spotit.domain.repository.SyncRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first synchronization repository.
 * Room remains the single source of truth; network failures never delete or overwrite local data.
 */
@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val apiService: SpotItApiService,
    private val itemDao: ItemDao,
    private val locationDao: LocationDao,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val networkMonitor: NetworkMonitor
) : SyncRepository {

    override suspend fun syncPendingChanges(): Resource<SyncResultSummary> {
        if (!networkMonitor.isCurrentlyOnline()) {
            return Resource.Error("No internet connection. Local changes remain safely stored.")
        }

        val prefs = preferencesDataStore.getSnapshot()
        return try {
            // 1. Sync pending locations first so FK references exist on server
            val pendingLocations = locationDao.getPendingSyncLocations()
            var syncedLocationsCount = 0
            if (pendingLocations.isNotEmpty()) {
                val locResponse = apiService.syncLocations(
                    SyncLocationsRequestDto(
                        locations = pendingLocations.map {
                            RemoteLocationDto(
                                id = it.id,
                                name = it.name,
                                parentLocationId = it.parentLocationId,
                                createdAt = it.createdAt,
                                updatedAt = it.updatedAt,
                                isDeleted = it.syncStatus == SyncStatus.PENDING_DELETE.name
                            )
                        }
                    )
                )
                if (!locResponse.isSuccessful) {
                    return Resource.Error("Location sync failed (HTTP ${locResponse.code()})")
                }
                val body = locResponse.body()
                body?.syncedIds?.forEach { id ->
                    val existing = locationDao.getById(id)
                    if (existing?.syncStatus == SyncStatus.PENDING_DELETE.name) {
                        locationDao.deleteById(id)
                    } else {
                        locationDao.updateSyncStatus(id, SyncStatus.SYNCED.name)
                    }
                    syncedLocationsCount++
                }
                // Merge remote locations safely without clobbering local pending edits
                body?.serverLocations?.forEach { remote ->
                    val local = locationDao.getById(remote.id)
                    val isPendingLocal = local != null && local.syncStatus != SyncStatus.SYNCED.name
                    if (!isPendingLocal && !remote.isDeleted && (local == null || remote.updatedAt > local.updatedAt)) {
                        locationDao.upsert(
                            LocationEntity(
                                id = remote.id,
                                name = remote.name,
                                parentLocationId = remote.parentLocationId,
                                createdAt = remote.createdAt,
                                updatedAt = remote.updatedAt,
                                syncStatus = SyncStatus.SYNCED.name
                            )
                        )
                    }
                }
            }

            // 2. Sync pending items
            val pendingItems = itemDao.getPendingSyncItems()
            var syncedItemsCount = 0
            var conflictsCount = 0
            val itemResponse = apiService.syncItems(
                SyncItemsRequestDto(
                    items = pendingItems.map {
                        RemoteItemDto(
                            id = it.id,
                            name = it.name,
                            categoryId = it.categoryId,
                            locationId = it.locationId,
                            boxId = it.boxId,
                            description = it.description,
                            imagePaths = decodeStringList(it.imagePaths),
                            tags = decodeStringList(it.tags),
                            accessCount = it.accessCount,
                            createdAt = it.createdAt,
                            updatedAt = it.updatedAt,
                            isDeleted = it.syncStatus == SyncStatus.PENDING_DELETE.name
                        )
                    },
                    lastSyncedAt = prefs.lastSyncedAt
                )
            )
            if (!itemResponse.isSuccessful) {
                return Resource.Error("Item sync failed (HTTP ${itemResponse.code()})")
            }

            val body = itemResponse.body()
            body?.syncedIds?.forEach { id ->
                val existing = itemDao.getById(id)
                if (existing?.syncStatus == SyncStatus.PENDING_DELETE.name) {
                    itemDao.deleteById(id)
                } else {
                    itemDao.updateSyncStatus(id, SyncStatus.SYNCED.name)
                }
                syncedItemsCount++
            }
            body?.conflicts?.forEach { conflict ->
                itemDao.updateSyncStatus(conflict.id, SyncStatus.CONFLICT.name)
                conflictsCount++
            }
            // Merge non-conflicting newer remote items safely
            body?.serverItems?.forEach { remote ->
                val local = itemDao.getById(remote.id)
                val isPendingOrConflictLocal = local != null && local.syncStatus != SyncStatus.SYNCED.name
                if (!isPendingOrConflictLocal) {
                    if (remote.isDeleted && local != null) {
                        itemDao.deleteById(remote.id)
                    } else if (!remote.isDeleted && (local == null || remote.updatedAt > local.updatedAt)) {
                        itemDao.upsert(
                            ItemEntity(
                                id = remote.id,
                                name = remote.name,
                                categoryId = remote.categoryId,
                                locationId = remote.locationId,
                                boxId = remote.boxId,
                                description = remote.description,
                                imagePaths = encodeStringList(remote.imagePaths),
                                tags = encodeStringList(remote.tags),
                                accessCount = remote.accessCount,
                                createdAt = remote.createdAt,
                                updatedAt = remote.updatedAt,
                                syncStatus = SyncStatus.SYNCED.name
                            )
                        )
                    }
                }
            }

            val ts = body?.serverTimestamp ?: System.currentTimeMillis()
            preferencesDataStore.setLastSyncedAt(ts)

            val summaryMessage = if (conflictsCount > 0) {
                "Synced $syncedItemsCount items and $syncedLocationsCount locations ($conflictsCount conflict(s) flagged)"
            } else {
                "Synced $syncedItemsCount items and $syncedLocationsCount locations"
            }

            Resource.Success(
                SyncResultSummary(
                    syncedItems = syncedItemsCount,
                    syncedLocations = syncedLocationsCount,
                    conflictsDetected = conflictsCount,
                    message = summaryMessage
                )
            )
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Unable to reach sync server", e)
        }
    }

    override suspend fun registerDeviceToken(token: String): Resource<Unit> {
        if (!networkMonitor.isCurrentlyOnline()) {
            return Resource.Error("Offline")
        }
        return try {
            val response = apiService.registerDevice(DeviceRegistrationRequestDto(token = token))
            if (response.isSuccessful) {
                Resource.Success(Unit)
            } else {
                Resource.Error("HTTP ${response.code()}")
            }
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Device registration failed", e)
        }
    }
}
