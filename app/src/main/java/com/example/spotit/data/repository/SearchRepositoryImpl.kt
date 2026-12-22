package com.example.spotit.data.repository

import com.example.spotit.data.local.dao.SearchHistoryDao
import com.example.spotit.data.local.entities.SearchHistoryEntity
import com.example.spotit.data.mapper.toDomain
import com.example.spotit.domain.model.SearchHistoryEntry
import com.example.spotit.domain.repository.SearchRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SearchRepositoryImpl @Inject constructor(
    private val searchHistoryDao: SearchHistoryDao
) : SearchRepository {

    override fun observeRecentSearches(limit: Int): Flow<List<SearchHistoryEntry>> =
        searchHistoryDao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    override suspend fun recordSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        searchHistoryDao.upsert(
            SearchHistoryEntity(
                query = trimmed,
                searchedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteSearchEntry(id: Long) {
        searchHistoryDao.deleteById(id)
    }

    override suspend fun clearHistory() {
        searchHistoryDao.clearAll()
    }
}
