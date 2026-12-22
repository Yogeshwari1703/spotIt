package com.example.spotit.feature.items

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spotit.core.utils.AudioStorageManager
import com.example.spotit.core.utils.ImageStorageManager
import com.example.spotit.core.utils.PlaybackState
import com.example.spotit.core.utils.RecorderState
import com.example.spotit.core.utils.VoicePlayerManager
import com.example.spotit.core.utils.VoiceRecorderManager
import com.example.spotit.domain.model.Category
import com.example.spotit.domain.model.Item
import com.example.spotit.domain.model.LocationWithPath
import com.example.spotit.domain.model.StorageBox
import com.example.spotit.domain.model.VoiceNote
import com.example.spotit.domain.repository.CategoryRepository
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.LocationRepository
import com.example.spotit.domain.repository.StorageBoxRepository
import com.example.spotit.domain.repository.VoiceNoteRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import com.example.spotit.domain.usecase.ValidateItemUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

data class PendingVoiceNote(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String,
    val durationMs: Long,
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class AddEditItemUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val name: String = "",
    val categoryId: String? = null,
    val locationId: String? = null,
    val boxId: String? = null,
    val description: String = "",
    val tagsText: String = "",
    val imagePaths: List<String> = emptyList(),
    val existingVoiceNotes: List<VoiceNote> = emptyList(),
    val pendingVoiceNotes: List<PendingVoiceNote> = emptyList(),
    val categories: List<Category> = emptyList(),
    val locations: List<LocationWithPath> = emptyList(),
    val boxes: List<StorageBox> = emptyList(),
    val nameError: Boolean = false,
    val categoryError: Boolean = false,
    val draftRecordingPath: String? = null,
    val draftRecordingDurationMs: Long = 0L,
    val draftRecordingTitle: String = "",
    val userMessage: String? = null,
    val savedItemId: String? = null
)

