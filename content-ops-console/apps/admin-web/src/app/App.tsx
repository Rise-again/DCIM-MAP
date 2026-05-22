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
  type AdminDataSet,
  type DataSource
} from "../services/api";
import { loadCurrentSession, loginAdmin, logoutAdmin } from "../services/authClient";
import type { PageKey, SimulateAction } from "./types";

function renderPage(
  activePage: PageKey,
  data: AdminDataSet,
  onSimulate: SimulateAction
) {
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
          onSimulate={onSimulate}
        />
      );
    case "dashboard":
    default:
      return (
        <DashboardPage
          dashboard={data.dashboard}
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
  const [actionNotice, setActionNotice] = useState("");

  function handleSimulateAction(message: string) {
    setActionNotice(`${message} 这是演示级轻操作，不会写入真实后端。`);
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
    } catch (error) {
      setLoginError(error instanceof Error ? error.message : "登录失败，请检查配置。");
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
  }

  useEffect(() => {
    if (!authSession) {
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
      dataSource={dataSource}
      isLoadingData={isLoadingData}
      notice={actionNotice}
      onChangePage={setActivePage}
      onLogout={handleLogout}
    >
      {renderPage(activePage, adminData, handleSimulateAction)}
    </AppShell>
  );
}
