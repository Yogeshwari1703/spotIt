package com.example.spotit.data.local.database

import com.example.spotit.data.local.dao.CategoryDao
import com.example.spotit.data.local.dao.LocationDao
import com.example.spotit.data.local.entities.CategoryEntity
import com.example.spotit.data.local.entities.LocationEntity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Seeds default categories idempotently on first launch.
 * Never fabricates fake personal items — only structural starter categories
 * and a basic Home → Bedroom/Living Room skeleton if the DB is empty.
 */
@Singleton
class DatabaseSeeder @Inject constructor(
    private val categoryDao: CategoryDao,
    private val locationDao: LocationDao
) {
    suspend fun seedIfNeeded() {
        val now = System.currentTimeMillis()
        val defaultCategories = listOf(
            CategoryEntity(id = "cat_electronics", name = "Electronics", icon = "electronics", createdAt = now),
            CategoryEntity(id = "cat_documents", name = "Documents", icon = "documents", createdAt = now),
            CategoryEntity(id = "cat_clothing", name = "Clothing", icon = "clothing", createdAt = now),
            CategoryEntity(id = "cat_accessories", name = "Accessories", icon = "accessories", createdAt = now),
            CategoryEntity(id = "cat_household", name = "Household", icon = "household", createdAt = now),
            CategoryEntity(id = "cat_books", name = "Books", icon = "books", createdAt = now),
            CategoryEntity(id = "cat_medicines", name = "Medicines", icon = "medicines", createdAt = now),
            CategoryEntity(id = "cat_other", name = "Other", icon = "other", createdAt = now)
        )
        categoryDao.insertAllIgnore(defaultCategories)

        if (locationDao.getAll().isEmpty()) {
            val defaultLocations = listOf(
                LocationEntity(
                    id = "loc_home",
                    name = "Home",
                    parentLocationId = null,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "PENDING_UPLOAD"
                ),
                LocationEntity(
                    id = "loc_bedroom",
                    name = "Bedroom",
                    parentLocationId = "loc_home",
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "PENDING_UPLOAD"
                ),
                LocationEntity(
                    id = "loc_living_room",
                    name = "Living Room",
                    parentLocationId = "loc_home",
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = "PENDING_UPLOAD"
                )
            )
            locationDao.upsertAll(defaultLocations)
        }
    }
}
