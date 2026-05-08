package com.mapphotoapp.backend

data class AppConfig(
    val port: Int,
    val database: DatabaseConfig,
    val auth: AuthConfig,
    val objectStorage: ObjectStorageConfig,
    val contentReview: ContentReviewConfig,
    val admin: AdminConfig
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
                ),
                objectStorage = ObjectStorageConfig(
                    endpoint = env("MINIO_ENDPOINT", "http://localhost:9000"),
                    publicBaseUrl = env("MINIO_PUBLIC_BASE_URL", "http://localhost:9000"),
                    accessKey = env("MINIO_ACCESS_KEY", env("MINIO_ROOT_USER", "liujimap")),
                    secretKey = env("MINIO_SECRET_KEY", env("MINIO_ROOT_PASSWORD", "liujimap_minio_password")),
                    bucket = env("MINIO_BUCKET", "liujimap-dev")
                ),
                contentReview = ContentReviewConfig(
                    mode = env("CONTENT_REVIEW_MODE", "post_publish")
                ),
                admin = AdminConfig(
                    secret = env("ADMIN_API_SECRET", "local-dev-admin-secret")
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

data class ObjectStorageConfig(
    val endpoint: String,
    val publicBaseUrl: String,
    val accessKey: String,
    val secretKey: String,
    val bucket: String
)

data class ContentReviewConfig(
    val mode: String
) {
    val publishImmediately: Boolean
        get() = mode.trim().lowercase() != "pre_review"
}

data class AdminConfig(
    val secret: String
)

private fun env(name: String, default: String): String {
    return System.getenv(name)?.takeIf { it.isNotBlank() } ?: default
}
