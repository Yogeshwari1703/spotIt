package com.example.spotit.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spotit.domain.model.Category
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.LocationWithPath
import com.example.spotit.domain.model.SearchHistoryEntry
import com.example.spotit.domain.model.SearchQuery
import com.example.spotit.domain.model.SortOption
import com.example.spotit.domain.repository.CategoryRepository
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.LocationRepository
import com.example.spotit.domain.repository.SearchRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import com.example.spotit.domain.usecase.SearchItemsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val selectedCategoryId: String? = null,
    val selectedLocationId: String? = null,
    val sortOption: SortOption = SortOption.NEWEST_FIRST,
    val results: List<ItemDetails> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val recentSearches: List<SearchHistoryEntry> = emptyList(),
    val categories: List<Category> = emptyList(),
    val locations: List<LocationWithPath> = emptyList()
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    itemRepository: ItemRepository,
    categoryRepository: CategoryRepository,
    locationRepository: LocationRepository,
    private val searchRepository: SearchRepository,
    private val searchItemsUseCase: SearchItemsUseCase,
    private val hierarchyUseCases: LocationHierarchyUseCases
) : ViewModel() {

    private val searchParams = MutableStateFlow(SearchQuery())

    val uiState: StateFlow<SearchUiState> = combine(
        itemRepository.observeAllItems(),
        categoryRepository.observeCategories(),
        locationRepository.observeLocations(),
        searchRepository.observeRecentSearches(8),
        searchParams
    ) { allItems, categories, locations, history, params ->
        val filtered = searchItemsUseCase(allItems, params)
        val suggestions = searchItemsUseCase.buildSuggestions(allItems, params.query)
        val flatLocs = hierarchyUseCases.buildFlatHierarchyList(locations, emptyMap())
        SearchUiState(
            query = params.query,
            selectedCategoryId = params.categoryId,
            selectedLocationId = params.locationId,
            sortOption = params.sortOption,
            results = filtered,
            suggestions = suggestions,
            recentSearches = history,
            categories = categories,
            locations = flatLocs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState()
    )

    fun onQueryChange(newQuery: String) {
        searchParams.update { it.copy(query = newQuery) }
    }

    fun submitSearch(query: String = searchParams.value.query) {
        searchParams.update { it.copy(query = query) }
        viewModelScope.launch { searchRepository.recordSearch(query) }
    }

    fun selectCategory(categoryId: String?) {
        searchParams.update { it.copy(categoryId = if (it.categoryId == categoryId) null else categoryId) }
    }

    fun selectLocation(locationId: String?) {
        searchParams.update { it.copy(locationId = locationId) }
    }

    fun selectSort(sortOption: SortOption) {
        searchParams.update { it.copy(sortOption = sortOption) }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch { searchRepository.deleteSearchEntry(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { searchRepository.clearHistory() }
    }
}
