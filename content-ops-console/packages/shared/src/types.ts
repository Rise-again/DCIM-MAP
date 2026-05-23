import type {
  API_MODES,
  CONTENT_STATUS_OPTIONS,
  REPORT_STATUS_OPTIONS,
  RISK_LEVEL_OPTIONS,
  USER_STATUS_OPTIONS
} from "./constants.js";

export type ApiMode = (typeof API_MODES)[number];
export type ContentStatus = (typeof CONTENT_STATUS_OPTIONS)[number];
export type ReportStatus = (typeof REPORT_STATUS_OPTIONS)[number];
export type RiskLevel = (typeof RISK_LEVEL_OPTIONS)[number];
export type UserStatus = (typeof USER_STATUS_OPTIONS)[number];

export interface ApiResponse<T> {
  code: "OK" | "ERROR";
  data: T;
  message: string;
  requestId: string;
  timestamp: string;
}

export interface AdminProfile {
  displayName: string;
  id: string;
  roleLabel: "ops-admin";
}

export interface LoginRequest {
  password: string;
  username: string;
}

export interface AuthSession {
  admin: AdminProfile;
  expiresAt: string;
}

export interface ContentMetrics {
  comments: number;
  reports: number;
  views: number;
}

export interface ContentItem {
  authorAlias: string;
  authorRef: string;
  category: "text" | "image" | "video" | "mixed";
  createdAt: string;
  excerpt: string;
  id: string;
  isDemo: true;
  locationLabel: string;
  mediaCount: number;
  metrics: ContentMetrics;
  riskLevel: RiskLevel;
  status: ContentStatus;
  tags: string[];
  title: string;
  updatedAt: string;
}

export interface ReportTicket {
  assignedTo: string;
  contentId: string;
  createdAt: string;
  dueAt: string;
  handlingSuggestion: string;
  id: string;
  isDemo: true;
  priority: RiskLevel;
  reason: string;
  reporterAlias: string;
  status: ReportStatus;
  summary: string;
}

export interface AdminUser {
  accountStatus: UserStatus;
  contentCount: number;
  createdAt: string;
  displayName: string;
  id: string;
  isDemo: true;
  lastActiveAt: string;
  maskedPhone: string;
  reportCount: number;
  riskTags: string[];
}

export interface ServiceProbe {
  detail: string;
  name: string;
  status: "up" | "degraded" | "down" | "mock";
}

export interface HealthStatus {
  checkedAt: string;
  environment: ApiMode;
  isDemo: true;
  probes: ServiceProbe[];
  service: "content-ops-bff";
  status: "up" | "degraded" | "down";
}

export interface AuditLog {
  actor: string;
  event: string;
  id: string;
  ipLabel: string;
  isDemo: true;
  requestId: string;
  result: "success" | "blocked" | "simulated";
  target: string;
  time: string;
}

export interface SimulatedActionRequest {
  action: string;
  note: string;
  target: string;
}

export interface SimulatedActionResult {
  auditLog: AuditLog;
  message: string;
}

export interface DashboardTrendPoint {
  label: string;
  openReports: number;
  pendingReviews: number;
  riskHigh: number;
}

export interface DashboardSnapshot {
  contentPending: number;
  contentTotal: number;
  healthStatus: HealthStatus["status"];
  isDemo: true;
  lastUpdatedAt: string;
  openReports: number;
  reviewSlaHours: number;
  reviewTrend: DashboardTrendPoint[];
  riskHighCount: number;
  userTotal: number;
}
