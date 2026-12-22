package com.example.spotit.di

import com.example.spotit.data.repository.CategoryRepositoryImpl
import com.example.spotit.data.repository.ItemRepositoryImpl
import com.example.spotit.data.repository.LocationRepositoryImpl
import com.example.spotit.data.repository.ReminderRepositoryImpl
import com.example.spotit.data.repository.SearchRepositoryImpl
import com.example.spotit.data.repository.StorageBoxRepositoryImpl
import com.example.spotit.data.repository.SyncRepositoryImpl
import com.example.spotit.data.repository.VoiceNoteRepositoryImpl
import com.example.spotit.domain.repository.CategoryRepository
import com.example.spotit.domain.repository.ItemRepository
import com.example.spotit.domain.repository.LocationRepository
import com.example.spotit.domain.repository.ReminderRepository
import com.example.spotit.domain.repository.SearchRepository
import com.example.spotit.domain.repository.StorageBoxRepository
import com.example.spotit.domain.repository.SyncRepository
import com.example.spotit.domain.repository.VoiceNoteRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindItemRepository(impl: ItemRepositoryImpl): ItemRepository
    @Binds @Singleton abstract fun bindCategoryRepository(impl: CategoryRepositoryImpl): CategoryRepository
    @Binds @Singleton abstract fun bindLocationRepository(impl: LocationRepositoryImpl): LocationRepository
    @Binds @Singleton abstract fun bindStorageBoxRepository(impl: StorageBoxRepositoryImpl): StorageBoxRepository
    @Binds @Singleton abstract fun bindVoiceNoteRepository(impl: VoiceNoteRepositoryImpl): VoiceNoteRepository
    @Binds @Singleton abstract fun bindReminderRepository(impl: ReminderRepositoryImpl): ReminderRepository
    @Binds @Singleton abstract fun bindSearchRepository(impl: SearchRepositoryImpl): SearchRepository
    @Binds @Singleton abstract fun bindSyncRepository(impl: SyncRepositoryImpl): SyncRepository
}
