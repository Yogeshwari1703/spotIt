package com.example.spotit.feature.items

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.spotit.R
import com.example.spotit.core.designsystem.SpotItLoadingState
import com.example.spotit.core.permissions.PermissionHelpers
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditItemScreen(
    onNavigateBack: () -> Unit,
    onSaved: (String) -> Unit,
    viewModel: AddEditItemViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val recorderState by viewModel.recorderState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var showMicPermissionDialog by remember { mutableStateOf(false) }
    var locationExpanded by remember { mutableStateOf(false) }
    var boxExpanded by remember { mutableStateOf(false) }
    var noteToDeleteId by remember { mutableStateOf<Pair<Boolean, String>?>(null) } // isExisting to id

    // Safe lifecycle handling for MediaRecorder / MediaPlayer
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onLifecycleStop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.savedItemId) {
        val savedId = state.savedItemId
        if (savedId != null) onSaved(savedId)
    }

    LaunchedEffect(state.userMessage) {
        state.userMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris -> viewModel.onPhotosPicked(uris) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success -> viewModel.onCameraCaptureResult(success) }

    val cameraPermissionDeniedMsg = stringResource(R.string.photo_permission_denied)
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = viewModel.prepareCameraCaptureUri()
            takePictureLauncher.launch(uri)
        } else {
            viewModel.showMessage(cameraPermissionDeniedMsg)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceRecording()
        } else {
            showMicPermissionDialog = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (state.isEditMode) R.string.items_edit_title else R.string.items_add_title
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        if (state.isLoading) {
            SpotItLoadingState(modifier = Modifier.fillMaxSize().padding(innerPadding))
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Item Name
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = { Text(stringResource(R.string.items_field_name)) },
                placeholder = { Text(stringResource(R.string.items_field_name_hint)) },
                isError = state.nameError,
                supportingText = if (state.nameError) {
                    { Text(stringResource(R.string.items_error_name_required)) }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Categories
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.items_field_category),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = { showNewCategoryDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.items_new_category))
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(state.categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = state.categoryId == cat.id,
                            onClick = { viewModel.onCategorySelect(cat.id) },
                            label = { Text(cat.name) }
                        )
                    }
                }
                if (state.categoryError) {
                    Text(
                        text = stringResource(R.string.items_error_category_required),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // Hierarchical Location dropdown
            val selectedLocationLabel = state.locations
                .find { it.location.id == state.locationId }?.fullPath
                ?: stringResource(R.string.items_no_location)
            ExposedDropdownMenuBox(
                expanded = locationExpanded,
                onExpandedChange = { locationExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedLocationLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.items_field_location)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = locationExpanded,
                    onDismissRequest = { locationExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.items_no_location)) },
                        onClick = {
                            viewModel.onLocationSelect(null)
                            locationExpanded = false
                        }
                    )
                    state.locations.forEach { loc ->
                        DropdownMenuItem(
                            text = { Text(loc.fullPath) },
                            onClick = {
                                viewModel.onLocationSelect(loc.location.id)
                                locationExpanded = false
                            }
                        )
                    }
                }
            }

            // Optional Storage Box dropdown
            if (state.boxes.isNotEmpty()) {
                val selectedBoxLabel = state.boxes
                    .find { it.id == state.boxId }?.name
                    ?: stringResource(R.string.items_no_box)
                ExposedDropdownMenuBox(
                    expanded = boxExpanded,
                    onExpandedChange = { boxExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedBoxLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.items_field_box)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = boxExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = boxExpanded,
                        onDismissRequest = { boxExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.items_no_box)) },
                            onClick = {
                                viewModel.onBoxSelect(null)
                                boxExpanded = false
                            }
                        )
                        state.boxes.forEach { box ->
                            DropdownMenuItem(
                                text = { Text(box.name) },
                                onClick = {
                                    viewModel.onBoxSelect(box.id)
                                    boxExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Voice Notes section (can save item with ONLY name + voice note!)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.voice_notes_section),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.items_voice_note_only_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                VoiceNoteRecorderCard(
                    recorderState = recorderState,
                    draftFilePath = state.draftRecordingPath,
                    draftDurationMs = state.draftRecordingDurationMs,
                    draftTitle = state.draftRecordingTitle,
                    onDraftTitleChange = viewModel::onDraftTitleChange,
                    onStartRecording = {
                        if (PermissionHelpers.hasAudioPermission(context)) {
                            viewModel.startVoiceRecording()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onStopRecording = viewModel::stopVoiceRecording,
                    onDiscardDraft = viewModel::discardDraftRecording,
                    onSaveDraft = viewModel::saveDraftVoiceNote,
                    onPreviewToggle = viewModel::toggleDraftPreview,
                    isPreviewPlaying = playbackState.activeNoteId == AddEditItemViewModel.DRAFT_PREVIEW_ID &&
                        playbackState.isPlaying
                )

                state.existingVoiceNotes.forEach { note ->
                    VoiceNotePlaybackRow(
                        noteId = note.id,
                        title = note.title,
                        durationMs = note.durationMs,
                        createdAt = note.createdAt,
                        playbackState = playbackState,
                        onTogglePlay = { viewModel.togglePlayback(note.id, note.filePath) },
                        onSeek = { pos -> viewModel.seekPlayback(note.id, pos) },
                        onDelete = { noteToDeleteId = true to note.id }
                    )
                }

                state.pendingVoiceNotes.forEach { note ->
                    VoiceNotePlaybackRow(
                        noteId = note.id,
                        title = note.title,
                        durationMs = note.durationMs,
                        createdAt = note.createdAt,
                        playbackState = playbackState,
                        onTogglePlay = { viewModel.togglePlayback(note.id, note.filePath) },
                        onSeek = { pos -> viewModel.seekPlayback(note.id, pos) },
                        onDelete = { noteToDeleteId = false to note.id }
                    )
                }
            }

            // Photos section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.items_photos_section),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (PermissionHelpers.hasCameraPermission(context)) {
                                val uri = viewModel.prepareCameraCaptureUri()
                                takePictureLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.items_take_photo))
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.items_pick_photo))
                    }
                }

                if (state.imagePaths.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.imagePaths, key = { it }) { path ->
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = state.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { viewModel.removePhoto(path) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_delete),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Description (optional)
            OutlinedTextField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text(stringResource(R.string.items_field_description)) },
                placeholder = { Text(stringResource(R.string.items_field_description_hint)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Tags (optional)
            OutlinedTextField(
                value = state.tagsText,
                onValueChange = viewModel::onTagsChange,
                label = { Text(stringResource(R.string.items_field_tags)) },
                placeholder = { Text(stringResource(R.string.items_field_tags_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = viewModel::saveItem,
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showNewCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text(stringResource(R.string.category_add_title)) },
            text = {
                OutlinedTextField(
                    value = newCatName,
                    onValueChange = { newCatName = it },
                    label = { Text(stringResource(R.string.category_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            viewModel.createCategory(newCatName)
                            showNewCategoryDialog = false
                        }
                    }
                ) { Text(stringResource(R.string.action_add)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showMicPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showMicPermissionDialog = false },
            title = { Text(stringResource(R.string.voice_note_permission_title)) },
            text = { Text(stringResource(R.string.voice_note_permission_desc)) },
            confirmButton = {
                Button(onClick = {
                    showMicPermissionDialog = false
                    PermissionHelpers.openAppSettings(context)
                }) { Text(stringResource(R.string.action_open_settings)) }
            },
            dismissButton = {
                TextButton(onClick = { showMicPermissionDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    noteToDeleteId?.let { (isExisting, id) ->
        AlertDialog(
            onDismissRequest = { noteToDeleteId = null },
            title = { Text(stringResource(R.string.voice_note_delete_title)) },
            text = { Text(stringResource(R.string.voice_note_delete_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        if (isExisting) viewModel.deleteExistingVoiceNote(id)
                        else viewModel.removePendingVoiceNote(id)
                        noteToDeleteId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { noteToDeleteId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
