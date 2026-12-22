package com.example.spotit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spotit.data.local.entities.LocationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {
    @Query("SELECT * FROM locations WHERE sync_status != 'PENDING_DELETE' ORDER BY name ASC")
    fun observeAll(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE sync_status != 'PENDING_DELETE' ORDER BY updated_at DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE sync_status != 'PENDING_DELETE' ORDER BY name ASC")
    suspend fun getAll(): List<LocationEntity>

    @Query("SELECT * FROM locations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LocationEntity?

    @Query("SELECT * FROM locations WHERE sync_status IN ('PENDING_UPLOAD', 'PENDING_DELETE')")
    suspend fun getPendingSyncLocations(): List<LocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(location: LocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(locations: List<LocationEntity>)

    @Query("UPDATE locations SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("DELETE FROM locations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM locations")
    suspend fun deleteAll()
}
