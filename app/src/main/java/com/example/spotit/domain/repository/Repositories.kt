package com.example.spotit.domain.repository

import com.example.spotit.core.common.Resource
import com.example.spotit.domain.model.Category
import com.example.spotit.domain.model.Item
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.Reminder
import com.example.spotit.domain.model.SearchHistoryEntry
import com.example.spotit.domain.model.SearchQuery
import com.example.spotit.domain.model.StorageBox
import com.example.spotit.domain.model.StorageLocation
import com.example.spotit.domain.model.SyncResultSummary
import com.example.spotit.domain.model.VoiceNote
import kotlinx.coroutines.flow.Flow

interface ItemRepository {
    fun observeAllItems(): Flow<List<ItemDetails>>
    fun observeRecentItems(limit: Int = 6): Flow<List<ItemDetails>>
    fun observeFrequentItems(limit: Int = 6): Flow<List<ItemDetails>>
    fun observeItemById(id: String): Flow<ItemDetails?>
    fun observeItemsByLocation(locationId: String): Flow<List<ItemDetails>>
    fun observeItemsByBox(boxId: String): Flow<List<ItemDetails>>
    fun observeItemsByCategory(categoryId: String): Flow<List<ItemDetails>>
    fun searchItems(query: SearchQuery): Flow<List<ItemDetails>>
    fun observeItemCount(): Flow<Int>
    fun observePendingSyncCount(): Flow<Int>
    suspend fun getItemById(id: String): ItemDetails?
    suspend fun upsertItem(item: Item): String
    suspend fun moveItemToLocation(itemId: String, newLocationId: String?)
    suspend fun recordItemAccess(itemId: String)
    suspend fun deleteItem(itemId: String)
    suspend fun deleteAllData()
}

interface CategoryRepository {
    fun observeCategories(): Flow<List<Category>>
    fun observeCategoryCount(): Flow<Int>
    suspend fun getCategoryById(id: String): Category?
    suspend fun addCategory(name: String, icon: String): Result<Category>
    suspend fun deleteCategory(id: String)
}

interface LocationRepository {
    fun observeLocations(): Flow<List<StorageLocation>>
    fun observeRecentLocations(limit: Int = 5): Flow<List<StorageLocation>>
    suspend fun getAllLocations(): List<StorageLocation>
    suspend fun getLocationById(id: String): StorageLocation?
    suspend fun upsertLocation(location: StorageLocation): Result<StorageLocation>
    suspend fun deleteLocation(id: String)
}

interface StorageBoxRepository {
    fun observeBoxes(): Flow<List<StorageBox>>
    fun observeBoxCount(): Flow<Int>
    suspend fun getBoxById(id: String): StorageBox?
    suspend fun getBoxByQrCodeId(qrCodeId: String): StorageBox?
    suspend fun upsertBox(box: StorageBox): StorageBox
    suspend fun deleteBox(id: String)
}

interface VoiceNoteRepository {
    fun observeVoiceNotesForItem(itemId: String): Flow<List<VoiceNote>>
    suspend fun getVoiceNotesForItem(itemId: String): List<VoiceNote>
    suspend fun addVoiceNote(note: VoiceNote): VoiceNote
    suspend fun deleteVoiceNote(noteId: String)
}

interface ReminderRepository {
    fun observeActiveReminders(): Flow<List<Reminder>>
    fun observeCompletedReminders(): Flow<List<Reminder>>
    suspend fun getReminderById(id: String): Reminder?
    suspend fun upsertReminder(reminder: Reminder): Reminder
    suspend fun markCompleted(id: String, completed: Boolean)
    suspend fun dismissReminder(id: String)
    suspend fun deleteReminder(id: String)
}

interface SearchRepository {
    fun observeRecentSearches(limit: Int = 8): Flow<List<SearchHistoryEntry>>
    suspend fun recordSearch(query: String)
    suspend fun deleteSearchEntry(id: Long)
    suspend fun clearHistory()
}

interface SyncRepository {
    suspend fun syncPendingChanges(): Resource<SyncResultSummary>
    suspend fun registerDeviceToken(token: String): Resource<Unit>
}
