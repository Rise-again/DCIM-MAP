package com.mapphotoapp.backend

import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.authRoutes(
    authService: AuthService,
    rateLimiter: InMemoryRateLimiter
) {
    route("/auth") {
        post("/sms/send") {
            val request = call.receive<SendSmsRequest>()
            val ipAddress = call.clientIpKey()
            rateLimiter.checkAuthDimensions(
                scope = "auth:sms",
                ipAddress = ipAddress,
                phone = request.phone,
                deviceId = request.deviceId,
                rule = InMemoryRateLimiter.SmsSend
            )
            val response = authService.sendSmsCode(
                rawPhone = request.phone,
                rawDeviceId = request.deviceId,
                ipAddress = ipAddress
            )
            call.respondApi(data = response.toJsonElement())
        }

        post("/phone/login") {
            val request = call.receive<PhoneLoginRequest>()
            rateLimiter.checkAuthDimensions(
                scope = "auth:phone-login",
                ipAddress = call.clientIpKey(),
                phone = request.phone,
                deviceId = request.deviceId,
                rule = InMemoryRateLimiter.PhoneLogin
            )
            val response = authService.loginWithPhone(
                rawPhone = request.phone,
                code = request.code,
                deviceName = request.deviceName,
                rawDeviceId = request.deviceId
            )
            call.audit(
                event = "auth.phone_login",
                userId = runCatching { authService.requireUserId(response.accessToken) }.getOrNull(),
                extra = mapOf("deviceIdPresent" to !request.deviceId.isNullOrBlank())
            )
            call.respondApi(data = response.toJsonElement())
        }

        post("/refresh") {
            val request = call.receive<RefreshTokenRequest>()
            rateLimiter.checkAuthDimensions(
                scope = "auth:refresh",
                ipAddress = call.clientIpKey(),
                phone = null,
                deviceId = request.deviceId,
                rule = InMemoryRateLimiter.RefreshToken
            )
            val response = authService.refresh(
                refreshToken = request.refreshToken,
                rawDeviceId = request.deviceId
            )
            call.audit(event = "auth.refresh_token", extra = mapOf("deviceIdPresent" to !request.deviceId.isNullOrBlank()))
            call.respondApi(data = response.toJsonElement())
        }

        post("/logout") {
            val request = call.receive<LogoutRequest>()
            val response = authService.logout(request.refreshToken)
            call.audit(event = "auth.logout", outcome = if (response.revoked) "success" else "noop")
            call.respondApi(data = response.toJsonElement())
        }

        post("/oauth/mock") {
            val request = call.receive<OAuthMockRequest>()
            rateLimiter.check(
                scope = "auth:oauth-mock",
                key = call.clientIpKey(),
                rule = InMemoryRateLimiter.OAuthMock
            )
            val response = authService.mockOAuth(request.platform)
            call.respondApi(data = response.toJsonElement())
        }

        post("/oauth/bind-phone") {
            val request = call.receive<OAuthBindPhoneRequest>()
            rateLimiter.checkAuthDimensions(
                scope = "auth:oauth-bind",
                ipAddress = call.clientIpKey(),
                phone = request.phone,
                deviceId = request.deviceId,
                rule = InMemoryRateLimiter.PhoneLogin
            )
            val response = authService.bindOAuthPhone(
                rawPlatform = request.platform,
                providerOpenId = request.providerOpenId,
                rawPhone = request.phone,
                code = request.code,
                deviceName = request.deviceName,
                rawDeviceId = request.deviceId
            )
            call.respondApi(data = response.toJsonElement())
        }
    }
}

fun Route.userRoutes(authService: AuthService) {
    route("/users") {
        get("/me") {
            val response = authService.getCurrentUser(call.requireBearerToken())
            call.respondApi(data = response.toJsonElement())
        }

        delete("/me") {
            val token = call.requireBearerToken()
            val userId = authService.requireUserId(token)
            val response = authService.deleteCurrentUser(token)
            call.audit(
                event = "user.delete_account",
                userId = userId,
                targetType = "user",
                targetId = userId,
                extra = mapOf("revokedSessions" to response.revokedSessions)
            )
            call.respondApi(data = response.toJsonElement())
        }

        patch("/me") {
            val request = call.receive<UpdateProfileRequest>()
            val response = authService.updateCurrentUserProfile(call.requireBearerToken(), request)
            call.respondApi(data = response.toJsonElement())
        }

        get("/{id}") {
            val response = authService.getPublicUserProfile(
                accessToken = call.requireBearerToken(),
                rawUserId = call.parameters["id"].orEmpty()
            )
            call.respondApi(data = response.toJsonElement())
        }
    }
}

fun Route.sessionRoutes(authService: AuthService) {
    route("/sessions") {
        get {
            val response = authService.listSessions(call.requireBearerToken())
            call.respondApi(data = response.toJsonElement())
        }

        delete("/{id}") {
            val sessionId = call.parameters["id"].orEmpty()
            val token = call.requireBearerToken()
            val userId = authService.requireUserId(token)
            val response = authService.revokeSession(
                accessToken = token,
                rawSessionId = sessionId
            )
            call.audit(
                event = "auth.revoke_session",
                userId = userId,
                targetType = "session",
                targetId = sessionId,
                outcome = if (response.revoked) "success" else "noop"
            )
            call.respondApi(data = response.toJsonElement())
        }
    }
}
