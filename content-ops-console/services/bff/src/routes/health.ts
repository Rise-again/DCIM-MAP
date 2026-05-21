import { Router } from "express";

import type { EnvConfig } from "../config/env.js";
import { ok } from "../http/api-response.js";
import { getRequestId } from "../middleware/request-id.js";

export interface HealthPayload {
  backend: {
    mode: EnvConfig["bffMode"];
    realBackendConfigured: boolean;
    status: "mock-ready" | "real-ready";
    target: string;
  };
  guardrails: string[];
  service: string;
  stage: string;
  status: "up";
}

export function createHealthRouter(config: EnvConfig) {
  const router = Router();

  router.get("/", (_req, res) => {
    const payload: HealthPayload = {
      backend: {
        mode: config.bffMode,
        realBackendConfigured: Boolean(config.realBackendBaseUrl),
        status: config.bffMode === "real" ? "real-ready" : "mock-ready",
        target: config.bffMode === "real" ? config.realBackendBaseUrl : "mock"
      },
      guardrails: [
        "frontend-does-not-store-secrets",
        "mock-first-demo-data",
        "real-mode-starts-with-safe-read-apis"
      ],
      service: "content-ops-bff",
      stage: "step-3-bff-bootstrap",
      status: "up"
    };

    res.json(ok(payload, getRequestId(res)));
  });

  return router;
}

