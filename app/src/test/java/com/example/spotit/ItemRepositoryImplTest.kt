package com.example.spotit

import com.example.spotit.core.utils.AudioStorageManager
import com.example.spotit.core.utils.ImageStorageManager
import com.example.spotit.core.utils.QrCodeGenerator
import com.example.spotit.data.local.dao.CategoryDao
import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.dao.LocationDao
import com.example.spotit.data.local.dao.ReminderDao
import com.example.spotit.data.local.dao.SearchHistoryDao
import com.example.spotit.data.local.dao.StorageBoxDao
import com.example.spotit.data.local.dao.VoiceNoteDao
import com.example.spotit.data.local.entities.ItemEntity
import com.example.spotit.data.local.entities.VoiceNoteEntity
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import com.example.spotit.data.repository.ItemRepositoryImpl
import com.example.spotit.domain.model.UserPreferences
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import com.example.spotit.domain.usecase.SearchItemsUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ItemRepositoryImplTest {

    private val itemDao = mockk<ItemDao>(relaxed = true)
    private val categoryDao = mockk<CategoryDao>(relaxed = true)
    private val locationDao = mockk<LocationDao>(relaxed = true)
    private val storageBoxDao = mockk<StorageBoxDao>(relaxed = true)
    private val voiceNoteDao = mockk<VoiceNoteDao>(relaxed = true)
    private val reminderDao = mockk<ReminderDao>(relaxed = true)
    private val searchHistoryDao = mockk<SearchHistoryDao>(relaxed = true)
    private val imageStorage = mockk<ImageStorageManager>(relaxed = true)
    private val audioStorage = mockk<AudioStorageManager>(relaxed = true)
    private val qrCodeGenerator = mockk<QrCodeGenerator>(relaxed = true)
    private val prefs = mockk<UserPreferencesDataStore>(relaxed = true)

    private val repository = ItemRepositoryImpl(
        itemDao = itemDao,
        categoryDao = categoryDao,
        locationDao = locationDao,
        storageBoxDao = storageBoxDao,
        voiceNoteDao = voiceNoteDao,
        reminderDao = reminderDao,
        searchHistoryDao = searchHistoryDao,
        locationHierarchyUseCases = LocationHierarchyUseCases(),
        searchItemsUseCase = SearchItemsUseCase(),
        imageStorageManager = imageStorage,
        audioStorageManager = audioStorage,
        qrCodeGenerator = qrCodeGenerator,
        preferencesDataStore = prefs
    )

    @Test
    fun deleteItem_cleansUpAttachedImagesAndVoiceNoteAudioFiles() = runTest {
        coEvery { itemDao.getById("i1") } returns ItemEntity(
            id = "i1",
            name = "Passport",
            categoryId = "cat_documents",
            locationId = null,
            boxId = null,
            description = "",
            imagePaths = """["/files/item_images/p1.jpg"]""",
            tags = "[]",
            accessCount = 0,
            createdAt = 1L,
            updatedAt = 1L,
            syncStatus = "PENDING_UPLOAD"
        )
        coEvery { voiceNoteDao.getByItemId("i1") } returns listOf(
            VoiceNoteEntity("vn1", "i1", "/files/voice_notes/vn1.m4a", 3000L, "Note 1", 1L)
        )
        coEvery { prefs.getSnapshot() } returns UserPreferences(syncEnabled = false)

        repository.deleteItem("i1")

        verify { imageStorage.deleteImage("/files/item_images/p1.jpg") }
        verify { audioStorage.deleteFile("/files/voice_notes/vn1.m4a") }
        coVerify { itemDao.deleteById("i1") }
    }

    @Test
    fun deleteItem_marksPendingDeleteWhenSyncEnabledAndRecordAlreadySynced() = runTest {
        coEvery { itemDao.getById("i2") } returns ItemEntity(
            id = "i2",
            name = "Charger",
            categoryId = "cat_electronics",
            locationId = null,
            boxId = null,
            description = "",
            imagePaths = "[]",
            tags = "[]",
            accessCount = 0,
            createdAt = 1L,
            updatedAt = 1L,
            syncStatus = "SYNCED"
        )
        coEvery { voiceNoteDao.getByItemId("i2") } returns emptyList()
        coEvery { prefs.getSnapshot() } returns UserPreferences(syncEnabled = true)

        repository.deleteItem("i2")

        coVerify { itemDao.updateSyncStatus("i2", "PENDING_DELETE") }
        coVerify(exactly = 0) { itemDao.deleteById("i2") }
    }
}
