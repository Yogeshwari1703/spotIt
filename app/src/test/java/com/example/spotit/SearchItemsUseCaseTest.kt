package com.example.spotit

import com.example.spotit.domain.model.Category
import com.example.spotit.domain.model.Item
import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.SearchQuery
import com.example.spotit.domain.model.SortOption
import com.example.spotit.domain.model.StorageBox
import com.example.spotit.domain.usecase.SearchItemsUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchItemsUseCaseTest {

    private val useCase = SearchItemsUseCase()

    private val docs = Category("cat_docs", "Documents", "documents", 1L)
    private val elec = Category("cat_elec", "Electronics", "electronics", 1L)

    private val items = listOf(
        ItemDetails(
            item = Item(
                id = "1", name = "Passport", categoryId = docs.id, locationId = "loc_drawer",
                boxId = null, description = "Kept inside the blue folder",
                imagePaths = emptyList(), tags = listOf("travel", "id"),
                accessCount = 5, createdAt = 100L, updatedAt = 100L
            ),
            category = docs,
            locationPath = "Home → Bedroom → Cupboard → Top Drawer",
            box = null,
            voiceNotes = emptyList()
        ),
        ItemDetails(
            item = Item(
                id = "2", name = "Laptop Charger", categoryId = elec.id, locationId = "loc_desk",
                boxId = "box_1", description = "65W USB-C adapter",
                imagePaths = emptyList(), tags = listOf("work", "cable"),
                accessCount = 2, createdAt = 200L, updatedAt = 200L
            ),
            category = elec,
            locationPath = "Home → Study → Desk",
            box = StorageBox("box_1", "Tech Pouch", "loc_desk", "BOX-TECH1234", 1L),
            voiceNotes = emptyList()
        )
    )

    @Test
    fun searchMatchesNameDescriptionTagCategoryAndLocationPath() {
        assertEquals(listOf("1"), useCase(items, SearchQuery(query = "passport")).map { it.item.id })
        assertEquals(listOf("1"), useCase(items, SearchQuery(query = "blue folder")).map { it.item.id })
        assertEquals(listOf("1"), useCase(items, SearchQuery(query = "travel")).map { it.item.id })
        assertEquals(listOf("1"), useCase(items, SearchQuery(query = "top drawer")).map { it.item.id })
        assertEquals(listOf("2"), useCase(items, SearchQuery(query = "electronics")).map { it.item.id })
        assertEquals(listOf("2"), useCase(items, SearchQuery(query = "tech pouch")).map { it.item.id })
    }

    @Test
    fun searchFiltersByCategoryAndSortsByNameAndDate() {
        val newest = useCase(items, SearchQuery(sortOption = SortOption.NEWEST_FIRST))
        assertEquals(listOf("2", "1"), newest.map { it.item.id })

        val nameAsc = useCase(items, SearchQuery(sortOption = SortOption.NAME_ASC))
        assertEquals(listOf("2", "1"), nameAsc.map { it.item.id }) // Laptop Charger < Passport

        val onlyDocs = useCase(items, SearchQuery(categoryId = docs.id))
        assertEquals(listOf("1"), onlyDocs.map { it.item.id })
    }

    @Test
    fun buildSuggestions_returnsMatchingNamesAndTags() {
        val suggestions = useCase.buildSuggestions(items, "pas")
        assertTrue(suggestions.contains("Passport"))
    }
}
