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
  const [isLoggedIn, setIsLoggedIn] = useState(false);
  const [activePage, setActivePage] = useState<PageKey>("dashboard");
  const [adminData, setAdminData] = useState<AdminDataSet>(fallbackAdminData);
  const [dataSource, setDataSource] = useState<DataSource>("mock-client");
  const [isLoadingData, setIsLoadingData] = useState(false);
  const [actionNotice, setActionNotice] = useState("");

  function handleSimulateAction(message: string) {
    setActionNotice(`${message} 这是前端模拟轻操作，不会写入真实后端。`);
  }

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
      dataSource={dataSource}
      isLoadingData={isLoadingData}
      notice={actionNotice}
      onChangePage={setActivePage}
      onLogout={() => setIsLoggedIn(false)}
    >
      {renderPage(activePage, adminData, handleSimulateAction)}
    </AppShell>
  );
}
