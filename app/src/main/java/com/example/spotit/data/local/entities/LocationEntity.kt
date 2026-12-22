package com.example.spotit.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "locations",
    foreignKeys = [
        ForeignKey(
            entity = LocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_location_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["parent_location_id"]),
        Index(value = ["name"]),
        Index(value = ["sync_status"])
    ]
)
data class LocationEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "parent_location_id")
    val parentLocationId: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "sync_status")
    val syncStatus: String = "PENDING_UPLOAD"
)
