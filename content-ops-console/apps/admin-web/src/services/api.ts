import type { ApiMode, HealthStatus } from "../../../../packages/shared/src";
import { fallbackAdminData } from "../mocks/adminMocks";
import { isUnauthorizedError } from "./apiClient";
import { normalizeHealth, type BffHealthPayload } from "./healthMapper";
import { mockClient } from "./mockClient";
import { realClient } from "./realClient";
import type { AdminDataSet, DataSource } from "./types";
import { requestData } from "./apiClient";

export type { AdminDataSet, DataSource } from "./types";
export { fallbackAdminData };

export const activeApiMode: ApiMode =
  import.meta.env.VITE_API_MODE === "real" ? "real" : "mock";

function createDegradedHealth(detail: string): HealthStatus {
  return {
    checkedAt: new Date().toISOString(),
    environment: activeApiMode,
    isDemo: true,
    probes: [
      {
        detail,
        name: "BFF",
        status: "down"
      },
      {
        detail: "Backend status cannot be queried while BFF is unavailable.",
        name: "Backend",
        status: "degraded"
      },
      {
        detail: "Database status remains behind the backend boundary.",
        name: "Database",
        status: "degraded"
      },
      {
        detail: "Object storage status remains behind the backend boundary.",
        name: "Object Storage",
        status: "degraded"
      },
      {
        detail: "Safe degraded display is active.",
        name: "Guardrails",
        status: "mock"
      }
    ],
    service: "content-ops-bff",
    status: "degraded"
  };
}

export async function loadHealthStatus(): Promise<{
  health: HealthStatus;
  source: DataSource;
  warning?: string;
}> {
  if (activeApiMode === "mock") {
    return {
      health: {
        ...fallbackAdminData.health,
        checkedAt: new Date().toISOString()
      },
      source: "mock-client",
      warning: "当前为本地 Mock 模式，健康状态为脱敏演示内容。"
    };
  }

  try {
    const payload = await requestData<BffHealthPayload>("/health");
    return {
      health: normalizeHealth(payload),
      source: "real-client"
    };
  } catch (error) {
    if (isUnauthorizedError(error)) {
      throw error;
    }

    console.warn("BFF health check failed. Showing degraded health state.", error);
    return {
      health: createDegradedHealth("BFF health endpoint is currently unreachable."),
      source: "real-client-fallback",
      warning: "健康检查接口暂不可用，已显示降级状态，页面不会崩溃。"
    };
  }
}

export async function loadAdminData(): Promise<{
  data: AdminDataSet;
  source: DataSource;
  warning?: string;
}> {
  if (activeApiMode === "mock") {
    return {
      data: await mockClient.load(),
      source: "mock-client",
      warning: "当前为本地 Mock 模式，所有数据均为脱敏演示内容。"
    };
  }

  try {
    return {
      data: await realClient.load(),
      source: "real-client"
    };
  } catch (error) {
    if (isUnauthorizedError(error)) {
      throw error;
    }

    console.warn("Real API mode failed. Falling back to local mock data.", error);
    return {
      data: await mockClient.load(),
      source: "real-client-fallback",
      warning: "BFF 数据接口暂不可用，已降级展示脱敏演示数据。"
    };
  }
}
