package com.mapphotoapp.backend

import io.ktor.http.HttpHeaders
import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.application.call
import io.ktor.server.request.header
import io.ktor.server.request.receiveMultipart
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.toByteArray

fun Route.uploadRoutes(
    authService: AuthService,
    objectStorageService: ObjectStorageService,
    rateLimiter: InMemoryRateLimiter
) {
    route("/uploads") {
        post("/images") {
            val userId = authService.requireUserId(call.requireBearerToken())
            rateLimiter.check(
                scope = "upload:image",
                key = userId.toString(),
                rule = InMemoryRateLimiter.ImageUpload
            )
            val contentLength = call.request.header(HttpHeaders.ContentLength)?.toLongOrNull()
            if (contentLength != null && contentLength > MAX_MULTIPART_BYTES) {
                validationError("Upload request cannot exceed 9MB.", ErrorCodes.UPLOAD_REQUEST_TOO_LARGE)
            }

            val multipart = call.receiveMultipart()
            var uploaded: UploadedImageDto? = null
            var fileCount = 0

            multipart.forEachPart { part ->
                try {
                    if (part is PartData.FileItem) {
                        fileCount += 1
                        if (fileCount > 1) {
                            validationError("Only one image can be uploaded at a time.", ErrorCodes.UPLOAD_TOO_MANY_FILES)
                        }
                        val contentType = part.contentType?.toString() ?: "application/octet-stream"
                        val bytes = part.provider().toByteArray()
                        uploaded = objectStorageService.uploadCommunityImage(
                            userId = userId,
                            originalFileName = part.originalFileName,
                            contentType = contentType,
                            bytes = bytes
                        )
                    }
                } finally {
                    part.dispose()
                }
            }

            val image = uploaded ?: validationError(
                "Please upload a multipart/form-data file field.",
                ErrorCodes.UPLOAD_FILE_REQUIRED
            )
            call.respondApi(data = image.toJsonElement())
        }
    }
}

private const val MAX_MULTIPART_BYTES = 9L * 1024L * 1024L
