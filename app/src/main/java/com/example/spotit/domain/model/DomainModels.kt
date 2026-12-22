package com.example.spotit.domain.model

enum class SyncStatus {
    SYNCED,
    PENDING_UPLOAD,
    PENDING_DELETE,
    CONFLICT
}

enum class ReminderType {
    BORROWED_ITEM,
    DOCUMENT_EXPIRY,
    WARRANTY_EXPIRY,
    PERIODIC_CHECK
}

enum class SortOption {
    NEWEST_FIRST,
    OLDEST_FIRST,
    NAME_ASC,
    NAME_DESC
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

data class Category(
    val id: String,
    val name: String,
    val icon: String,
    val createdAt: Long
)

data class StorageLocation(
    val id: String,
    val name: String,
    val parentLocationId: String?,
    val createdAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD
)

data class LocationWithPath(
    val location: StorageLocation,
    val fullPath: String,
    val depth: Int,
    val itemCount: Int
)

data class StorageBox(
    val id: String,
    val name: String,
    val locationId: String?,
    val qrCodeId: String,
    val createdAt: Long,
    val locationPath: String? = null,
    val itemCount: Int = 0
)

data class VoiceNote(
    val id: String,
    val itemId: String,
    val filePath: String,
    val durationMs: Long,
    val title: String,
    val createdAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD
)

data class Item(
    val id: String,
    val name: String,
    val categoryId: String,
    val locationId: String?,
    val boxId: String?,
    val description: String,
    val imagePaths: List<String>,
    val tags: List<String>,
    val accessCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD
)

data class ItemDetails(
    val item: Item,
    val category: Category?,
    val locationPath: String?,
    val box: StorageBox?,
    val voiceNotes: List<VoiceNote>
)

data class Reminder(
    val id: String,
    val itemId: String?,
    val itemName: String? = null,
    val title: String,
    val reminderDate: Long,
    val reminderType: ReminderType,
    val isCompleted: Boolean,
    val isDismissed: Boolean = false,
    val createdAt: Long
)

data class SearchQuery(
    val query: String = "",
    val categoryId: String? = null,
    val locationId: String? = null,
    val sortOption: SortOption = SortOption.NEWEST_FIRST
)

data class SearchHistoryEntry(
    val id: Long = 0,
    val query: String,
    val searchedAt: Long
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val languageCode: String = "en",
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val syncEnabled: Boolean = false,
    val serverBaseUrl: String = "",
    val lastSyncedAt: Long = 0L,
    val authToken: String = ""
)

data class SyncResultSummary(
    val syncedItems: Int,
    val syncedLocations: Int,
    val conflictsDetected: Int,
    val message: String
)
