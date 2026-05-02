package com.mapphotoapp.backend

data class AppConfig(
    val port: Int,
    val database: DatabaseConfig,
    val auth: AuthConfig
) {
    companion object {
        fun fromEnv(): AppConfig {
            return AppConfig(
                port = env("PORT", "8080").toInt(),
                database = DatabaseConfig(
                    url = env("DB_URL", "jdbc:postgresql://localhost:5432/liujimap"),
                    user = env("DB_USER", "liujimap"),
                    password = env("DB_PASSWORD", "liujimap_dev_password")
                ),
                auth = AuthConfig(
                    jwtSecret = env("JWT_SECRET", "local-dev-change-me-liujimap-auth-secret"),
                    smsCodeMinutes = env("SMS_CODE_MINUTES", "5").toLong(),
                    smsCooldownSeconds = env("SMS_COOLDOWN_SECONDS", "60").toLong(),
                    accessTokenMinutes = env("ACCESS_TOKEN_MINUTES", "120").toLong(),
                    refreshTokenDays = env("REFRESH_TOKEN_DAYS", "7").toLong()
                )
            )
        }
    }
}

data class DatabaseConfig(
    val url: String,
    val user: String,
    val password: String
)

data class AuthConfig(
    val jwtSecret: String,
    val smsCodeMinutes: Long,
    val smsCooldownSeconds: Long,
    val accessTokenMinutes: Long,
    val refreshTokenDays: Long
)

private fun env(name: String, default: String): String {
    return System.getenv(name)?.takeIf { it.isNotBlank() } ?: default
}
