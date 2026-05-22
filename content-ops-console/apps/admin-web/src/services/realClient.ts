import type {
  AdminUser,
  AuditLog,
  ContentItem,
  DashboardSnapshot,
  ReportTicket
} from "../../../../packages/shared/src";
import { requestData } from "./apiClient";
import { normalizeHealth, type BffHealthPayload } from "./healthMapper";
import type { AdminDataSet } from "./types";

export async function loadRealData(): Promise<AdminDataSet> {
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
    auditLogs,
    contents,
    dashboard,
    health: normalizeHealth(bffHealth),
    reports,
    users
  };
}

export const realClient = {
  load: loadRealData
};
