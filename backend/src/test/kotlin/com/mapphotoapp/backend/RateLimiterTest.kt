package com.mapphotoapp.backend

import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class RateLimiterTest {
    @Test
    fun `throws 429 when requests exceed rule window`() {
        val clock = MutableClock(Instant.parse("2026-05-03T00:00:00Z"))
        val limiter = InMemoryRateLimiter(clock)
        val rule = RateLimitRule(
            maxRequests = 2,
            windowMillis = 60_000L,
            message = "too many",
            code = "RATE_LIMITED_TEST"
        )

        limiter.check("test", "user-1", rule)
        limiter.check("test", "user-1", rule)
        val error = assertFailsWith<ApiException> {
            limiter.check("test", "user-1", rule)
        }

        assertEquals(HttpStatusCode.TooManyRequests, error.status)
        assertEquals("RATE_LIMITED_TEST", error.code)
    }

    @Test
    fun `allows requests again after window resets`() {
        val clock = MutableClock(Instant.parse("2026-05-03T00:00:00Z"))
        val limiter = InMemoryRateLimiter(clock)
        val rule = RateLimitRule(
            maxRequests = 1,
            windowMillis = 60_000L,
            message = "too many",
            code = "RATE_LIMITED_TEST"
        )

        limiter.check("test", "user-1", rule)
        clock.currentInstant = clock.currentInstant.plusMillis(60_000L)

        limiter.check("test", "user-1", rule)
    }

    @Test
    fun `checks auth requests by device id as a separate dimension`() {
        val clock = MutableClock(Instant.parse("2026-05-03T00:00:00Z"))
        val limiter = InMemoryRateLimiter(clock)
        val rule = RateLimitRule(
            maxRequests = 2,
            windowMillis = 60_000L,
            message = "too many",
            code = "RATE_LIMITED_TEST"
        )

        limiter.checkAuthDimensions("auth", "10.0.0.1", "13900000001", "device-a", rule)
        limiter.checkAuthDimensions("auth", "10.0.0.2", "13900000002", "device-a", rule)

        val error = assertFailsWith<ApiException> {
            limiter.checkAuthDimensions("auth", "10.0.0.3", "13900000003", "device-a", rule)
        }

        assertEquals(HttpStatusCode.TooManyRequests, error.status)
        assertEquals("RATE_LIMITED_TEST", error.code)
    }
}

private class MutableClock(
    var currentInstant: Instant,
    private val zoneId: ZoneId = ZoneId.of("UTC")
) : Clock() {
    override fun instant(): Instant = currentInstant

    override fun getZone(): ZoneId = zoneId

    override fun withZone(zone: ZoneId): Clock = MutableClock(currentInstant, zone)
}
