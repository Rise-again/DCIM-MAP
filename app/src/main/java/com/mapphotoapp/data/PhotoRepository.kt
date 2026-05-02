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

    fun observePhotos(ownerUserId: String): Flow<List<PhotoEntity>> = photoDao.observeByOwner(ownerUserId)

    suspend fun addPhoto(ownerUserId: String, photo: PhotoEntity) {
        photoDao.insert(photo.copy(ownerUserId = ownerUserId))
    }

    suspend fun syncSystemPhotos(
        ownerUserId: String,
        context: Context,
        fallbackLocation: Location? = null,
        isUserStillActive: () -> Boolean = { true }
    ) {
        if (!isUserStillActive()) return

        val latestTimestamp = photoDao.getLatestTimestamp(ownerUserId)?.minus(60_000L)
        val importedPhotos = MediaStorePhotoImporter(context).scanPhotos(
            ownerUserId = ownerUserId,
            minTimestampMs = latestTimestamp,
            fallbackLocation = fallbackLocation
        )
        if (importedPhotos.isEmpty()) return
        if (!isUserStillActive()) return

        val existingByUri = importedPhotos
            .map(PhotoEntity::uri)
            .chunked(DB_CHUNK_SIZE)
            .flatMap { uris -> photoDao.getByOwnerAndUris(ownerUserId, uris) }
            .associateBy(PhotoEntity::uri)
        val existingByMediaId = importedPhotos
            .mapNotNull(PhotoEntity::mediaId)
            .distinct()
            .chunked(DB_CHUNK_SIZE)
            .flatMap { mediaIds -> photoDao.getByOwnerAndMediaIds(ownerUserId, mediaIds) }
            .associateBy(PhotoEntity::mediaId)
        val displayNames = importedPhotos.mapNotNull(PhotoEntity::displayName).distinct()
        val fileSizes = importedPhotos.mapNotNull(PhotoEntity::sizeBytes).distinct()
        val existingByFileSignature = if (displayNames.isNotEmpty() && fileSizes.isNotEmpty()) {
            displayNames.chunked(DB_CHUNK_SIZE).flatMap { nameChunk ->
                fileSizes.chunked(DB_CHUNK_SIZE).flatMap { sizeChunk ->
                    photoDao.getByOwnerAndFileSignatures(ownerUserId, nameChunk, sizeChunk)
                }
            }
                .distinctBy(PhotoEntity::id)
                .mapNotNull { existingPhoto ->
                    existingPhoto.fileSignatureKey()?.let { key -> key to existingPhoto }
                }
                .toMap()
        } else {
            emptyMap()
        }

        importedPhotos.chunked(DB_CHUNK_SIZE).forEach { photoChunk ->
            if (!isUserStillActive()) return

            val mergedPhotos = photoChunk.map { importedPhoto ->
                val existingPhoto = existingByUri[importedPhoto.uri]
                    ?: importedPhoto.mediaId?.let(existingByMediaId::get)
                    ?: existingByFileSignature[importedPhoto.fileSignatureKey()]
                if (existingPhoto == null) {
                    importedPhoto.copy(ownerUserId = ownerUserId)
                } else {
                    importedPhoto.copy(
                        id = existingPhoto.id,
                        ownerUserId = ownerUserId,
                        mediaId = importedPhoto.mediaId ?: existingPhoto.mediaId,
                        latitude = importedPhoto.latitude ?: existingPhoto.latitude,
                        longitude = importedPhoto.longitude ?: existingPhoto.longitude,
                        timestamp = importedPhoto.timestamp.takeIf { it > 0 } ?: existingPhoto.timestamp,
                        source = if (existingPhoto.source == "camera") existingPhoto.source else importedPhoto.source,
                        locationSource = if (importedPhoto.latitude != null && importedPhoto.longitude != null) {
                            importedPhoto.locationSource
                        } else {
                            existingPhoto.locationSource
                        },
                        remoteId = existingPhoto.remoteId,
                        syncStatus = existingPhoto.syncStatus,
                        isLocalOnly = existingPhoto.isLocalOnly,
                        mediaStatus = existingPhoto.mediaStatus,
                        photoHash = importedPhoto.photoHash ?: existingPhoto.photoHash,
                        displayName = importedPhoto.displayName ?: existingPhoto.displayName,
                        sizeBytes = importedPhoto.sizeBytes ?: existingPhoto.sizeBytes
                    )
                }
            }
            photoDao.insertAll(mergedPhotos)
        }
    }

    suspend fun countUnownedPhotos(): Int = photoDao.countUnownedPhotos()

    suspend fun claimUnownedPhotos(ownerUserId: String): Int {
        return photoDao.claimUnownedPhotos(ownerUserId)
    }

    suspend fun deleteLocalPhotos(ownerUserId: String): Int {
        return photoDao.deleteByOwner(ownerUserId)
    }

    private fun PhotoEntity.fileSignatureKey(): String? {
        val name = displayName ?: return null
        val size = sizeBytes ?: return null
        return "$timestamp|$name|$size"
    }
}
