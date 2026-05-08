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

    fun sendSmsCode(rawPhone: String, rawDeviceId: String?, ipAddress: String): SendSmsResponse {
        val phone = normalizePhone(rawPhone)
        val deviceId = normalizeDeviceId(rawDeviceId)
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
                    insert into phone_verification_codes(phone, code_hash, purpose, expires_at, device_id, ip_address)
                    values (?, ?, ?, ?, ?, ?)
                    """.trimIndent()
                ).use { statement ->
                    statement.setString(1, phone)
                    statement.setString(2, codeHash)
                    statement.setString(3, purpose)
                    statement.setObject(4, expiresAt)
                    statement.setString(5, deviceId)
                    statement.setString(6, ipAddress.take(64))
                    statement.executeUpdate()
                }
            }
        }

        logger.info(
            "SMS verification code issued purpose={} phoneHash={} deviceIdPresent={} ipAddressPresent={}",
            purpose,
            Security.hashValue(phone).take(12),
            deviceId != null,
            ipAddress.isNotBlank()
        )
        return SendSmsResponse(
            phone = phone,
            expiresInSeconds = auth.smsCodeMinutes * 60,
            cooldownSeconds = auth.smsCooldownSeconds,
            devCode = code
        )
    }

    fun loginWithPhone(rawPhone: String, code: String, deviceName: String?, rawDeviceId: String?): AuthTokenResponse {
        val phone = normalizePhone(rawPhone)
        val deviceId = normalizeDeviceId(rawDeviceId)
        requireCode(code)

        return withConnection(database) { connection ->
            connection.inTransaction {
                val codeId = consumeSmsCode(connection, phone, "login", code)
                val user = createOrGetUserByPhone(connection, phone)
                attachVerificationCodeUser(connection, codeId, user.id)
                createTokenResponse(connection, user, deviceName, deviceId)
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
        deviceName: String?,
        rawDeviceId: String?
    ): AuthTokenResponse {
        val platform = normalizeProvider(rawPlatform)
        val deviceId = normalizeDeviceId(rawDeviceId)
        val openId = providerOpenId.trim()
        if (openId.isBlank()) {
            validationError("Third-party account id is required.", ErrorCodes.OAUTH_OPEN_ID_REQUIRED)
        }
        val phone = normalizePhone(rawPhone)
        requireCode(code)

        return withConnection(database) { connection ->
            connection.inTransaction {
                val codeId = consumeSmsCode(connection, phone, "login", code)
                val user = createOrGetUserByPhone(connection, phone)
                attachVerificationCodeUser(connection, codeId, user.id)
                bindOAuthAccount(connection, user.id, platform, openId)
                createTokenResponse(connection, user, deviceName, deviceId)
            }
        }
    }

    fun refresh(refreshToken: String, rawDeviceId: String?): RefreshTokenResponse {
        if (refreshToken.isBlank()) {
            unauthorized("Refresh token is required.", ErrorCodes.AUTH_INVALID_REFRESH_TOKEN)
        }
        val deviceId = normalizeDeviceId(rawDeviceId)
        val refreshTokenHash = Security.hashValue(refreshToken)
        val now = OffsetDateTime.now(ZoneOffset.UTC)

        return withConnection(database) { connection ->
            connection.inTransaction {
                val tokenRecord = findTokenHistoryByHash(connection, refreshTokenHash)

                if (tokenRecord != null && tokenRecord.status != REFRESH_STATUS_ACTIVE) {
                    markRefreshTokenReused(connection, refreshTokenHash)
                    revokeAllSessions(connection, tokenRecord.userId, markReuseDetected = true)
                    throw ApiException(
                        HttpStatusCode.Unauthorized,
                        ErrorCodes.AUTH_INVALID_REFRESH_TOKEN,
                        "Login state has expired. Please sign in again."
                    )
                }

                val session = when {
                    tokenRecord != null -> findSessionByIdForUpdate(connection, tokenRecord.sessionId)
                    else -> findLegacySessionByRefreshHash(connection, refreshTokenHash)
                }

                if (session == null || session.revokedAt != null || session.expiresAt.isBefore(now)) {
                    if (tokenRecord != null) {
                        revokeTokenHistory(connection, refreshTokenHash)
                    }
                    throw ApiException(
                        HttpStatusCode.Unauthorized,
                        ErrorCodes.AUTH_INVALID_REFRESH_TOKEN,
                        "Login state has expired. Please sign in again."
                    )
                }

                val newRefreshToken = Security.generateRefreshToken()
                val newRefreshTokenHash = Security.hashValue(newRefreshToken)
                val refreshExpiresAt = now.plusDays(auth.refreshTokenDays)

                rotateRefreshToken(
                    connection = connection,
                    oldTokenHash = refreshTokenHash,
                    newTokenHash = newRefreshTokenHash,
                    session = session,
                    refreshExpiresAt = refreshExpiresAt,
                    deviceId = deviceId
                )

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
            connection.inTransaction {
                val tokenRecord = findTokenHistoryByHash(connection, refreshTokenHash)
                val rows = connection.prepareStatement(
                    """
                    update user_sessions
                    set revoked_at = now(), updated_at = now()
                    where refresh_token_hash = ? and revoked_at is null
                    """.trimIndent()
                ).use { statement ->
                    statement.setString(1, refreshTokenHash)
                    statement.executeUpdate()
                }

                if (tokenRecord != null) {
                    revokeTokenHistory(connection, refreshTokenHash)
                }
                rows
            }
        }
        return LogoutResponse(revoked = updatedRows > 0)
    }

    fun getCurrentUser(accessToken: String): CurrentUserResponse {
        val claims = requireClaims(accessToken)
        val user = withConnection(database) { connection ->
            ensureSessionStillActive(connection, claims.sessionId, claims.userId)
            findUserById(connection, claims.userId)
        }
        return CurrentUserResponse(user = user.toDto())
    }

    fun getPublicUserProfile(accessToken: String, rawUserId: String): PublicUserProfileResponse {
        requireClaims(accessToken)
        val targetUserId = try {
            UUID.fromString(rawUserId.trim())
        } catch (_: IllegalArgumentException) {
            validationError("User id is invalid.", ErrorCodes.USER_ID_INVALID)
        }

        return withConnection(database) { connection ->
            PublicUserProfileResponse(user = readPublicUserProfile(connection, targetUserId))
        }
    }

    fun updateCurrentUserProfile(accessToken: String, request: UpdateProfileRequest): PublicUserProfileResponse {
        val claims = requireClaims(accessToken)
        return withConnection(database) { connection ->
            connection.inTransaction {
                val currentAvatar = connection.prepareStatement(
                    "select avatar_url from user_profiles where user_id = ? limit 1"
                ).use { statement ->
                    statement.setObject(1, claims.userId)
                    statement.executeQuery().use { result ->
                        if (result.next()) result.getString("avatar_url") else null
                    }
                }

                val nickname = normalizeOptionalProfileText(request.nickname, maxLength = 40)
                val avatarUrl = normalizeOptionalProfileText(request.avatarUrl, maxLength = 1000)
                val bio = normalizeOptionalProfileText(request.bio, maxLength = 240)

                connection.prepareStatement(
                    """
                    insert into user_profiles(user_id, nickname, avatar_url, bio)
                    values (?, ?, ?, ?)
                    on conflict(user_id) do update set
                        nickname = coalesce(excluded.nickname, user_profiles.nickname),
                        avatar_url = coalesce(excluded.avatar_url, user_profiles.avatar_url),
                        bio = coalesce(excluded.bio, user_profiles.bio),
                        updated_at = now()
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, claims.userId)
                    statement.setString(2, nickname)
                    statement.setString(3, avatarUrl)
                    statement.setString(4, bio)
                    statement.executeUpdate()
                }

                if (!currentAvatar.isNullOrBlank() && avatarUrl != null && currentAvatar != avatarUrl) {
                    queueMediaCleanupObject(
                        connection = connection,
                        userId = claims.userId,
                        objectUrl = currentAvatar,
                        objectKind = "avatar",
                        sourceTable = "user_profiles",
                        sourceId = claims.userId
                    )
                }

                PublicUserProfileResponse(user = readPublicUserProfile(connection, claims.userId))
            }
        }
    }

    fun deleteCurrentUser(accessToken: String): DeleteAccountResponse {
        val claims = requireClaims(accessToken)
        return withConnection(database) { connection ->
            connection.inTransaction {
                val queuedObjects = queueUserCleanupObjects(connection, claims.userId)
                markUserContentDeleted(connection, claims.userId)
                anonymizeUserProfile(connection, claims.userId)
                anonymizeOAuthAccounts(connection, claims.userId)
                val revokedSessions = revokeAllSessions(connection, claims.userId)

                connection.prepareStatement(
                    """
                    update users
                    set phone = null,
                        status = 'deleted',
                        deletion_status = 'deleted',
                        deleted_at = coalesce(deleted_at, now()),
                        deleted_reason = 'user_requested',
                        updated_at = now()
                    where id = ?
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, claims.userId)
                    statement.executeUpdate()
                }

                DeleteAccountResponse(
                    deleted = true,
                    revokedSessions = revokedSessions,
                    queuedCleanupObjects = queuedObjects
                )
            }
        }
    }

    fun requireUserId(accessToken: String): UUID {
        return requireClaims(accessToken).userId
    }

    fun listSessions(accessToken: String): SessionsResponse {
        val claims = requireClaims(accessToken)
        val sessions = withConnection(database) { connection ->
            connection.prepareStatement(
                """
                select id, device_name, device_id, created_at, last_refreshed_at, expires_at, revoked_at
                from user_sessions
                where user_id = ?
                order by created_at desc
                """.trimIndent()
            ).use { statement ->
                statement.setObject(1, claims.userId)
                statement.executeQuery().use { result ->
                    val items = mutableListOf<SessionDto>()
                    while (result.next()) {
                        val id = result.getObject("id", UUID::class.java)
                        items += SessionDto(
                            id = id.toString(),
                            deviceName = result.getString("device_name"),
                            deviceId = result.getString("device_id"),
                            createdAt = result.getObject("created_at", OffsetDateTime::class.java).toString(),
                            lastRefreshedAt = result.getObject("last_refreshed_at", OffsetDateTime::class.java)?.toString(),
                            expiresAt = result.getObject("expires_at", OffsetDateTime::class.java).toString(),
                            revokedAt = result.getObject("revoked_at", OffsetDateTime::class.java)?.toString(),
                            current = id == claims.sessionId
                        )
                    }
                    items
                }
            }
        }
        return SessionsResponse(sessions)
    }

    fun revokeSession(accessToken: String, rawSessionId: String): DeleteSessionResponse {
        val claims = requireClaims(accessToken)
        val sessionId = try {
            UUID.fromString(rawSessionId)
        } catch (_: IllegalArgumentException) {
            validationError("Session id is invalid.", ErrorCodes.SESSION_ID_INVALID)
        }

        val updatedRows = withConnection(database) { connection ->
            connection.inTransaction {
                val rows = connection.prepareStatement(
                    """
                    update user_sessions
                    set revoked_at = coalesce(revoked_at, now()), updated_at = now()
                    where id = ? and user_id = ? and revoked_at is null
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, sessionId)
                    statement.setObject(2, claims.userId)
                    statement.executeUpdate()
                }

                connection.prepareStatement(
                    """
                    update refresh_token_history
                    set status = 'revoked', revoked_at = coalesce(revoked_at, now())
                    where session_id = ? and status = 'active'
                    """.trimIndent()
                ).use { statement ->
                    statement.setObject(1, sessionId)
                    statement.executeUpdate()
                }
                rows
            }
        }
        return DeleteSessionResponse(revoked = updatedRows > 0)
    }

    private fun requireClaims(accessToken: String): AccessTokenClaims {
        val claims = Security.verifyAccessToken(accessToken, auth)
        withConnection(database) { connection ->
            ensureSessionStillActive(connection, claims.sessionId, claims.userId)
        }
        return claims
    }

    private fun normalizePhone(rawPhone: String): String {
        val phone = rawPhone.trim()
        if (!phonePattern.matches(phone)) {
            validationError("Phone number format is invalid.", ErrorCodes.PHONE_INVALID)
        }
        return phone
    }

    private fun normalizeProvider(rawProvider: String): String {
        val provider = rawProvider.trim().lowercase()
        if (provider !in allowedProviders) {
            validationError("OAuth platform must be wechat or qq.", ErrorCodes.OAUTH_PLATFORM_INVALID)
        }
        return provider
    }

    private fun normalizeDeviceId(rawDeviceId: String?): String? {
        return rawDeviceId
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.take(128)
    }

    private fun requireCode(code: String) {
        if (!Regex("^\\d{6}$").matches(code.trim())) {
            validationError("Verification code must be 6 digits.", ErrorCodes.CODE_REQUIRED)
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
                            ErrorCodes.SMS_TOO_FREQUENT,
                            "Verification code was requested too frequently. Please try again later."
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
    ): UUID {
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
        } ?: throw ApiException(HttpStatusCode.BadRequest, ErrorCodes.CODE_INVALID, "Verification code is invalid or expired.")

        if (latestCode.expiresAt.isBefore(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw ApiException(HttpStatusCode.BadRequest, ErrorCodes.CODE_EXPIRED, "Verification code has expired.")
        }

        val expectedHash = Security.hashSmsCode(phone, purpose, code.trim(), auth.jwtSecret)
        if (latestCode.codeHash != expectedHash) {
            throw ApiException(HttpStatusCode.BadRequest, ErrorCodes.CODE_INVALID, "Verification code is invalid.")
        }

        connection.prepareStatement(
            "update phone_verification_codes set consumed_at = now() where id = ?"
        ).use { statement ->
            statement.setObject(1, latestCode.id)
            statement.executeUpdate()
        }
        return latestCode.id
    }

    private fun attachVerificationCodeUser(connection: Connection, codeId: UUID, userId: UUID) {
        connection.prepareStatement(
            "update phone_verification_codes set user_id = ? where id = ?"
        ).use { statement ->
            statement.setObject(1, userId)
            statement.setObject(2, codeId)
            statement.executeUpdate()
        }
    }

    private fun createOrGetUserByPhone(connection: Connection, phone: String): UserRecord {
        val phoneHash = Security.hashValue(phone)
        val insertedUserId = connection.prepareStatement(
            """
            insert into users(phone, phone_hash, status, deletion_status)
            values (?, ?, 'active', 'active')
            on conflict do nothing
            returning id
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, phone)
            statement.setString(2, phoneHash)
            statement.executeQuery().use { result ->
                if (result.next()) result.getObject("id", UUID::class.java) else null
            }
        }

        val userId = insertedUserId ?: connection.prepareStatement(
            """
            select id
            from users
            where phone_hash = ?
              and status = 'active'
              and deletion_status = 'active'
              and deleted_at is null
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, phoneHash)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(
                        HttpStatusCode.Conflict,
                        ErrorCodes.USER_DELETED,
                        "This phone number is not available right now."
                    )
                }
                result.getObject("id", UUID::class.java)
            }
        }

        connection.prepareStatement(
            """
            update users
            set phone = ?, phone_hash = ?, updated_at = now()
            where id = ? and deletion_status = 'active'
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, phone)
            statement.setString(2, phoneHash)
            statement.setObject(3, userId)
            statement.executeUpdate()
        }

        val nickname = "liujimap-${phone.takeLast(4)}"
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
        deviceName: String?,
        deviceId: String?
    ): AuthTokenResponse {
        val refreshToken = Security.generateRefreshToken()
        val refreshTokenHash = Security.hashValue(refreshToken)
        val refreshExpiresAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(auth.refreshTokenDays)

        val sessionId = connection.prepareStatement(
            """
            insert into user_sessions(user_id, refresh_token_hash, device_name, device_id, expires_at)
            values (?, ?, ?, ?, ?)
            returning id
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, user.id)
            statement.setString(2, refreshTokenHash)
            statement.setString(3, deviceName?.take(120))
            statement.setString(4, deviceId)
            statement.setObject(5, refreshExpiresAt)
            statement.executeQuery().use { result ->
                result.next()
                result.getObject("id", UUID::class.java)
            }
        }

        insertRefreshTokenHistory(connection, refreshTokenHash, sessionId, user.id, REFRESH_STATUS_ACTIVE)

        val (accessToken, accessExpiresIn) = Security.issueAccessToken(user.id, sessionId, auth)
        return AuthTokenResponse(
            user = user.toDto(),
            accessToken = accessToken,
            accessTokenExpiresInSeconds = accessExpiresIn,
            refreshToken = refreshToken,
            refreshTokenExpiresInSeconds = auth.refreshTokenDays * 24 * 60 * 60
        )
    }

    private fun rotateRefreshToken(
        connection: Connection,
        oldTokenHash: String,
        newTokenHash: String,
        session: SessionRecord,
        refreshExpiresAt: OffsetDateTime,
        deviceId: String?
    ) {
        connection.prepareStatement(
            """
            update user_sessions
            set refresh_token_hash = ?,
                expires_at = ?,
                last_refreshed_at = now(),
                device_id = coalesce(?, device_id),
                updated_at = now()
            where id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, newTokenHash)
            statement.setObject(2, refreshExpiresAt)
            statement.setString(3, deviceId)
            statement.setObject(4, session.id)
            statement.executeUpdate()
        }

        connection.prepareStatement(
            """
            update refresh_token_history
            set status = 'rotated', rotated_at = now()
            where token_hash = ? and status = 'active'
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, oldTokenHash)
            statement.executeUpdate()
        }

        insertRefreshTokenHistory(connection, newTokenHash, session.id, session.userId, REFRESH_STATUS_ACTIVE)
    }

    private fun insertRefreshTokenHistory(
        connection: Connection,
        tokenHash: String,
        sessionId: UUID,
        userId: UUID,
        status: String
    ) {
        connection.prepareStatement(
            """
            insert into refresh_token_history(token_hash, session_id, user_id, status)
            values (?, ?, ?, ?)
            on conflict(token_hash) do nothing
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, tokenHash)
            statement.setObject(2, sessionId)
            statement.setObject(3, userId)
            statement.setString(4, status)
            statement.executeUpdate()
        }
    }

    private fun findTokenHistoryByHash(connection: Connection, refreshTokenHash: String): RefreshTokenRecord? {
        return connection.prepareStatement(
            """
            select token_hash, session_id, user_id, status
            from refresh_token_history
            where token_hash = ?
            limit 1
            for update
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, refreshTokenHash)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    RefreshTokenRecord(
                        tokenHash = result.getString("token_hash"),
                        sessionId = result.getObject("session_id", UUID::class.java),
                        userId = result.getObject("user_id", UUID::class.java),
                        status = result.getString("status")
                    )
                }
            }
        }
    }

    private fun findLegacySessionByRefreshHash(connection: Connection, refreshTokenHash: String): SessionRecord? {
        val session = connection.prepareStatement(
            """
            select id, user_id, expires_at, revoked_at
            from user_sessions
            where refresh_token_hash = ?
            limit 1
            for update
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, refreshTokenHash)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    SessionRecord(
                        id = result.getObject("id", UUID::class.java),
                        userId = result.getObject("user_id", UUID::class.java),
                        expiresAt = result.getObject("expires_at", OffsetDateTime::class.java),
                        revokedAt = result.getObject("revoked_at", OffsetDateTime::class.java)
                    )
                }
            }
        }

        if (session != null) {
            insertRefreshTokenHistory(connection, refreshTokenHash, session.id, session.userId, REFRESH_STATUS_ACTIVE)
        }
        return session
    }

    private fun findSessionByIdForUpdate(connection: Connection, sessionId: UUID): SessionRecord? {
        return connection.prepareStatement(
            """
            select id, user_id, expires_at, revoked_at
            from user_sessions
            where id = ?
            limit 1
            for update
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, sessionId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    null
                } else {
                    SessionRecord(
                        id = result.getObject("id", UUID::class.java),
                        userId = result.getObject("user_id", UUID::class.java),
                        expiresAt = result.getObject("expires_at", OffsetDateTime::class.java),
                        revokedAt = result.getObject("revoked_at", OffsetDateTime::class.java)
                    )
                }
            }
        }
    }

    private fun revokeTokenHistory(connection: Connection, tokenHash: String) {
        connection.prepareStatement(
            """
            update refresh_token_history
            set status = 'revoked', revoked_at = coalesce(revoked_at, now())
            where token_hash = ? and status = 'active'
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, tokenHash)
            statement.executeUpdate()
        }
    }

    private fun markRefreshTokenReused(connection: Connection, tokenHash: String) {
        connection.prepareStatement(
            """
            update refresh_token_history
            set reused_at = coalesce(reused_at, now())
            where token_hash = ?
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, tokenHash)
            statement.executeUpdate()
        }
    }

    private fun revokeAllSessions(
        connection: Connection,
        userId: UUID,
        markReuseDetected: Boolean = false
    ): Int {
        val revokedSessions = connection.prepareStatement(
            """
            update user_sessions
            set revoked_at = coalesce(revoked_at, now()),
                reuse_detected_at = case
                    when ? then coalesce(reuse_detected_at, now())
                    else reuse_detected_at
                end,
                updated_at = now()
            where user_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setBoolean(1, markReuseDetected)
            statement.setObject(2, userId)
            statement.executeUpdate()
        }

        connection.prepareStatement(
            """
            update refresh_token_history
            set status = 'revoked', revoked_at = coalesce(revoked_at, now())
            where user_id = ? and status = 'active'
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeUpdate()
        }

        return revokedSessions
    }

    private fun ensureSessionStillActive(connection: Connection, sessionId: UUID, userId: UUID) {
        connection.prepareStatement(
            """
            select 1
            from user_sessions s
            join users u on u.id = s.user_id
            where s.id = ?
              and s.user_id = ?
              and s.revoked_at is null
              and s.expires_at > now()
              and u.status = 'active'
              and u.deletion_status = 'active'
              and u.deleted_at is null
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, sessionId)
            statement.setObject(2, userId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.Unauthorized, ErrorCodes.AUTH_INVALID_TOKEN, "Login state has expired.")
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
            where u.id = ?
              and u.status = 'active'
              and u.deletion_status = 'active'
              and u.deleted_at is null
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.Unauthorized, ErrorCodes.AUTH_INVALID_TOKEN, "User does not exist or is disabled.")
                }
                UserRecord(
                    id = result.getObject("id", UUID::class.java),
                    phone = result.getString("phone"),
                    nickname = result.getString("nickname")
                )
            }
        }
    }

    private fun readPublicUserProfile(connection: Connection, targetUserId: UUID): PublicUserProfileDto {
        return connection.prepareStatement(
            """
            select u.id,
                   p.nickname,
                   p.avatar_url,
                   p.bio,
                   (select count(*) from posts po
                    where po.author_id = u.id
                      and po.deleted_at is null
                      and po.visibility = 'public'
                      and po.review_status = 'approved') as post_count,
                   (select count(*) from comments c
                    where c.author_id = u.id
                      and c.deleted_at is null
                      and c.review_status = 'approved') as comment_count
            from users u
            left join user_profiles p on p.user_id = u.id
            where u.id = ?
              and u.status = 'active'
              and u.deletion_status = 'active'
              and u.deleted_at is null
            limit 1
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, targetUserId)
            statement.executeQuery().use { result ->
                if (!result.next()) {
                    throw ApiException(HttpStatusCode.NotFound, ErrorCodes.USER_NOT_FOUND, "User does not exist.")
                }
                PublicUserProfileDto(
                    id = result.getObject("id", UUID::class.java).toString(),
                    nickname = result.getString("nickname"),
                    avatarUrl = result.getString("avatar_url"),
                    bio = result.getString("bio"),
                    postCount = result.getLong("post_count"),
                    commentCount = result.getLong("comment_count")
                )
            }
        }
    }

    private fun normalizeOptionalProfileText(value: String?, maxLength: Int): String? {
        val text = value?.trim() ?: return null
        if (text.length > maxLength) {
            validationError("Profile field is too long.", ErrorCodes.CONTENT_TOO_LONG)
        }
        return text
    }

    private fun queueMediaCleanupObject(
        connection: Connection,
        userId: UUID,
        objectUrl: String,
        objectKind: String,
        sourceTable: String,
        sourceId: UUID
    ) {
        connection.prepareStatement(
            """
            insert into media_cleanup_tasks(user_id, object_url, object_kind, source_table, source_id)
            values (?, ?, ?, ?, ?)
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.setString(2, objectUrl)
            statement.setString(3, objectKind)
            statement.setString(4, sourceTable)
            statement.setObject(5, sourceId)
            statement.executeUpdate()
        }
    }

    private fun queueUserCleanupObjects(connection: Connection, userId: UUID): Int {
        val profileObjects = connection.prepareStatement(
            """
            insert into user_data_cleanup_tasks(user_id, object_url, object_kind)
            select user_id, avatar_url, 'avatar'
            from user_profiles
            where user_id = ? and avatar_url is not null and avatar_url <> ''
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeUpdate()
        }

        val postImageObjects = connection.prepareStatement(
            """
            insert into user_data_cleanup_tasks(user_id, object_url, object_kind)
            select p.author_id, pi.url, 'post_image'
            from posts p
            join post_images pi on pi.post_id = p.id
            where p.author_id = ? and pi.url is not null and pi.url <> ''
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeUpdate()
        }

        return profileObjects + postImageObjects
    }

    private fun markUserContentDeleted(connection: Connection, userId: UUID) {
        connection.prepareStatement(
            """
            update post_images
            set deleted_at = coalesce(deleted_at, now())
            where post_id in (select id from posts where author_id = ?)
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeUpdate()
        }

        connection.prepareStatement(
            """
            update posts
            set deleted_at = coalesce(deleted_at, now()), updated_at = now()
            where author_id = ? and deleted_at is null
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeUpdate()
        }

        connection.prepareStatement(
            """
            update comments
            set deleted_at = coalesce(deleted_at, now()), updated_at = now()
            where author_id = ? and deleted_at is null
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeUpdate()
        }

        connection.prepareStatement(
            "delete from likes where user_id = ?"
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeUpdate()
        }
    }

    private fun anonymizeUserProfile(connection: Connection, userId: UUID) {
        connection.prepareStatement(
            """
            update user_profiles
            set nickname = 'deleted-user',
                avatar_url = null,
                bio = null,
                deleted_at = coalesce(deleted_at, now()),
                updated_at = now()
            where user_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeUpdate()
        }
    }

    private fun anonymizeOAuthAccounts(connection: Connection, userId: UUID) {
        connection.prepareStatement(
            """
            update oauth_accounts
            set provider_open_id = provider || ':deleted:' || id::text,
                union_id = null,
                deleted_at = coalesce(deleted_at, now())
            where user_id = ?
            """.trimIndent()
        ).use { statement ->
            statement.setObject(1, userId)
            statement.executeUpdate()
        }
    }

    private companion object {
        const val REFRESH_STATUS_ACTIVE = "active"
    }
}

private data class VerificationCodeRow(
    val id: UUID,
    val codeHash: String,
    val expiresAt: OffsetDateTime
)

private data class RefreshTokenRecord(
    val tokenHash: String,
    val sessionId: UUID,
    val userId: UUID,
    val status: String
)

private data class SessionRecord(
    val id: UUID,
    val userId: UUID,
    val expiresAt: OffsetDateTime,
    val revokedAt: OffsetDateTime?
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
