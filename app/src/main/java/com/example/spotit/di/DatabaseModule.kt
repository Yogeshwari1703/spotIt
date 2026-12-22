package com.example.spotit.di

import android.content.Context
import androidx.room.Room
import com.example.spotit.core.common.AppConstants
import com.example.spotit.data.local.dao.CategoryDao
import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.dao.LocationDao
import com.example.spotit.data.local.dao.ReminderDao
import com.example.spotit.data.local.dao.SearchHistoryDao
import com.example.spotit.data.local.dao.StorageBoxDao
import com.example.spotit.data.local.dao.VoiceNoteDao
import com.example.spotit.data.local.database.DatabaseMigrations
import com.example.spotit.data.local.database.SpotItDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SpotItDatabase =
        Room.databaseBuilder(
            context,
            SpotItDatabase::class.java,
            AppConstants.DATABASE_NAME
        )
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()

    @Provides fun provideItemDao(db: SpotItDatabase): ItemDao = db.itemDao()
    @Provides fun provideCategoryDao(db: SpotItDatabase): CategoryDao = db.categoryDao()
    @Provides fun provideLocationDao(db: SpotItDatabase): LocationDao = db.locationDao()
    @Provides fun provideStorageBoxDao(db: SpotItDatabase): StorageBoxDao = db.storageBoxDao()
    @Provides fun provideVoiceNoteDao(db: SpotItDatabase): VoiceNoteDao = db.voiceNoteDao()
    @Provides fun provideReminderDao(db: SpotItDatabase): ReminderDao = db.reminderDao()
    @Provides fun provideSearchHistoryDao(db: SpotItDatabase): SearchHistoryDao = db.searchHistoryDao()
}
