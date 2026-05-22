import cors from "cors";
import express from "express";

import type { EnvConfig } from "./config/env.js";
import { auditContext } from "./middleware/audit.js";
import { optionalDemoAuth, requireAdminSession } from "./middleware/auth.js";
import { errorHandler, notFoundHandler } from "./middleware/error.js";
import { requestId } from "./middleware/request-id.js";
import { createAuthRouter } from "./routes/auth.js";
import { createDataRouter } from "./routes/data.js";
import { createHealthRouter } from "./routes/health.js";

export function createApp(config: EnvConfig) {
  const app = express();

  app.disable("x-powered-by");
  app.use(cors({ origin: true, credentials: true }));
  app.use(express.json({ limit: "1mb" }));
  app.use(requestId);
  app.use(auditContext);
  app.use(optionalDemoAuth);

  app.get("/", (_req, res) => {
    res.redirect("/api/health");
  });

  app.use("/api/auth", createAuthRouter(config));
  app.use("/api/health", createHealthRouter(config));
  app.use("/api", requireAdminSession(config), createDataRouter());

  app.use(notFoundHandler);
  app.use(errorHandler);

  return app;
}
