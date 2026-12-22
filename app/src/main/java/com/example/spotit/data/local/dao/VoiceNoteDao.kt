package com.example.spotit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.spotit.data.local.entities.VoiceNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceNoteDao {
    @Query("SELECT * FROM voice_notes ORDER BY created_at DESC")
    fun observeAll(): Flow<List<VoiceNoteEntity>>

    @Query("SELECT * FROM voice_notes WHERE item_id = :itemId ORDER BY created_at DESC")
    fun observeByItemId(itemId: String): Flow<List<VoiceNoteEntity>>

    @Query("SELECT * FROM voice_notes WHERE item_id = :itemId ORDER BY created_at DESC")
    suspend fun getByItemId(itemId: String): List<VoiceNoteEntity>

    @Query("SELECT * FROM voice_notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VoiceNoteEntity?

    @Query("SELECT * FROM voice_notes")
    suspend fun getAll(): List<VoiceNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: VoiceNoteEntity)

    @Query("DELETE FROM voice_notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM voice_notes")
    suspend fun deleteAll()
}
