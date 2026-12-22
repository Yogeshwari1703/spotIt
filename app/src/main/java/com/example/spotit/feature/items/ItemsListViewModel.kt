package com.example.spotit.feature.items

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spotit.domain.model.Category
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.repository.CategoryRepository
import com.example.spotit.domain.repository.ItemRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ItemsListUiState(
    val isLoading: Boolean = true,
    val items: List<ItemDetails> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: String? = null
)

@HiltViewModel
class ItemsListViewModel @Inject constructor(
    itemRepository: ItemRepository,
    categoryRepository: CategoryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val initialCat = savedStateHandle.get<String>("categoryId")?.takeIf { it.isNotBlank() }
    private val selectedCategoryId = MutableStateFlow(initialCat)

    val uiState: StateFlow<ItemsListUiState> = combine(
        itemRepository.observeAllItems(),
        categoryRepository.observeCategories(),
        selectedCategoryId
    ) { allItems, categories, catId ->
        val filtered = if (catId == null) allItems else allItems.filter { it.item.categoryId == catId }
        ItemsListUiState(
            isLoading = false,
            items = filtered,
            categories = categories,
            selectedCategoryId = catId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ItemsListUiState(selectedCategoryId = initialCat)
    )

    fun selectCategory(categoryId: String?) {
        selectedCategoryId.value = categoryId
    }
}
