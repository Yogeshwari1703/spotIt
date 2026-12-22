package com.example.spotit.data.repository

import com.example.spotit.core.utils.AudioStorageManager
import com.example.spotit.data.local.dao.VoiceNoteDao
import com.example.spotit.data.mapper.toDomain
import com.example.spotit.data.mapper.toEntity
import com.example.spotit.domain.model.SyncStatus
import com.example.spotit.domain.model.VoiceNote
import com.example.spotit.domain.repository.VoiceNoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VoiceNoteRepositoryImpl @Inject constructor(
    private val voiceNoteDao: VoiceNoteDao,
    private val audioStorageManager: AudioStorageManager
) : VoiceNoteRepository {

    override fun observeVoiceNotesForItem(itemId: String): Flow<List<VoiceNote>> =
        voiceNoteDao.observeByItemId(itemId).map { list -> list.map { it.toDomain() } }

    override suspend fun getVoiceNotesForItem(itemId: String): List<VoiceNote> =
        voiceNoteDao.getByItemId(itemId).map { it.toDomain() }

    override suspend fun addVoiceNote(note: VoiceNote): VoiceNote {
        val id = note.id.ifBlank { UUID.randomUUID().toString() }
        val toSave = note.copy(
            id = id,
            createdAt = if (note.createdAt == 0L) System.currentTimeMillis() else note.createdAt,
            syncStatus = SyncStatus.PENDING_UPLOAD
        )
        voiceNoteDao.upsert(toSave.toEntity())
        return toSave
    }

    override suspend fun deleteVoiceNote(noteId: String) {
        val entity = voiceNoteDao.getById(noteId)
        if (entity != null) {
            audioStorageManager.deleteFile(entity.filePath)
            voiceNoteDao.deleteById(noteId)
        }
    }
}
