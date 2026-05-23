import { Router } from "express";
import type { AdminProfile } from "../../../../packages/shared/dist/index.js";

import {
  mockContents,
  mockDashboard,
  mockReports,
  mockUsers
} from "../adapters/mock-data-adapter.js";
import { listAuditLogs, recordSimulatedAction } from "../adapters/mock-audit-store.js";
import { ok } from "../http/api-response.js";
import { getRequestId } from "../middleware/request-id.js";

interface SimulatedActionRequest {
  action: string;
  note: string;
  target: string;
}

function getClientLabel(forwardedFor: unknown, remoteAddress: string | undefined): string {
  if (typeof forwardedFor === "string" && forwardedFor.trim()) {
    return "forwarded-demo";
  }

  return remoteAddress ? "request-demo" : "unknown-demo";
}

function readSimulatedAction(body: unknown): SimulatedActionRequest | null {
  if (!body || typeof body !== "object") {
    return null;
  }

  const candidate = body as Partial<SimulatedActionRequest>;
  if (
    typeof candidate.action !== "string" ||
    typeof candidate.note !== "string" ||
    typeof candidate.target !== "string"
  ) {
    return null;
  }

  return {
    action: candidate.action,
    note: candidate.note,
    target: candidate.target
  };
}

export function createDataRouter() {
  const router = Router();

  router.get("/dashboard", (_req, res) => {
    res.json(ok(mockDashboard, getRequestId(res)));
  });

  router.get("/content", (_req, res) => {
    res.json(ok(mockContents, getRequestId(res)));
  });

  router.get("/reports", (_req, res) => {
    res.json(ok(mockReports, getRequestId(res)));
  });

  router.get("/users", (_req, res) => {
    res.json(ok(mockUsers, getRequestId(res)));
  });

  router.get("/audit-logs", (_req, res) => {
    res.json(ok(listAuditLogs(), getRequestId(res)));
  });

  router.post("/simulated-actions", (req, res) => {
    const requestId = getRequestId(res);
    const simulatedAction = readSimulatedAction(req.body);

    if (!simulatedAction) {
      res.status(400).json({
        code: "ERROR",
        data: null,
        message: "Simulated action payload is invalid.",
        requestId,
        timestamp: new Date().toISOString()
      });
      return;
    }

    const auditLog = recordSimulatedAction({
      ...simulatedAction,
      admin: res.locals.admin as AdminProfile,
      ipLabel: getClientLabel(req.headers["x-forwarded-for"], req.socket.remoteAddress),
      requestId
    });

    res.json(
      ok(
        {
          auditLog,
          message: "Simulated action recorded. No real backend data was changed."
        },
        requestId
      )
    );
  });

  return router;
}
