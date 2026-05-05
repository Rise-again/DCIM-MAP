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

    fun uploadCommunityImage(
        userId: UUID,
        originalFileName: String?,
        contentType: String,
        bytes: ByteArray
    ): UploadedImageDto {
        validateImage(contentType, bytes)
        ensureBucket()

        val objectName = "community/$userId/${UUID.randomUUID()}${extensionFor(originalFileName, contentType)}"
        ByteArrayInputStream(bytes).use { input ->
            client.putObject(
                PutObjectArgs.builder()
                    .bucket(config.bucket)
                    .`object`(objectName)
                    .contentType(contentType)
                    .stream(input, bytes.size.toLong(), -1)
                    .build()
            )
        }

        return UploadedImageDto(
            url = "${config.publicBaseUrl.trimEnd('/')}/${config.bucket}/$objectName",
            objectName = objectName,
            bucket = config.bucket,
            contentType = contentType,
            sizeBytes = bytes.size.toLong()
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

    private fun validateImage(contentType: String, bytes: ByteArray) {
        val normalizedType = contentType.lowercase()
        if (normalizedType !in ALLOWED_IMAGE_TYPES) {
            validationError("只允许上传 jpg、png、webp 或 gif 图片", "UPLOAD_IMAGE_TYPE_UNSUPPORTED")
        }
        if (bytes.isEmpty()) {
            validationError("上传文件不能为空", "UPLOAD_EMPTY")
        }
        if (bytes.size > MAX_IMAGE_BYTES) {
            validationError("图片不能超过 8MB", "UPLOAD_TOO_LARGE")
        }
    }

    private fun extensionFor(originalFileName: String?, contentType: String): String {
        val safeExtension = originalFileName
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase()
            ?.takeIf { it in setOf("jpg", "jpeg", "png", "webp", "gif") }

        return when {
            safeExtension != null -> ".$safeExtension"
            contentType.equals("image/jpeg", ignoreCase = true) -> ".jpg"
            contentType.equals("image/png", ignoreCase = true) -> ".png"
            contentType.equals("image/webp", ignoreCase = true) -> ".webp"
            contentType.equals("image/gif", ignoreCase = true) -> ".gif"
            else -> ".img"
        }
    }
}

private val ALLOWED_IMAGE_TYPES = setOf(
    "image/jpeg",
    "image/png",
    "image/webp",
    "image/gif"
)
