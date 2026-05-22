import {
  mockAuditLogs,
  mockContents,
  mockDashboard,
  mockHealth,
  mockReports,
  mockUsers
} from "../../../../packages/shared/src";
import type { AdminDataSet } from "../services/types";

export const fallbackAdminData: AdminDataSet = {
  auditLogs: mockAuditLogs,
  contents: mockContents,
  dashboard: mockDashboard,
  health: mockHealth,
  reports: mockReports,
  users: mockUsers
};
