import type { ReactNode } from "react";

import { DEMO_NOTICE } from "../../../../packages/shared/src";
import { guardrails, pages } from "../app/pageConfig";
import type { PageKey } from "../app/types";
import { activeApiMode, type DataSource } from "../services/api";

export function LoginView({ onEnter }: { onEnter: () => void }) {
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
            当前版本用于快速完成后台管理系统演示闭环：先以脱敏 Mock
            数据走通页面，再通过 Node.js BFF 接入真实健康检查。
          </p>

          <div className="hero-actions" aria-label="当前运行信息">
            <span className="status-pill">前端端口 3001</span>
            <span className="status-pill accent">API 模式 {activeApiMode}</span>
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

export function AppShell({
  activePage,
  children,
  dataSource,
  isLoadingData,
  notice,
  onChangePage,
  onLogout
}: {
  activePage: PageKey;
  children: ReactNode;
  dataSource: DataSource;
  isLoadingData: boolean;
  notice: string;
  onChangePage: (page: PageKey) => void;
  onLogout: () => void;
}) {
  const active = pages.find((page) => page.key === activePage) ?? pages[0];
  const sourceLabels: Record<DataSource, string> = {
    "mock-client": "Mock Client",
    "real-client": "Real Client",
    "real-client-fallback": "Real Fallback"
  };
  const sourceLabel = sourceLabels[dataSource];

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

        {notice ? (
          <div className="action-toast" role="status">
            {notice}
          </div>
        ) : null}

        {children}
      </section>
    </main>
  );
}
