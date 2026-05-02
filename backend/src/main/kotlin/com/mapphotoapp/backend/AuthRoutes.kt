package com.mapphotoapp.backend

import io.ktor.http.HttpHeaders
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.request.receive
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.authRoutes(authService: AuthService) {
    route("/auth") {
        post("/sms/send") {
            val request = call.receive<SendSmsRequest>()
            val response = authService.sendSmsCode(request.phone)
            call.respondApi(data = response.toJsonElement())
        }

        post("/phone/login") {
            val request = call.receive<PhoneLoginRequest>()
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
            val response = authService.mockOAuth(request.platform)
            call.respondApi(data = response.toJsonElement())
        }

        post("/oauth/bind-phone") {
            val request = call.receive<OAuthBindPhoneRequest>()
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

private fun ApplicationCall.requireBearerToken(): String {
    val header = request.headers[HttpHeaders.Authorization]?.trim()
    if (header.isNullOrBlank() || !header.startsWith("Bearer ", ignoreCase = true)) {
        unauthorized()
    }
    return header.substringAfter(" ").trim().takeIf { it.isNotBlank() } ?: unauthorized()
}
