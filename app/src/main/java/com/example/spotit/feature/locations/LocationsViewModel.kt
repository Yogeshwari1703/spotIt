package com.example.spotit.feature.locations

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.LocationWithPath
import com.example.spotit.domain.model.StorageLocation
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.LocationRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LocationsUiState(
    val isLoading: Boolean = true,
    val hierarchy: List<LocationWithPath> = emptyList(),
    val errorMessage: String? = null
)

@HiltViewModel
class LocationsViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    itemRepository: ItemRepository,
    private val hierarchyUseCases: LocationHierarchyUseCases
) : ViewModel() {

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val uiState: StateFlow<LocationsUiState> = combine(
        locationRepository.observeLocations(),
        itemRepository.observeAllItems()
    ) { locations, items ->
        val counts = items.mapNotNull { it.item.locationId }.groupingBy { it }.eachCount()
        LocationsUiState(
            isLoading = false,
            hierarchy = hierarchyUseCases.buildFlatHierarchyList(locations, counts)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocationsUiState()
    )

    fun saveLocation(id: String?, name: String, parentLocationId: String?, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = locationRepository.upsertLocation(
                StorageLocation(
                    id = id ?: "",
                    name = name,
                    parentLocationId = parentLocationId,
                    createdAt = 0L
                )
            )
            result.onSuccess {
                _errorMessage.value = null
                onResult(true)
            }.onFailure { err ->
                _errorMessage.value = err.message
                onResult(false)
            }
        }
    }

    fun deleteLocation(id: String) {
        viewModelScope.launch {
            locationRepository.deleteLocation(id)
        }
    }

    fun getInvalidParentIds(editingId: String?): Set<String> {
        if (editingId == null) return emptySet()
        val all = uiState.value.hierarchy.map { it.location }
        return hierarchyUseCases.getDescendantIds(editingId, all) + editingId
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

data class LocationDetailUiState(
    val isLoading: Boolean = true,
    val fullPath: String = "",
    val location: StorageLocation? = null,
    val subLocations: List<LocationWithPath> = emptyList(),
    val items: List<ItemDetails> = emptyList()
)

@HiltViewModel
class LocationDetailViewModel @Inject constructor(
    locationRepository: LocationRepository,
    itemRepository: ItemRepository,
    private val hierarchyUseCases: LocationHierarchyUseCases,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val locationId: String = savedStateHandle.get<String>("locationId").orEmpty()

    val uiState: StateFlow<LocationDetailUiState> = combine(
        locationRepository.observeLocations(),
        itemRepository.observeAllItems()
    ) { allLocations, allItems ->
        val byId = allLocations.associateBy { it.id }
        val loc = byId[locationId]
        val counts = allItems.mapNotNull { it.item.locationId }.groupingBy { it }.eachCount()
        val children = allLocations
            .filter { it.parentLocationId == locationId }
            .sortedBy { it.name.lowercase() }
            .map { child ->
                LocationWithPath(
                    location = child,
                    fullPath = hierarchyUseCases.buildFullPath(child.id, byId) ?: child.name,
                    depth = 1,
                    itemCount = counts[child.id] ?: 0
                )
            }
        LocationDetailUiState(
            isLoading = false,
            location = loc,
            fullPath = hierarchyUseCases.buildFullPath(locationId, byId) ?: loc?.name.orEmpty(),
            subLocations = children,
            items = allItems.filter { it.item.locationId == locationId }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LocationDetailUiState()
    )
}
