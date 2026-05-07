package com.mapphotoapp.backend

import io.ktor.http.HttpStatusCode
import io.ktor.http.HttpHeaders
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.header
import io.ktor.server.response.header
import io.ktor.server.response.respond
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.encodeToJsonElement
import java.time.OffsetDateTime
import java.util.UUID

val jsonCodec: Json = Json {
    prettyPrint = false
    ignoreUnknownKeys = true
    explicitNulls = false
}

class ApiException(
    val status: HttpStatusCode,
    val code: String,
    val publicMessage: String
) : RuntimeException(publicMessage)

@Serializable
data class ApiResponse(
    val code: String,
    val message: String,
    val data: JsonElement? = null,
    val requestId: String,
    val timestamp: String
)

suspend fun ApplicationCall.respondApi(
    status: HttpStatusCode = HttpStatusCode.OK,
    code: String = ErrorCodes.OK,
    message: String = "success",
    data: JsonElement?
) {
    val requestId = request.header("X-Request-Id") ?: UUID.randomUUID().toString()
    response.header("X-Request-Id", requestId)
    respond(
        status = status,
        message = ApiResponse(
            code = code,
            message = message,
            data = data,
            requestId = requestId,
            timestamp = OffsetDateTime.now().toString()
        )
    )
}

inline fun <reified T> T.toJsonElement(): JsonElement = jsonCodec.encodeToJsonElement(this)

fun validationError(message: String, code: String = ErrorCodes.VALIDATION_ERROR): Nothing {
    throw ApiException(HttpStatusCode.BadRequest, code, message)
}

fun unauthorized(message: String = "Please sign in first.", code: String = ErrorCodes.AUTH_REQUIRED): Nothing {
    throw ApiException(HttpStatusCode.Unauthorized, code, message)
}

fun tooManyRequests(message: String = "Too many requests. Please try again later.", code: String = ErrorCodes.RATE_LIMITED): Nothing {
    throw ApiException(HttpStatusCode.TooManyRequests, code, message)
}

fun ApplicationCall.requireBearerToken(): String {
    val header = request.headers[HttpHeaders.Authorization]?.trim()
    if (header.isNullOrBlank() || !header.startsWith("Bearer ", ignoreCase = true)) {
        unauthorized()
    }
    return header.substringAfter(" ").trim().takeIf { it.isNotBlank() } ?: unauthorized()
}