@HiltViewModel
class AddEditItemViewModel @Inject constructor(
    private val itemRepository: ItemRepository,
    private val categoryRepository: CategoryRepository,
    private val locationRepository: LocationRepository,
    private val storageBoxRepository: StorageBoxRepository,
    private val voiceNoteRepository: VoiceNoteRepository,
    private val locationHierarchyUseCases: LocationHierarchyUseCases,
    private val validateItemUseCase: ValidateItemUseCase,
    private val imageStorageManager: ImageStorageManager,
    private val audioStorageManager: AudioStorageManager,
    private val voiceRecorderManager: VoiceRecorderManager,
    private val voicePlayerManager: VoicePlayerManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val editingItemId: String? = savedStateHandle.get<String>("itemId")?.takeIf { it.isNotBlank() }
    private val initialLocationId: String? = savedStateHandle.get<String>("locationId")?.takeIf { it.isNotBlank() }
    private val initialBoxId: String? = savedStateHandle.get<String>("boxId")?.takeIf { it.isNotBlank() }

    private var existingCreatedAt: Long = 0L
    private var existingAccessCount: Int = 0
    private var pendingCameraFile: File? = null
    private var savedSuccessfully = false

    private val _uiState = MutableStateFlow(
        AddEditItemUiState(
            isEditMode = editingItemId != null,
            locationId = initialLocationId,
            boxId = initialBoxId
        )
    )
    val uiState: StateFlow<AddEditItemUiState> = _uiState.asStateFlow()
    val recorderState: StateFlow<RecorderState> = voiceRecorderManager.state
    val playbackState: StateFlow<PlaybackState> = voicePlayerManager.state

    init {
        viewModelScope.launch {
            combine(
                categoryRepository.observeCategories(),
                locationRepository.observeLocations(),
                storageBoxRepository.observeBoxes()
            ) { cats, locs, boxes ->
                val flatLocs = locationHierarchyUseCases.buildFlatHierarchyList(locs, emptyMap())
                Triple(cats, flatLocs, boxes)
            }.collect { (cats, flatLocs, boxes) ->
                _uiState.update { current ->
                    current.copy(
                        categories = cats,
                        locations = flatLocs,
                        boxes = boxes,
                        categoryId = current.categoryId ?: cats.firstOrNull()?.id
                    )
                }
            }
        }

        viewModelScope.launch {
            if (editingItemId != null) {
                val details = itemRepository.getItemById(editingItemId)
                if (details != null) {
                    existingCreatedAt = details.item.createdAt
                    existingAccessCount = details.item.accessCount
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            name = details.item.name,
                            categoryId = details.item.categoryId,
                            locationId = details.item.locationId,
                            boxId = details.item.boxId,
                            description = details.item.description,
                            tagsText = details.item.tags.joinToString(", "),
                            imagePaths = details.item.imagePaths,
                            existingVoiceNotes = details.voiceNotes
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = false) }
    }

    fun onCategorySelect(categoryId: String) {
        _uiState.update { it.copy(categoryId = categoryId, categoryError = false) }
    }

    fun onLocationSelect(locationId: String?) {
        _uiState.update { it.copy(locationId = locationId) }
    }

    fun onBoxSelect(boxId: String?) {
        _uiState.update { it.copy(boxId = boxId) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun onTagsChange(value: String) {
        _uiState.update { it.copy(tagsText = value) }
    }

    fun onDraftTitleChange(value: String) {
        _uiState.update { it.copy(draftRecordingTitle = value) }
    }

    fun createCategory(name: String, icon: String = "other") {
        viewModelScope.launch {
            categoryRepository.addCategory(name, icon)
                .onSuccess { created ->
                    _uiState.update { it.copy(categoryId = created.id, categoryError = false) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(userMessage = err.message) }
                }
        }
    }

    fun prepareCameraCaptureUri(): Uri {
        val file = imageStorageManager.createCameraCaptureFile()
        pendingCameraFile = file
        return imageStorageManager.getFileProviderUri(file)
    }

    fun onCameraCaptureResult(success: Boolean) {
        val file = pendingCameraFile
        pendingCameraFile = null
        if (!success || file == null) {
            file?.delete()
            return
        }
        viewModelScope.launch {
            imageStorageManager.compressCapturedFile(file).onSuccess { path ->
                _uiState.update { it.copy(imagePaths = it.imagePaths + path) }
            }.onFailure {
                file.delete()
                _uiState.update { it.copy(userMessage = "Could not save captured photo.") }
            }
        }
    }

    fun onPhotosPicked(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = mutableListOf<String>()
            uris.forEach { uri ->
                imageStorageManager.importFromUri(uri).onSuccess { imported.add(it) }
            }
            if (imported.isNotEmpty()) {
                _uiState.update { it.copy(imagePaths = it.imagePaths + imported) }
            }
        }
    }

    fun removePhoto(path: String) {
        _uiState.update { it.copy(imagePaths = it.imagePaths - path) }
    }

    // ---- Voice Notes (MediaRecorder + MediaPlayer) ----

    fun startVoiceRecording() {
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
            _uiState.update { it.copy(userMessage = "Could not start recording. Please try again.") }
        }
    }

    fun stopVoiceRecording() {
        val result = voiceRecorderManager.stopRecording() ?: return
        _uiState.update {
            it.copy(
                draftRecordingPath = result.filePath,
                draftRecordingDurationMs = result.durationMs,
                draftRecordingTitle = ""
            )
        }
    }

    fun discardDraftRecording() {
        voiceRecorderManager.stopAndDiscard()
        val path = _uiState.value.draftRecordingPath
        if (path != null) {
            voicePlayerManager.release()
            audioStorageManager.deleteFile(path)
        }
        _uiState.update {
            it.copy(
                draftRecordingPath = null,
                draftRecordingDurationMs = 0L,
                draftRecordingTitle = ""
            )
        }
    }

    fun saveDraftVoiceNote() {
        val state = _uiState.value
        val path = state.draftRecordingPath ?: return
        voicePlayerManager.release()
        val nextIndex = state.existingVoiceNotes.size + state.pendingVoiceNotes.size + 1
        val title = state.draftRecordingTitle.trim().ifBlank { "Voice Note $nextIndex" }
        val pending = PendingVoiceNote(
            filePath = path,
            durationMs = state.draftRecordingDurationMs,
            title = title
        )
        _uiState.update {
            it.copy(
                pendingVoiceNotes = it.pendingVoiceNotes + pending,
                draftRecordingPath = null,
                draftRecordingDurationMs = 0L,
                draftRecordingTitle = ""
            )
        }
    }

    fun toggleDraftPreview() {
        val path = _uiState.value.draftRecordingPath ?: return
        voicePlayerManager.togglePlayPause(DRAFT_PREVIEW_ID, path)
    }

    fun togglePlayback(noteId: String, filePath: String) {
        voicePlayerManager.togglePlayPause(noteId, filePath)
    }

    fun seekPlayback(noteId: String, positionMs: Int) {
        voicePlayerManager.seekTo(noteId, positionMs)
    }

    fun removePendingVoiceNote(noteId: String) {
        val target = _uiState.value.pendingVoiceNotes.find { it.id == noteId } ?: return
        if (playbackState.value.activeNoteId == noteId) voicePlayerManager.release()
        audioStorageManager.deleteFile(target.filePath)
        _uiState.update { it.copy(pendingVoiceNotes = it.pendingVoiceNotes.filterNot { n -> n.id == noteId }) }
    }

    fun deleteExistingVoiceNote(noteId: String) {
        viewModelScope.launch {
            if (playbackState.value.activeNoteId == noteId) voicePlayerManager.release()
            voiceNoteRepository.deleteVoiceNote(noteId)
            _uiState.update {
                it.copy(existingVoiceNotes = it.existingVoiceNotes.filterNot { n -> n.id == noteId })
            }
        }
    }

    fun onLifecycleStop() {
        // Safely stop active recording/playback on lifecycle interruptions
        if (voiceRecorderManager.state.value.isRecording) {
            stopVoiceRecording()
        }
        voicePlayerManager.pause()
    }

    fun clearMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(userMessage = message) }
    }

    fun saveItem() {
        // If user hit Save while actively recording or holding a recorded draft, attach it automatically!
        if (voiceRecorderManager.state.value.isRecording) {
            stopVoiceRecording()
        }
        if (_uiState.value.draftRecordingPath != null) {
            saveDraftVoiceNote()
        }

        val state = _uiState.value
        val validation = validateItemUseCase(state.name, state.categoryId)
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    nameError = validation.nameError,
                    categoryError = validation.categoryError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val itemId = itemRepository.upsertItem(
                    Item(
                        id = editingItemId ?: "",
                        name = state.name.trim(),
                        categoryId = state.categoryId!!,
                        locationId = state.locationId,
                        boxId = state.boxId,
                        description = state.description.trim(),
                        imagePaths = state.imagePaths,
                        tags = validateItemUseCase.parseTags(state.tagsText),
                        accessCount = existingAccessCount,
                        createdAt = existingCreatedAt,
                        updatedAt = System.currentTimeMillis()
                    )
                )

                state.pendingVoiceNotes.forEach { pending ->
                    voiceNoteRepository.addVoiceNote(
                        VoiceNote(
                            id = pending.id,
                            itemId = itemId,
                            filePath = pending.filePath,
                            durationMs = pending.durationMs,
                            title = pending.title,
                            createdAt = pending.createdAt
                        )
                    )
                }

                savedSuccessfully = true
                _uiState.update { it.copy(isSaving = false, savedItemId = itemId) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, userMessage = e.localizedMessage ?: "Failed to save item")
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceRecorderManager.release()
        voicePlayerManager.release()
        if (!savedSuccessfully) {
            _uiState.value.draftRecordingPath?.let { audioStorageManager.deleteFile(it) }
            _uiState.value.pendingVoiceNotes.forEach { audioStorageManager.deleteFile(it.filePath) }
        }
    }

    companion object {
        const val DRAFT_PREVIEW_ID = "__draft_preview__"
    }
}
