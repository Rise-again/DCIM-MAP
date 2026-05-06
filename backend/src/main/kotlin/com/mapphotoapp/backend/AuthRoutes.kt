package com.mapphotoapp.backend

import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.authRoutes(
    authService: AuthService,
    rateLimiter: InMemoryRateLimiter
) {
    route("/auth") {
        post("/sms/send") {
            val request = call.receive<SendSmsRequest>()
            rateLimiter.check(
                scope = "auth:sms",
                key = "${call.clientIpKey()}:${request.phone.trim()}",
                rule = InMemoryRateLimiter.SmsSend
            )
            val response = authService.sendSmsCode(request.phone)
            call.respondApi(data = response.toJsonElement())
        }

        post("/phone/login") {
            val request = call.receive<PhoneLoginRequest>()
            rateLimiter.check(
                scope = "auth:phone-login",
                key = "${call.clientIpKey()}:${request.phone.trim()}",
                rule = InMemoryRateLimiter.PhoneLogin
            )
            val response = authService.loginWithPhone(
                rawPhone = request.phone,
                code = request.code,
                deviceName = request.deviceName
            )
            call.respondApi(data = response.toJsonElement())
        }

        post("/refresh") {
            val request = call.receive<RefreshTokenRequest>()
            val response = authService.refresh(request.refreshToken)
            call.respondApi(data = response.toJsonElement())
        }

        post("/logout") {
            val request = call.receive<LogoutRequest>()
            val response = authService.logout(request.refreshToken)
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
            rateLimiter.check(
                scope = "auth:oauth-bind",
                key = "${call.clientIpKey()}:${request.phone.trim()}",
                rule = InMemoryRateLimiter.PhoneLogin
            )
            val response = authService.bindOAuthPhone(
                rawPlatform = request.platform,
                providerOpenId = request.providerOpenId,
                rawPhone = request.phone,
                code = request.code,
                deviceName = request.deviceName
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
            val response = authService.revokeSession(
                accessToken = call.requireBearerToken(),
                rawSessionId = sessionId
            )
            call.respondApi(data = response.toJsonElement())
        }
    }
}
