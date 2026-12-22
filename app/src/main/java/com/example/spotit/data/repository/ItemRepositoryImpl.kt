package com.example.spotit.data.repository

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
import com.example.spotit.data.local.entities.CategoryEntity
import com.example.spotit.data.local.entities.ItemEntity
import com.example.spotit.data.local.entities.LocationEntity
import com.example.spotit.data.local.entities.StorageBoxEntity
import com.example.spotit.data.local.entities.VoiceNoteEntity
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import com.example.spotit.data.mapper.toDomain
import com.example.spotit.data.mapper.toEntity
import com.example.spotit.domain.model.Item
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.SearchQuery
import com.example.spotit.domain.model.SyncStatus
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import com.example.spotit.domain.usecase.SearchItemsUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ItemRepositoryImpl @Inject constructor(
    private val itemDao: ItemDao,
    private val categoryDao: CategoryDao,
    private val locationDao: LocationDao,
    private val storageBoxDao: StorageBoxDao,
    private val voiceNoteDao: VoiceNoteDao,
    private val reminderDao: ReminderDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val locationHierarchyUseCases: LocationHierarchyUseCases,
    private val searchItemsUseCase: SearchItemsUseCase,
    private val imageStorageManager: ImageStorageManager,
    private val audioStorageManager: AudioStorageManager,
    private val qrCodeGenerator: QrCodeGenerator,
    private val preferencesDataStore: UserPreferencesDataStore
) : ItemRepository {

    private fun joinDetails(
        items: List<ItemEntity>,
        categories: List<CategoryEntity>,
        locations: List<LocationEntity>,
        boxes: List<StorageBoxEntity>,
        voiceNotes: List<VoiceNoteEntity>
    ): List<ItemDetails> {
        val catById = categories.associateBy({ it.id }, { it.toDomain() })
        val locById = locations.associateBy({ it.id }, { it.toDomain() })
        val boxById = boxes.associateBy({ it.id }, { it.toDomain() })
        val notesByItem = voiceNotes.map { it.toDomain() }.groupBy { it.itemId }

        return items.map { entity ->
            val domain = entity.toDomain()
            ItemDetails(
                item = domain,
                category = catById[domain.categoryId],
                locationPath = locationHierarchyUseCases.buildFullPath(domain.locationId, locById),
                box = domain.boxId?.let { boxById[it] },
                voiceNotes = notesByItem[domain.id].orEmpty()
            )
        }
    }

    private fun observeJoined(itemsFlow: Flow<List<ItemEntity>>): Flow<List<ItemDetails>> =
        combine(
            itemsFlow,
            categoryDao.observeAll(),
            locationDao.observeAll(),
            storageBoxDao.observeAll(),
            voiceNoteDao.observeAll()
        ) { items, categories, locations, boxes, notes ->
            joinDetails(items, categories, locations, boxes, notes)
        }

    override fun observeAllItems(): Flow<List<ItemDetails>> =
        observeJoined(itemDao.observeAll())

    override fun observeRecentItems(limit: Int): Flow<List<ItemDetails>> =
        observeJoined(itemDao.observeRecent(limit))

    override fun observeFrequentItems(limit: Int): Flow<List<ItemDetails>> =
        observeJoined(itemDao.observeFrequent(limit))

    override fun observeItemById(id: String): Flow<ItemDetails?> =
        observeJoined(itemDao.observeById(id).map { listOfNotNull(it) })
            .map { it.firstOrNull() }

    override fun observeItemsByLocation(locationId: String): Flow<List<ItemDetails>> =
        observeJoined(itemDao.observeByLocation(locationId))

    override fun observeItemsByBox(boxId: String): Flow<List<ItemDetails>> =
        observeJoined(itemDao.observeByBox(boxId))

    override fun observeItemsByCategory(categoryId: String): Flow<List<ItemDetails>> =
        observeJoined(itemDao.observeByCategory(categoryId))

    override fun searchItems(query: SearchQuery): Flow<List<ItemDetails>> =
        observeAllItems().map { all -> searchItemsUseCase(all, query) }

    override fun observeItemCount(): Flow<Int> = itemDao.observeCount()

    override fun observePendingSyncCount(): Flow<Int> = itemDao.observePendingSyncCount()

    override suspend fun getItemById(id: String): ItemDetails? {
        val entity = itemDao.getById(id) ?: return null
        if (entity.syncStatus == SyncStatus.PENDING_DELETE.name) return null
        return joinDetails(
            items = listOf(entity),
            categories = categoryDao.getAll(),
            locations = locationDao.getAll(),
            boxes = storageBoxDao.getAll(),
            voiceNotes = voiceNoteDao.getByItemId(id)
        ).firstOrNull()
    }

    override suspend fun upsertItem(item: Item): String {
        val now = System.currentTimeMillis()
        val id = item.id.ifBlank { UUID.randomUUID().toString() }
        val toSave = item.copy(
            id = id,
            name = item.name.trim(),
            description = item.description.trim(),
            createdAt = if (item.createdAt == 0L) now else item.createdAt,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING_UPLOAD
        )
        itemDao.upsert(toSave.toEntity())
        return id
    }

    override suspend fun moveItemToLocation(itemId: String, newLocationId: String?) {
        itemDao.moveToLocation(itemId, newLocationId, System.currentTimeMillis())
    }

    override suspend fun recordItemAccess(itemId: String) {
        itemDao.incrementAccessCount(itemId)
    }

    override suspend fun deleteItem(itemId: String) {
        val existing = itemDao.getById(itemId)?.toDomain()
        val notes = voiceNoteDao.getByItemId(itemId)

        existing?.imagePaths?.forEach { imageStorageManager.deleteImage(it) }
        notes.forEach { audioStorageManager.deleteFile(it.filePath) }

        val prefs = preferencesDataStore.getSnapshot()
        if (prefs.syncEnabled && existing?.syncStatus == SyncStatus.SYNCED) {
            itemDao.updateSyncStatus(itemId, SyncStatus.PENDING_DELETE.name)
        } else {
            itemDao.deleteById(itemId)
        }
    }

    override suspend fun deleteAllData() {
        reminderDao.deleteAll()
        voiceNoteDao.deleteAll()
        itemDao.deleteAll()
        storageBoxDao.deleteAll()
        locationDao.deleteAll()
        searchHistoryDao.clearAll()
        imageStorageManager.deleteAllImages()
        audioStorageManager.deleteAllRecordings()
        qrCodeGenerator.deleteAllQrImages()
        preferencesDataStore.clearSyncMetadata()
    }
}
