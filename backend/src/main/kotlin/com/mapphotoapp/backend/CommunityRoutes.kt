package com.mapphotoapp.backend

import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.UUID

fun Route.communityRoutes(
    authService: AuthService,
    communityService: CommunityService,
    rateLimiter: InMemoryRateLimiter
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
        call.respondApi(data = communityService.report(userId, request).toJsonElement())
    }
}

private fun String?.toUuidPath(errorCode: String): UUID {
    val raw = this?.trim().orEmpty()
    return runCatching { UUID.fromString(raw) }.getOrElse {
        validationError("ID 格式不正确", errorCode)
    }
}
