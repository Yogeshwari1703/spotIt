package com.example.spotit.data.repository

import com.example.spotit.data.local.dao.LocationDao
import com.example.spotit.data.mapper.toDomain
import com.example.spotit.data.mapper.toEntity
import com.example.spotit.domain.model.StorageLocation
import com.example.spotit.domain.model.SyncStatus
import com.example.spotit.domain.repository.LocationRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationRepositoryImpl @Inject constructor(
    private val locationDao: LocationDao,
    private val hierarchyUseCases: LocationHierarchyUseCases
) : LocationRepository {

    override fun observeLocations(): Flow<List<StorageLocation>> =
        locationDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeRecentLocations(limit: Int): Flow<List<StorageLocation>> =
        locationDao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun getAllLocations(): List<StorageLocation> =
        locationDao.getAll().map { it.toDomain() }

    override suspend fun getLocationById(id: String): StorageLocation? =
        locationDao.getById(id)?.toDomain()

    override suspend fun upsertLocation(location: StorageLocation): Result<StorageLocation> {
        val cleanName = location.name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Location name cannot be empty"))
        }

        val id = location.id.ifBlank { "loc_${UUID.randomUUID().toString().take(8)}" }
        val existingAll = getAllLocations()
        if (hierarchyUseCases.wouldCreateCycle(id, location.parentLocationId, existingAll)) {
            return Result.failure(IllegalStateException("Circular location hierarchy detected"))
        }

        val now = System.currentTimeMillis()
        val updated = location.copy(
            id = id,
            name = cleanName,
            createdAt = if (location.createdAt == 0L) now else location.createdAt,
            syncStatus = SyncStatus.PENDING_UPLOAD
        )
        locationDao.upsert(updated.toEntity(updatedAt = now))
        return Result.success(updated)
    }

    override suspend fun deleteLocation(id: String) {
        // ForeignKey.SET_NULL safely unassigns items and promotes child locations without data loss.
        locationDao.deleteById(id)
    }
}
