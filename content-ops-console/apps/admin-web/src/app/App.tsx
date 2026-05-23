import type { AuthSession, LoginRequest } from "../../../../packages/shared/src";
import { useEffect, useState } from "react";

import { AppShell, LoginView } from "../components/Shell";
import { ContentPage } from "../pages/ContentPage";
import { DashboardPage } from "../pages/DashboardPage";
import { HealthPage } from "../pages/HealthPage";
import { ReportsPage } from "../pages/ReportsPage";
import { UsersPage } from "../pages/UsersPage";
import {
  fallbackAdminData,
  loadAdminData,
  loadHealthStatus,
  type AdminDataSet,
  type DataSource
} from "../services/api";
import { isUnauthorizedError } from "../services/apiClient";
import { loadCurrentSession, loginAdmin, logoutAdmin } from "../services/authClient";
import { recordSimulatedAction } from "../services/simulatedActionClient";
import type { PageKey, SimulateAction } from "./types";

function renderPage({
  activePage,
  data,
  healthNotice,
  isRefreshingHealth,
  onRefreshHealth,
  onSimulate
}: {
  activePage: PageKey;
  data: AdminDataSet;
  healthNotice: string;
  isRefreshingHealth: boolean;
  onRefreshHealth: () => void;
  onSimulate: SimulateAction;
}) {
  switch (activePage) {
    case "content":
      return <ContentPage contents={data.contents} onSimulate={onSimulate} />;
    case "reports":
      return <ReportsPage reports={data.reports} onSimulate={onSimulate} />;
    case "users":
      return <UsersPage onSimulate={onSimulate} users={data.users} />;
    case "health":
      return (
        <HealthPage
          auditLogs={data.auditLogs}
          health={data.health}
          healthNotice={healthNotice}
          isRefreshing={isRefreshingHealth}
          onRefresh={onRefreshHealth}
        />
      );
    case "dashboard":
    default:
      return (
        <DashboardPage
          auditLogs={data.auditLogs}
          dashboard={data.dashboard}
          health={data.health}
          onSimulate={onSimulate}
          reports={data.reports}
        />
      );
  }
}

