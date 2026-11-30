import { commonGuardrails, HEALTH_STAGE } from "./health-contract.js";
function buildHealthUrl(baseUrl) {
    return `${baseUrl.replace(/\/$/, "")}/health`;
}
async function fetchWithTimeout(url, timeoutMs, requestId) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
        return await fetch(url, {
            headers: {
                Accept: "application/json",
                "X-Request-Id": requestId
            },
            signal: controller.signal
        });
    }
    finally {
        clearTimeout(timer);
    }
}
function isHealthyUpstream(payload) {
    const data = payload.data;
    return (payload.code === "OK" &&
        data?.status === "up" &&
        data.database === "up" &&
        (data.objectStorage === "up" || data.objectStorage === "configured"));
}
export async function createRealHealthPayload(config, requestId) {
    try {
        const response = await fetchWithTimeout(buildHealthUrl(config.realBackendBaseUrl), config.healthProxyTimeoutMs, requestId);
        if (!response.ok) {
            return {
                backend: {
                    detail: `Real backend responded with HTTP ${response.status}.`,
                    mode: "real",
                    realBackendConfigured: true,
                    status: "real-degraded",
                    target: "configured"
                },
                guardrails: [...commonGuardrails],
                service: "content-ops-bff",
                stage: HEALTH_STAGE,
                status: "degraded"
            };
        }
        const upstream = (await response.json());
        const isUp = isHealthyUpstream(upstream);
        return {
            backend: {
                detail: isUp
                    ? "Real backend health check is reachable and healthy."
                    : "Real backend health check returned degraded service state.",
                mode: "real",
                realBackendConfigured: true,
                status: isUp ? "real-up" : "real-degraded",
                target: "configured",
                upstream: {
                    database: upstream.data?.database,
                    objectStorage: upstream.data?.objectStorage,
                    objectStorageDetail: upstream.data?.objectStorageDetail,
                    requestId: upstream.requestId,
                    service: upstream.data?.service,
                    stage: upstream.data?.stage,
                    status: upstream.data?.status,
                    timestamp: upstream.data?.timestamp ?? upstream.timestamp
                }
            },
            guardrails: [...commonGuardrails],
            service: "content-ops-bff",
            stage: HEALTH_STAGE,
            status: isUp ? "up" : "degraded"
        };
    }
    catch (error) {
        const message = error instanceof Error ? error.message : "unknown error";
        return {
            backend: {
                detail: `Real backend health check unreachable: ${message}`,
                mode: "real",
                realBackendConfigured: true,
                status: "real-unreachable",
                target: "configured"
            },
            guardrails: [...commonGuardrails],
            service: "content-ops-bff",
            stage: HEALTH_STAGE,
            status: "degraded"
        };
    }
}
