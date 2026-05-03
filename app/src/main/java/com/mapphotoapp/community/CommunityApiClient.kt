package com.mapphotoapp.community

import android.content.ContentResolver
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.mapphotoapp.R
import com.mapphotoapp.auth.UserSessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.UUID

data class CommunityUser(
    val id: String,
    val nickname: String?,
    val avatarUrl: String?
)

data class CommunityImage(
    val id: String,
    val url: String,
    val width: Int?,
    val height: Int?,
    val sortOrder: Int
)

data class CommunityPost(
    val id: String,
    val author: CommunityUser,
    val content: String,
    val images: List<CommunityImage>,
    val latitude: Double?,
    val longitude: Double?,
    val likeCount: Int,
    val commentCount: Int,
    val likedByMe: Boolean,
    val createdAt: String
)

data class CommunityComment(
    val id: String,
    val postId: String,
    val parentId: String?,
    val author: CommunityUser,
    val content: String,
    val likeCount: Int,
    val likedByMe: Boolean,
    val createdAt: String
)

data class CommunityPage<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val hasMore: Boolean
)

data class UploadedCommunityImage(
    val url: String,
    val width: Int?,
    val height: Int?
)

class CommunityApiClient(
    context: Context,
    private val sessionStore: UserSessionStore
) {
    private val appContext = context.applicationContext
    private val baseUrl = appContext.getString(R.string.backend_base_url).trimEnd('/')

    suspend fun listPosts(page: Int, size: Int): CommunityPage<CommunityPost> {
        val data = requestJson("GET", "/posts?page=$page&size=$size", null)
        return CommunityPage(
            items = data.optJSONArray("items").orEmpty().mapJsonObjects(::parsePost),
            page = data.optInt("page", page),
            size = data.optInt("size", size),
            hasMore = data.optBoolean("hasMore", false)
        )
    }

    suspend fun getPost(id: String): CommunityPost {
        return parsePost(requestJson("GET", "/posts/$id", null))
    }

    suspend fun createPost(
        content: String,
        image: UploadedCommunityImage?
    ): CommunityPost {
        val images = JSONArray()
        if (image != null) {
            images.put(
                JSONObject()
                    .put("url", image.url)
                    .put("width", image.width)
                    .put("height", image.height)
                    .put("sortOrder", 0)
            )
        }
        val body = JSONObject()
            .put("content", content)
            .put("images", images)
        return parsePost(requestJson("POST", "/posts", body))
    }

    suspend fun listComments(postId: String, page: Int, size: Int): CommunityPage<CommunityComment> {
        val data = requestJson("GET", "/posts/$postId/comments?page=$page&size=$size", null)
        return CommunityPage(
            items = data.optJSONArray("items").orEmpty().mapJsonObjects(::parseComment),
            page = data.optInt("page", page),
            size = data.optInt("size", size),
            hasMore = data.optBoolean("hasMore", false)
        )
    }

    suspend fun createComment(postId: String, content: String): CommunityComment {
        val body = JSONObject().put("content", content)
        return parseComment(requestJson("POST", "/posts/$postId/comments", body))
    }

    suspend fun likePost(postId: String): Int {
        return requestJson("POST", "/posts/$postId/likes", null).optInt("likeCount", 0)
    }

    suspend fun unlikePost(postId: String): Int {
        return requestJson("DELETE", "/posts/$postId/likes", null).optInt("likeCount", 0)
    }

    suspend fun likeComment(commentId: String): Int {
        return requestJson("POST", "/comments/$commentId/likes", null).optInt("likeCount", 0)
    }

    suspend fun unlikeComment(commentId: String): Int {
        return requestJson("DELETE", "/comments/$commentId/likes", null).optInt("likeCount", 0)
    }

    suspend fun uploadImage(uri: Uri): UploadedCommunityImage = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        val contentType = resolver.getType(uri) ?: "image/jpeg"
        val bytes = resolver.openInputStream(uri)?.use { input -> input.readBytes() }
            ?: throw CommunityApiException(400, "UPLOAD_READ_FAILED", "无法读取图片")
        val (width, height) = imageBounds(resolver, uri)
        val uploadData = uploadMultipart(bytes, contentType)
        UploadedCommunityImage(
            url = normalizeImageUrl(uploadData.getString("url")),
            width = width,
            height = height
        )
    }

    private suspend fun requestJson(
        method: String,
        path: String,
        body: JSONObject?
    ): JSONObject = withContext(Dispatchers.IO) {
        val token = sessionStore.getAccessToken()
            ?: throw CommunityApiException(HttpURLConnection.HTTP_UNAUTHORIZED, "AUTH_REQUIRED", "请先登录")

        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (body != null) {
                connection.outputStream.use { output ->
                    output.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }
            parseEnvelope(connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun uploadMultipart(bytes: ByteArray, contentType: String): JSONObject {
        val token = sessionStore.getAccessToken()
            ?: throw CommunityApiException(HttpURLConnection.HTTP_UNAUTHORIZED, "AUTH_REQUIRED", "请先登录")
        val boundary = "----Liujimap${UUID.randomUUID()}"
        val connection = (URL("$baseUrl/uploads/images").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }

        try {
            connection.outputStream.use { output ->
                fun writeText(value: String) {
                    output.write(value.toByteArray(Charsets.UTF_8))
                }
                val extension = when {
                    contentType.contains("png", ignoreCase = true) -> "png"
                    contentType.contains("webp", ignoreCase = true) -> "webp"
                    else -> "jpg"
                }
                writeText("--$boundary\r\n")
                writeText("Content-Disposition: form-data; name=\"file\"; filename=\"community-image.$extension\"\r\n")
                writeText("Content-Type: $contentType\r\n\r\n")
                output.write(bytes)
                writeText("\r\n--$boundary--\r\n")
            }
            return parseEnvelope(connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseEnvelope(connection: HttpURLConnection): JSONObject {
        val statusCode = connection.responseCode
        val responseText = readResponseText(connection, statusCode)
        val envelope = JSONObject(responseText)
        val code = envelope.optString("code", "UNKNOWN")
        val message = envelope.optString("message", "请求失败")
        if (statusCode !in 200..299 || code != "OK") {
            throw CommunityApiException(statusCode, code, message)
        }
        return envelope.optJSONObject("data") ?: JSONObject()
    }

    private fun readResponseText(connection: HttpURLConnection, statusCode: Int): String {
        val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader -> reader.readText() }
    }

    private fun parsePost(json: JSONObject): CommunityPost {
        return CommunityPost(
            id = json.getString("id"),
            author = parseUser(json.getJSONObject("author")),
            content = json.optString("content"),
            images = json.optJSONArray("images").orEmpty().mapJsonObjects(::parseImage),
            latitude = json.optNullableDouble("latitude"),
            longitude = json.optNullableDouble("longitude"),
            likeCount = json.optInt("likeCount", 0),
            commentCount = json.optInt("commentCount", 0),
            likedByMe = json.optBoolean("likedByMe", false),
            createdAt = json.optString("createdAt")
        )
    }

    private fun parseComment(json: JSONObject): CommunityComment {
        return CommunityComment(
            id = json.getString("id"),
            postId = json.getString("postId"),
            parentId = json.optNullableString("parentId"),
            author = parseUser(json.getJSONObject("author")),
            content = json.optString("content"),
            likeCount = json.optInt("likeCount", 0),
            likedByMe = json.optBoolean("likedByMe", false),
            createdAt = json.optString("createdAt")
        )
    }

    private fun parseUser(json: JSONObject): CommunityUser {
        return CommunityUser(
            id = json.getString("id"),
            nickname = json.optNullableString("nickname"),
            avatarUrl = json.optNullableString("avatarUrl")
        )
    }

    private fun parseImage(json: JSONObject): CommunityImage {
        return CommunityImage(
            id = json.getString("id"),
            url = normalizeImageUrl(json.getString("url")),
            width = json.optNullableInt("width"),
            height = json.optNullableInt("height"),
            sortOrder = json.optInt("sortOrder", 0)
        )
    }

    private fun imageBounds(resolver: ContentResolver, uri: Uri): Pair<Int?, Int?> {
        return resolver.openInputStream(uri)?.use { input ->
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(input, null, options)
            options.outWidth.takeIf { it > 0 } to options.outHeight.takeIf { it > 0 }
        } ?: (null to null)
    }

    private fun normalizeImageUrl(url: String): String {
        return url
            .replace("http://localhost:9000", "http://127.0.0.1:9000")
            .replace("http://0.0.0.0:9000", "http://127.0.0.1:9000")
    }
}

class CommunityApiException(
    val statusCode: Int,
    val code: String,
    override val message: String
) : RuntimeException(message)

fun Throwable.communityUserMessage(): String {
    return when (this) {
        is SocketTimeoutException -> "请求超时，请确认后端服务和网络连接正常"
        is CommunityApiException -> when (code) {
            "AUTH_REQUIRED", "AUTH_INVALID_TOKEN", "AUTH_TOKEN_EXPIRED" -> "登录状态已失效，请重新登录"
            "POST_CONTENT_REQUIRED" -> "请输入帖子内容"
            "COMMENT_CONTENT_REQUIRED" -> "请输入评论内容"
            "UPLOAD_NOT_IMAGE" -> "请选择图片文件"
            "UPLOAD_TOO_LARGE" -> "图片不能超过 8MB"
            else -> message.ifBlank { "请求失败，请稍后再试" }
        }
        else -> "无法连接社群服务，请确认电脑后端已启动，并已执行 adb reverse tcp:8080 tcp:8080"
    }
}

private fun JSONArray?.orEmpty(): JSONArray = this ?: JSONArray()

private fun <T> JSONArray.mapJsonObjects(mapper: (JSONObject) -> T): List<T> {
    return buildList {
        for (index in 0 until length()) {
            add(mapper(getJSONObject(index)))
        }
    }
}

private fun JSONObject.optNullableString(name: String): String? {
    if (!has(name) || isNull(name)) return null
    return optString(name).takeIf { it.isNotBlank() && it != "null" }
}

private fun JSONObject.optNullableDouble(name: String): Double? {
    if (!has(name) || isNull(name)) return null
    return optDouble(name)
}

private fun JSONObject.optNullableInt(name: String): Int? {
    if (!has(name) || isNull(name)) return null
    return optInt(name)
}
