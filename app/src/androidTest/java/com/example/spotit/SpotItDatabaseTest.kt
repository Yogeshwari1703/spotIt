package com.example.spotit

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.spotit.data.local.database.SpotItDatabase
import com.example.spotit.data.local.entities.CategoryEntity
import com.example.spotit.data.local.entities.ItemEntity
import com.example.spotit.data.local.entities.LocationEntity
import com.example.spotit.data.local.entities.VoiceNoteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpotItDatabaseTest {

    private lateinit var db: SpotItDatabase

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SpotItDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertSearchUpdateAndForeignKeyBehavior() = runTest {
        db.categoryDao().insertIgnore(CategoryEntity("cat_docs", "Documents", "documents", 1L))
        db.locationDao().upsert(LocationEntity("loc_drawer", "Top Drawer", null, 1L, 1L))

        val passport = ItemEntity(
            id = "item_1",
            name = "Passport",
            categoryId = "cat_docs",
            locationId = "loc_drawer",
            boxId = null,
            description = "Blue folder",
            imagePaths = "[]",
            tags = """["travel"]""",
            createdAt = 1L,
            updatedAt = 1L
        )
        db.itemDao().upsert(passport)
        db.voiceNoteDao().upsert(
            VoiceNoteEntity("vn_1", "item_1", "/tmp/vn_1.m4a", 4200L, "Passport hint", 2L)
        )

        // Search by name & description
        val found = db.itemDao().searchByText("Passport").first()
        assertEquals(1, found.size)
        assertEquals("item_1", found.first().id)

        // Deleting location must NOT delete items (SET_NULL foreign key)
        db.locationDao().deleteById("loc_drawer")
        val afterLocDelete = db.itemDao().getById("item_1")
        assertEquals("Passport", afterLocDelete?.name)
        assertNull(afterLocDelete?.locationId)

        // Deleting item cascades to voice_notes
        db.itemDao().deleteById("item_1")
        val notes = db.voiceNoteDao().getByItemId("item_1")
        assertTrue(notes.isEmpty())
    }
}
