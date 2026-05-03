package com.mapphotoapp.backend

import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.server.application.call
import io.ktor.server.request.receiveMultipart
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.toByteArray

fun Route.uploadRoutes(
    authService: AuthService,
    objectStorageService: ObjectStorageService
) {
    route("/uploads") {
        post("/images") {
            val userId = authService.requireUserId(call.requireBearerToken())
            val multipart = call.receiveMultipart()
            var uploaded: UploadedImageDto? = null

            multipart.forEachPart { part ->
                try {
                    if (part is PartData.FileItem && uploaded == null) {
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

            val image = uploaded ?: validationError("请使用 multipart/form-data 上传 file 图片字段", "UPLOAD_FILE_REQUIRED")
            call.respondApi(data = image.toJsonElement())
        }
    }
}
