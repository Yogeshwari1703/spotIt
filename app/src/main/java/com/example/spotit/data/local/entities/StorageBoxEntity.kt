package com.example.spotit.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "storage_boxes",
    foreignKeys = [
        ForeignKey(
            entity = LocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["location_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["qr_code_id"], unique = true),
        Index(value = ["location_id"])
    ]
)
data class StorageBoxEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "location_id")
    val locationId: String?,
    @ColumnInfo(name = "qr_code_id")
    val qrCodeId: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
