package com.example.spotit.data.repository

import com.example.spotit.data.local.dao.CategoryDao
import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.entities.CategoryEntity
import com.example.spotit.data.mapper.toDomain
import com.example.spotit.domain.model.Category
import com.example.spotit.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepositoryImpl @Inject constructor(
    private val categoryDao: CategoryDao,
    private val itemDao: ItemDao
) : CategoryRepository {

    override fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeCategoryCount(): Flow<Int> = categoryDao.observeCount()

    override suspend fun getCategoryById(id: String): Category? =
        categoryDao.getById(id)?.toDomain()

    override suspend fun addCategory(name: String, icon: String): Result<Category> {
        val clean = name.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Category name is required"))
        if (categoryDao.findByName(clean) != null) {
            return Result.failure(IllegalStateException("Category already exists"))
        }
        val entity = CategoryEntity(
            id = "cat_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            icon = icon.ifBlank { "other" },
            createdAt = System.currentTimeMillis()
        )
        categoryDao.insertIgnore(entity)
        return Result.success(entity.toDomain())
    }

    override suspend fun deleteCategory(id: String) {
        if (itemDao.countByCategory(id) == 0) {
            categoryDao.deleteById(id)
        }
    }
}
