import { DEMO_NOTICE } from "./constants.js";
import type {
  AdminUser,
  AuditLog,
  ContentItem,
  DashboardSnapshot,
  HealthStatus,
  ReportTicket
} from "./types.js";

export const mockDashboard: DashboardSnapshot = {
  contentPending: 18,
  contentTotal: 1268,
  healthStatus: "up",
  isDemo: true,
  lastUpdatedAt: "2026-05-21T09:30:00.000Z",
  openReports: 7,
  reviewSlaHours: 2,
  reviewTrend: [
    { label: "05/16", openReports: 3, pendingReviews: 12, riskHigh: 1 },
    { label: "05/17", openReports: 4, pendingReviews: 15, riskHigh: 2 },
    { label: "05/18", openReports: 5, pendingReviews: 14, riskHigh: 2 },
    { label: "05/19", openReports: 6, pendingReviews: 19, riskHigh: 3 },
    { label: "05/20", openReports: 5, pendingReviews: 16, riskHigh: 2 },
    { label: "05/21", openReports: 7, pendingReviews: 18, riskHigh: 3 }
  ],
  riskHighCount: 3,
  userTotal: 842
};

export const mockContents: ContentItem[] = [
  {
    authorAlias: "用户 A-1842",
    authorRef: "usr_demo_1842",
    category: "mixed",
    createdAt: "2026-05-21T08:12:00.000Z",
    excerpt: "演示内容：城市生活记录合集，包含文字和媒体资源，等待运营审核。",
    id: "cnt_demo_1001",
    isDemo: true,
    locationLabel: "华南区域",
    mediaCount: 4,
    metrics: { comments: 12, reports: 1, views: 236 },
    riskLevel: "medium",
    status: "pending",
    tags: ["演示数据", "待审核", "媒体内容"],
    title: "城市生活记录合集",
    updatedAt: "2026-05-21T08:42:00.000Z"
  },
  {
    authorAlias: "用户 B-0927",
    authorRef: "usr_demo_0927",
    category: "image",
    createdAt: "2026-05-20T17:26:00.000Z",
    excerpt: "演示内容：媒体资源已完成基础检查，展示为普通通过内容。",
    id: "cnt_demo_1002",
    isDemo: true,
    locationLabel: "华东区域",
    mediaCount: 2,
    metrics: { comments: 6, reports: 0, views: 512 },
    riskLevel: "low",
    status: "approved",
    tags: ["演示数据", "已通过"],
    title: "媒体资源审核样例",
    updatedAt: "2026-05-20T18:05:00.000Z"
  },
  {
    authorAlias: "用户 C-7710",
    authorRef: "usr_demo_7710",
    category: "text",
    createdAt: "2026-05-20T11:03:00.000Z",
    excerpt: "演示内容：该记录被多次举报，进入高风险复核队列。",
    id: "cnt_demo_1003",
    isDemo: true,
    locationLabel: "公开区域",
    mediaCount: 0,
    metrics: { comments: 28, reports: 5, views: 890 },
    riskLevel: "high",
    status: "flagged",
    tags: ["演示数据", "高风险", "需复核"],
    title: "争议文本内容样例",
    updatedAt: "2026-05-21T07:18:00.000Z"
  }
];

export const mockReports: ReportTicket[] = [
  {
    assignedTo: "ops_admin_demo",
    contentId: "cnt_demo_1003",
    createdAt: "2026-05-21T07:20:00.000Z",
    dueAt: "2026-05-21T09:20:00.000Z",
    handlingSuggestion: "优先复核文本内容，保留操作记录，暂不执行真实封禁。",
    id: "rpt_demo_9001",
    isDemo: true,
    priority: "high",
    reason: "疑似违规表达",
    reporterAlias: "举报用户 R-2301",
    status: "in_review",
    summary: "同一内容 2 小时内收到多次举报，建议运营复核。"
  },
  {
    assignedTo: "unassigned",
    contentId: "cnt_demo_1001",
    createdAt: "2026-05-21T08:31:00.000Z",
    dueAt: "2026-05-21T10:31:00.000Z",
    handlingSuggestion: "先进行媒体资源预览，确认是否需要补充说明。",
    id: "rpt_demo_9002",
    isDemo: true,
    priority: "medium",
    reason: "内容描述不清",
    reporterAlias: "举报用户 R-1078",
    status: "open",
    summary: "用户反馈内容描述与媒体资源不完全一致。"
  }
];

export const mockUsers: AdminUser[] = [
  {
    accountStatus: "active",
    contentCount: 42,
    createdAt: "2026-04-28T09:00:00.000Z",
    displayName: "用户 A-1842",
    id: "usr_demo_1842",
    isDemo: true,
    lastActiveAt: "2026-05-21T08:42:00.000Z",
    maskedPhone: "138****1842",
    reportCount: 1,
    riskTags: ["普通用户"]
  },
  {
    accountStatus: "limited",
    contentCount: 18,
    createdAt: "2026-05-01T13:45:00.000Z",
    displayName: "用户 C-7710",
    id: "usr_demo_7710",
    isDemo: true,
    lastActiveAt: "2026-05-21T07:18:00.000Z",
    maskedPhone: "139****7710",
    reportCount: 5,
    riskTags: ["高频举报", "需复核"]
  }
];

export const mockHealth: HealthStatus = {
  checkedAt: "2026-05-21T09:30:00.000Z",
  environment: "mock",
  isDemo: true,
  probes: [
    { detail: "BFF mock response ready", name: "BFF", status: "up" },
    { detail: "Real backend is proxied by BFF in read-only mode", name: "Backend", status: "mock" },
    { detail: "Database status is hidden behind backend boundary", name: "Database", status: "mock" },
    {
      detail: "Object storage status is hidden behind backend boundary",
      name: "Object Storage",
      status: "mock"
    },
    { detail: "Mock-first safe demo mode", name: "Guardrails", status: "mock" }
  ],
  service: "content-ops-bff",
  status: "up"
};

export const mockAuditLogs: AuditLog[] = [
  {
    actor: "ops_admin_demo",
    event: "review.simulated",
    id: "aud_demo_3001",
    ipLabel: "intranet-demo",
    isDemo: true,
    requestId: "req_demo_6f8c",
    result: "simulated",
    target: "cnt_demo_1001",
    time: "2026-05-21T08:45:00.000Z"
  },
  {
    actor: "system",
    event: "health.check",
    id: "aud_demo_3002",
    ipLabel: "localhost",
    isDemo: true,
    requestId: "req_demo_9a21",
    result: "success",
    target: "content-ops-bff",
    time: "2026-05-21T09:30:00.000Z"
  }
];

export const mockDataSet = {
  auditLogs: mockAuditLogs,
  contents: mockContents,
  dashboard: mockDashboard,
  demoNotice: DEMO_NOTICE,
  health: mockHealth,
  reports: mockReports,
  users: mockUsers
};
