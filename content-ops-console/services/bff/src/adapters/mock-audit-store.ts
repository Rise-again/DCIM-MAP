import type {
  AdminProfile,
  AuditLog
} from "../../../../packages/shared/dist/index.js";
import { mockAuditLogs } from "../../../../packages/shared/dist/mock-data.js";

const auditLogs: AuditLog[] = [...mockAuditLogs];

interface SimulatedAuditInput {
  action: string;
  admin: AdminProfile;
  ipLabel: string;
  requestId: string;
  target: string;
}

function normalizeText(value: string, fallback: string): string {
  const trimmed = value.trim();
  return trimmed.length > 0 ? trimmed.slice(0, 120) : fallback;
}

export function listAuditLogs(): AuditLog[] {
  return [...auditLogs];
}

export function recordSimulatedAction({
  action,
  admin,
  ipLabel,
  requestId,
  target
}: SimulatedAuditInput): AuditLog {
  const auditLog: AuditLog = {
    actor: admin.id,
    event: normalizeText(action, "simulated.action"),
    id: `aud_sim_${Date.now().toString(36)}`,
    ipLabel,
    isDemo: true,
    requestId,
    result: "simulated",
    target: normalizeText(target, "demo-target"),
    time: new Date().toISOString()
  };

  auditLogs.unshift(auditLog);

  return auditLog;
}
