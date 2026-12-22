package com.example.spotit

import com.example.spotit.data.local.dao.CategoryDao
import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.entities.CategoryEntity
import com.example.spotit.data.repository.CategoryRepositoryImpl
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryRepositoryImplTest {

    private val categoryDao = mockk<CategoryDao>(relaxed = true)
    private val itemDao = mockk<ItemDao>(relaxed = true)
    private val repository = CategoryRepositoryImpl(categoryDao, itemDao)

    @Test
    fun addCategory_rejectsBlankAndDuplicateNames() = runTest {
        val blankResult = repository.addCategory("   ", "other")
        assertTrue(blankResult.isFailure)

        coEvery { categoryDao.findByName("Travel") } returns CategoryEntity("cat_1", "Travel", "other", 1L)
        val dupResult = repository.addCategory("Travel", "other")
        assertTrue(dupResult.isFailure)
        coVerify(exactly = 0) { categoryDao.insertIgnore(any()) }
    }

    @Test
    fun addCategory_trimsAndPersistsCustomCategory() = runTest {
        coEvery { categoryDao.findByName("Sports") } returns null
        coEvery { categoryDao.insertIgnore(any()) } returns 1L

        val result = repository.addCategory("  Sports  ", "")
        assertTrue(result.isSuccess)
        assertEquals("Sports", result.getOrNull()?.name)
        assertEquals("other", result.getOrNull()?.icon)
        coVerify(exactly = 1) { categoryDao.insertIgnore(any()) }
    }

    @Test
    fun deleteCategory_refusesDeleteWhenItemsReferenceIt() = runTest {
        coEvery { itemDao.countByCategory("cat_docs") } returns 2
        repository.deleteCategory("cat_docs")
        coVerify(exactly = 0) { categoryDao.deleteById("cat_docs") }

        coEvery { itemDao.countByCategory("cat_empty") } returns 0
        repository.deleteCategory("cat_empty")
        coVerify(exactly = 1) { categoryDao.deleteById("cat_empty") }
    }
}
