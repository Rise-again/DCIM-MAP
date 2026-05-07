package com.mapphotoapp.backend

import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.origin
import java.time.Clock
import java.util.concurrent.ConcurrentHashMap

data class RateLimitRule(
    val maxRequests: Int,
    val windowMillis: Long,
    val message: String,
    val code: String
)

class InMemoryRateLimiter(
    private val clock: Clock = Clock.systemUTC()
) {
    private val buckets = ConcurrentHashMap<String, Bucket>()

    fun check(scope: String, key: String, rule: RateLimitRule) {
        val now = clock.millis()
        val bucketKey = "$scope:$key"
        val allowed = buckets.compute(bucketKey) { _, old ->
            val current = old ?: Bucket(windowStartedAt = now, count = 0)
            val bucket = if (now - current.windowStartedAt >= rule.windowMillis) {
                Bucket(windowStartedAt = now, count = 0)
            } else {
                current
            }
            bucket.copy(count = bucket.count + 1)
        }?.let { it.count <= rule.maxRequests } ?: true

        if (!allowed) {
            tooManyRequests(rule.message, rule.code)
        }

        if (buckets.size > MAX_BUCKETS) {
            cleanup(now)
        }
    }

    fun checkAuthDimensions(
        scope: String,
        ipAddress: String,
        phone: String?,
        deviceId: String?,
        rule: RateLimitRule
    ) {
        check(scope, "ip:$ipAddress", rule)
        phone?.trim()?.takeIf { it.isNotBlank() }?.let { check(scope, "phone:$it", rule) }
        deviceId?.trim()?.takeIf { it.isNotBlank() }?.let { check(scope, "device:$it", rule) }
    }

    private fun cleanup(now: Long) {
        buckets.entries.removeIf { (_, bucket) -> now - bucket.windowStartedAt > CLEANUP_AFTER_MILLIS }
    }

    private data class Bucket(
        val windowStartedAt: Long,
        val count: Int
    )

    companion object {
        private const val MAX_BUCKETS = 20_000
        private const val CLEANUP_AFTER_MILLIS = 30 * 60 * 1000L

        val SmsSend = RateLimitRule(
            maxRequests = 5,
            windowMillis = 10 * 60 * 1000L,
            message = "Verification code was requested too frequently.",
            code = ErrorCodes.SMS_RATE_LIMITED
        )
        val PhoneLogin = RateLimitRule(
            maxRequests = 10,
            windowMillis = 10 * 60 * 1000L,
            message = "Login was attempted too frequently.",
            code = ErrorCodes.LOGIN_RATE_LIMITED
        )
        val RefreshToken = RateLimitRule(
            maxRequests = 30,
            windowMillis = 10 * 60 * 1000L,
            message = "Refresh token was used too frequently.",
            code = ErrorCodes.AUTH_REFRESH_RATE_LIMITED
        )
        val CreatePost = RateLimitRule(
            maxRequests = 12,
            windowMillis = 10 * 60 * 1000L,
            message = "Post creation was requested too frequently.",
            code = ErrorCodes.POST_RATE_LIMITED
        )
        val CreateComment = RateLimitRule(
            maxRequests = 30,
            windowMillis = 10 * 60 * 1000L,
            message = "Comment creation was requested too frequently.",
            code = ErrorCodes.COMMENT_RATE_LIMITED
        )
        val Like = RateLimitRule(
            maxRequests = 120,
            windowMillis = 60 * 1000L,
            message = "Like action was requested too frequently.",
            code = ErrorCodes.LIKE_RATE_LIMITED
        )
        val Report = RateLimitRule(
            maxRequests = 20,
            windowMillis = 10 * 60 * 1000L,
            message = "Report was requested too frequently.",
            code = ErrorCodes.REPORT_RATE_LIMITED
        )
        val ImageUpload = RateLimitRule(
            maxRequests = 20,
            windowMillis = 10 * 60 * 1000L,
            message = "Image upload was requested too frequently.",
            code = ErrorCodes.UPLOAD_RATE_LIMITED
        )
        val OAuthMock = RateLimitRule(
            maxRequests = 30,
            windowMillis = 10 * 60 * 1000L,
            message = "OAuth login was requested too frequently.",
            code = ErrorCodes.OAUTH_RATE_LIMITED
        )
    }
}

fun ApplicationCall.clientIpKey(): String {
    return request.headers["X-Forwarded-For"]
        ?.split(',')
        ?.firstOrNull()
        ?.trim()
        ?.takeIf { it.isNotBlank() }
        ?: request.headers["X-Real-IP"]?.trim()?.takeIf { it.isNotBlank() }
        ?: request.origin.remoteHost.takeIf { it.isNotBlank() }
        ?: "unknown-client"
}
