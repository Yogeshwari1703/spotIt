package com.example.spotit

import com.example.spotit.domain.model.Category
import com.example.spotit.domain.model.Item
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.SortOption
import com.example.spotit.domain.repository.CategoryRepository
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.LocationRepository
import com.example.spotit.domain.repository.SearchRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import com.example.spotit.domain.usecase.SearchItemsUseCase
import com.example.spotit.feature.search.SearchViewModel
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val itemRepository = mockk<ItemRepository>()
    private val categoryRepository = mockk<CategoryRepository>()
    private val locationRepository = mockk<LocationRepository>()
    private val searchRepository = mockk<SearchRepository>(relaxed = true)

    private val docs = Category("cat_docs", "Documents", "documents", 1L)
    private val elec = Category("cat_elec", "Electronics", "electronics", 1L)

    private val sampleItems = listOf(
        ItemDetails(
            item = Item("1", "Passport", docs.id, null, null, "Blue folder", emptyList(), listOf("travel"), 0, 100L, 100L),
            category = docs,
            locationPath = "Home → Bedroom",
            box = null,
            voiceNotes = emptyList()
        ),
        ItemDetails(
            item = Item("2", "USB Charger", elec.id, null, null, "65W", emptyList(), listOf("tech"), 0, 200L, 200L),
            category = elec,
            locationPath = "Home → Desk",
            box = null,
            voiceNotes = emptyList()
        )
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { itemRepository.observeAllItems() } returns flowOf(sampleItems)
        every { categoryRepository.observeCategories() } returns flowOf(listOf(docs, elec))
        every { locationRepository.observeLocations() } returns flowOf(emptyList())
        every { searchRepository.observeRecentSearches(any()) } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun queryCategoryAndSortUpdateStateFlowResults() = runTest {
        val viewModel = SearchViewModel(
            itemRepository = itemRepository,
            categoryRepository = categoryRepository,
            locationRepository = locationRepository,
            searchRepository = searchRepository,
            searchItemsUseCase = SearchItemsUseCase(),
            hierarchyUseCases = LocationHierarchyUseCases()
        )

        val job = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(listOf("2", "1"), viewModel.uiState.value.results.map { it.item.id })

        viewModel.selectSort(SortOption.NAME_ASC)
        advanceUntilIdle()
        assertEquals(listOf("1", "2"), viewModel.uiState.value.results.map { it.item.id })

        viewModel.submitSearch("passport")
        advanceUntilIdle()
        assertEquals(listOf("1"), viewModel.uiState.value.results.map { it.item.id })
        coVerify { searchRepository.recordSearch("passport") }

        job.cancel()
    }
}
