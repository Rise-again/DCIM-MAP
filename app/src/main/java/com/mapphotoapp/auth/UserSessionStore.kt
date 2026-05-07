package com.mapphotoapp.auth

import android.content.Context

data class StoredAuthSession(
    val userId: String,
    val phone: String?,
    val nickname: String?,
    val accessToken: String,
    val accessTokenExpiresAtMillis: Long,
    val refreshToken: String,
    val refreshTokenExpiresAtMillis: Long,
    val loginType: String,
    val socialPlatform: String? = null
)

class UserSessionStore(context: Context) {
    private val crypto = SessionCrypto()
    private val preferences = context.applicationContext.getSharedPreferences(
        "map_photo_user_session",
        Context.MODE_PRIVATE
    )

    init {
        clearLegacyPlaintextTokensIfNeeded()
    }

    fun isLoggedIn(): Boolean {
        return getRefreshToken() != null
    }

    fun getAccessToken(): String? {
        return getEncryptedString(KEY_ACCESS_TOKEN)
    }

    fun getRefreshToken(): String? {
        return getEncryptedString(KEY_REFRESH_TOKEN)
    }

    fun getUserId(): String? {
        return preferences.getString(KEY_USER_ID, null)
    }

    fun getPhone(): String? {
        return preferences.getString(KEY_PHONE, null)
    }

    fun getNickname(): String? {
        return preferences.getString(KEY_NICKNAME, null)
    }

    fun getAccessTokenExpiresAtMillis(): Long {
        return preferences.getLong(KEY_ACCESS_EXPIRES_AT, 0L)
    }

    fun getRefreshTokenExpiresAtMillis(): Long {
        return preferences.getLong(KEY_REFRESH_EXPIRES_AT, 0L)
    }

    fun isAccessTokenFresh(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return getAccessToken() != null && getAccessTokenExpiresAtMillis() > nowMillis + TOKEN_REFRESH_SKEW_MS
    }

    fun isRefreshTokenFresh(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return getRefreshToken() != null && getRefreshTokenExpiresAtMillis() > nowMillis
    }

    fun saveBackendSession(session: StoredAuthSession) {
        preferences.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putString(KEY_LOGIN_TYPE, session.loginType)
            .putString(KEY_SOCIAL_PLATFORM, session.socialPlatform)
            .putString(KEY_PHONE, session.phone)
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_NICKNAME, session.nickname)
            .putEncryptedString(KEY_ACCESS_TOKEN, session.accessToken)
            .putLong(KEY_ACCESS_EXPIRES_AT, session.accessTokenExpiresAtMillis)
            .putEncryptedString(KEY_REFRESH_TOKEN, session.refreshToken)
            .putLong(KEY_REFRESH_EXPIRES_AT, session.refreshTokenExpiresAtMillis)
            .apply()
    }

    fun updateTokens(
        accessToken: String,
        accessTokenExpiresAtMillis: Long,
        refreshToken: String,
        refreshTokenExpiresAtMillis: Long
    ) {
        preferences.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putEncryptedString(KEY_ACCESS_TOKEN, accessToken)
            .putLong(KEY_ACCESS_EXPIRES_AT, accessTokenExpiresAtMillis)
            .putEncryptedString(KEY_REFRESH_TOKEN, refreshToken)
            .putLong(KEY_REFRESH_EXPIRES_AT, refreshTokenExpiresAtMillis)
            .apply()
    }

    fun clearSession() {
        preferences.edit().clear().apply()
    }

    private fun clearLegacyPlaintextTokensIfNeeded() {
        val accessToken = preferences.getString(KEY_ACCESS_TOKEN, null)
        val refreshToken = preferences.getString(KEY_REFRESH_TOKEN, null)
        val hasInvalidAccessToken = accessToken != null && crypto.decrypt(accessToken) == null
        val hasInvalidRefreshToken = refreshToken != null && crypto.decrypt(refreshToken) == null

        if (hasInvalidAccessToken || hasInvalidRefreshToken) {
            clearSession()
        }
    }

    private fun getEncryptedString(key: String): String? {
        val encrypted = preferences.getString(key, null) ?: return null
        return crypto.decrypt(encrypted)
    }

    private fun android.content.SharedPreferences.Editor.putEncryptedString(
        key: String,
        value: String
    ): android.content.SharedPreferences.Editor {
        return putString(key, crypto.encrypt(value))
    }

    companion object {
        private const val KEY_LOGGED_IN = "logged_in"
        private const val KEY_LOGIN_TYPE = "login_type"
        private const val KEY_SOCIAL_PLATFORM = "social_platform"
        private const val KEY_PHONE = "phone"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_NICKNAME = "nickname"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_ACCESS_EXPIRES_AT = "access_expires_at"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_REFRESH_EXPIRES_AT = "refresh_expires_at"
        private const val TOKEN_REFRESH_SKEW_MS = 60_000L
    }
}
