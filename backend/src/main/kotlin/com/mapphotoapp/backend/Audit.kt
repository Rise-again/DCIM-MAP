package com.mapphotoapp.backend

import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import org.slf4j.LoggerFactory
import java.util.UUID

private val auditLogger = LoggerFactory.getLogger("liujimap-audit")

fun ApplicationCall.audit(
    event: String,
    userId: UUID? = null,
    targetType: String? = null,
    targetId: Any? = null,
    outcome: String = "success",
    extra: Map<String, Any?> = emptyMap()
) {
    val fields = linkedMapOf<String, Any?>(
        "event" to event,
        "requestId" to requestIdOrNull(),
        "method" to request.httpMethod.value,
        "path" to request.path(),
        "clientIp" to clientIpKey(),
        "outcome" to outcome,
        "userId" to userId,
        "targetType" to targetType,
        "targetId" to targetId
    )
    extra.forEach { (key, value) -> fields[key] = value }

    auditLogger.info(
        fields.entries
            .filter { it.value != null }
            .joinToString(" ") { "${it.key}=${it.value}" }
    )
}
