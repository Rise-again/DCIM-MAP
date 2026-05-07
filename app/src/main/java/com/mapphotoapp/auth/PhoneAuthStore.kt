package com.mapphotoapp.auth

import android.content.Context
import com.mapphotoapp.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

data class PhoneAuthResult(
    val success: Boolean,
    val message: String
)

data class SocialAuthSession(
    val platform: String,
    val platformLabel: String,
    val providerOpenId: String
)

data class SocialAuthStartResult(
    val success: Boolean,
    val message: String,
    val session: SocialAuthSession? = null
)

class PhoneAuthStore(
    context: Context,
    private val sessionStore: UserSessionStore
) {
    private val appContext = context.applicationContext
    private val baseUrl = appContext.getString(R.string.backend_base_url).trimEnd('/')
    private val deviceIdStore = DeviceIdStore(appContext)

    suspend fun sendVerificationCode(phone: String): PhoneAuthResult {
        return callAsResult {
            val response = postJson(
                path = "/auth/sms/send",
                body = JSONObject()
                    .put("phone", phone)
                    .put("deviceId", deviceIdStore.getOrCreateDeviceId())
            )
            val devCode = response.data.getString("devCode")
            PhoneAuthResult(true, "验证码：$devCode（开发阶段后端返回）")
        }
    }

    suspend fun loginOrRegister(phone: String, code: String): PhoneAuthResult {
        return callAsResult {
            val response = postJson(
                path = "/auth/phone/login",
                body = JSONObject()
                    .put("phone", phone)
                    .put("code", code)
                    .put("deviceName", "android-local")
                    .put("deviceId", deviceIdStore.getOrCreateDeviceId())
            )
            saveAuthResponse(response.data, loginType = "phone", socialPlatform = null)
            PhoneAuthResult(true, "登录成功")
        }
    }

    suspend fun startSocialLogin(platformLabel: String): SocialAuthStartResult {
        return try {
            val platform = toBackendPlatform(platformLabel)
            val response = postJson(
                path = "/auth/oauth/mock",
                body = JSONObject().put("platform", platform)
            )
            val data = response.data
            SocialAuthStartResult(
                success = true,
                message = "${platformLabel}授权成功，请绑定手机号",
                session = SocialAuthSession(
                    platform = data.getString("platform"),
                    platformLabel = platformLabel,
                    providerOpenId = data.getString("providerOpenId")
                )
            )
        } catch (error: AuthApiException) {
            SocialAuthStartResult(false, error.userMessage())
        } catch (_: SocketTimeoutException) {
            SocialAuthStartResult(false, networkErrorMessage())
        } catch (_: Throwable) {
            SocialAuthStartResult(false, networkErrorMessage())
        }
    }

    suspend fun bindSocialPhone(
        session: SocialAuthSession,
        phone: String,
        code: String
    ): PhoneAuthResult {
        return callAsResult {
            val response = postJson(
                path = "/auth/oauth/bind-phone",
                body = JSONObject()
                    .put("platform", session.platform)
                    .put("providerOpenId", session.providerOpenId)
                    .put("phone", phone)
                    .put("code", code)
                    .put("deviceName", "android-${session.platform}")
                    .put("deviceId", deviceIdStore.getOrCreateDeviceId())
            )
            saveAuthResponse(response.data, loginType = "social", socialPlatform = session.platformLabel)
            PhoneAuthResult(true, "${session.platformLabel}账号已绑定手机号")
        }
    }

    suspend fun validateStoredSession(): Boolean {
        val refreshToken = sessionStore.getRefreshToken() ?: return false
        if (!sessionStore.isRefreshTokenFresh()) {
            sessionStore.clearSession()
            return false
        }

        if (!sessionStore.isAccessTokenFresh()) {
            return refreshWithToken(refreshToken)
        }

        val accessToken = sessionStore.getAccessToken() ?: return refreshWithToken(refreshToken)
        return try {
            getJson(path = "/users/me", accessToken = accessToken)
            true
        } catch (error: AuthApiException) {
            if (error.statusCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
                refreshWithToken(refreshToken)
            } else {
                true
            }
        } catch (_: Throwable) {
            true
        }
    }

    suspend fun logout() {
        val refreshToken = sessionStore.getRefreshToken()
        if (!refreshToken.isNullOrBlank()) {
            try {
                postJson(
                    path = "/auth/logout",
                    body = JSONObject().put("refreshToken", refreshToken)
                )
            } catch (_: Throwable) {
                // Local logout should still succeed if the development server is unavailable.
            }
        }
        sessionStore.clearSession()
    }

    suspend fun deleteAccount(): PhoneAuthResult {
        val accessToken = sessionStore.getAccessToken()
            ?: return PhoneAuthResult(false, "请先登录")
        return callAsResult {
            deleteJson(path = "/users/me", accessToken = accessToken)
            sessionStore.clearSession()
            PhoneAuthResult(true, "账号已注销")
        }
    }

    private suspend fun refreshWithToken(refreshToken: String): Boolean {
        return try {
            val response = postJson(
                path = "/auth/refresh",
                body = JSONObject()
                    .put("refreshToken", refreshToken)
                    .put("deviceId", deviceIdStore.getOrCreateDeviceId())
            )
            val data = response.data
            val now = System.currentTimeMillis()
            sessionStore.updateTokens(
                accessToken = data.getString("accessToken"),
                accessTokenExpiresAtMillis = now + data.getLong("accessTokenExpiresInSeconds") * 1000L,
                refreshToken = data.getString("refreshToken"),
                refreshTokenExpiresAtMillis = now + data.getLong("refreshTokenExpiresInSeconds") * 1000L
            )
            true
        } catch (_: Throwable) {
            sessionStore.clearSession()
            false
        }
    }

    private fun saveAuthResponse(data: JSONObject, loginType: String, socialPlatform: String?) {
        val user = data.getJSONObject("user")
        val now = System.currentTimeMillis()
        sessionStore.saveBackendSession(
            StoredAuthSession(
                userId = user.getString("id"),
                phone = user.optString("phone").takeIf { it.isNotBlank() },
                nickname = user.optString("nickname").takeIf { it.isNotBlank() },
                accessToken = data.getString("accessToken"),
                accessTokenExpiresAtMillis = now + data.getLong("accessTokenExpiresInSeconds") * 1000L,
                refreshToken = data.getString("refreshToken"),
                refreshTokenExpiresAtMillis = now + data.getLong("refreshTokenExpiresInSeconds") * 1000L,
                loginType = loginType,
                socialPlatform = socialPlatform
            )
        )
    }

    private suspend fun <T> callAsResult(block: suspend () -> T): T {
        return try {
            block()
        } catch (error: AuthApiException) {
            @Suppress("UNCHECKED_CAST")
            PhoneAuthResult(false, error.userMessage()) as T
        } catch (_: SocketTimeoutException) {
            @Suppress("UNCHECKED_CAST")
            PhoneAuthResult(false, networkErrorMessage()) as T
        } catch (_: Throwable) {
            @Suppress("UNCHECKED_CAST")
            PhoneAuthResult(false, networkErrorMessage()) as T
        }
    }

    private suspend fun postJson(
        path: String,
        body: JSONObject,
        accessToken: String? = null
    ): ApiEnvelope {
        return requestJson(method = "POST", path = path, body = body, accessToken = accessToken)
    }

    private suspend fun getJson(path: String, accessToken: String): ApiEnvelope {
        return requestJson(method = "GET", path = path, body = null, accessToken = accessToken)
    }

    private suspend fun deleteJson(path: String, accessToken: String): ApiEnvelope {
        return requestJson(method = "DELETE", path = path, body = null, accessToken = accessToken)
    }

    private suspend fun requestJson(
        method: String,
        path: String,
        body: JSONObject?,
        accessToken: String?
    ): ApiEnvelope = withContext(Dispatchers.IO) {
        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
            if (accessToken != null) {
                setRequestProperty("Authorization", "Bearer $accessToken")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (body != null) {
                connection.outputStream.use { output ->
                    output.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }

            val statusCode = connection.responseCode
            val responseText = readResponseText(connection, statusCode)
            val json = JSONObject(responseText)
            val code = json.optString("code", "UNKNOWN")
            val message = json.optString("message", "请求失败")
            val data = json.optJSONObject("data") ?: JSONObject()

            if (statusCode !in 200..299 || code != "OK") {
                throw AuthApiException(statusCode, code, message)
            }

            ApiEnvelope(code = code, message = message, data = data)
        } finally {
            connection.disconnect()
        }
    }

    private fun readResponseText(connection: HttpURLConnection, statusCode: Int): String {
        val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
            reader.readText()
        }
    }

    private fun toBackendPlatform(platformLabel: String): String {
        return when (platformLabel) {
            "微信", "wechat" -> "wechat"
            "QQ", "qq" -> "qq"
            else -> platformLabel.lowercase()
        }
    }

    private fun AuthApiException.userMessage(): String {
        return when (code) {
            "PHONE_INVALID" -> "请输入正确的手机号"
            "SMS_TOO_FREQUENT" -> "验证码发送太频繁，请稍后再试"
            "CODE_REQUIRED" -> "请输入6位验证码"
            "CODE_INVALID" -> "验证码不正确"
            "CODE_EXPIRED" -> "验证码已过期，请重新获取"
            "AUTH_INVALID_REFRESH_TOKEN", "AUTH_INVALID_TOKEN", "AUTH_TOKEN_EXPIRED" -> "登录状态已失效，请重新登录"
            "USER_DELETED" -> "账号已注销或不可用"
            "OAUTH_PLATFORM_INVALID" -> "暂不支持该第三方登录方式"
            else -> message.ifBlank { "请求失败，请稍后再试" }
        }
    }

    private fun networkErrorMessage(): String {
        val isLocalBackend = baseUrl.contains("localhost") ||
            baseUrl.contains("127.0.0.1") ||
            baseUrl.contains("10.0.2.2")
        return if (isLocalBackend) {
            "无法连接账号服务，请确认电脑后端已启动，并已执行 adb reverse tcp:8080 tcp:8080"
        } else {
            "无法连接云端账号服务，请检查手机网络，或确认云服务器后端正在运行"
        }
    }
}

private data class ApiEnvelope(
    val code: String,
    val message: String,
    val data: JSONObject
)

private class AuthApiException(
    val statusCode: Int,
    val code: String,
    override val message: String
) : RuntimeException(message)
