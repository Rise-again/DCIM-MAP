package com.mapphotoapp.backend

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.defaultheaders.DefaultHeaders
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.slf4j.LoggerFactory
import java.time.OffsetDateTime

private val logger = LoggerFactory.getLogger("liujimap-backend")

fun main() {
    val config = AppConfig.fromEnv()
    embeddedServer(
        factory = Netty,
        host = "0.0.0.0",
        port = config.port
    ) {
        module(config)
    }.start(wait = true)
}

fun Application.module(config: AppConfig = AppConfig.fromEnv()) {
    install(DefaultHeaders)
    install(CallLogging)
    install(ContentNegotiation) {
        json(jsonCodec)
    }
    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowHeader("X-Request-Id")
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Patch)
        allowMethod(HttpMethod.Delete)
    }
    install(StatusPages) {
        exception<ApiException> { call, cause ->
            call.respondApi(
                status = cause.status,
                code = cause.code,
                message = cause.publicMessage,
                data = null
            )
        }
        exception<Throwable> { call, cause ->
            logger.error("Unhandled request error", cause)
            call.respondApi(
                status = HttpStatusCode.InternalServerError,
                code = "INTERNAL_ERROR",
                message = "服务器暂时不可用，请稍后再试",
                data = null
            )
        }
    }

    runDatabaseMigrations(config.database)
    val authService = AuthService(config.database, config.auth)
    val communityService = CommunityService(config.database)
    val objectStorageService = ObjectStorageService(config.objectStorage)
    val rateLimiter = InMemoryRateLimiter()

    routing {
        get("/") {
            call.respondApi(
                data = buildJsonObject {
                    put("service", "liujimap-backend")
                    put("docs", "/docs")
                    put("health", "/health")
                    put("stage", CURRENT_STAGE)
                }
            )
        }

        get("/health") {
            val databaseStatus = checkDatabase(config.database)
            val status = if (databaseStatus == "up") HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable
            call.respondApi(
                status = status,
                data = buildJsonObject {
                    put("service", "liujimap-backend")
                    put("status", if (databaseStatus == "up") "up" else "degraded")
                    put("database", databaseStatus)
                    put("objectStorage", "configured")
                    put("stage", CURRENT_STAGE)
                    put("timestamp", OffsetDateTime.now().toString())
                }
            )
        }

        get("/openapi.yaml") {
            call.respondText(openApiYaml, io.ktor.http.ContentType.Text.Plain)
        }

        get("/docs") {
            call.respondText(apiDocsHtml, io.ktor.http.ContentType.Text.Html)
        }

        authRoutes(authService, rateLimiter)
        userRoutes(authService)
        sessionRoutes(authService)
        uploadRoutes(authService, objectStorageService, rateLimiter)
        communityRoutes(authService, communityService, rateLimiter)
    }
}

private const val CURRENT_STAGE = "6.4-community-cursor-consistency"
