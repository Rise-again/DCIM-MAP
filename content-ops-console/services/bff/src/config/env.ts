export type BffMode = "mock" | "real";

export interface EnvConfig {
  adminApiSecret?: string;
  adminPassword?: string;
  adminUsername: string;
  bffMode: BffMode;
  cookieSecure: boolean;
  healthProxyTimeoutMs: number;
  nodeEnv: string;
  port: number;
  realBackendBaseUrl: string;
  sessionHours: number;
  sessionSecret?: string;
}

function parsePort(value: string | undefined): number {
  const parsed = Number(value ?? "3002");
  if (!Number.isInteger(parsed) || parsed < 1 || parsed > 65535) {
    return 3002;
  }
  return parsed;
}

function parseMode(value: string | undefined): BffMode {
  return value === "real" ? "real" : "mock";
}

function parseTimeout(value: string | undefined): number {
  const parsed = Number(value ?? "3000");
  if (!Number.isInteger(parsed) || parsed < 500 || parsed > 15000) {
    return 3000;
  }
  return parsed;
}

function parseSessionHours(value: string | undefined): number {
  const parsed = Number(value ?? "8");
  if (!Number.isInteger(parsed) || parsed < 1 || parsed > 72) {
    return 8;
  }
  return parsed;
}

export function loadEnv(): EnvConfig {
  return {
    adminApiSecret: process.env.ADMIN_API_SECRET,
    adminPassword: process.env.ADMIN_PASSWORD,
    adminUsername: process.env.ADMIN_USERNAME ?? "admin",
    bffMode: parseMode(process.env.BFF_MODE),
    cookieSecure: process.env.BFF_COOKIE_SECURE === "true",
    healthProxyTimeoutMs: parseTimeout(process.env.HEALTH_PROXY_TIMEOUT_MS),
    nodeEnv: process.env.NODE_ENV ?? "development",
    port: parsePort(process.env.PORT),
    realBackendBaseUrl: process.env.REAL_BACKEND_BASE_URL ?? "http://localhost:8080",
    sessionHours: parseSessionHours(process.env.BFF_SESSION_HOURS),
    sessionSecret: process.env.BFF_SESSION_SECRET
  };
}
