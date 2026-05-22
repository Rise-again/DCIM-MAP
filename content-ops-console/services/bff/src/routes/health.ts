import { Router } from "express";

import { createRealHealthPayload } from "../adapters/backend-health-adapter.js";
import { createMockHealthPayload } from "../adapters/mock-health-adapter.js";
import type { EnvConfig } from "../config/env.js";
import { ok } from "../http/api-response.js";
import { getRequestId } from "../middleware/request-id.js";

export function createHealthRouter(config: EnvConfig) {
  const router = Router();

  router.get("/", async (_req, res) => {
    const requestId = getRequestId(res);
    const payload =
      config.bffMode === "real"
        ? await createRealHealthPayload(config, requestId)
        : createMockHealthPayload(config);

    res.json(ok(payload, requestId));
  });

  return router;
}
