import {
  mockAuditLogs,
  mockContents,
  mockDashboard,
  mockHealth,
  mockReports,
  mockUsers
} from "../../../../packages/shared/src";
import type {
  AdminUser,
  ApiMode,
  ApiResponse,
  AuditLog,
  ContentItem,
  DashboardSnapshot,
  HealthStatus,
  ReportTicket
} from "../../../../packages/shared/src";

interface BffHealthPayload {
  backend?: {
    mode?: ApiMode;
    status?: string;
    target?: string;
  };
  guardrails?: string[];
  service?: string;
  stage?: string;
  status?: "up" | "degraded" | "down";
}

export interface AdminDataSet {
  auditLogs: AuditLog[];
  contents: ContentItem[];
  dashboard: DashboardSnapshot;
  health: HealthStatus;
  reports: ReportTicket[];
  users: AdminUser[];
}

export type DataSource = "bff" | "local-mock";

export const fallbackAdminData: AdminDataSet = {
  auditLogs: mockAuditLogs,
  contents: mockContents,
  dashboard: mockDashboard,
  health: mockHealth,
  reports: mockReports,
  users: mockUsers
};

const bffBaseUrl = (
  import.meta.env.VITE_BFF_BASE_URL ?? "http://localhost:3002"
).replace(/\/$/, "");

async function requestData<T>(path: string): Promise<T> {
  const response = await fetch(`${bffBaseUrl}/api${path}`, {
    headers: {
      Accept: "application/json"
    }
  });

  if (!response.ok) {
    throw new Error(`BFF request failed: ${response.status}`);
  }

  const payload = (await response.json()) as ApiResponse<T>;
  if (payload.code !== "OK") {
    throw new Error(payload.message || "BFF returned an error.");
  }

  return payload.data;
}

function normalizeHealth(payload: BffHealthPayload): HealthStatus {
  const backendMode = payload.backend?.mode ?? "mock";
  const status = payload.status ?? "up";
  const backendStatus = backendMode === "real" ? "up" : "mock";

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
        detail: payload.backend?.target
          ? `Target: ${payload.backend.target}`
          : "Backend target hidden behind BFF",
        name: "Backend",
        status: backendStatus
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

export async function loadAdminData(): Promise<{
  data: AdminDataSet;
  source: DataSource;
}> {
  try {
    const [dashboard, contents, reports, users, auditLogs, bffHealth] =
      await Promise.all([
        requestData<DashboardSnapshot>("/dashboard"),
        requestData<ContentItem[]>("/content"),
        requestData<ReportTicket[]>("/reports"),
        requestData<AdminUser[]>("/users"),
        requestData<AuditLog[]>("/audit-logs"),
        requestData<BffHealthPayload>("/health")
      ]);

    return {
      data: {
        auditLogs,
        contents,
        dashboard,
        health: normalizeHealth(bffHealth),
        reports,
        users
      },
      source: "bff"
    };
  } catch (error) {
    console.warn("Falling back to local mock data.", error);
    return {
      data: fallbackAdminData,
      source: "local-mock"
    };
  }
}
