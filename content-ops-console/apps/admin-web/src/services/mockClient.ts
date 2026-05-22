import { fallbackAdminData } from "../mocks/adminMocks";
import type { AdminDataSet } from "./types";

export async function loadMockData(): Promise<AdminDataSet> {
  return fallbackAdminData;
}

export const mockClient = {
  load: loadMockData
};
