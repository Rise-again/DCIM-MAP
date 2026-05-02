package com.mapphotoapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos WHERE ownerUserId = :ownerUserId AND mediaStatus = 'available' ORDER BY timestamp DESC")
    fun observeByOwner(ownerUserId: String): Flow<List<PhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(photo: PhotoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(photos: List<PhotoEntity>)

    @Query("SELECT * FROM photos WHERE ownerUserId = :ownerUserId AND uri IN (:uris)")
    suspend fun getByOwnerAndUris(ownerUserId: String, uris: List<String>): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE ownerUserId = :ownerUserId AND mediaId IN (:mediaIds)")
    suspend fun getByOwnerAndMediaIds(ownerUserId: String, mediaIds: List<Long>): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE ownerUserId = :ownerUserId AND displayName IN (:displayNames) AND sizeBytes IN (:sizeBytes)")
    suspend fun getByOwnerAndFileSignatures(
        ownerUserId: String,
        displayNames: List<String>,
        sizeBytes: List<Long>
    ): List<PhotoEntity>

    @Query("SELECT MAX(timestamp) FROM photos WHERE ownerUserId = :ownerUserId")
    suspend fun getLatestTimestamp(ownerUserId: String): Long?

    @Query("SELECT COUNT(*) FROM photos WHERE ownerUserId IS NULL")
    suspend fun countUnownedPhotos(): Int

    @Query("UPDATE photos SET ownerUserId = :ownerUserId WHERE ownerUserId IS NULL")
    suspend fun claimUnownedPhotos(ownerUserId: String): Int

    @Query("DELETE FROM photos WHERE ownerUserId = :ownerUserId")
    suspend fun deleteByOwner(ownerUserId: String): Int
}
