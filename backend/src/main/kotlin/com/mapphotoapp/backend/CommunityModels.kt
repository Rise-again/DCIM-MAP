package com.mapphotoapp.backend

import kotlinx.serialization.Serializable

@Serializable
data class CommunityUserDto(
    val id: String,
    val nickname: String? = null,
    val avatarUrl: String? = null
)

@Serializable
data class PostImageInput(
    val url: String,
    val width: Int? = null,
    val height: Int? = null,
    val sortOrder: Int = 0,
    val objectName: String? = null,
    val bucket: String? = null,
    val contentType: String? = null,
    val sizeBytes: Long? = null
)

@Serializable
data class CreatePostRequest(
    val content: String,
    val images: List<PostImageInput> = emptyList(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val visibility: String = "public"
)

@Serializable
data class PostImageDto(
    val id: String,
    val url: String,
    val width: Int? = null,
    val height: Int? = null,
    val sortOrder: Int = 0
)

@Serializable
data class UploadedImageDto(
    val url: String,
    val objectName: String,
    val bucket: String,
    val contentType: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int
)

@Serializable
data class PostDto(
    val id: String,
    val author: CommunityUserDto,
    val content: String,
    val images: List<PostImageDto>,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val likeCount: Int,
    val commentCount: Int,
    val likedByMe: Boolean,
    val reviewStatus: String,
    val createdAt: String
)

@Serializable
data class CreateCommentRequest(
    val content: String,
    val parentId: String? = null
)

@Serializable
data class CommentDto(
    val id: String,
    val postId: String,
    val parentId: String? = null,
    val author: CommunityUserDto,
    val content: String,
    val likeCount: Int,
    val likedByMe: Boolean,
    val reviewStatus: String,
    val createdAt: String
)

@Serializable
data class LikeResponse(
    val targetType: String,
    val targetId: String,
    val liked: Boolean,
    val likeCount: Int
)

@Serializable
data class CreateReportRequest(
    val targetType: String,
    val targetId: String,
    val reason: String
)

@Serializable
data class ReportResponse(
    val id: String,
    val status: String
)

@Serializable
data class DeletePostResponse(
    val deleted: Boolean,
    val queuedCleanupObjects: Int
)

@Serializable
data class ReviewContentRequest(
    val targetType: String,
    val targetId: String,
    val reviewStatus: String,
    val reason: String? = null
)

@Serializable
data class ReviewContentResponse(
    val targetType: String,
    val targetId: String,
    val reviewStatus: String
)

@Serializable
data class ResolveReportRequest(
    val status: String,
    val note: String? = null
)

@Serializable
data class ResolveReportResponse(
    val id: String,
    val status: String
)

@Serializable
data class PageResponse<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val hasMore: Boolean
)

@Serializable
data class CursorPageResponse<T>(
    val items: List<T>,
    val nextCursor: String? = null,
    val limit: Int,
    val hasMore: Boolean
)
