package com.mapphotoapp.backend

import io.minio.BucketExistsArgs
import io.minio.MakeBucketArgs
import io.minio.MinioClient
import io.minio.PutObjectArgs
import io.minio.SetBucketPolicyArgs
import java.io.ByteArrayInputStream
import java.util.UUID

private const val MAX_IMAGE_BYTES = 8 * 1024 * 1024

class ObjectStorageService(
    private val config: ObjectStorageConfig
) {
    private val client: MinioClient = MinioClient.builder()
        .endpoint(config.endpoint)
        .credentials(config.accessKey, config.secretKey)
        .build()

    @Volatile
    private var bucketReady = false

    fun healthStatus(): ObjectStorageHealth {
        return try {
            val exists = client.bucketExists(
                BucketExistsArgs.builder()
                    .bucket(config.bucket)
                    .build()
            )
            if (exists) {
                ObjectStorageHealth(status = "up", detail = "bucket-access-ok")
            } else {
                ObjectStorageHealth(status = "configured", detail = "bucket-missing")
            }
        } catch (error: Throwable) {
            ObjectStorageHealth(status = "down", detail = error.javaClass.simpleName)
        }
    }

    fun uploadCommunityImage(
        userId: UUID,
        originalFileName: String?,
        contentType: String,
        bytes: ByteArray
    ): UploadedImageDto {
        validateImageSize(bytes)
        val imageInfo = validateImageBytes(contentType, bytes)
        ensureBucket()

        val objectName = "community/$userId/${UUID.randomUUID()}${extensionFor(originalFileName, imageInfo.contentType)}"
        ByteArrayInputStream(bytes).use { input ->
            client.putObject(
                PutObjectArgs.builder()
                    .bucket(config.bucket)
                    .`object`(objectName)
                    .contentType(imageInfo.contentType)
                    .stream(input, bytes.size.toLong(), -1)
                    .build()
            )
        }

        return UploadedImageDto(
            url = "${config.publicBaseUrl.trimEnd('/')}/${config.bucket}/$objectName",
            objectName = objectName,
            bucket = config.bucket,
            contentType = imageInfo.contentType,
            sizeBytes = bytes.size.toLong(),
            width = imageInfo.width,
            height = imageInfo.height
        )
    }

    @Synchronized
    private fun ensureBucket() {
        if (bucketReady) return

        val exists = client.bucketExists(
            BucketExistsArgs.builder()
                .bucket(config.bucket)
                .build()
        )
        if (!exists) {
            client.makeBucket(
                MakeBucketArgs.builder()
                    .bucket(config.bucket)
                    .build()
            )
        }
        setPublicReadPolicy()
        bucketReady = true
    }

    private fun setPublicReadPolicy() {
        val policy = """
            {
              "Version": "2012-10-17",
              "Statement": [
                {
                  "Effect": "Allow",
                  "Principal": { "AWS": ["*"] },
                  "Action": ["s3:GetObject"],
                  "Resource": ["arn:aws:s3:::${config.bucket}/*"]
                }
              ]
            }
        """.trimIndent()

        client.setBucketPolicy(
            SetBucketPolicyArgs.builder()
                .bucket(config.bucket)
                .config(policy)
                .build()
        )
    }

    private fun validateImageSize(bytes: ByteArray) {
        if (bytes.isEmpty()) {
            validationError("Uploaded file cannot be empty.", ErrorCodes.UPLOAD_EMPTY)
        }
        if (bytes.size > MAX_IMAGE_BYTES) {
            validationError("Image cannot exceed 8MB.", ErrorCodes.UPLOAD_TOO_LARGE)
        }
    }

    private fun extensionFor(originalFileName: String?, contentType: String): String {
        val safeExtension = originalFileName
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase()
            ?.takeIf { it in setOf("jpg", "jpeg", "png", "webp", "gif") }

        return when {
            safeExtension != null -> ".$safeExtension"
            contentType == "image/jpeg" -> ".jpg"
            contentType == "image/png" -> ".png"
            contentType == "image/webp" -> ".webp"
            contentType == "image/gif" -> ".gif"
            else -> ".img"
        }
    }
}

data class ObjectStorageHealth(
    val status: String,
    val detail: String
)
