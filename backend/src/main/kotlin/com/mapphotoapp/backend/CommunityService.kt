package com.mapphotoapp.backend

import io.ktor.http.HttpStatusCode
import java.net.URI
import java.nio.charset.StandardCharsets
import java.sql.Connection
import java.sql.ResultSet
import java.time.OffsetDateTime
import java.util.Base64
import java.util.UUID

private const val REVIEW_PENDING = "pending"
private const val REVIEW_APPROVED = "approved"
private const val REVIEW_REJECTED = "rejected"

class CommunityService(
    private val database: DatabaseConfig,
    private val contentReview: ContentReviewConfig
) {
    fun createPost(userId: UUID, request: CreatePostRequest): PostDto {
        val content = normalizeText(request.content, maxLength = 2000, fieldName = "Post content")
        val visibility = request.visibility.trim().lowercase().ifBlank { "public" }
        if (visibility !in setOf("public", "private")) {
            validationError("Post visibility is invalid.", ErrorCodes.POST_VISIBILITY_INVALID)
        }
        if (request.images.size > 9) {
            validationError("A post can contain at most 9 images.", ErrorCodes.POST_IMAGES_TOO_MANY)
        }

        val reviewStatus = initialReviewStatus()
        val postId = withConnection(database) { connection ->
            connection.inTransaction {
                val id = connection.prepareStatement(
                    """
                    insert into posts(author_id, content, visibility, latitude, longitude, review_status, reviewed_at)
                    values (?, ?, ?, ?, ?, ?, case when ? = 'approved' then now() else null end)
                    returning id
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, userId)
                    statement.setString(2, content)
                    statement.setString(3, visibility)
                    statement.setNullableDouble(4, request.latitude)
                    statement.setNullableDouble(5, request.longitude)
                    statement.setString(6, reviewStatus)
                    statement.setString(7, reviewStatus)
                    statement.executeQuery().use { result ->
                        result.next()
                        result.getObject("id", UUID::class.java)
                    }
                }

                request.images.forEachIndexed { index, image ->
                    insertPostImage(connection, id, image, index)
                }
                id
            }
        }

        return getPost(userId, postId)
    }

    fun listPosts(userId: UUID, page: Int, size: Int): PageResponse<PostDto> {
        val normalizedPage = page.coerceAtLeast(1)
        val normalizedSize = size.coerceIn(1, 50)
        val offset = (normalizedPage - 1) * normalizedSize

        return withConnection(database) { connection ->
            val ids = connection.prepareStatement(
                """
                select id
                from posts
                where deleted_at is null and visibility = 'public'
                  and (review_status = 'approved' or (author_id = ? and review_status = 'pending'))
                order by created_at desc
                limit ? offset ?
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, userId)
                statement.setInt(2, normalizedSize + 1)
                statement.setInt(3, offset)
                statement.executeQuery().use { result ->
                    buildList {
                        while (result.next()) add(result.getObject("id", UUID::class.java))
                    }
                }
            }

            PageResponse(
                items = ids.take(normalizedSize).map { id -> getPost(connection, userId, id) },
                page = normalizedPage,
                size = normalizedSize,
                hasMore = ids.size > normalizedSize
            )
        }
    }

    fun listPostsByCursor(userId: UUID, rawCursor: String?, limit: Int): CursorPageResponse<PostDto> {
        val normalizedLimit = limit.coerceIn(1, 50)
        val cursor = decodeCursor(rawCursor)

        return withConnection(database) { connection ->
            val rows = if (cursor == null) {
                connection.prepareStatement(
                    """
                    select id, created_at
                    from posts
                    where deleted_at is null and visibility = 'public'
                      and (review_status = 'approved' or (author_id = ? and review_status = 'pending'))
                    order by created_at desc, id desc
                    limit ?
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, userId)
                    statement.setInt(2, normalizedLimit + 1)
                    readCursorRows(statement.executeQuery())
                }
            } else {
                connection.prepareStatement(
                    """
                    select id, created_at
                    from posts
                    where deleted_at is null and visibility = 'public'
                      and (review_status = 'approved' or (author_id = ? and review_status = 'pending'))
                      and (created_at < ? or (created_at = ? and id < ?))
                    order by created_at desc, id desc
                    limit ?
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, userId)
                    statement.setObject(2, cursor.createdAt)
                    statement.setObject(3, cursor.createdAt)
                    statement.setObject(4, cursor.id)
                    statement.setInt(5, normalizedLimit + 1)
                    readCursorRows(statement.executeQuery())
                }
            }

            val items = rows.take(normalizedLimit)
            CursorPageResponse(
                items = items.map { row -> getPost(connection, userId, row.id) },
                nextCursor = if (rows.size > normalizedLimit && items.isNotEmpty()) {
                    encodeCursor(items.last().createdAt, items.last().id)
                } else {
                    null
                },
                limit = normalizedLimit,
                hasMore = rows.size > normalizedLimit
            )
        }
    }

    fun getPost(userId: UUID, postId: UUID): PostDto {
        return withConnection(database) { connection ->
            getPost(connection, userId, postId)
        }
    }

    fun deletePost(userId: UUID, postId: UUID): DeletePostResponse {
        return withConnection(database) { connection ->
            connection.inTransaction {
                val authorId = readPostAuthor(connection, postId)
                if (authorId != userId) {
                    throw ApiException(HttpStatusCode.Forbidden, ErrorCodes.POST_DELETE_FORBIDDEN, "Only the author can delete this post.")
                }
                val queued = queuePostImageCleanup(connection, userId, postId)
                connection.prepareStatement(
                    """
                    update post_images
                    set deleted_at = coalesce(deleted_at, now())
                    where post_id = ? and deleted_at is null
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, postId)
                    statement.executeUpdate()
                }
                connection.prepareStatement(
                    """
                    update posts
                    set deleted_at = coalesce(deleted_at, now()), updated_at = now()
                    where id = ? and deleted_at is null
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, postId)
                    statement.executeUpdate()
                }
                DeletePostResponse(deleted = true, queuedCleanupObjects = queued)
            }
        }
    }

    fun createComment(userId: UUID, postId: UUID, request: CreateCommentRequest): CommentDto {
        val content = normalizeText(request.content, maxLength = 1000, fieldName = "Comment content")
        val parentId = request.parentId?.toUuid(ErrorCodes.COMMENT_PARENT_NOT_TOP_LEVEL)
        val reviewStatus = initialReviewStatus()

        val commentId = withConnection(database) { connection ->
            connection.inTransaction {
                ensurePostExists(connection, postId)
                if (parentId != null) {
                    ensureTopLevelParentComment(connection, parentId, postId)
                }
                val id = connection.prepareStatement(
                    """
                    insert into comments(post_id, author_id, parent_id, content, review_status, reviewed_at)
                    values (?, ?, ?, ?, ?, case when ? = 'approved' then now() else null end)
                    returning id
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, postId)
                    statement.setObject(2, userId)
                    statement.setNullableUuid(3, parentId)
                    statement.setString(4, content)
                    statement.setString(5, reviewStatus)
                    statement.setString(6, reviewStatus)
                    statement.executeQuery().use { result ->
                        result.next()
                        result.getObject("id", UUID::class.java)
                    }
                }
                connection.prepareStatement(
                    "update posts set comment_count = comment_count + 1, updated_at = now() where id = ?"
                ).use { statement ->
                    statement.setObject(1, postId)
                    statement.executeUpdate()
                }
                id
            }
        }

        return getComment(userId, commentId)
    }

    fun listComments(userId: UUID, postId: UUID, page: Int, size: Int): PageResponse<CommentDto> {
        val normalizedPage = page.coerceAtLeast(1)
        val normalizedSize = size.coerceIn(1, 50)
        val offset = (normalizedPage - 1) * normalizedSize

        return withConnection(database) { connection ->
            ensurePostExists(connection, postId)
            val ids = connection.prepareStatement(
                """
                select id
                from comments
                where post_id = ? and deleted_at is null
                  and (review_status = 'approved' or (author_id = ? and review_status = 'pending'))
                order by created_at asc
                limit ? offset ?
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, postId)
                statement.setObject(2, userId)
                statement.setInt(3, normalizedSize + 1)
                statement.setInt(4, offset)
                statement.executeQuery().use { result ->
                    buildList {
                        while (result.next()) add(result.getObject("id", UUID::class.java))
                    }
                }
            }

            PageResponse(
                items = ids.take(normalizedSize).map { id -> getComment(connection, userId, id) },
                page = normalizedPage,
                size = normalizedSize,
                hasMore = ids.size > normalizedSize
            )
        }
    }

    fun listCommentsByCursor(userId: UUID, postId: UUID, rawCursor: String?, limit: Int): CursorPageResponse<CommentDto> {
        val normalizedLimit = limit.coerceIn(1, 50)
        val cursor = decodeCursor(rawCursor)

        return withConnection(database) { connection ->
            ensurePostExists(connection, postId)
            val rows = if (cursor == null) {
                connection.prepareStatement(
                    """
                    select id, created_at
                    from comments
                    where post_id = ? and deleted_at is null
                      and (review_status = 'approved' or (author_id = ? and review_status = 'pending'))
                    order by created_at asc, id asc
                    limit ?
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, postId)
                    statement.setObject(2, userId)
                    statement.setInt(3, normalizedLimit + 1)
                    readCursorRows(statement.executeQuery())
                }
            } else {
                connection.prepareStatement(
                    """
                    select id, created_at
                    from comments
                    where post_id = ? and deleted_at is null
                      and (review_status = 'approved' or (author_id = ? and review_status = 'pending'))
                      and (created_at > ? or (created_at = ? and id > ?))
                    order by created_at asc, id asc
                    limit ?
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, postId)
                    statement.setObject(2, userId)
                    statement.setObject(3, cursor.createdAt)
                    statement.setObject(4, cursor.createdAt)
                    statement.setObject(5, cursor.id)
                    statement.setInt(6, normalizedLimit + 1)
                    readCursorRows(statement.executeQuery())
                }
            }

            val items = rows.take(normalizedLimit)
            CursorPageResponse(
                items = items.map { row -> getComment(connection, userId, row.id) },
                nextCursor = if (rows.size > normalizedLimit && items.isNotEmpty()) {
                    encodeCursor(items.last().createdAt, items.last().id)
                } else {
                    null
                },
                limit = normalizedLimit,
                hasMore = rows.size > normalizedLimit
            )
        }
    }

    fun likePost(userId: UUID, postId: UUID): LikeResponse = likeTarget(userId, "post", postId)

    fun unlikePost(userId: UUID, postId: UUID): LikeResponse = unlikeTarget(userId, "post", postId)

    fun likeComment(userId: UUID, commentId: UUID): LikeResponse = likeTarget(userId, "comment", commentId)

    fun unlikeComment(userId: UUID, commentId: UUID): LikeResponse = unlikeTarget(userId, "comment", commentId)

    fun report(userId: UUID, request: CreateReportRequest): ReportResponse {
        val targetType = normalizeTargetType(request.targetType)
        val targetId = request.targetId.toUuid(ErrorCodes.REPORT_TARGET_ID_INVALID)
        val reason = normalizeText(request.reason, maxLength = 240, fieldName = "Report reason")

        return withConnection(database) { connection ->
            connection.inTransaction {
                ensureTargetExists(connection, targetType, targetId)
                connection.prepareStatement(
                    """
                    insert into content_reports(target_type, target_id, reporter_id, reason)
                    values (?, ?, ?, ?)
                    on conflict(target_type, target_id, reporter_id)
                    do update set reason = excluded.reason, status = 'pending', created_at = now(),
                                  resolved_at = null, resolved_by = null, resolution_note = null
                    returning id, status
                    """.trimIndent()
                ).use { statement ->
                    statement.setString(1, targetType)
                    statement.setObject(2, targetId)
                    statement.setObject(3, userId)
                    statement.setString(4, reason)
                    statement.executeQuery().use { result ->
                        result.next()
                        ReportResponse(
                            id = result.getObject("id", UUID::class.java).toString(),
                            status = result.getString("status")
                        )
                    }
                }
            }
        }
    }

    fun reviewContent(request: ReviewContentRequest): ReviewContentResponse {
        val targetType = normalizeTargetType(request.targetType)
        val targetId = request.targetId.toUuid("REVIEW_TARGET_ID_INVALID")
        val reviewStatus = normalizeReviewStatus(request.reviewStatus)
        val reason = request.reason?.trim()?.take(280)
        val table = if (targetType == "post") "posts" else "comments"

        return withConnection(database) { connection ->
            val rows = connection.prepareStatement(
                """
                update $table
                set review_status = ?,
                    reviewed_at = case when ? = 'approved' then now() else reviewed_at end,
                    rejected_at = case when ? = 'rejected' then now() else null end,
                    review_reason = ?
                where id = ? and deleted_at is null
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, reviewStatus)
                statement.setString(2, reviewStatus)
                statement.setString(3, reviewStatus)
                statement.setString(4, reason)
                statement.setObject(5, targetId)
                statement.executeUpdate()
            }
            if (rows == 0) {
                val code = if (targetType == "post") ErrorCodes.POST_NOT_FOUND else ErrorCodes.COMMENT_NOT_FOUND
                throw ApiException(HttpStatusCode.NotFound, code, "Target content does not exist.")
            }
            ReviewContentResponse(targetType = targetType, targetId = targetId.toString(), reviewStatus = reviewStatus)
        }
    }

    fun resolveReport(reportId: UUID, request: ResolveReportRequest): ResolveReportResponse {
        val status = request.status.trim().lowercase()
        if (status !in setOf("resolved", "rejected")) {
            validationError("Report status must be resolved or rejected.", ErrorCodes.REPORT_STATUS_INVALID)
        }

        return withConnection(database) { connection ->
            val rows = connection.prepareStatement(
                """
                update content_reports
                set status = ?, resolved_at = now(), resolution_note = ?
                where id = ?
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, status)
                statement.setString(2, request.note?.trim()?.take(280))
                statement.setObject(3, reportId)
                statement.executeUpdate()
            }
            if (rows == 0) {
                throw ApiException(HttpStatusCode.NotFound, ErrorCodes.REPORT_NOT_FOUND, "Report does not exist.")
            }
            ResolveReportResponse(id = reportId.toString(), status = status)
        }
    }

    private fun likeTarget(userId: UUID, targetType: String, targetId: UUID): LikeResponse {
        return withConnection(database) { connection ->
            connection.inTransaction {
                ensureTargetExists(connection, targetType, targetId)
                val inserted = connection.prepareStatement(
                    """
                    insert into likes(target_type, target_id, user_id)
                    values (?, ?, ?)
                    on conflict(target_type, target_id, user_id) do nothing
                    """.trimIndent()
                ).use { statement ->
                    statement.setString(1, targetType)
                    statement.setObject(2, targetId)
                    statement.setObject(3, userId)
                    statement.executeUpdate()
                }
                if (inserted > 0) {
                    adjustLikeCount(connection, targetType, targetId, delta = 1)
                }
                LikeResponse(targetType, targetId.toString(), liked = true, likeCount = readLikeCount(connection, targetType, targetId))
            }
        }
    }

    private fun unlikeTarget(userId: UUID, targetType: String, targetId: UUID): LikeResponse {
        return withConnection(database) { connection ->
            connection.inTransaction {
                ensureTargetExists(connection, targetType, targetId)
                val deleted = connection.prepareStatement(
                    "delete from likes where target_type = ? and target_id = ? and user_id = ?"
                ).use { statement ->
                    statement.setString(1, targetType)
                    statement.setObject(2, targetId)
                    statement.setObject(3, userId)
                    statement.executeUpdate()
                }
                if (deleted > 0) {
                    adjustLikeCount(connection, targetType, targetId, delta = -1)
                }
                LikeResponse(targetType, targetId.toString(), liked = false, likeCount = readLikeCount(connection, targetType, targetId))
            }
        }
    }

    private fun getPost(connection: Connection, userId: UUID, postId: UUID): PostDto {
        return connection.prepareStatement(
            """
            select p.id, p.author_id, p.content, p.latitude, p.longitude, p.like_count, p.comment_count,
                   p.review_status, p.created_at, up.nickname, up.avatar_url
            from posts p
            left join user_profiles up on up.user_id = p.author_id
            where p.id = ?
              and p.deleted_at is null
              and (p.review_status = 'approved' or (p.author_id = ? and p.review_status = 'pending'))
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, postId)
            statement.setObject(2, userId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.NotFound, ErrorCodes.POST_NOT_FOUND, "Post does not exist or is hidden.")
                }
                result.toPostDto(
                    images = readPostImages(connection, postId),
                    likedByMe = isLikedByUser(connection, "post", postId, userId)
                )
            }
        }
    }

    private fun getComment(userId: UUID, commentId: UUID): CommentDto {
        return withConnection(database) { connection ->
            getComment(connection, userId, commentId)
        }
    }

    private fun getComment(connection: Connection, userId: UUID, commentId: UUID): CommentDto {
        return connection.prepareStatement(
            """
            select c.id, c.post_id, c.parent_id, c.author_id, c.content, c.like_count, c.review_status,
                   c.created_at, up.nickname, up.avatar_url
            from comments c
            left join user_profiles up on up.user_id = c.author_id
            where c.id = ?
              and c.deleted_at is null
              and (c.review_status = 'approved' or (c.author_id = ? and c.review_status = 'pending'))
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, commentId)
            statement.setObject(2, userId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.NotFound, ErrorCodes.COMMENT_NOT_FOUND, "Comment does not exist or is hidden.")
                }
                result.toCommentDto(likedByMe = isLikedByUser(connection, "comment", commentId, userId))
            }
        }
    }

    private fun insertPostImage(connection: Connection, postId: UUID, image: PostImageInput, fallbackOrder: Int) {
        val url = image.url.trim()
        if (url.isBlank() || url.length > 1000) {
            validationError("Image URL is invalid.", ErrorCodes.POST_IMAGE_URL_INVALID)
        }
        connection.prepareStatement(
            """
            insert into post_images(post_id, url, width, height, sort_order, object_name, bucket, content_type, size_bytes)
            values (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, postId)
            statement.setString(2, url)
            statement.setNullableInt(3, image.width)
            statement.setNullableInt(4, image.height)
            statement.setInt(5, image.sortOrder.takeIf { it >= 0 } ?: fallbackOrder)
            statement.setString(6, image.objectName ?: objectNameFromPublicUrl(url))
            statement.setString(7, image.bucket)
            statement.setString(8, image.contentType)
            statement.setNullableLong(9, image.sizeBytes)
            statement.executeUpdate()
        }
    }

    private fun readPostImages(connection: Connection, postId: UUID): List<PostImageDto> {
        return connection.prepareStatement(
            """
            select id, url, width, height, sort_order
            from post_images
            where post_id = ? and deleted_at is null
            order by sort_order asc, created_at asc
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, postId)
            statement.executeQuery().use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            PostImageDto(
                                id = result.getObject("id", UUID::class.java).toString(),
                                url = result.getString("url"),
                                width = result.getIntOrNull("width"),
                                height = result.getIntOrNull("height"),
                                sortOrder = result.getInt("sort_order")
                            )
                        )
                    }
                }
            }
        }
    }

    private fun ensurePostExists(connection: Connection, postId: UUID) {
        if (!exists(connection, "select 1 from posts where id = ? and deleted_at is null and review_status <> 'rejected'", postId)) {
            throw ApiException(HttpStatusCode.NotFound, ErrorCodes.POST_NOT_FOUND, "Post does not exist or is hidden.")
        }
    }

    private fun ensureCommentExists(connection: Connection, commentId: UUID, postId: UUID? = null) {
        val sql = if (postId == null) {
            "select 1 from comments where id = ? and deleted_at is null and review_status <> 'rejected'"
        } else {
            "select 1 from comments where id = ? and post_id = ? and deleted_at is null and review_status <> 'rejected'"
        }
        val found = connection.prepareStatement(sql).use { statement ->
            statement.setObject(1, commentId)
            if (postId != null) statement.setObject(2, postId)
            statement.executeQuery().use { it.next() }
        }
        if (!found) {
            throw ApiException(HttpStatusCode.NotFound, ErrorCodes.COMMENT_NOT_FOUND, "Comment does not exist or is hidden.")
        }
    }

    private fun ensureTopLevelParentComment(connection: Connection, commentId: UUID, postId: UUID) {
        connection.prepareStatement(
            """
            select parent_id
            from comments
            where id = ? and post_id = ? and deleted_at is null and review_status <> 'rejected'
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, commentId)
            statement.setObject(2, postId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.NotFound, ErrorCodes.COMMENT_NOT_FOUND, "Comment does not exist or is hidden.")
                }
                if (result.getObject("parent_id", UUID::class.java) != null) {
                    validationError(
                        "Only replies to top-level comments are supported.",
                        ErrorCodes.COMMENT_PARENT_NOT_TOP_LEVEL
                    )
                }
            }
        }
    }

    private fun ensureTargetExists(connection: Connection, targetType: String, targetId: UUID) {
        when (targetType) {
            "post" -> ensurePostExists(connection, targetId)
            "comment" -> ensureCommentExists(connection, targetId)
            else -> validationError("Target type must be post or comment.", ErrorCodes.TARGET_TYPE_INVALID)
        }
    }

    private fun readPostAuthor(connection: Connection, postId: UUID): UUID {
        return connection.prepareStatement(
            "select author_id from posts where id = ? and deleted_at is null limit 1"
        ).use { statement ->
            statement.setObject(1, postId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.NotFound, ErrorCodes.POST_NOT_FOUND, "Post does not exist.")
                }
                result.getObject("author_id", UUID::class.java)
            }
        }
    }

    private fun queuePostImageCleanup(connection: Connection, userId: UUID, postId: UUID): Int {
        return connection.prepareStatement(
            """
            insert into media_cleanup_tasks(user_id, object_url, object_name, bucket, object_kind, source_table, source_id)
            select ?, url, coalesce(object_name, ?), bucket, 'post_image', 'post_images', id
            from post_images
            where post_id = ? and deleted_at is null and url is not null and url <> ''
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.setNull(2, java.sql.Types.VARCHAR)
            statement.setObject(3, postId)
            statement.executeUpdate()
        }
    }

    private fun isLikedByUser(connection: Connection, targetType: String, targetId: UUID, userId: UUID): Boolean {
        return connection.prepareStatement(
            "select 1 from likes where target_type = ? and target_id = ? and user_id = ? limit 1"
        ).use { statement ->
            statement.setString(1, targetType)
            statement.setObject(2, targetId)
            statement.setObject(3, userId)
            statement.executeQuery().use { it.next() }
        }
    }

    private fun adjustLikeCount(connection: Connection, targetType: String, targetId: UUID, delta: Int) {
        val table = if (targetType == "post") "posts" else "comments"
        connection.prepareStatement(
            "update $table set like_count = greatest(like_count + ?, 0), updated_at = now() where id = ?"
        ).use { statement ->
            statement.setInt(1, delta)
            statement.setObject(2, targetId)
            statement.executeUpdate()
        }
    }

    private fun readLikeCount(connection: Connection, targetType: String, targetId: UUID): Int {
        val table = if (targetType == "post") "posts" else "comments"
        return connection.prepareStatement("select like_count from $table where id = ?").use { statement ->
            statement.setObject(1, targetId)
            statement.executeQuery().use { result ->
                result.next()
                result.getInt("like_count")
            }
        }
    }

    private fun exists(connection: Connection, sql: String, id: UUID): Boolean {
        return connection.prepareStatement(sql).use { statement ->
            statement.setObject(1, id)
            statement.executeQuery().use { it.next() }
        }
    }

    private fun readCursorRows(result: ResultSet): List<CursorRow> {
        return result.use {
            buildList {
                while (it.next()) {
                    add(
                        CursorRow(
                            id = it.getObject("id", UUID::class.java),
                            createdAt = it.getObject("created_at", OffsetDateTime::class.java)
                        )
                    )
                }
            }
        }
    }

    private fun encodeCursor(createdAt: OffsetDateTime, id: UUID): String {
        val raw = "${createdAt}|$id"
        return Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(raw.toByteArray(StandardCharsets.UTF_8))
    }

    private fun decodeCursor(rawCursor: String?): CursorRow? {
        val raw = rawCursor?.trim().orEmpty()
        if (raw.isBlank()) return null
        val decoded = runCatching {
            String(Base64.getUrlDecoder().decode(raw), StandardCharsets.UTF_8)
        }.getOrElse {
            validationError("Cursor is invalid.", ErrorCodes.CURSOR_INVALID)
        }
        val parts = decoded.split("|", limit = 2)
        if (parts.size != 2) validationError("Cursor is invalid.", ErrorCodes.CURSOR_INVALID)
        val createdAt = runCatching { OffsetDateTime.parse(parts[0]) }.getOrElse {
            validationError("Cursor is invalid.", ErrorCodes.CURSOR_INVALID)
        }
        val id = runCatching { UUID.fromString(parts[1]) }.getOrElse {
            validationError("Cursor is invalid.", ErrorCodes.CURSOR_INVALID)
        }
        return CursorRow(id = id, createdAt = createdAt)
    }

    private fun ResultSet.toPostDto(images: List<PostImageDto>, likedByMe: Boolean): PostDto {
        val authorId = getObject("author_id", UUID::class.java).toString()
        return PostDto(
            id = getObject("id", UUID::class.java).toString(),
            author = CommunityUserDto(
                id = authorId,
                nickname = getString("nickname"),
                avatarUrl = getString("avatar_url")
            ),
            content = getString("content"),
            images = images,
            latitude = getDoubleOrNull("latitude"),
            longitude = getDoubleOrNull("longitude"),
            likeCount = getInt("like_count"),
            commentCount = getInt("comment_count"),
            likedByMe = likedByMe,
            reviewStatus = getString("review_status"),
            createdAt = getObject("created_at", OffsetDateTime::class.java).toString()
        )
    }

    private fun ResultSet.toCommentDto(likedByMe: Boolean): CommentDto {
        val authorId = getObject("author_id", UUID::class.java).toString()
        return CommentDto(
            id = getObject("id", UUID::class.java).toString(),
            postId = getObject("post_id", UUID::class.java).toString(),
            parentId = getObject("parent_id", UUID::class.java)?.toString(),
            author = CommunityUserDto(
                id = authorId,
                nickname = getString("nickname"),
                avatarUrl = getString("avatar_url")
            ),
            content = getString("content"),
            likeCount = getInt("like_count"),
            likedByMe = likedByMe,
            reviewStatus = getString("review_status"),
            createdAt = getObject("created_at", OffsetDateTime::class.java).toString()
        )
    }

    private fun initialReviewStatus(): String = if (contentReview.publishImmediately) REVIEW_APPROVED else REVIEW_PENDING

    private fun normalizeText(value: String, maxLength: Int, fieldName: String): String {
        val text = value.trim()
        if (text.isBlank()) validationError("$fieldName is required.", ErrorCodes.CONTENT_REQUIRED)
        if (text.length > maxLength) validationError("$fieldName cannot exceed $maxLength characters.", ErrorCodes.CONTENT_TOO_LONG)
        return text
    }

    private fun normalizeTargetType(rawTargetType: String): String {
        val targetType = rawTargetType.trim().lowercase()
        if (targetType !in setOf("post", "comment")) {
            validationError("Target type must be post or comment.", ErrorCodes.TARGET_TYPE_INVALID)
        }
        return targetType
    }

    private fun normalizeReviewStatus(rawReviewStatus: String): String {
        val reviewStatus = rawReviewStatus.trim().lowercase()
        if (reviewStatus !in setOf(REVIEW_PENDING, REVIEW_APPROVED, REVIEW_REJECTED)) {
            validationError("Review status must be pending, approved or rejected.", ErrorCodes.REVIEW_STATUS_INVALID)
        }
        return reviewStatus
    }

    private fun String.toUuid(errorCode: String): UUID {
        return runCatching { UUID.fromString(trim()) }.getOrElse {
            validationError("ID is invalid.", errorCode)
        }
    }

    private fun objectNameFromPublicUrl(url: String): String? {
        return runCatching {
            val path = URI(url).path.trimStart('/')
            path.substringAfter('/', missingDelimiterValue = "").ifBlank { null }
        }.getOrNull()
    }
}

private data class CursorRow(
    val id: UUID,
    val createdAt: OffsetDateTime
)

private fun java.sql.PreparedStatement.setNullableDouble(index: Int, value: Double?) {
    if (value == null) setNull(index, java.sql.Types.DOUBLE) else setDouble(index, value)
}

private fun java.sql.PreparedStatement.setNullableInt(index: Int, value: Int?) {
    if (value == null) setNull(index, java.sql.Types.INTEGER) else setInt(index, value)
}

private fun java.sql.PreparedStatement.setNullableLong(index: Int, value: Long?) {
    if (value == null) setNull(index, java.sql.Types.BIGINT) else setLong(index, value)
}

private fun java.sql.PreparedStatement.setNullableUuid(index: Int, value: UUID?) {
    if (value == null) setNull(index, java.sql.Types.OTHER) else setObject(index, value)
}

private fun ResultSet.getIntOrNull(column: String): Int? {
    val value = getInt(column)
    return if (wasNull()) null else value
}

private fun ResultSet.getDoubleOrNull(column: String): Double? {
    val value = getDouble(column)
    return if (wasNull()) null else value
}
