package com.mapphotoapp.backend

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.request.header
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

fun Route.communityRoutes(
    authService: AuthService,
    communityService: CommunityService,
    rateLimiter: InMemoryRateLimiter,
    admin: AdminConfig
) {
    route("/posts") {
        post {
            val userId = authService.requireUserId(call.requireBearerToken())
            rateLimiter.check(
                scope = "community:create-post",
                key = userId.toString(),
                rule = InMemoryRateLimiter.CreatePost
            )
            val request = call.receive<CreatePostRequest>()
            call.respondApi(data = communityService.createPost(userId, request).toJsonElement())
        }

        get {
            val userId = authService.requireUserId(call.requireBearerToken())
            val cursor = call.queryParameters["cursor"]
            val limit = call.queryParameters["limit"]?.toIntOrNull()
            if (cursor != null || limit != null) {
                call.respondApi(
                    data = communityService.listPostsByCursor(
                        userId = userId,
                        rawCursor = cursor,
                        limit = limit ?: 20
                    ).toJsonElement()
                )
            } else {
                val page = call.queryParameters["page"]?.toIntOrNull() ?: 1
                val size = call.queryParameters["size"]?.toIntOrNull() ?: 20
                call.respondApi(data = communityService.listPosts(userId, page, size).toJsonElement())
            }
        }

        get("/{id}") {
            val userId = authService.requireUserId(call.requireBearerToken())
            val postId = call.parameters["id"].toUuidPath("POST_ID_INVALID")
            call.respondApi(data = communityService.getPost(userId, postId).toJsonElement())
        }

        delete("/{id}") {
            val userId = authService.requireUserId(call.requireBearerToken())
            val postId = call.parameters["id"].toUuidPath("POST_ID_INVALID")
            val response = communityService.deletePost(userId, postId)
            call.audit(
                event = "community.delete_post",
                userId = userId,
                targetType = "post",
                targetId = postId,
                extra = mapOf("queuedCleanupObjects" to response.queuedCleanupObjects)
            )
            call.respondApi(data = response.toJsonElement())
        }

        post("/{id}/comments") {
            val userId = authService.requireUserId(call.requireBearerToken())
            rateLimiter.check(
                scope = "community:create-comment",
                key = userId.toString(),
                rule = InMemoryRateLimiter.CreateComment
            )
            val postId = call.parameters["id"].toUuidPath("POST_ID_INVALID")
            val request = call.receive<CreateCommentRequest>()
            call.respondApi(data = communityService.createComment(userId, postId, request).toJsonElement())
        }

        get("/{id}/comments") {
            val userId = authService.requireUserId(call.requireBearerToken())
            val postId = call.parameters["id"].toUuidPath("POST_ID_INVALID")
            val cursor = call.queryParameters["cursor"]
            val limit = call.queryParameters["limit"]?.toIntOrNull()
            if (cursor != null || limit != null) {
                call.respondApi(
                    data = communityService.listCommentsByCursor(
                        userId = userId,
                        postId = postId,
                        rawCursor = cursor,
                        limit = limit ?: 20
                    ).toJsonElement()
                )
            } else {
                val page = call.queryParameters["page"]?.toIntOrNull() ?: 1
                val size = call.queryParameters["size"]?.toIntOrNull() ?: 20
                call.respondApi(data = communityService.listComments(userId, postId, page, size).toJsonElement())
            }
        }

        post("/{id}/likes") {
            val userId = authService.requireUserId(call.requireBearerToken())
            rateLimiter.check(
                scope = "community:like-post",
                key = userId.toString(),
                rule = InMemoryRateLimiter.Like
            )
            val postId = call.parameters["id"].toUuidPath("POST_ID_INVALID")
            call.respondApi(data = communityService.likePost(userId, postId).toJsonElement())
        }

        delete("/{id}/likes") {
            val userId = authService.requireUserId(call.requireBearerToken())
            rateLimiter.check(
                scope = "community:unlike-post",
                key = userId.toString(),
                rule = InMemoryRateLimiter.Like
            )
            val postId = call.parameters["id"].toUuidPath("POST_ID_INVALID")
            call.respondApi(data = communityService.unlikePost(userId, postId).toJsonElement())
        }
    }

    route("/comments") {
        post("/{id}/likes") {
            val userId = authService.requireUserId(call.requireBearerToken())
            rateLimiter.check(
                scope = "community:like-comment",
                key = userId.toString(),
                rule = InMemoryRateLimiter.Like
            )
            val commentId = call.parameters["id"].toUuidPath("COMMENT_ID_INVALID")
            call.respondApi(data = communityService.likeComment(userId, commentId).toJsonElement())
        }

        delete("/{id}/likes") {
            val userId = authService.requireUserId(call.requireBearerToken())
            rateLimiter.check(
                scope = "community:unlike-comment",
                key = userId.toString(),
                rule = InMemoryRateLimiter.Like
            )
            val commentId = call.parameters["id"].toUuidPath("COMMENT_ID_INVALID")
            call.respondApi(data = communityService.unlikeComment(userId, commentId).toJsonElement())
        }
    }

    post("/reports") {
        val userId = authService.requireUserId(call.requireBearerToken())
        rateLimiter.check(
            scope = "community:report",
            key = userId.toString(),
            rule = InMemoryRateLimiter.Report
        )
        val request = call.receive<CreateReportRequest>()
        val response = communityService.report(userId, request)
        call.audit(
            event = "community.report_content",
            userId = userId,
            targetType = request.targetType,
            targetId = request.targetId
        )
        call.respondApi(data = response.toJsonElement())
    }

    route("/admin") {
        patch("/content/review") {
            call.requireAdminSecret(admin)
            val request = call.receive<ReviewContentRequest>()
            val response = communityService.reviewContent(request)
            call.audit(
                event = "admin.review_content",
                targetType = request.targetType,
                targetId = request.targetId,
                extra = mapOf("reviewStatus" to request.reviewStatus)
            )
            call.respondApi(data = response.toJsonElement())
        }

        patch("/reports/{id}") {
            call.requireAdminSecret(admin)
            val reportId = call.parameters["id"].toUuidPath("REPORT_ID_INVALID")
            val request = call.receive<ResolveReportRequest>()
            val response = communityService.resolveReport(reportId, request)
            call.audit(
                event = "admin.resolve_report",
                targetType = "report",
                targetId = reportId,
                extra = mapOf("status" to request.status)
            )
            call.respondApi(data = response.toJsonElement())
        }
    }
}

private fun String?.toUuidPath(errorCode: String): UUID {
    val raw = this?.trim().orEmpty()
    return runCatching { UUID.fromString(raw) }.getOrElse {
        validationError("ID is invalid.", errorCode)
    }
}

private fun ApplicationCall.requireAdminSecret(admin: AdminConfig) {
    val provided = request.header("X-Admin-Secret")?.trim()
    if (provided.isNullOrBlank() || provided != admin.secret) {
        throw ApiException(HttpStatusCode.Unauthorized, ErrorCodes.ADMIN_SECRET_REQUIRED, "Admin secret is required.")
    }
}
