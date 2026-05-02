package com.mapphotoapp.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "photos",
    indices = [
        Index(value = ["ownerUserId", "uri"], unique = true),
        Index(value = ["ownerUserId", "mediaId"], unique = true),
        Index(value = ["ownerUserId", "timestamp"]),
        Index(value = ["ownerUserId", "photoHash"])
    ]
)
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: String? = null,
    val mediaId: Long? = null,
    val uri: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timestamp: Long,
    val source: String = "camera",
    val locationSource: String = "none",
    val remoteId: String? = null,
    @ColumnInfo(defaultValue = "local") val syncStatus: String = "local",
    @ColumnInfo(defaultValue = "0") val isLocalOnly: Boolean = false,
    @ColumnInfo(defaultValue = "available") val mediaStatus: String = "available",
    val photoHash: String? = null,
    val displayName: String? = null,
    val sizeBytes: Long? = null
)
