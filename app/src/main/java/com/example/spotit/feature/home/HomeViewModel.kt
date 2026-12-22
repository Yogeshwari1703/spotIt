package com.example.spotit.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spotit.domain.model.Category
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.LocationWithPath
import com.example.spotit.domain.repository.CategoryRepository
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.LocationRepository
import com.example.spotit.domain.repository.StorageBoxRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val totalItems: Int = 0,
    val totalCategories: Int = 0,
    val totalBoxes: Int = 0,
    val pendingSyncCount: Int = 0,
    val recentItems: List<ItemDetails> = emptyList(),
    val frequentItems: List<ItemDetails> = emptyList(),
    val categories: List<Category> = emptyList(),
    val recentLocations: List<LocationWithPath> = emptyList()
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    itemRepository: ItemRepository,
    categoryRepository: CategoryRepository,
    locationRepository: LocationRepository,
    storageBoxRepository: StorageBoxRepository,
    private val locationHierarchyUseCases: LocationHierarchyUseCases
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        itemRepository.observeAllItems(),
        itemRepository.observeRecentItems(5),
        itemRepository.observeFrequentItems(5),
        categoryRepository.observeCategories(),
        locationRepository.observeLocations(),
        storageBoxRepository.observeBoxCount(),
        itemRepository.observePendingSyncCount()
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val allItems = args[0] as List<ItemDetails>
        @Suppress("UNCHECKED_CAST")
        val recent = args[1] as List<ItemDetails>
        @Suppress("UNCHECKED_CAST")
        val frequent = (args[2] as List<ItemDetails>).filter { it.item.accessCount > 0 }
        @Suppress("UNCHECKED_CAST")
        val categories = args[3] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val locations = args[4] as List<com.example.spotit.domain.model.StorageLocation>
        val boxCount = args[5] as Int
        val pendingSync = args[6] as Int

        val countsByLoc = allItems.mapNotNull { it.item.locationId }.groupingBy { it }.eachCount()
        val locById = locations.associateBy { it.id }
        val recentLocations = locations
            .sortedByDescending { it.createdAt }
            .take(5)
            .map { loc ->
                LocationWithPath(
                    location = loc,
                    fullPath = locationHierarchyUseCases.buildFullPath(loc.id, locById) ?: loc.name,
                    depth = locationHierarchyUseCases.getDepth(loc.id, locById),
                    itemCount = countsByLoc[loc.id] ?: 0
                )
            }

        HomeUiState(
            isLoading = false,
            totalItems = allItems.size,
            totalCategories = categories.size,
            totalBoxes = boxCount,
            pendingSyncCount = pendingSync,
            recentItems = recent,
            frequentItems = frequent,
            categories = categories,
            recentLocations = recentLocations
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )
}
