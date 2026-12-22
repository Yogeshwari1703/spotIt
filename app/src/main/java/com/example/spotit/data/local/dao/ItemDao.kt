package com.example.spotit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spotit.data.local.entities.ItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Query("SELECT * FROM items WHERE sync_status != 'PENDING_DELETE' ORDER BY created_at DESC")
    fun observeAll(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE sync_status != 'PENDING_DELETE' ORDER BY created_at DESC")
    suspend fun getAll(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE sync_status != 'PENDING_DELETE' ORDER BY created_at DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE sync_status != 'PENDING_DELETE' ORDER BY access_count DESC, updated_at DESC LIMIT :limit")
    fun observeFrequent(limit: Int): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE id = :id AND sync_status != 'PENDING_DELETE' LIMIT 1")
    fun observeById(id: String): Flow<ItemEntity?>

    @Query("SELECT * FROM items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ItemEntity?

    @Query("SELECT * FROM items WHERE location_id = :locationId AND sync_status != 'PENDING_DELETE' ORDER BY name ASC")
    fun observeByLocation(locationId: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE box_id = :boxId AND sync_status != 'PENDING_DELETE' ORDER BY name ASC")
    fun observeByBox(boxId: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE category_id = :categoryId AND sync_status != 'PENDING_DELETE' ORDER BY created_at DESC")
    fun observeByCategory(categoryId: String): Flow<List<ItemEntity>>

    @Query(
        """
        SELECT * FROM items 
        WHERE sync_status != 'PENDING_DELETE'
          AND (
            name LIKE '%' || :query || '%'
            OR description LIKE '%' || :query || '%'
            OR tags LIKE '%' || :query || '%'
          )
        ORDER BY updated_at DESC
        """
    )
    fun searchByText(query: String): Flow<List<ItemEntity>>

    @Query("SELECT COUNT(*) FROM items WHERE sync_status != 'PENDING_DELETE'")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM items WHERE category_id = :categoryId AND sync_status != 'PENDING_DELETE'")
    suspend fun countByCategory(categoryId: String): Int

    @Query("SELECT COUNT(*) FROM items WHERE sync_status IN ('PENDING_UPLOAD', 'PENDING_DELETE')")
    fun observePendingSyncCount(): Flow<Int>

    @Query("SELECT * FROM items WHERE sync_status IN ('PENDING_UPLOAD', 'PENDING_DELETE')")
    suspend fun getPendingSyncItems(): List<ItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ItemEntity>)

    @Query("UPDATE items SET access_count = access_count + 1 WHERE id = :id")
    suspend fun incrementAccessCount(id: String)

    @Query("UPDATE items SET location_id = :locationId, updated_at = :updatedAt, sync_status = 'PENDING_UPLOAD' WHERE id = :itemId")
    suspend fun moveToLocation(itemId: String, locationId: String?, updatedAt: Long)

    @Query("UPDATE items SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM items")
    suspend fun deleteAll()
}
