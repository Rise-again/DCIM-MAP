package com.mapphotoapp.backend

import io.ktor.server.application.ApplicationCall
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
            message = "验证码请求过于频繁，请稍后再试",
            code = "SMS_RATE_LIMITED"
        )
        val PhoneLogin = RateLimitRule(
            maxRequests = 10,
            windowMillis = 10 * 60 * 1000L,
            message = "登录尝试过于频繁，请稍后再试",
            code = "LOGIN_RATE_LIMITED"
        )
        val CreatePost = RateLimitRule(
            maxRequests = 12,
            windowMillis = 10 * 60 * 1000L,
            message = "发帖过于频繁，请稍后再试",
            code = "POST_RATE_LIMITED"
        )
        val CreateComment = RateLimitRule(
            maxRequests = 30,
            windowMillis = 10 * 60 * 1000L,
            message = "评论过于频繁，请稍后再试",
            code = "COMMENT_RATE_LIMITED"
        )
        val Like = RateLimitRule(
            maxRequests = 120,
            windowMillis = 60 * 1000L,
            message = "点赞操作过于频繁，请稍后再试",
            code = "LIKE_RATE_LIMITED"
        )
        val ImageUpload = RateLimitRule(
            maxRequests = 20,
            windowMillis = 10 * 60 * 1000L,
            message = "图片上传过于频繁，请稍后再试",
            code = "UPLOAD_RATE_LIMITED"
        )
        val OAuthMock = RateLimitRule(
            maxRequests = 30,
            windowMillis = 10 * 60 * 1000L,
            message = "第三方登录请求过于频繁，请稍后再试",
            code = "OAUTH_RATE_LIMITED"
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
        ?: "unknown-client"
}
