package com.example.spotit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spotit.data.local.entities.StorageBoxEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StorageBoxDao {
    @Query("SELECT * FROM storage_boxes ORDER BY created_at DESC")
    fun observeAll(): Flow<List<StorageBoxEntity>>

    @Query("SELECT * FROM storage_boxes ORDER BY created_at DESC")
    suspend fun getAll(): List<StorageBoxEntity>

    @Query("SELECT COUNT(*) FROM storage_boxes")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM storage_boxes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StorageBoxEntity?

    @Query("SELECT * FROM storage_boxes WHERE LOWER(qr_code_id) = LOWER(:qrCodeId) LIMIT 1")
    suspend fun getByQrCodeId(qrCodeId: String): StorageBoxEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(box: StorageBoxEntity)

    @Query("DELETE FROM storage_boxes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM storage_boxes")
    suspend fun deleteAll()
}
