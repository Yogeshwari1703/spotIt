package com.example.spotit.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class RemoteItemDto(
    val id: String,
    val name: String,
    val categoryId: String,
    val locationId: String? = null,
    val boxId: String? = null,
    val description: String = "",
    val imagePaths: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val accessCount: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class RemoteLocationDto(
    val id: String,
    val name: String,
    val parentLocationId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false
)

@Serializable
data class SyncItemsRequestDto(
    val items: List<RemoteItemDto>,
    val lastSyncedAt: Long
)

@Serializable
data class SyncItemsResponseDto(
    val syncedIds: List<String> = emptyList(),
    val conflicts: List<RemoteItemDto> = emptyList(),
    val serverItems: List<RemoteItemDto> = emptyList(),
    val serverTimestamp: Long
)

@Serializable
data class SyncLocationsRequestDto(
    val locations: List<RemoteLocationDto>
)

@Serializable
data class SyncLocationsResponseDto(
    val syncedIds: List<String> = emptyList(),
    val serverLocations: List<RemoteLocationDto> = emptyList(),
    val serverTimestamp: Long
)

@Serializable
data class BackupRequestDto(
    val exportedAt: Long,
    val items: List<RemoteItemDto>,
    val locations: List<RemoteLocationDto>
)

@Serializable
data class BackupResponseDto(
    val backupId: String,
    val savedItems: Int,
    val savedLocations: Int,
    val timestamp: Long
)

@Serializable
data class DeviceRegistrationRequestDto(
    val token: String,
    val platform: String = "android",
    val appVersion: String = "1.0.0"
)

@Serializable
data class DeviceRegistrationResponseDto(
    val registered: Boolean,
    val message: String = ""
)

@Serializable
data class HealthResponseDto(
    val status: String,
    val timestamp: Long
)
