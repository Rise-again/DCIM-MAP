export type BffMode = "mock" | "real";

export interface EnvConfig {
  adminApiSecret?: string;
  bffMode: BffMode;
  nodeEnv: string;
  port: number;
  realBackendBaseUrl: string;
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

export function loadEnv(): EnvConfig {
  return {
    adminApiSecret: process.env.ADMIN_API_SECRET,
    bffMode: parseMode(process.env.BFF_MODE),
    nodeEnv: process.env.NODE_ENV ?? "development",
    port: parsePort(process.env.PORT),
    realBackendBaseUrl: process.env.REAL_BACKEND_BASE_URL ?? "http://localhost:8080",
    sessionSecret: process.env.BFF_SESSION_SECRET
  };
}