export function App() {
  const [authSession, setAuthSession] = useState<AuthSession | null>(null);
  const [isCheckingSession, setIsCheckingSession] = useState(true);
  const [isLoggingIn, setIsLoggingIn] = useState(false);
  const [loginError, setLoginError] = useState("");
  const [activePage, setActivePage] = useState<PageKey>("dashboard");
  const [adminData, setAdminData] = useState<AdminDataSet>(fallbackAdminData);
  const [dataSource, setDataSource] = useState<DataSource>("mock-client");
  const [isLoadingData, setIsLoadingData] = useState(false);
  const [isRefreshingHealth, setIsRefreshingHealth] = useState(false);
  const [actionNotice, setActionNotice] = useState("");
  const [dataNotice, setDataNotice] = useState("");
  const [healthNotice, setHealthNotice] = useState("");

  async function handleSimulateAction(message: string) {
    setActionNotice("正在记录模拟操作审计。");

    try {
      const result = await recordSimulatedAction({
        action: `ui.${activePage}.simulated`,
        note: message,
        target: activePage
      });

      setAdminData((current) => ({
        ...current,
        auditLogs: [result.auditLog, ...current.auditLogs].slice(0, 12)
      }));
      setActionNotice(`${message} 已生成模拟审计记录，不会写入真实后端。`);
    } catch (error) {
      if (isUnauthorizedError(error)) {
        setAuthSession(null);
        setAdminData(fallbackAdminData);
        setDataSource("mock-client");
        setLoginError("登录已过期，请重新登录。");
        setActionNotice("");
        setDataNotice("");
        setHealthNotice("");
        return;
      }

      setActionNotice("模拟操作记录失败，请确认 BFF 服务可用；真实后端未被修改。");
    }
  }

  async function handleRefreshHealth() {
    setIsRefreshingHealth(true);
    setHealthNotice("正在刷新 BFF 与后端健康状态。");

    try {
      const result = await loadHealthStatus();
      setAdminData((current) => ({
        ...current,
        dashboard: {
          ...current.dashboard,
          healthStatus: result.health.status,
          lastUpdatedAt: result.health.checkedAt
        },
        health: result.health
      }));
      setDataSource(result.source);
      setHealthNotice(
        result.warning ??
          (result.health.status === "degraded"
            ? "健康检查返回降级状态，请稍后复核。"
            : "健康检查已刷新。")
      );
    } catch (error) {
      if (isUnauthorizedError(error)) {
        setAuthSession(null);
        setAdminData(fallbackAdminData);
        setDataSource("mock-client");
        setLoginError("登录已过期，请重新登录。");
        setActionNotice("");
        setDataNotice("");
        setHealthNotice("");
        return;
      }

      setHealthNotice("健康检查刷新失败，页面已保留最近一次可见状态。");
    } finally {
      setIsRefreshingHealth(false);
    }
  }

  useEffect(() => {
    let isMounted = true;

    loadCurrentSession()
      .then((session) => {
        if (isMounted && session) {
          setAuthSession(session);
        }
      })
      .finally(() => {
        if (isMounted) {
          setIsCheckingSession(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, []);

  async function handleLogin(credentials: LoginRequest) {
    setIsLoggingIn(true);
    setLoginError("");

    try {
      const session = await loginAdmin(credentials);
      setAuthSession(session);
      setDataNotice("");
      setHealthNotice("");
    } catch (error) {
      setLoginError(error instanceof Error ? error.message : "登录失败，请检查 BFF 配置。");
    } finally {
      setIsLoggingIn(false);
    }
  }

  async function handleLogout() {
    await logoutAdmin().catch(() => undefined);
    setAuthSession(null);
    setAdminData(fallbackAdminData);
    setDataSource("mock-client");
    setActivePage("dashboard");
    setActionNotice("");
    setDataNotice("");
    setHealthNotice("");
  }

  useEffect(() => {
    if (!authSession) {
      return;
    }

    let isMounted = true;
    setIsLoadingData(true);
    setDataNotice("正在从 BFF 读取后台数据，请稍候。");

    loadAdminData()
      .then((result) => {
        if (!isMounted) {
          return;
        }
        setAdminData(result.data);
        setDataSource(result.source);
        setDataNotice(result.warning ?? "");
      })
      .catch((error) => {
        if (!isMounted) {
          return;
        }

        if (isUnauthorizedError(error)) {
          setAuthSession(null);
          setAdminData(fallbackAdminData);
          setDataSource("mock-client");
          setLoginError("登录已过期，请重新登录。");
          setDataNotice("");
          setActionNotice("");
          setHealthNotice("");
          return;
        }

        setAdminData(fallbackAdminData);
        setDataSource("real-client-fallback");
        setDataNotice("数据加载失败，已保留脱敏演示数据，页面不会崩溃。");
      })
      .finally(() => {
        if (isMounted) {
          setIsLoadingData(false);
        }
      });

    return () => {
      isMounted = false;
    };
  }, [authSession]);

  if (!authSession) {
    return (
      <LoginView
        error={loginError}
        isCheckingSession={isCheckingSession}
        isSubmitting={isLoggingIn}
        onSubmit={handleLogin}
      />
    );
  }

  return (
    <AppShell
      activePage={activePage}
      adminName={authSession.admin.displayName}
      dataNotice={dataNotice}
      dataSource={dataSource}
      isLoadingData={isLoadingData}
      notice={actionNotice}
      onChangePage={setActivePage}
      onLogout={handleLogout}
    >
      {renderPage({
        activePage,
        data: adminData,
        healthNotice,
        isRefreshingHealth,
        onRefreshHealth: () => void handleRefreshHealth(),
        onSimulate: handleSimulateAction
      })}
    </AppShell>
  );
}
