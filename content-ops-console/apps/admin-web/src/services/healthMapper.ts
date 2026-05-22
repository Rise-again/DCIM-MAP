import type { ApiMode, HealthStatus } from "../../../../packages/shared/src";

export interface BffHealthPayload {
  backend?: {
    detail?: string;
    mode?: ApiMode;
    status?: string;
    target?: string;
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
  guardrails?: string[];
  service?: string;
  stage?: string;
  status?: "up" | "degraded" | "down";
}

export function normalizeHealth(payload: BffHealthPayload): HealthStatus {
  const backendMode = payload.backend?.mode ?? "mock";
  const status = payload.status ?? "up";
  const upstream = payload.backend?.upstream;
  const backendProbeStatus =
    payload.backend?.status === "real-up"
      ? "up"
      : payload.backend?.status === "mock-ready"
        ? "mock"
        : "degraded";
  const databaseStatus =
    upstream?.database === "up" ? "up" : backendMode === "real" ? "degraded" : "mock";
  const objectStorageStatus =
    upstream?.objectStorage === "up" || upstream?.objectStorage === "configured"
      ? "up"
      : backendMode === "real"
        ? "degraded"
        : "mock";

  return {
    checkedAt: new Date().toISOString(),
    environment: backendMode,
    isDemo: true,
    probes: [
      {
        detail: `${payload.service ?? "content-ops-bff"} ${payload.stage ?? "ready"}`,
        name: "BFF",
        status
      },
      {
        detail:
          payload.backend?.detail ??
          upstream?.service ??
          "Backend target hidden behind BFF",
        name: "Backend",
        status: backendProbeStatus
      },
      {
        detail: upstream?.stage ?? "Database status hidden behind backend boundary",
        name: "Database",
        status: databaseStatus
      },
      {
        detail:
          upstream?.objectStorageDetail ??
          "Object storage status hidden behind backend boundary",
        name: "Object Storage",
        status: objectStorageStatus
      },
      {
        detail: `${payload.guardrails?.length ?? 0} guardrails enabled`,
        name: "Guardrails",
        status: "mock"
      }
    ],
    service: "content-ops-bff",
    status
  };
}
