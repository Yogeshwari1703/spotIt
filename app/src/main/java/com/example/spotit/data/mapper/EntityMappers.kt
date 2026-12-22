package com.example.spotit.data.mapper

import com.example.spotit.data.local.entities.CategoryEntity
import com.example.spotit.data.local.entities.ItemEntity
import com.example.spotit.data.local.entities.LocationEntity
import com.example.spotit.data.local.entities.ReminderEntity
import com.example.spotit.data.local.entities.SearchHistoryEntity
import com.example.spotit.data.local.entities.StorageBoxEntity
import com.example.spotit.data.local.entities.VoiceNoteEntity
import com.example.spotit.domain.model.Category
import com.example.spotit.domain.model.Item
import com.example.spotit.domain.model.Reminder
import com.example.spotit.domain.model.ReminderType
import com.example.spotit.domain.model.SearchHistoryEntry
import com.example.spotit.domain.model.StorageBox
import com.example.spotit.domain.model.StorageLocation
import com.example.spotit.domain.model.SyncStatus
import com.example.spotit.domain.model.VoiceNote
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val mapperJson = Json { ignoreUnknownKeys = true }

fun String.toSyncStatus(): SyncStatus =
    runCatching { SyncStatus.valueOf(this) }.getOrDefault(SyncStatus.PENDING_UPLOAD)

fun String.toReminderType(): ReminderType =
    runCatching { ReminderType.valueOf(this) }.getOrDefault(ReminderType.PERIODIC_CHECK)

fun encodeStringList(list: List<String>): String =
    mapperJson.encodeToString(list)

fun decodeStringList(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching { mapperJson.decodeFromString<List<String>>(raw) }.getOrElse {
        raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }
}

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    icon = icon,
    createdAt = createdAt
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    icon = icon,
    createdAt = createdAt
)

fun LocationEntity.toDomain(): StorageLocation = StorageLocation(
    id = id,
    name = name,
    parentLocationId = parentLocationId,
    createdAt = createdAt,
    syncStatus = syncStatus.toSyncStatus()
)

fun StorageLocation.toEntity(updatedAt: Long = System.currentTimeMillis()): LocationEntity = LocationEntity(
    id = id,
    name = name,
    parentLocationId = parentLocationId,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus.name
)

fun StorageBoxEntity.toDomain(
    locationPath: String? = null,
    itemCount: Int = 0
): StorageBox = StorageBox(
    id = id,
    name = name,
    locationId = locationId,
    qrCodeId = qrCodeId,
    createdAt = createdAt,
    locationPath = locationPath,
    itemCount = itemCount
)

fun StorageBox.toEntity(): StorageBoxEntity = StorageBoxEntity(
    id = id,
    name = name,
    locationId = locationId,
    qrCodeId = qrCodeId,
    createdAt = createdAt
)

fun ItemEntity.toDomain(): Item = Item(
    id = id,
    name = name,
    categoryId = categoryId,
    locationId = locationId,
    boxId = boxId,
    description = description,
    imagePaths = decodeStringList(imagePaths),
    tags = decodeStringList(tags),
    accessCount = accessCount,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus.toSyncStatus()
)

fun Item.toEntity(): ItemEntity = ItemEntity(
    id = id,
    name = name,
    categoryId = categoryId,
    locationId = locationId,
    boxId = boxId,
    description = description,
    imagePaths = encodeStringList(imagePaths),
    tags = encodeStringList(tags),
    accessCount = accessCount,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus.name
)

fun VoiceNoteEntity.toDomain(): VoiceNote = VoiceNote(
    id = id,
    itemId = itemId,
    filePath = filePath,
    durationMs = durationMs,
    title = title,
    createdAt = createdAt,
    syncStatus = syncStatus.toSyncStatus()
)

fun VoiceNote.toEntity(): VoiceNoteEntity = VoiceNoteEntity(
    id = id,
    itemId = itemId,
    filePath = filePath,
    durationMs = durationMs,
    title = title,
    createdAt = createdAt,
    syncStatus = syncStatus.name
)

fun ReminderEntity.toDomain(itemName: String? = null): Reminder = Reminder(
    id = id,
    itemId = itemId,
    itemName = itemName,
    title = title,
    reminderDate = reminderDate,
    reminderType = reminderType.toReminderType(),
    isCompleted = isCompleted,
    isDismissed = isDismissed,
    createdAt = createdAt
)

fun Reminder.toEntity(): ReminderEntity = ReminderEntity(
    id = id,
    itemId = itemId,
    title = title,
    reminderDate = reminderDate,
    reminderType = reminderType.name,
    isCompleted = isCompleted,
    isDismissed = isDismissed,
    createdAt = createdAt
)

fun SearchHistoryEntity.toDomain(): SearchHistoryEntry = SearchHistoryEntry(
    id = id,
    query = query,
    searchedAt = searchedAt
)
