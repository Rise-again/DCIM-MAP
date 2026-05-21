import { useEffect, useState } from "react";

import { DEMO_NOTICE } from "../../../packages/shared/src";
import {
  fallbackAdminData,
  loadAdminData,
  type AdminDataSet,
  type DataSource
} from "./services/api";

type PageKey = "dashboard" | "content" | "reports" | "users" | "health";

const pages: Array<{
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

const guardrails = [
  "默认脱敏 Mock，不暴露真实产品创意",
  "前端不保存密钥、Token、数据库密码",
  "Real 模式先只接安全读接口"
] as const;

function formatTime(value: string) {
  return new Intl.DateTimeFormat("zh-CN", {
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    month: "2-digit"
  }).format(new Date(value));
}

function statusLabel(status: string) {
  const labels: Record<string, string> = {
    active: "活跃",
    approved: "已通过",
    degraded: "降级",
    dismissed: "已驳回",
    down: "异常",
    flagged: "需复核",
    high: "高",
    in_review: "处理中",
    limited: "限制中",
    low: "低",
    medium: "中",
    mock: "演示",
    open: "待处理",
    pending: "待审核",
    rejected: "已拒绝",
    resolved: "已解决",
    suspended: "已暂停",
    up: "正常"
  };
  return labels[status] ?? status;
}

function LoginView({ onEnter }: { onEnter: () => void }) {
  const apiMode = import.meta.env.VITE_API_MODE ?? "mock";

  return (
    <main className="console-shell">
      <section className="hero-card login-hero" aria-labelledby="hero-title">
        <div className="hero-copy">
          <div className="hero-kicker">
            <span className="eyebrow">ContentOps Console</span>
            <span className="kicker-line" />
            <span>UGC Admin MVP</span>
          </div>

          <h1 className="hero-title" id="hero-title">
            <span>通用内容运营</span>
            <span>管理后台</span>
          </h1>

          <p>
            当前版本用于快速完成后台管理系统演示闭环：先以脱敏 Mock 数据走通页面，
            再通过 Node.js BFF 接入真实健康检查。
          </p>

          <div className="hero-actions" aria-label="当前运行信息">
            <span className="status-pill">前端端口 3001</span>
            <span className="status-pill accent">API 模式 {apiMode}</span>
            <span className="status-pill quiet">演示数据脱敏</span>
          </div>
        </div>

        <aside className="principle-panel login-panel" aria-label="演示登录">
          <div className="panel-heading">
            <span className="signal-dot" />
            <strong>演示工作台</strong>
          </div>
          <p className="panel-copy">{DEMO_NOTICE}</p>
          <button className="primary-action" type="button" onClick={onEnter}>
            进入演示后台
          </button>
          <ul>
            {guardrails.map((item) => (
              <li key={item}>{item}</li>
            ))}
          </ul>
        </aside>
      </section>
    </main>
  );
}

function DashboardPage({
  dashboard,
  reports
}: Pick<AdminDataSet, "dashboard" | "reports">) {
  const metrics = [
    ["内容总量", dashboard.contentTotal.toLocaleString("zh-CN"), "Content"],
    ["待审核", dashboard.contentPending.toString(), "Pending"],
    ["待处理举报", dashboard.openReports.toString(), "Reports"],
    ["高风险内容", dashboard.riskHighCount.toString(), "Risk"]
  ];

  return (
    <div className="page-stack">
      <div className="metric-grid">
        {metrics.map(([label, value, hint]) => (
          <article className="metric-card" key={label}>
            <span>{hint}</span>
            <strong>{value}</strong>
            <p>{label}</p>
          </article>
        ))}
      </div>

      <section className="content-panel">
        <div className="panel-title">
          <div>
            <span>Queue</span>
            <h2>今日优先处理</h2>
          </div>
          <em>SLA {dashboard.reviewSlaHours}h</em>
        </div>
        <div className="review-list">
          {reports.map((report) => (
            <article className="review-item" key={report.id}>
              <div>
                <strong>{report.reason}</strong>
                <p>{report.summary}</p>
              </div>
              <span className={`badge risk-${report.priority}`}>
                {statusLabel(report.priority)}
              </span>
            </article>
          ))}
        </div>
      </section>
    </div>
  );
}

function ContentPage({ contents }: Pick<AdminDataSet, "contents">) {
  return (
    <section className="content-panel">
      <div className="panel-title">
        <div>
          <span>Content Review</span>
          <h2>内容审核队列</h2>
        </div>
        <em>演示数据</em>
      </div>
      <div className="data-table">
        <div className="table-row table-head">
          <span>内容</span>
          <span>作者</span>
          <span>风险</span>
          <span>状态</span>
          <span>更新时间</span>
        </div>
        {contents.map((item) => (
          <div className="table-row" key={item.id}>
            <span>
              <strong>{item.title}</strong>
              <small>{item.excerpt}</small>
            </span>
            <span>{item.authorAlias}</span>
            <span className={`badge risk-${item.riskLevel}`}>
              {statusLabel(item.riskLevel)}
            </span>
            <span className={`badge status-${item.status}`}>
              {statusLabel(item.status)}
            </span>
            <span>{formatTime(item.updatedAt)}</span>
          </div>
        ))}
      </div>
    </section>
  );
}

function ReportsPage({ reports }: Pick<AdminDataSet, "reports">) {
  return (
    <div className="ticket-grid">
      {reports.map((ticket) => (
        <article className="ticket-card" key={ticket.id}>
          <div className="ticket-head">
            <span className={`badge risk-${ticket.priority}`}>
              {statusLabel(ticket.priority)}
            </span>
            <small>{ticket.id}</small>
          </div>
          <h2>{ticket.reason}</h2>
          <p>{ticket.summary}</p>
          <dl>
            <div>
              <dt>处理建议</dt>
              <dd>{ticket.handlingSuggestion}</dd>
            </div>
            <div>
              <dt>状态</dt>
              <dd>{statusLabel(ticket.status)}</dd>
            </div>
          </dl>
        </article>
      ))}
    </div>
  );
}

function UsersPage({ users }: Pick<AdminDataSet, "users">) {
  return (
    <section className="content-panel">
      <div className="panel-title">
        <div>
          <span>User Ops</span>
          <h2>脱敏用户列表</h2>
        </div>
        <em>无真实隐私</em>
      </div>
      <div className="user-grid">
        {users.map((user) => (
          <article className="user-card" key={user.id}>
            <div className="avatar-mark">{user.displayName.slice(-2)}</div>
            <div>
              <strong>{user.displayName}</strong>
              <p>{user.maskedPhone}</p>
            </div>
            <span className={`badge status-${user.accountStatus}`}>
              {statusLabel(user.accountStatus)}
            </span>
            <small>{user.riskTags.join(" / ")}</small>
          </article>
        ))}
      </div>
    </section>
  );
}

function HealthPage({
  auditLogs,
  health
}: Pick<AdminDataSet, "auditLogs" | "health">) {
  return (
    <div className="page-stack">
      <section className="content-panel">
        <div className="panel-title">
          <div>
            <span>System Probe</span>
            <h2>系统健康检查</h2>
          </div>
          <em>{statusLabel(health.status)}</em>
        </div>
        <div className="probe-grid">
          {health.probes.map((probe) => (
            <article className="probe-card" key={probe.name}>
              <span className={`probe-dot status-${probe.status}`} />
              <strong>{probe.name}</strong>
              <p>{probe.detail}</p>
              <em>{statusLabel(probe.status)}</em>
            </article>
          ))}
        </div>
      </section>

      <section className="content-panel compact-panel">
        <div className="panel-title">
          <div>
            <span>Audit Preview</span>
            <h2>最近操作记录</h2>
          </div>
        </div>
        {auditLogs.map((log) => (
          <div className="audit-line" key={log.id}>
            <span>{log.event}</span>
            <strong>{log.requestId}</strong>
            <em>{formatTime(log.time)}</em>
          </div>
        ))}
      </section>
    </div>
  );
}

function renderPage(activePage: PageKey, data: AdminDataSet) {
  switch (activePage) {
    case "content":
      return <ContentPage contents={data.contents} />;
    case "reports":
      return <ReportsPage reports={data.reports} />;
    case "users":
      return <UsersPage users={data.users} />;
    case "health":
      return <HealthPage auditLogs={data.auditLogs} health={data.health} />;
    case "dashboard":
    default:
      return <DashboardPage dashboard={data.dashboard} reports={data.reports} />;
  }
}

function AppShell({
  activePage,
  data,
  dataSource,
  isLoadingData,
  onChangePage,
  onLogout
}: {
  activePage: PageKey;
  data: AdminDataSet;
  dataSource: DataSource;
  isLoadingData: boolean;
  onChangePage: (page: PageKey) => void;
  onLogout: () => void;
}) {
  const active = pages.find((page) => page.key === activePage) ?? pages[0];
  const sourceLabel =
    dataSource === "bff" ? "BFF Mock API" : "Local Mock Fallback";

  return (
    <main className="admin-layout">
      <aside className="sidebar">
        <div className="brand-block">
          <span className="brand-mark">CO</span>
          <div>
            <strong>ContentOps</strong>
            <small>Console</small>
          </div>
        </div>

        <div className="nav-caption">运营工作台</div>
        <nav className="side-nav" aria-label="后台导航">
          {pages.map((page) => (
            <button
              className={page.key === activePage ? "nav-item active" : "nav-item"}
              key={page.key}
              type="button"
              onClick={() => onChangePage(page.key)}
            >
              <span className="nav-icon">{page.icon}</span>
              <div className="nav-copy">
                <strong>{page.label}</strong>
                <small>{page.description}</small>
              </div>
              <span className="nav-marker">{page.marker}</span>
            </button>
          ))}
        </nav>

        <div className="sidebar-footer">
          <span className="signal-dot" />
          <div>
            <strong>Mock Safe</strong>
            <small>演示数据已脱敏</small>
          </div>
        </div>
      </aside>

      <section className="workspace">
        <header className="topbar">
          <div>
            <span className="eyebrow">Mock-first Admin Workspace</span>
            <h1>{active.label}</h1>
            <p>{active.description}，当前页面数据均为脱敏演示内容。</p>
          </div>
          <div className="topbar-actions">
            <span className="status-pill quiet">
              {isLoadingData ? "同步中" : sourceLabel}
            </span>
            <button className="ghost-action" type="button" onClick={onLogout}>
              退出演示
            </button>
          </div>
        </header>

        {renderPage(activePage, data)}
      </section>
    </main>
  );
}

export function App() {
  const [isLoggedIn, setIsLoggedIn] = useState(false);
  const [activePage, setActivePage] = useState<PageKey>("dashboard");
  const [adminData, setAdminData] = useState<AdminDataSet>(fallbackAdminData);
  const [dataSource, setDataSource] = useState<DataSource>("local-mock");
  const [isLoadingData, setIsLoadingData] = useState(false);

  useEffect(() => {
    if (!isLoggedIn) {
      return;
    }

    let isMounted = true;
    setIsLoadingData(true);

    loadAdminData()
      .then((result) => {
        if (!isMounted) {
          return;
        }
        setAdminData(result.data);
        setDataSource(result.source);
      })
      .finally(() => {
        if (isMounted) {
          setIsLoadingData(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, [isLoggedIn]);

  if (!isLoggedIn) {
    return <LoginView onEnter={() => setIsLoggedIn(true)} />;
  }

  return (
    <AppShell
      activePage={activePage}
      data={adminData}
      dataSource={dataSource}
      isLoadingData={isLoadingData}
      onChangePage={setActivePage}
      onLogout={() => setIsLoggedIn(false)}
    />
  );
}
