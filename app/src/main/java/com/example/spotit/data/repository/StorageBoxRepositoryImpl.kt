package com.example.spotit.data.repository

import com.example.spotit.data.local.dao.ItemDao
import com.example.spotit.data.local.dao.LocationDao
import com.example.spotit.data.local.dao.StorageBoxDao
import com.example.spotit.data.mapper.toDomain
import com.example.spotit.data.mapper.toEntity
import com.example.spotit.domain.model.StorageBox
import com.example.spotit.domain.repository.StorageBoxRepository
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import com.example.spotit.domain.usecase.QrValidationUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageBoxRepositoryImpl @Inject constructor(
    private val storageBoxDao: StorageBoxDao,
    private val locationDao: LocationDao,
    private val itemDao: ItemDao,
    private val hierarchyUseCases: LocationHierarchyUseCases,
    private val qrValidationUseCase: QrValidationUseCase
) : StorageBoxRepository {

    override fun observeBoxes(): Flow<List<StorageBox>> = combine(
        storageBoxDao.observeAll(),
        locationDao.observeAll(),
        itemDao.observeAll()
    ) { boxes, locations, items ->
        val locById = locations.associateBy({ it.id }, { it.toDomain() })
        val countByBox = items.mapNotNull { it.boxId }.groupingBy { it }.eachCount()
        boxes.map { entity ->
            entity.toDomain(
                locationPath = hierarchyUseCases.buildFullPath(entity.locationId, locById),
                itemCount = countByBox[entity.id] ?: 0
            )
        }
    }

    override fun observeBoxCount(): Flow<Int> = storageBoxDao.observeCount()

    override suspend fun getBoxById(id: String): StorageBox? {
        val entity = storageBoxDao.getById(id) ?: return null
        val locById = locationDao.getAll().associateBy({ it.id }, { it.toDomain() })
        return entity.toDomain(
            locationPath = hierarchyUseCases.buildFullPath(entity.locationId, locById)
        )
    }

    override suspend fun getBoxByQrCodeId(qrCodeId: String): StorageBox? {
        val entity = storageBoxDao.getByQrCodeId(qrCodeId) ?: return null
        val locById = locationDao.getAll().associateBy({ it.id }, { it.toDomain() })
        return entity.toDomain(
            locationPath = hierarchyUseCases.buildFullPath(entity.locationId, locById)
        )
    }

    override suspend fun upsertBox(box: StorageBox): StorageBox {
        val now = System.currentTimeMillis()
        val id = box.id.ifBlank { UUID.randomUUID().toString() }
        val qrId = box.qrCodeId.ifBlank { qrValidationUseCase.generateBoxQrId() }
        val toSave = box.copy(
            id = id,
            name = box.name.trim(),
            qrCodeId = qrId,
            createdAt = if (box.createdAt == 0L) now else box.createdAt
        )
        storageBoxDao.upsert(toSave.toEntity())
        return toSave
    }

    override suspend fun deleteBox(id: String) {
        storageBoxDao.deleteById(id)
    }
}
