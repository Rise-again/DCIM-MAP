import type { RequestHandler } from "express";
import { createHmac, timingSafeEqual } from "node:crypto";

import type { EnvConfig } from "../config/env.js";

export const SESSION_COOKIE_NAME = "content_ops_session";

export interface AdminProfile {
  displayName: string;
  id: string;
  roleLabel: "ops-admin";
}

interface SessionPayload {
  admin: AdminProfile;
  exp: number;
  iat: number;
}

export const optionalDemoAuth: RequestHandler = (_req, res, next) => {
  res.locals.authMode = "demo";
  next();
};

function base64UrlEncode(value: string): string {
  return Buffer.from(value, "utf8").toString("base64url");
}

function base64UrlDecode(value: string): string {
  return Buffer.from(value, "base64url").toString("utf8");
}

function sign(value: string, secret: string): string {
  return createHmac("sha256", secret).update(value).digest("base64url");
}

function safeEqual(left: string, right: string): boolean {
  const leftBuffer = Buffer.from(left);
  const rightBuffer = Buffer.from(right);

  if (leftBuffer.length !== rightBuffer.length) {
    return false;
  }

  return timingSafeEqual(leftBuffer, rightBuffer);
}

function parseCookies(header: string | undefined): Record<string, string> {
  if (!header) {
    return {};
  }

  return header.split(";").reduce<Record<string, string>>((cookies, part) => {
    const [rawName, ...rawValue] = part.trim().split("=");
    if (!rawName || rawValue.length === 0) {
      return cookies;
    }

    cookies[rawName] = decodeURIComponent(rawValue.join("="));
    return cookies;
  }, {});
}

export function isAuthConfigured(config: EnvConfig): boolean {
  return Boolean(config.adminPassword && config.sessionSecret);
}

export function verifyPassword(config: EnvConfig, username: string, password: string): boolean {
  if (!config.adminPassword || username !== config.adminUsername) {
    return false;
  }

  return safeEqual(password, config.adminPassword);
}

export function createAdminProfile(config: EnvConfig): AdminProfile {
  return {
    displayName: "ContentOps Admin",
    id: config.adminUsername,
    roleLabel: "ops-admin"
  };
}

export function createSessionToken(config: EnvConfig, admin: AdminProfile): string {
  if (!config.sessionSecret) {
    throw new Error("BFF session secret is not configured.");
  }

  const now = Math.floor(Date.now() / 1000);
  const payload: SessionPayload = {
    admin,
    exp: now + config.sessionHours * 60 * 60,
    iat: now
  };
  const encodedPayload = base64UrlEncode(JSON.stringify(payload));
  const signature = sign(encodedPayload, config.sessionSecret);

  return `${encodedPayload}.${signature}`;
}

export function readSessionToken(config: EnvConfig, token: string | undefined): SessionPayload | null {
  if (!token || !config.sessionSecret) {
    return null;
  }

  const [encodedPayload, signature] = token.split(".");
  if (!encodedPayload || !signature) {
    return null;
  }

  const expectedSignature = sign(encodedPayload, config.sessionSecret);
  if (!safeEqual(signature, expectedSignature)) {
    return null;
  }

  try {
    const payload = JSON.parse(base64UrlDecode(encodedPayload)) as SessionPayload;
    if (!payload.admin?.id || payload.exp < Math.floor(Date.now() / 1000)) {
      return null;
    }

    return payload;
  } catch {
    return null;
  }
}

export function readSessionFromRequest(
  config: EnvConfig,
  cookieHeader: string | undefined
): SessionPayload | null {
  const cookies = parseCookies(cookieHeader);
  return readSessionToken(config, cookies[SESSION_COOKIE_NAME]);
}

export function requireAdminSession(config: EnvConfig): RequestHandler {
  return (req, res, next) => {
    const session = readSessionFromRequest(config, req.headers.cookie);

    if (!session) {
      res.status(401).json({
        code: "ERROR",
        message: "Authentication required.",
        requestId: String(res.locals.requestId),
        timestamp: new Date().toISOString()
      });
      return;
    }

    res.locals.admin = session.admin;
    res.locals.authMode = "session";
    next();
  };
}
