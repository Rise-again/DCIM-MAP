import type { AuthSession, LoginRequest } from "../../../../packages/shared/src";
import { activeApiMode } from "./api";
import { requestApi } from "./apiClient";

export async function loginAdmin(credentials: LoginRequest): Promise<AuthSession> {
  if (activeApiMode === "mock") {
    return {
      admin: {
        displayName: "ContentOps Admin",
        id: credentials.username || "demo-admin",
        roleLabel: "ops-admin"
      },
      expiresAt: new Date(Date.now() + 8 * 60 * 60 * 1000).toISOString()
    };
  }

  return requestApi<AuthSession>("/auth/login", {
    body: JSON.stringify(credentials),
    headers: {
      "Content-Type": "application/json"
    },
    method: "POST"
  });
}

export async function loadCurrentSession(): Promise<AuthSession | null> {
  if (activeApiMode === "mock") {
    return null;
  }

  try {
    return await requestApi<AuthSession>("/auth/me");
  } catch {
    return null;
  }
}

export async function logoutAdmin(): Promise<void> {
  if (activeApiMode === "mock") {
    return;
  }

  await requestApi<{ loggedOut: true }>("/auth/logout", {
    method: "POST"
  });
}
