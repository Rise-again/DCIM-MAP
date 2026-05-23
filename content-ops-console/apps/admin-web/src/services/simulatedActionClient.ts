import type {
  AuditLog,
  SimulatedActionRequest,
  SimulatedActionResult
} from "../../../../packages/shared/src";
import { activeApiMode } from "./api";
import { requestApi } from "./apiClient";

function createLocalAuditLog(request: SimulatedActionRequest): AuditLog {
  return {
    actor: "demo-admin",
    event: request.action || "simulated.action",
    id: `aud_local_${Date.now().toString(36)}`,
    ipLabel: "browser-demo",
    isDemo: true,
    requestId: `local_${Math.random().toString(16).slice(2, 8)}`,
    result: "simulated",
    target: request.target || "demo-target",
    time: new Date().toISOString()
  };
}

export async function recordSimulatedAction(
  request: SimulatedActionRequest
): Promise<SimulatedActionResult> {
  if (activeApiMode === "mock") {
    return {
      auditLog: createLocalAuditLog(request),
      message: "已记录本地模拟审计，不会写入真实后端。"
    };
  }

  return requestApi<SimulatedActionResult>("/simulated-actions", {
    body: JSON.stringify(request),
    headers: {
      "Content-Type": "application/json"
    },
    method: "POST"
  });
}
