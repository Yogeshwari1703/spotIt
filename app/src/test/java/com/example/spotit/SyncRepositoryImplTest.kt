package com.example.spotit

import com.example.spotit.core.common.Resource
import com.example.spotit.core.utils.NetworkMonitor
import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.dao.LocationDao
import com.example.spotit.data.local.entities.ItemEntity
import com.example.spotit.data.local.entities.LocationEntity
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import com.example.spotit.data.remote.api.SpotItApiService
import com.example.spotit.data.remote.dto.RemoteItemDto
import com.example.spotit.data.remote.dto.SyncItemsResponseDto
import com.example.spotit.data.remote.dto.SyncLocationsResponseDto
import com.example.spotit.data.repository.SyncRepositoryImpl
import com.example.spotit.domain.model.SyncStatus
import com.example.spotit.domain.model.UserPreferences
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class SyncRepositoryImplTest {

    private val apiService = mockk<SpotItApiService>(relaxed = true)
    private val itemDao = mockk<ItemDao>(relaxed = true)
    private val locationDao = mockk<LocationDao>(relaxed = true)
    private val prefs = mockk<UserPreferencesDataStore>(relaxed = true)
    private val networkMonitor = mockk<NetworkMonitor>()

    private val repository = SyncRepositoryImpl(
        apiService = apiService,
        itemDao = itemDao,
        locationDao = locationDao,
        preferencesDataStore = prefs,
        networkMonitor = networkMonitor
    )

    @Test
    fun syncPendingChanges_whenOffline_returnsErrorAndPreservesLocalData() = runTest {
        every { networkMonitor.isCurrentlyOnline() } returns false

        val result = repository.syncPendingChanges()

        assertTrue(result is Resource.Error)
        coVerify(exactly = 0) { apiService.syncItems(any()) }
        coVerify(exactly = 0) { itemDao.deleteById(any()) }
    }

    @Test
    fun syncPendingChanges_syncsLocationsItemsFlagsConflictsAndMergesRemote() = runTest {
        every { networkMonitor.isCurrentlyOnline() } returns true
        coEvery { prefs.getSnapshot() } returns UserPreferences(syncEnabled = true, lastSyncedAt = 100L)

        coEvery { locationDao.getPendingSyncLocations() } returns listOf(
            LocationEntity("loc_1", "Bedroom", null, 10L, 20L, SyncStatus.PENDING_UPLOAD.name)
        )
        coEvery { locationDao.getById("loc_1") } returns
            LocationEntity("loc_1", "Bedroom", null, 10L, 20L, SyncStatus.PENDING_UPLOAD.name)
        coEvery { apiService.syncLocations(any()) } returns Response.success(
            SyncLocationsResponseDto(syncedIds = listOf("loc_1"), serverTimestamp = 500L)
        )

        val localPendingItem = ItemEntity(
            id = "item_1",
            name = "Passport",
            categoryId = "cat_documents",
            locationId = "loc_1",
            boxId = null,
            description = "Blue folder",
            imagePaths = "[]",
            tags = """["travel"]""",
            createdAt = 10L,
            updatedAt = 20L,
            syncStatus = SyncStatus.PENDING_UPLOAD.name
        )
        coEvery { itemDao.getPendingSyncItems() } returns listOf(localPendingItem)
        coEvery { itemDao.getById("item_1") } returns localPendingItem
        coEvery { itemDao.getById("item_remote_new") } returns null

        coEvery { apiService.syncItems(any()) } returns Response.success(
            SyncItemsResponseDto(
                syncedIds = listOf("item_1"),
                conflicts = listOf(
                    RemoteItemDto("item_conflict", "Old Keys", "cat_other", createdAt = 1L, updatedAt = 999L)
                ),
                serverItems = listOf(
                    RemoteItemDto("item_remote_new", "Umbrella", "cat_household", createdAt = 50L, updatedAt = 300L),
                    // Should NOT overwrite local pending item
                    RemoteItemDto("item_1", "Stale Server Passport", "cat_documents", createdAt = 10L, updatedAt = 500L)
                ),
                serverTimestamp = 1000L
            )
        )

        val result = repository.syncPendingChanges()

        assertTrue(result is Resource.Success)
        val summary = (result as Resource.Success).data
        assertEquals(1, summary.syncedLocations)
        assertEquals(1, summary.syncedItems)
        assertEquals(1, summary.conflictsDetected)
        coVerify { locationDao.updateSyncStatus("loc_1", SyncStatus.SYNCED.name) }
        coVerify { itemDao.updateSyncStatus("item_1", SyncStatus.SYNCED.name) }
        coVerify { itemDao.updateSyncStatus("item_conflict", SyncStatus.CONFLICT.name) }
        coVerify { itemDao.upsert(match { it.id == "item_remote_new" && it.name == "Umbrella" }) }
        coVerify(exactly = 0) { itemDao.upsert(match { it.id == "item_1" }) }
        coVerify { prefs.setLastSyncedAt(1000L) }
    }
}
