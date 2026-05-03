package com.mapphotoapp.backend

import io.ktor.http.HttpStatusCode
import org.slf4j.LoggerFactory
import java.sql.Connection
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.UUID

class AuthService(
    private val database: DatabaseConfig,
    private val auth: AuthConfig
) {
    private val logger = LoggerFactory.getLogger(AuthService::class.java)
    private val phonePattern = Regex("^1[3-9]\\d{9}$")
    private val allowedProviders = setOf("wechat", "qq")

    fun sendSmsCode(rawPhone: String): SendSmsResponse {
        val phone = normalizePhone(rawPhone)
        val purpose = "login"
        val now = OffsetDateTime.now(ZoneOffset.UTC)
        val code = Security.generateSmsCode()
        val codeHash = Security.hashSmsCode(phone, purpose, code, auth.jwtSecret)
        val expiresAt = now.plusMinutes(auth.smsCodeMinutes)

        withConnection(database) { connection ->
            connection.inTransaction {
                ensureSmsNotTooFrequent(connection, phone, purpose, now)
                connection.prepareStatement(
                    """
                    insert into phone_verification_codes(phone, code_hash, purpose, expires_at)
                    values (?, ?, ?, ?)
                    """.trimIndent()
                ).use { statement ->
                    statement.setString(1, phone)
                    statement.setString(2, codeHash)
                    statement.setString(3, purpose)
                    statement.setObject(4, expiresAt)
                    statement.executeUpdate()
                }
            }
        }

        logger.info("Dev SMS code for phone {} is {}", phone, code)
        return SendSmsResponse(
            phone = phone,
            expiresInSeconds = auth.smsCodeMinutes * 60,
            cooldownSeconds = auth.smsCooldownSeconds,
            devCode = code
        )
    }

    fun loginWithPhone(rawPhone: String, code: String, deviceName: String?): AuthTokenResponse {
        val phone = normalizePhone(rawPhone)
        requireCode(code)

        return withConnection(database) { connection ->
            connection.inTransaction {
                consumeSmsCode(connection, phone, "login", code)
                val user = createOrGetUserByPhone(connection, phone)
                createTokenResponse(connection, user, deviceName)
            }
        }
    }

    fun mockOAuth(rawPlatform: String): OAuthMockResponse {
        val platform = normalizeProvider(rawPlatform)
        val providerOpenId = "mock_${platform}_${Security.hashValue(UUID.randomUUID().toString()).take(18)}"
        val mockAuthorizationCode = "mock_code_${Security.hashValue(providerOpenId).take(24)}"
        return OAuthMockResponse(
            platform = platform,
            providerOpenId = providerOpenId,
            mockAuthorizationCode = mockAuthorizationCode
        )
    }

    fun bindOAuthPhone(
        rawPlatform: String,
        providerOpenId: String,
        rawPhone: String,
        code: String,
        deviceName: String?
    ): AuthTokenResponse {
        val platform = normalizeProvider(rawPlatform)
        if (providerOpenId.isBlank()) {
            validationError("第三方账号标识不能为空", "OAUTH_OPEN_ID_REQUIRED")
        }
        val phone = normalizePhone(rawPhone)
        requireCode(code)

        return withConnection(database) { connection ->
            connection.inTransaction {
                consumeSmsCode(connection, phone, "login", code)
                val user = createOrGetUserByPhone(connection, phone)
                bindOAuthAccount(connection, user.id, platform, providerOpenId.trim())
                createTokenResponse(connection, user, deviceName)
            }
        }
    }

    fun refresh(refreshToken: String): RefreshTokenResponse {
        if (refreshToken.isBlank()) {
            unauthorized("Refresh Token 不能为空", "AUTH_INVALID_REFRESH_TOKEN")
        }
        val refreshTokenHash = Security.hashValue(refreshToken)
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        return withConnection(database) { connection ->
            connection.inTransaction {
                val session = findActiveSessionByRefreshHash(connection, refreshTokenHash, now)
                val newRefreshToken = Security.generateRefreshToken()
                val newRefreshTokenHash = Security.hashValue(newRefreshToken)
                val refreshExpiresAt = now.plusDays(auth.refreshTokenDays)

                connection.prepareStatement(
                    """
                    update user_sessions
                    set refresh_token_hash = ?, expires_at = ?, updated_at = now()
                    where id = ?
                    """.trimIndent()
                ).use { statement ->
                    statement.setString(1, newRefreshTokenHash)
                    statement.setObject(2, refreshExpiresAt)
                    statement.setObject(3, session.id)
                    statement.executeUpdate()
                }

                val (accessToken, accessExpiresIn) = Security.issueAccessToken(session.userId, session.id, auth)
                RefreshTokenResponse(
                    accessToken = accessToken,
                    accessTokenExpiresInSeconds = accessExpiresIn,
                    refreshToken = newRefreshToken,
                    refreshTokenExpiresInSeconds = auth.refreshTokenDays * 24 * 60 * 60
                )
            }
        }
    }

    fun logout(refreshToken: String): LogoutResponse {
        if (refreshToken.isBlank()) {
            return LogoutResponse(revoked = false)
        }
        val refreshTokenHash = Security.hashValue(refreshToken)
        val updatedRows = withConnection(database) { connection ->
            connection.prepareStatement(
                """
                update user_sessions
                set revoked_at = now(), updated_at = now()
                where refresh_token_hash = ? and revoked_at is null
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, refreshTokenHash)
                statement.executeUpdate()
            }
        }
        return LogoutResponse(revoked = updatedRows > 0)
    }

    fun getCurrentUser(accessToken: String): CurrentUserResponse {
        val claims = Security.verifyAccessToken(accessToken, auth)
        val user = withConnection(database) { connection ->
            ensureSessionStillActive(connection, claims.sessionId, claims.userId)
            findUserById(connection, claims.userId)
        }
        return CurrentUserResponse(user = user.toDto())
    }

    fun requireUserId(accessToken: String): UUID {
        val claims = Security.verifyAccessToken(accessToken, auth)
        withConnection(database) { connection ->
            ensureSessionStillActive(connection, claims.sessionId, claims.userId)
        }
        return claims.userId
    }

    private fun normalizePhone(rawPhone: String): String {
        val phone = rawPhone.trim()
        if (!phonePattern.matches(phone)) {
            validationError("手机号格式不正确", "PHONE_INVALID")
        }
        return phone
    }

    private fun normalizeProvider(rawProvider: String): String {
        val provider = rawProvider.trim().lowercase()
        if (provider !in allowedProviders) {
            validationError("第三方登录平台只支持 wechat 或 qq", "OAUTH_PLATFORM_INVALID")
        }
        return provider
    }

    private fun requireCode(code: String) {
        if (!Regex("^\\d{6}$").matches(code.trim())) {
            validationError("验证码必须是 6 位数字", "CODE_REQUIRED")
        }
    }

    private fun ensureSmsNotTooFrequent(
        connection: Connection,
        phone: String,
        purpose: String,
        now: OffsetDateTime
    ) {
        connection.prepareStatement(
            """
            select created_at
            from phone_verification_codes
            where phone = ? and purpose = ?
            order by created_at desc
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, phone)
            statement.setString(2, purpose)
            statement.executeQuery().use { result ->
                if (result.next()) {
                    val createdAt = result.getObject("created_at", OffsetDateTime::class.java)
                    if (createdAt.plusSeconds(auth.smsCooldownSeconds).isAfter(now)) {
                        throw ApiException(
                            HttpStatusCode.TooManyRequests,
                            "SMS_TOO_FREQUENT",
                            "验证码发送太频繁，请稍后再试"
                        )
                    }
                }
            }
        }
    }

    private fun consumeSmsCode(
        connection: Connection,
        phone: String,
        purpose: String,
        code: String
    ) {
        val latestCode = connection.prepareStatement(
            """
            select id, code_hash, expires_at
            from phone_verification_codes
            where phone = ? and purpose = ? and consumed_at is null
            order by created_at desc
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, phone)
            statement.setString(2, purpose)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    VerificationCodeRow(
                        id = result.getObject("id", UUID::class.java),
                        codeHash = result.getString("code_hash"),
                        expiresAt = result.getObject("expires_at", OffsetDateTime::class.java)
                    )
                }
            }
        } ?: throw ApiException(HttpStatusCode.BadRequest, "CODE_INVALID", "验证码不正确或已失效")

        if (latestCode.expiresAt.isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw ApiException(HttpStatusCode.BadRequest, "CODE_EXPIRED", "验证码已过期，请重新获取")
        }

        val expectedHash = Security.hashSmsCode(phone, purpose, code.trim(), auth.jwtSecret)
        if (latestCode.codeHash != expectedHash) {
            throw ApiException(HttpStatusCode.BadRequest, "CODE_INVALID", "验证码不正确")
        }

        connection.prepareStatement(
            "update phone_verification_codes set consumed_at = now() where id = ?"
        ).use { statement ->
            statement.setObject(1, latestCode.id)
            statement.executeUpdate()
        }
    }

    private fun createOrGetUserByPhone(connection: Connection, phone: String): UserRecord {
        val userId = connection.prepareStatement(
            """
            insert into users(phone, status)
            values (?, 'active')
            on conflict(phone) do update set updated_at = now()
            returning id
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, phone)
            statement.executeQuery().use { result ->
                result.next()
                result.getObject("id", UUID::class.java)
            }
        }

        val nickname = "留迹用户${phone.takeLast(4)}"
        connection.prepareStatement(
            """
            insert into user_profiles(user_id, nickname)
            values (?, ?)
            on conflict(user_id) do nothing
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.setString(2, nickname)
            statement.executeUpdate()
        }

        return findUserById(connection, userId)
    }

    private fun bindOAuthAccount(
        connection: Connection,
        userId: UUID,
        provider: String,
        providerOpenId: String
    ) {
        connection.prepareStatement(
            """
            insert into oauth_accounts(user_id, provider, provider_open_id)
            values (?, ?, ?)
            on conflict(provider, provider_open_id) do update set user_id = excluded.user_id
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.setString(2, provider)
            statement.setString(3, providerOpenId)
            statement.executeUpdate()
        }
    }

    private fun createTokenResponse(
        connection: Connection,
        user: UserRecord,
        deviceName: String?
    ): AuthTokenResponse {
        val refreshToken = Security.generateRefreshToken()
        val refreshTokenHash = Security.hashValue(refreshToken)
        val refreshExpiresAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(auth.refreshTokenDays)

        val sessionId = connection.prepareStatement(
            """
            insert into user_sessions(user_id, refresh_token_hash, device_name, expires_at)
            values (?, ?, ?, ?)
            returning id
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, user.id)
            statement.setString(2, refreshTokenHash)
            statement.setString(3, deviceName?.take(120))
            statement.setObject(4, refreshExpiresAt)
            statement.executeQuery().use { result ->
                result.next()
                result.getObject("id", UUID::class.java)
            }
        }

        val (accessToken, accessExpiresIn) = Security.issueAccessToken(user.id, sessionId, auth)
        return AuthTokenResponse(
            user = user.toDto(),
            accessToken = accessToken,
            accessTokenExpiresInSeconds = accessExpiresIn,
            refreshToken = refreshToken,
            refreshTokenExpiresInSeconds = auth.refreshTokenDays * 24 * 60 * 60
        )
    }

    private fun findActiveSessionByRefreshHash(
        connection: Connection,
        refreshTokenHash: String,
        now: OffsetDateTime
    ): SessionRecord {
        return connection.prepareStatement(
            """
            select id, user_id, expires_at, revoked_at
            from user_sessions
            where refresh_token_hash = ?
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, refreshTokenHash)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.Unauthorized, "AUTH_INVALID_REFRESH_TOKEN", "登录状态已失效，请重新登录")
                }

                val revokedAt = result.getObject("revoked_at", OffsetDateTime::class.java)
                val expiresAt = result.getObject("expires_at", OffsetDateTime::class.java)
                if (revokedAt != null || expiresAt.isBefore(now)) {
                    throw ApiException(HttpStatusCode.Unauthorized, "AUTH_INVALID_REFRESH_TOKEN", "登录状态已失效，请重新登录")
                }

                SessionRecord(
                    id = result.getObject("id", UUID::class.java),
                    userId = result.getObject("user_id", UUID::class.java)
                )
            }
        }
    }

    private fun ensureSessionStillActive(connection: Connection, sessionId: UUID, userId: UUID) {
        connection.prepareStatement(
            """
            select 1
            from user_sessions
            where id = ? and user_id = ? and revoked_at is null and expires_at > now()
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, sessionId)
            statement.setObject(2, userId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.Unauthorized, "AUTH_INVALID_TOKEN", "登录状态已失效，请重新登录")
                }
            }
        }
    }

    private fun findUserById(connection: Connection, userId: UUID): UserRecord {
        return connection.prepareStatement(
            """
            select u.id, u.phone, p.nickname
            from users u
            left join user_profiles p on p.user_id = u.id
            where u.id = ? and u.status = 'active'
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.Unauthorized, "AUTH_INVALID_TOKEN", "用户不存在或已被禁用")
                }
                UserRecord(
                    id = result.getObject("id", UUID::class.java),
                    phone = result.getString("phone"),
                    nickname = result.getString("nickname")
                )
            }
        }
    }
}

private data class VerificationCodeRow(
    val id: UUID,
    val codeHash: String,
    val expiresAt: OffsetDateTime
)

private data class SessionRecord(
    val id: UUID,
    val userId: UUID
)

private data class UserRecord(
    val id: UUID,
    val phone: String?,
    val nickname: String?
) {
    fun toDto(): AuthUserDto {
        return AuthUserDto(
            id = id.toString(),
            phone = phone,
            nickname = nickname
        )
    }
}
