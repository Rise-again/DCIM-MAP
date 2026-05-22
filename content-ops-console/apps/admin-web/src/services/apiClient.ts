import type { ApiResponse } from "../../../../packages/shared/src";

const apiMode = import.meta.env.VITE_API_MODE === "real" ? "real" : "mock";
const defaultBffBaseUrl = apiMode === "real" ? "" : "http://localhost:3002";
const bffBaseUrl = (
  import.meta.env.VITE_BFF_BASE_URL ?? defaultBffBaseUrl
).replace(/\/$/, "");
const bffApiPrefix = normalizePrefix(import.meta.env.VITE_BFF_API_PREFIX ?? "/api");

function normalizePrefix(value: string): string {
  const trimmed = value.trim();
  if (!trimmed) {
    return "";
  }
  return `/${trimmed.replace(/^\/+|\/+$/g, "")}`;
}

export async function requestApi<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const response = await fetch(`${bffBaseUrl}${bffApiPrefix}${path}`, {
    ...options,
    credentials: "include",
    headers: {
      Accept: "application/json",
      ...options.headers
    }
  });

  const payload = (await response.json().catch(() => null)) as ApiResponse<T> | null;

  if (!response.ok) {
    throw new Error(payload?.message || `BFF request failed: ${response.status}`);
  }

  if (!payload || payload.code !== "OK") {
    throw new Error(payload?.message || "BFF returned an error.");
  }

  return payload.data;
}

export async function requestData<T>(path: string): Promise<T> {
  return requestApi<T>(path);
}
