package com.example.spotit.feature.items

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spotit.core.utils.AudioStorageManager
import com.example.spotit.core.utils.PlaybackState
import com.example.spotit.core.utils.QrCodeGenerator
import com.example.spotit.core.utils.RecorderState
import com.example.spotit.core.utils.VoicePlayerManager
import com.example.spotit.core.utils.VoiceRecorderManager
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.LocationWithPath
import com.example.spotit.domain.model.VoiceNote
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.LocationRepository
import com.example.spotit.domain.repository.VoiceNoteRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import com.example.spotit.domain.usecase.QrValidationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ItemDetailUiState(
    val isLoading: Boolean = true,
    val details: ItemDetails? = null,
    val allLocations: List<LocationWithPath> = emptyList(),
    val qrBitmap: Bitmap? = null,
    val draftRecordingPath: String? = null,
    val draftRecordingDurationMs: Long = 0L,
    val draftRecordingTitle: String = "",
    val deleted: Boolean = false,
    val userMessage: String? = null
)

@HiltViewModel
class ItemDetailViewModel @Inject constructor(
    private val itemRepository: ItemRepository,
    private val locationRepository: LocationRepository,
    private val voiceNoteRepository: VoiceNoteRepository,
    private val locationHierarchyUseCases: LocationHierarchyUseCases,
    private val qrValidationUseCase: QrValidationUseCase,
    private val qrCodeGenerator: QrCodeGenerator,
    private val voicePlayerManager: VoicePlayerManager,
    private val voiceRecorderManager: VoiceRecorderManager,
    private val audioStorageManager: AudioStorageManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val itemId: String = savedStateHandle.get<String>("itemId").orEmpty()

    private val _uiState = MutableStateFlow(ItemDetailUiState())
    val uiState: StateFlow<ItemDetailUiState> = _uiState.asStateFlow()
    val playbackState: StateFlow<PlaybackState> = voicePlayerManager.state
    val recorderState: StateFlow<RecorderState> = voiceRecorderManager.state

    init {
        viewModelScope.launch {
            if (itemId.isNotBlank()) {
                itemRepository.recordItemAccess(itemId)
            }
        }

        val qrBitmap = if (itemId.isNotBlank()) {
            runCatching {
                qrCodeGenerator.generateQrBitmap(qrValidationUseCase.formatItemQrPayload(itemId), 420)
            }.getOrNull()
        } else null
        _uiState.update { it.copy(qrBitmap = qrBitmap) }

        viewModelScope.launch {
            combine(
                itemRepository.observeItemById(itemId),
                locationRepository.observeLocations()
            ) { details, locations ->
                val flat = locationHierarchyUseCases.buildFlatHierarchyList(locations, emptyMap())
                details to flat
            }.collect { (details, flat) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        details = details,
                        allLocations = flat
                    )
                }
            }
        }
    }

    fun togglePlayPause(noteId: String, filePath: String) {
        voicePlayerManager.togglePlayPause(noteId, filePath)
    }

    fun seekTo(noteId: String, positionMs: Int) {
        voicePlayerManager.seekTo(noteId, positionMs)
    }

    fun startRecording() {
        voicePlayerManager.release()
        voiceRecorderManager.startRecording(
            onMaxDurationReached = { result ->
                _uiState.update {
                    it.copy(
                        draftRecordingPath = result.filePath,
                        draftRecordingDurationMs = result.durationMs,
                        draftRecordingTitle = ""
                    )
                }
            }
        ).onFailure {
            _uiState.update { it.copy(userMessage = "Could not start recording.") }
        }
    }

    fun stopRecording() {
        val result = voiceRecorderManager.stopRecording() ?: return
        _uiState.update {
            it.copy(
                draftRecordingPath = result.filePath,
                draftRecordingDurationMs = result.durationMs,
                draftRecordingTitle = ""
            )
        }
    }

    fun onDraftTitleChange(value: String) {
        _uiState.update { it.copy(draftRecordingTitle = value) }
    }

    fun discardDraft() {
        voiceRecorderManager.stopAndDiscard()
        _uiState.value.draftRecordingPath?.let { path ->
            voicePlayerManager.release()
            audioStorageManager.deleteFile(path)
        }
        _uiState.update {
            it.copy(draftRecordingPath = null, draftRecordingDurationMs = 0L, draftRecordingTitle = "")
        }
    }

    fun saveDraftNote() {
        val state = _uiState.value
        val path = state.draftRecordingPath ?: return
        voicePlayerManager.release()
        val count = state.details?.voiceNotes?.size ?: 0
        val title = state.draftRecordingTitle.trim().ifBlank { "Voice Note ${count + 1}" }
        viewModelScope.launch {
            voiceNoteRepository.addVoiceNote(
                VoiceNote(
                    id = "",
                    itemId = itemId,
                    filePath = path,
                    durationMs = state.draftRecordingDurationMs,
                    title = title,
                    createdAt = System.currentTimeMillis()
                )
            )
            _uiState.update {
                it.copy(
                    draftRecordingPath = null,
                    draftRecordingDurationMs = 0L,
                    draftRecordingTitle = "",
                    userMessage = "Voice note saved"
                )
            }
        }
    }

    fun toggleDraftPreview() {
        val path = _uiState.value.draftRecordingPath ?: return
        voicePlayerManager.togglePlayPause(AddEditItemViewModel.DRAFT_PREVIEW_ID, path)
    }

    fun deleteVoiceNote(noteId: String) {
        viewModelScope.launch {
            if (playbackState.value.activeNoteId == noteId) voicePlayerManager.release()
            voiceNoteRepository.deleteVoiceNote(noteId)
        }
    }

    fun moveToLocation(newLocationId: String?) {
        viewModelScope.launch {
            itemRepository.moveItemToLocation(itemId, newLocationId)
        }
    }

    fun shareItemQr() {
        val name = _uiState.value.details?.item?.name ?: return
        val payload = qrValidationUseCase.formatItemQrPayload(itemId)
        qrCodeGenerator.sharePrintableLabel(name, itemId.take(12).uppercase(), payload)
    }

    fun deleteItem() {
        viewModelScope.launch {
            voicePlayerManager.release()
            voiceRecorderManager.release()
            itemRepository.deleteItem(itemId)
            _uiState.update { it.copy(deleted = true) }
        }
    }

    fun onLifecycleStop() {
        if (voiceRecorderManager.state.value.isRecording) stopRecording()
        voicePlayerManager.pause()
    }

    fun clearMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        voicePlayerManager.release()
        voiceRecorderManager.release()
        _uiState.value.draftRecordingPath?.let { audioStorageManager.deleteFile(it) }
    }
}
