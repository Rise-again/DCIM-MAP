function parsePort(value) {
    const parsed = Number(value ?? "3002");
    if (!Number.isInteger(parsed) || parsed < 1 || parsed > 65535) {
        return 3002;
    }
    return parsed;
}
function parseMode(value) {
    return value === "real" ? "real" : "mock";
}
function parseTimeout(value) {
    const parsed = Number(value ?? "3000");
    if (!Number.isInteger(parsed) || parsed < 500 || parsed > 15000) {
        return 3000;
    }
    return parsed;
}
export function loadEnv() {
    return {
        adminApiSecret: process.env.ADMIN_API_SECRET,
        bffMode: parseMode(process.env.BFF_MODE),
        healthProxyTimeoutMs: parseTimeout(process.env.HEALTH_PROXY_TIMEOUT_MS),
        nodeEnv: process.env.NODE_ENV ?? "development",
        port: parsePort(process.env.PORT),
        realBackendBaseUrl: process.env.REAL_BACKEND_BASE_URL ?? "http://localhost:8080",
        sessionSecret: process.env.BFF_SESSION_SECRET
    };
}
