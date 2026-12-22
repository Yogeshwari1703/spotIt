package com.example.spotit.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.spotit.data.local.dao.CategoryDao
import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.dao.LocationDao
import com.example.spotit.data.local.dao.ReminderDao
import com.example.spotit.data.local.dao.SearchHistoryDao
import com.example.spotit.data.local.dao.StorageBoxDao
import com.example.spotit.data.local.dao.VoiceNoteDao
import com.example.spotit.data.local.entities.CategoryEntity
import com.example.spotit.data.local.entities.ItemEntity
import com.example.spotit.data.local.entities.LocationEntity
import com.example.spotit.data.local.entities.ReminderEntity
import com.example.spotit.data.local.entities.SearchHistoryEntity
import com.example.spotit.data.local.entities.StorageBoxEntity
import com.example.spotit.data.local.entities.VoiceNoteEntity

@Database(
    entities = [
        CategoryEntity::class,
        LocationEntity::class,
        StorageBoxEntity::class,
        ItemEntity::class,
        VoiceNoteEntity::class,
        ReminderEntity::class,
        SearchHistoryEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class SpotItDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun categoryDao(): CategoryDao
    abstract fun locationDao(): LocationDao
    abstract fun storageBoxDao(): StorageBoxDao
    abstract fun voiceNoteDao(): VoiceNoteDao
    abstract fun reminderDao(): ReminderDao
    abstract fun searchHistoryDao(): SearchHistoryDao
}
