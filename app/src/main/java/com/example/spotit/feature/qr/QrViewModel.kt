package com.example.spotit.feature.qr

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spotit.core.utils.QrCodeGenerator
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.LocationWithPath
import com.example.spotit.domain.model.StorageBox
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.LocationRepository
import com.example.spotit.domain.repository.StorageBoxRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import com.example.spotit.domain.usecase.ParsedQrPayload
import com.example.spotit.domain.usecase.QrValidationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QrBoxesUiState(
    val isLoading: Boolean = true,
    val boxes: List<StorageBox> = emptyList(),
    val locations: List<LocationWithPath> = emptyList()
)

@HiltViewModel
class QrBoxesViewModel @Inject constructor(
    private val boxRepository: StorageBoxRepository,
    locationRepository: LocationRepository,
    private val hierarchyUseCases: LocationHierarchyUseCases,
    private val qrValidationUseCase: QrValidationUseCase
) : ViewModel() {

    val uiState: StateFlow<QrBoxesUiState> = combine(
        boxRepository.observeBoxes(),
        locationRepository.observeLocations()
    ) { boxes, locations ->
        val flat = hierarchyUseCases.buildFlatHierarchyList(locations, emptyMap())
        QrBoxesUiState(
            isLoading = false,
            boxes = boxes,
            locations = flat
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QrBoxesUiState()
    )

    fun createBox(name: String, locationId: String?, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val saved = boxRepository.upsertBox(
                StorageBox(
                    id = "",
                    name = name.trim(),
                    locationId = locationId,
                    qrCodeId = qrValidationUseCase.generateBoxQrId(),
                    createdAt = System.currentTimeMillis()
                )
            )
            onCreated(saved.id)
        }
    }

    fun deleteBox(boxId: String) {
        viewModelScope.launch { boxRepository.deleteBox(boxId) }
    }
}

data class QrBoxDetailUiState(
    val isLoading: Boolean = true,
    val box: StorageBox? = null,
    val qrBitmap: Bitmap? = null,
    val itemsInside: List<ItemDetails> = emptyList()
)

@HiltViewModel
class QrBoxDetailViewModel @Inject constructor(
    private val boxRepository: StorageBoxRepository,
    itemRepository: ItemRepository,
    private val qrValidationUseCase: QrValidationUseCase,
    private val qrCodeGenerator: QrCodeGenerator,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boxId: String = savedStateHandle.get<String>("boxId").orEmpty()

    private val _uiState = MutableStateFlow(QrBoxDetailUiState())
    val uiState: StateFlow<QrBoxDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val box = boxRepository.getBoxById(boxId)
            val qrBmp = box?.let {
                val payload = qrValidationUseCase.formatBoxQrPayload(it.qrCodeId)
                runCatching { qrCodeGenerator.generateQrBitmap(payload, 520) }.getOrNull()
            }
            _uiState.update { it.copy(box = box, qrBitmap = qrBmp, isLoading = false) }
        }

        viewModelScope.launch {
            itemRepository.observeItemsByBox(boxId).collect { items ->
                _uiState.update { it.copy(itemsInside = items) }
            }
        }
    }

    fun sharePrintableLabel() {
        val box = _uiState.value.box ?: return
        val payload = qrValidationUseCase.formatBoxQrPayload(box.qrCodeId)
        qrCodeGenerator.sharePrintableLabel(box.name, box.qrCodeId, payload)
    }
}

sealed interface QrScanResult {
    data object Idle : QrScanResult
    data class BoxFound(val boxId: String) : QrScanResult
    data class ItemFound(val itemId: String) : QrScanResult
    data object InvalidQr : QrScanResult
    data object NotFound : QrScanResult
}

@HiltViewModel
class QrScannerViewModel @Inject constructor(
    private val qrValidationUseCase: QrValidationUseCase,
    private val boxRepository: StorageBoxRepository,
    private val itemRepository: ItemRepository
) : ViewModel() {

    private val _scanResult = MutableStateFlow<QrScanResult>(QrScanResult.Idle)
    val scanResult: StateFlow<QrScanResult> = _scanResult.asStateFlow()

    private var handlingScan = false

    fun onBarcodeDetected(rawValue: String) {
        if (handlingScan) return
        handlingScan = true

        viewModelScope.launch {
            when (val parsed = qrValidationUseCase.parseQrPayload(rawValue)) {
                is ParsedQrPayload.Invalid -> {
                    _scanResult.value = QrScanResult.InvalidQr
                }
                is ParsedQrPayload.Box -> {
                    val box = boxRepository.getBoxByQrCodeId(parsed.qrCodeId)
                    _scanResult.value = if (box != null) {
                        QrScanResult.BoxFound(box.id)
                    } else {
                        QrScanResult.NotFound
                    }
                }
                is ParsedQrPayload.Item -> {
                    val item = itemRepository.getItemById(parsed.itemId)
                    _scanResult.value = if (item != null) {
                        QrScanResult.ItemFound(item.item.id)
                    } else {
                        QrScanResult.NotFound
                    }
                }
            }
        }
    }

    fun resetScan() {
        handlingScan = false
        _scanResult.value = QrScanResult.Idle
    }
}
