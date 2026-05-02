package com.mapphotoapp.data

import android.content.Context
import android.location.Location
import kotlinx.coroutines.flow.Flow

class PhotoRepository(
    private val photoDao: PhotoDao
) {
    companion object {
        private const val DB_CHUNK_SIZE = 200
    }

    fun observePhotos(): Flow<List<PhotoEntity>> = photoDao.observeAll()

    suspend fun addPhoto(photo: PhotoEntity) {
        photoDao.insert(photo)
    }

    suspend fun syncSystemPhotos(
        context: Context,
        fallbackLocation: Location? = null
    ) {
        val latestTimestamp = photoDao.getLatestTimestamp()?.minus(60_000L)
        val importedPhotos = MediaStorePhotoImporter(context).scanPhotos(
            minTimestampMs = latestTimestamp,
            fallbackLocation = fallbackLocation
        )
        if (importedPhotos.isEmpty()) return

        val existingByUri = importedPhotos
            .map(PhotoEntity::uri)
            .chunked(DB_CHUNK_SIZE)
            .flatMap { uris -> photoDao.getByUris(uris) }
            .associateBy(PhotoEntity::uri)

        importedPhotos.chunked(DB_CHUNK_SIZE).forEach { photoChunk ->
            val mergedPhotos = photoChunk.map { importedPhoto ->
                val existingPhoto = existingByUri[importedPhoto.uri]
                if (existingPhoto == null) {
                    importedPhoto
                } else {
                    importedPhoto.copy(
                        id = existingPhoto.id,
                        mediaId = importedPhoto.mediaId ?: existingPhoto.mediaId,
                        latitude = importedPhoto.latitude ?: existingPhoto.latitude,
                        longitude = importedPhoto.longitude ?: existingPhoto.longitude,
                        timestamp = importedPhoto.timestamp.takeIf { it > 0 } ?: existingPhoto.timestamp,
                        source = if (existingPhoto.source == "camera") existingPhoto.source else importedPhoto.source,
                        locationSource = if (importedPhoto.latitude != null && importedPhoto.longitude != null) {
                            importedPhoto.locationSource
                        } else {
                            existingPhoto.locationSource
                        }
                    )
                }
            }
            photoDao.insertAll(mergedPhotos)
        }
    }
}
