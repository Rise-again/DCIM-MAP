package com.mapphotoapp.data

import android.content.ContentUris
import android.content.Context
import android.location.Location
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.text.SimpleDateFormat
import java.util.Locale

class MediaStorePhotoImporter(
    private val context: Context
) {
    companion object {
        private const val RECENT_LOCATION_WINDOW_MS = 10 * 60 * 1000L
    }

    fun scanPhotos(
        ownerUserId: String,
        minTimestampMs: Long? = null,
        fallbackLocation: Location? = null
    ): List<PhotoEntity> {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE
        )

        val photos = mutableListOf<PhotoEntity>()
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        val selection = minTimestampMs?.let {
            "${MediaStore.Images.Media.DATE_ADDED} >= ? OR ${MediaStore.Images.Media.DATE_TAKEN} >= ?"
        }
        val selectionArgs = minTimestampMs?.let {
            val epochSeconds = (it / 1_000L).toString()
            arrayOf(epochSeconds, it.toString())
        }
        val now = System.currentTimeMillis()

        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val dateTakenIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val dateAddedIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val displayNameIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)

            while (cursor.moveToNext()) {
                val mediaId = cursor.getLong(idIndex)
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, mediaId)
                val mediaTimestamp = cursor.getLong(dateTakenIndex).takeIf { it > 0 }
                    ?: cursor.getLong(dateAddedIndex) * 1_000L
                val displayName = cursor.getString(displayNameIndex)
                val sizeBytes = cursor.getLong(sizeIndex).takeIf { it > 0L }

                val exif = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { ExifInterface(it) }
                }.getOrNull()

                val latLong = exif?.extractLatLong()
                val exifTimestamp = exif?.extractOriginalDateTime()
                val resolvedTimestamp = exifTimestamp ?: mediaTimestamp
                val fallbackLatLong = if (
                    latLong == null &&
                    fallbackLocation != null &&
                    now - resolvedTimestamp in 0..RECENT_LOCATION_WINDOW_MS
                ) {
                    fallbackLocation.latitude to fallbackLocation.longitude
                } else {
                    null
                }
                val resolvedLatLong = latLong ?: fallbackLatLong

                photos += PhotoEntity(
                    ownerUserId = ownerUserId,
                    mediaId = mediaId,
                    uri = uri.toString(),
                    latitude = resolvedLatLong?.first,
                    longitude = resolvedLatLong?.second,
                    timestamp = resolvedTimestamp,
                    source = "media_store",
                    locationSource = when {
                        latLong != null -> "exif"
                        fallbackLatLong != null -> "recent_location"
                        else -> "none"
                    },
                    displayName = displayName,
                    sizeBytes = sizeBytes
                )
            }
        }
        return photos
    }

    private fun ExifInterface.extractLatLong(): Pair<Double, Double>? {
        val latLong = FloatArray(2)
        return if (getLatLong(latLong)) {
            latLong[0].toDouble() to latLong[1].toDouble()
        } else {
            null
        }
    }

    private fun ExifInterface.extractOriginalDateTime(): Long? {
        val rawDate = getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: return null
        val formatter = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
        return runCatching { formatter.parse(rawDate)?.time }.getOrNull()
    }
}
