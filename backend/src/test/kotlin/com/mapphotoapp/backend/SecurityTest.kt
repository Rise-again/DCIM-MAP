package com.mapphotoapp.backend

import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SecurityTest {
    @Test
    fun `access token payload only contains session identity fields`() {
        val userId = UUID.randomUUID()
        val sessionId = UUID.randomUUID()
        val config = AuthConfig(
            jwtSecret = "test-secret-at-least-32-characters",
            smsCodeMinutes = 5,
            smsCooldownSeconds = 60,
            accessTokenMinutes = 120,
            refreshTokenDays = 7
        )

        val (token, _) = Security.issueAccessToken(userId, sessionId, config)
        val payloadJson = String(
            Base64.getUrlDecoder().decode(token.split(".")[1]),
            StandardCharsets.UTF_8
        )
        val claims = Security.verifyAccessToken(token, config)

        assertEquals(userId, claims.userId)
        assertEquals(sessionId, claims.sessionId)
        assertTrue(payloadJson.contains("\"userId\""))
        assertTrue(payloadJson.contains("\"sessionId\""))
        assertTrue(payloadJson.contains("\"iat\""))
        assertTrue(payloadJson.contains("\"exp\""))
        assertTrue(payloadJson.contains("\"typ\""))
        assertFalse(payloadJson.contains("phone"))
        assertFalse(payloadJson.contains("password"))
        assertFalse(payloadJson.contains("code"))
    }
}
