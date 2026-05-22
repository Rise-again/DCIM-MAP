import type { EnvConfig } from "../config/env.js";
import { commonGuardrails, HEALTH_STAGE, type HealthPayload } from "./health-contract.js";

export function createMockHealthPayload(config: EnvConfig): HealthPayload {
  return {
    backend: {
      detail: "BFF is running in mock mode. Real backend is not queried.",
      mode: config.bffMode,
      realBackendConfigured: Boolean(config.realBackendBaseUrl),
      status: "mock-ready",
      target: "mock",
      upstream: {
        database: "mock",
        objectStorage: "mock",
        objectStorageDetail: "Mock mode: object storage is not queried.",
        service: "content-ops-bff",
        stage: HEALTH_STAGE,
        status: "up",
        timestamp: new Date().toISOString()
      }
    },
    guardrails: [...commonGuardrails],
    service: "content-ops-bff",
    stage: HEALTH_STAGE,
    status: "up"
  };
}
