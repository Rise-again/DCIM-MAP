import type { EnvConfig } from "../config/env.js";

export type HealthState = "up" | "degraded";

export const HEALTH_STAGE = "step-9-real-health-check";

export const commonGuardrails = [
  "frontend-does-not-store-secrets",
  "mock-first-demo-data",
  "real-mode-starts-with-safe-read-apis"
] as const;

export interface UpstreamHealthData {
  database?: string;
  objectStorage?: string;
  objectStorageDetail?: string;
  service?: string;
  stage?: string;
  status?: string;
  timestamp?: string;
}

export interface UpstreamHealthResponse {
  code?: string;
  data?: UpstreamHealthData;
  requestId?: string;
  timestamp?: string;
}

export interface HealthPayload {
  backend: {
    detail: string;
    mode: EnvConfig["bffMode"];
    realBackendConfigured: boolean;
    status: "mock-ready" | "real-up" | "real-degraded" | "real-unreachable";
    target: "mock" | "configured";
    upstream?: {
      database?: string;
      objectStorage?: string;
      objectStorageDetail?: string;
      requestId?: string;
      service?: string;
      stage?: string;
      status?: string;
      timestamp?: string;
    };
  };
  guardrails: string[];
  service: string;
  stage: string;
  status: HealthState;
}
