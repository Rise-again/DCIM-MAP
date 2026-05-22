import type {
  AdminUser,
  AuditLog,
  ContentItem,
  DashboardSnapshot,
  HealthStatus,
  ReportTicket
} from "../../../../packages/shared/src";

export interface AdminDataSet {
  auditLogs: AuditLog[];
  contents: ContentItem[];
  dashboard: DashboardSnapshot;
  health: HealthStatus;
  reports: ReportTicket[];
  users: AdminUser[];
}

export type DataSource = "mock-client" | "real-client" | "real-client-fallback";
