export const DEMO_NOTICE =
  "演示数据已脱敏，仅用于 ContentOps Console 后台管理系统展示。";

export const API_MODES = ["mock", "real"] as const;

export const CONTENT_STATUS_OPTIONS = [
  "pending",
  "approved",
  "rejected",
  "flagged"
] as const;

export const REPORT_STATUS_OPTIONS = [
  "open",
  "in_review",
  "resolved",
  "dismissed"
] as const;

export const RISK_LEVEL_OPTIONS = ["low", "medium", "high"] as const;

export const USER_STATUS_OPTIONS = ["active", "limited", "suspended"] as const;

