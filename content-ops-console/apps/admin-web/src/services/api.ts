import type { ApiMode } from "../../../../packages/shared/src";
import { fallbackAdminData } from "../mocks/adminMocks";
import { mockClient } from "./mockClient";
import { realClient } from "./realClient";
import type { AdminDataSet, DataSource } from "./types";

export type { AdminDataSet, DataSource } from "./types";
export { fallbackAdminData };

export const activeApiMode: ApiMode =
  import.meta.env.VITE_API_MODE === "real" ? "real" : "mock";

export async function loadAdminData(): Promise<{
  data: AdminDataSet;
  source: DataSource;
}> {
  if (activeApiMode === "mock") {
    return {
      data: await mockClient.load(),
      source: "mock-client"
    };
  }

  try {
    return {
      data: await realClient.load(),
      source: "real-client"
    };
  } catch (error) {
    console.warn("Real API mode failed. Falling back to local mock data.", error);
    return {
      data: await mockClient.load(),
      source: "real-client-fallback"
    };
  }
}
