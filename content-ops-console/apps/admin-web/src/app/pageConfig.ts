import type { PageKey } from "./types";

export const pages: Array<{
  description: string;
  icon: string;
  key: PageKey;
  label: string;
  marker: string;
}> = [
  {
    description: "运营指标与待处理事项",
    icon: "D",
    key: "dashboard",
    label: "仪表盘",
    marker: "01"
  },
  {
    description: "内容审核与状态管理",
    icon: "C",
    key: "content",
    label: "内容管理",
    marker: "02"
  },
  {
    description: "举报工单处理闭环",
    icon: "R",
    key: "reports",
    label: "举报处理",
    marker: "03"
  },
  {
    description: "用户状态与风险标签",
    icon: "U",
    key: "users",
    label: "用户管理",
    marker: "04"
  },
  {
    description: "BFF 与服务健康状态",
    icon: "H",
    key: "health",
    label: "系统健康",
    marker: "05"
  }
];

export const guardrails = [
  "默认使用脱敏演示数据，不暴露真实产品创意",
  "前端不保存密钥、数据库密码或后端管理凭据",
  "Real 模式优先接安全只读接口，危险写操作保持模拟"
] as const;
