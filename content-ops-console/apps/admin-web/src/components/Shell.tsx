import type { LoginRequest } from "../../../../packages/shared/src";
import type { FormEvent, ReactNode } from "react";
import { useState } from "react";

import { DEMO_NOTICE } from "../../../../packages/shared/src";
import { guardrails, pages } from "../app/pageConfig";
import type { PageKey } from "../app/types";
import { activeApiMode, type DataSource } from "../services/api";

export function LoginView({
  error,
  isCheckingSession,
  isSubmitting,
  onSubmit
}: {
  error: string;
  isCheckingSession: boolean;
  isSubmitting: boolean;
  onSubmit: (credentials: LoginRequest) => void;
}) {
  const [username, setUsername] = useState("admin");
  const [password, setPassword] = useState("");
  const isRealMode = activeApiMode === "real";

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    onSubmit({ password, username });
  }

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
            第二轮已接入 BFF 登录壳：浏览器只提交管理员凭据，密码和会话密钥只保留在
            BFF 服务端。当前仍是面试演示后台，不连接真实危险写操作。
          </p>

          <div className="hero-actions" aria-label="当前运行信息">
            <span className="status-pill">前端端口 3001</span>
            <span className="status-pill accent">API 模式 {activeApiMode}</span>
            <span className="status-pill quiet">
              {isRealMode ? "BFF 登录校验" : "本地演示登录"}
            </span>
          </div>
        </div>

        <aside className="principle-panel login-panel" aria-label="后台登录">
          <div className="panel-heading">
            <span className="signal-dot" />
            <strong>管理员登录</strong>
          </div>
          <p className="panel-copy">{DEMO_NOTICE}</p>

          {isCheckingSession ? (
            <div className="state-banner" role="status">
              正在检查已有登录会话。
            </div>
          ) : null}

          <form className="login-form" onSubmit={handleSubmit}>
            <label>
              <span>管理员账号</span>
              <input
                autoComplete="username"
                disabled={isCheckingSession || isSubmitting}
                type="text"
                value={username}
                onChange={(event) => setUsername(event.target.value)}
              />
            </label>

            <label>
              <span>管理员密码</span>
              <input
                autoComplete="current-password"
                disabled={isCheckingSession || isSubmitting}
                placeholder={isRealMode ? "请输入服务器配置的密码" : "本地演示可留空"}
                required={isRealMode}
                type="password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
              />
            </label>

            {error ? (
              <div className="form-error" role="alert">
                {error}
              </div>
            ) : null}

            <button
              className="primary-action"
              disabled={isCheckingSession || isSubmitting}
              type="submit"
            >
              {isCheckingSession
                ? "检查会话中"
                : isSubmitting
                  ? "登录中"
                  : "进入后台"}
            </button>
          </form>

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
  adminName,
  children,
  dataNotice,
  dataSource,
  isLoadingData,
  notice,
  onChangePage,
  onLogout
}: {
  activePage: PageKey;
  adminName: string;
  children: ReactNode;
  dataNotice: string;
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
            <strong>{adminName}</strong>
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
              退出登录
            </button>
          </div>
        </header>

        {dataNotice ? (
          <div
            className={
              dataSource === "real-client-fallback" ? "state-banner warning" : "state-banner"
            }
            role="status"
          >
            {dataNotice}
          </div>
        ) : null}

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
