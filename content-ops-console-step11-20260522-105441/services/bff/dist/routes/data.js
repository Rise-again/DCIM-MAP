import { Router } from "express";
import { mockAuditLogs, mockContents, mockDashboard, mockReports, mockUsers } from "../adapters/mock-data-adapter.js";
import { ok } from "../http/api-response.js";
import { getRequestId } from "../middleware/request-id.js";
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
        res.json(ok(mockAuditLogs, getRequestId(res)));
    });
    return router;
}
