package com.mapphotoapp.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "photos",
    indices = [
        Index(value = ["uri"], unique = true),
        Index(value = ["mediaId"], unique = true)
    ]
)
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaId: Long? = null,
    val uri: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timestamp: Long,
    val source: String = "camera",
    val locationSource: String = "none"
)
