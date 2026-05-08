package com.mapphotoapp.backend

import kotlinx.serialization.Serializable

@Serializable
data class SendSmsRequest(
    val phone: String,
    val deviceId: String? = null
)

@Serializable
data class SendSmsResponse(
    val phone: String,
    val expiresInSeconds: Long,
    val cooldownSeconds: Long,
    val devCode: String
)

@Serializable
data class PhoneLoginRequest(
    val phone: String,
    val code: String,
    val deviceName: String? = null,
    val deviceId: String? = null
)

@Serializable
data class RefreshTokenRequest(
    val refreshToken: String,
    val deviceId: String? = null
)

@Serializable
data class LogoutRequest(
    val refreshToken: String
)

@Serializable
data class OAuthMockRequest(
    val platform: String
)

@Serializable
data class OAuthBindPhoneRequest(
    val platform: String,
    val providerOpenId: String,
    val phone: String,
    val code: String,
    val deviceName: String? = null,
    val deviceId: String? = null
)

@Serializable
data class AuthUserDto(
    val id: String,
    val phone: String? = null,
    val nickname: String? = null
)

@Serializable
data class AuthTokenResponse(
    val user: AuthUserDto,
    val accessToken: String,
    val accessTokenExpiresInSeconds: Long,
    val refreshToken: String,
    val refreshTokenExpiresInSeconds: Long
)

@Serializable
data class RefreshTokenResponse(
    val accessToken: String,
    val accessTokenExpiresInSeconds: Long,
    val refreshToken: String,
    val refreshTokenExpiresInSeconds: Long
)

@Serializable
data class LogoutResponse(
    val revoked: Boolean
)

@Serializable
data class OAuthMockResponse(
    val platform: String,
    val providerOpenId: String,
    val mockAuthorizationCode: String,
    val requiresPhoneBinding: Boolean = true
)

@Serializable
data class CurrentUserResponse(
    val user: AuthUserDto
)

@Serializable
data class PublicUserProfileDto(
    val id: String,
    val nickname: String? = null,
    val avatarUrl: String? = null,
    val bio: String? = null,
    val postCount: Long,
    val commentCount: Long
)

@Serializable
data class PublicUserProfileResponse(
    val user: PublicUserProfileDto
)

@Serializable
data class UpdateProfileRequest(
    val nickname: String? = null,
    val avatarUrl: String? = null,
    val bio: String? = null
)

@Serializable
data class SessionDto(
    val id: String,
    val deviceName: String? = null,
    val deviceId: String? = null,
    val createdAt: String,
    val lastRefreshedAt: String? = null,
    val expiresAt: String,
    val revokedAt: String? = null,
    val current: Boolean
)

@Serializable
data class SessionsResponse(
    val sessions: List<SessionDto>
)

@Serializable
data class DeleteSessionResponse(
    val revoked: Boolean
)

@Serializable
data class DeleteAccountResponse(
    val deleted: Boolean,
    val revokedSessions: Int,
    val queuedCleanupObjects: Int
)
