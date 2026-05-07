package com.mapphotoapp.backend

import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class AccessTokenClaims(
    val userId: UUID,
    val sessionId: UUID,
    val expiresAtEpochSeconds: Long
)

@Serializable
private data class JwtHeader(
    val alg: String = "HS256",
    val typ: String = "JWT"
)

@Serializable
private data class JwtPayload(
    val userId: String? = null,
    val sessionId: String? = null,
    val sub: String? = null,
    val sid: String? = null,
    val iat: Long,
    val exp: Long,
    val typ: String = "access"
)

object Security {
    private val random = SecureRandom()
    private val urlEncoder = Base64.getUrlEncoder().withoutPadding()
    private val urlDecoder = Base64.getUrlDecoder()
    private val jwtJson = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    fun generateSmsCode(): String {
        return random.nextInt(1_000_000).toString().padStart(6, '0')
    }

    fun generateRefreshToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return urlEncoder.encodeToString(bytes)
    }

    fun hashValue(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashSmsCode(phone: String, purpose: String, code: String, secret: String): String {
        return hashValue("$phone:$purpose:$code:$secret")
    }

    fun issueAccessToken(userId: UUID, sessionId: UUID, config: AuthConfig): Pair<String, Long> {
        val now = Instant.now().epochSecond
        val expiresAt = now + config.accessTokenMinutes * 60
        val header = encodeJson(JwtHeader())
        val payload = encodeJson(
            JwtPayload(
                userId = userId.toString(),
                sessionId = sessionId.toString(),
                iat = now,
                exp = expiresAt
            )
        )
        val unsigned = "$header.$payload"
        val signature = sign(unsigned, config.jwtSecret)
        return "$unsigned.$signature" to (expiresAt - now)
    }

    fun verifyAccessToken(token: String, config: AuthConfig): AccessTokenClaims {
        val parts = token.split(".")
        if (parts.size != 3) {
            throw invalidToken()
        }

        val unsigned = "${parts[0]}.${parts[1]}"
        val expectedSignature = sign(unsigned, config.jwtSecret)
        if (!MessageDigest.isEqual(expectedSignature.toByteArray(), parts[2].toByteArray())) {
            throw invalidToken()
        }

        val payload = try {
            jwtJson.decodeFromString<JwtPayload>(
                String(urlDecoder.decode(parts[1]), StandardCharsets.UTF_8)
            )
        } catch (_: Throwable) {
            throw invalidToken()
        }

        if (payload.typ != "access") {
            throw invalidToken()
        }
        if (payload.exp <= Instant.now().epochSecond) {
            throw ApiException(HttpStatusCode.Unauthorized, ErrorCodes.AUTH_TOKEN_EXPIRED, "Login token has expired.")
        }

        val userId = payload.userId ?: payload.sub ?: throw invalidToken()
        val sessionId = payload.sessionId ?: payload.sid ?: throw invalidToken()

        return try {
            AccessTokenClaims(
                userId = UUID.fromString(userId),
                sessionId = UUID.fromString(sessionId),
                expiresAtEpochSeconds = payload.exp
            )
        } catch (_: IllegalArgumentException) {
            throw invalidToken()
        }
    }

    private fun encodeJson(value: JwtHeader): String {
        return urlEncoder.encodeToString(jwtJson.encodeToString(value).toByteArray(StandardCharsets.UTF_8))
    }

    private fun encodeJson(value: JwtPayload): String {
        return urlEncoder.encodeToString(jwtJson.encodeToString(value).toByteArray(StandardCharsets.UTF_8))
    }

    private fun sign(value: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        return urlEncoder.encodeToString(mac.doFinal(value.toByteArray(StandardCharsets.UTF_8)))
    }

    private fun invalidToken(): ApiException {
        return ApiException(HttpStatusCode.Unauthorized, ErrorCodes.AUTH_INVALID_TOKEN, "Login token is invalid.")
    }
}
