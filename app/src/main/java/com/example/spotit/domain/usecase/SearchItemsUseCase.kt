package com.example.spotit.domain.usecase

import com.example.spotit.domain.model.ItemDetails
import com.example.spotit.domain.model.SearchQuery
import com.example.spotit.domain.model.SortOption
import javax.inject.Inject

/**
 * Offline filtering and sorting over item records across name, category,
 * full location hierarchy path, description, and tags.
 */
class SearchItemsUseCase @Inject constructor() {

    operator fun invoke(
        items: List<ItemDetails>,
        query: SearchQuery
    ): List<ItemDetails> {
        val normalizedQuery = query.query.trim().lowercase()

        val filtered = items.filter { details ->
            val matchesCategory = query.categoryId == null || details.item.categoryId == query.categoryId
            val matchesLocation = query.locationId == null || details.item.locationId == query.locationId
            val matchesText = if (normalizedQuery.isEmpty()) {
                true
            } else {
                details.item.name.lowercase().contains(normalizedQuery) ||
                    details.item.description.lowercase().contains(normalizedQuery) ||
                    (details.category?.name?.lowercase()?.contains(normalizedQuery) == true) ||
                    (details.locationPath?.lowercase()?.contains(normalizedQuery) == true) ||
                    (details.box?.name?.lowercase()?.contains(normalizedQuery) == true) ||
                    details.item.tags.any { tag -> tag.lowercase().contains(normalizedQuery) }
            }
            matchesCategory && matchesLocation && matchesText
        }

        return when (query.sortOption) {
            SortOption.NEWEST_FIRST -> filtered.sortedByDescending { it.item.createdAt }
            SortOption.OLDEST_FIRST -> filtered.sortedBy { it.item.createdAt }
            SortOption.NAME_ASC -> filtered.sortedBy { it.item.name.lowercase() }
            SortOption.NAME_DESC -> filtered.sortedByDescending { it.item.name.lowercase() }
        }
    }

    fun buildSuggestions(items: List<ItemDetails>, currentInput: String, limit: Int = 5): List<String> {
        val needle = currentInput.trim().lowercase()
        if (needle.isEmpty()) return emptyList()

        val pool = linkedSetOf<String>()
        items.forEach { d ->
            if (d.item.name.lowercase().contains(needle)) pool.add(d.item.name)
            d.item.tags.forEach { tag ->
                if (tag.lowercase().contains(needle)) pool.add(tag)
            }
            d.category?.name?.let { cat ->
                if (cat.lowercase().contains(needle)) pool.add(cat)
            }
        }
        return pool.take(limit)
    }
}
