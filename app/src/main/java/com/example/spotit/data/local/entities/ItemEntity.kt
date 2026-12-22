package com.example.spotit.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "items",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = LocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["location_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = StorageBoxEntity::class,
            parentColumns = ["id"],
            childColumns = ["box_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["name"]),
        Index(value = ["category_id"]),
        Index(value = ["location_id"]),
        Index(value = ["box_id"]),
        Index(value = ["created_at"]),
        Index(value = ["access_count"]),
        Index(value = ["sync_status"])
    ]
)
data class ItemEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "category_id")
    val categoryId: String,
    @ColumnInfo(name = "location_id")
    val locationId: String?,
    @ColumnInfo(name = "box_id")
    val boxId: String?,
    val description: String,
    @ColumnInfo(name = "image_paths")
    val imagePaths: String, // JSON array of file paths in app-private storage
    val tags: String,       // JSON array of tag strings
    @ColumnInfo(name = "access_count")
    val accessCount: Int = 0,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "sync_status")
    val syncStatus: String = "PENDING_UPLOAD"
)
