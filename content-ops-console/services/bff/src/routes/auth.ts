import { Router } from "express";

import type { EnvConfig } from "../config/env.js";
import { ok } from "../http/api-response.js";
import {
  createAdminProfile,
  createSessionToken,
  isAuthConfigured,
  readSessionFromRequest,
  SESSION_COOKIE_NAME,
  verifyPassword
} from "../middleware/auth.js";
import { getRequestId } from "../middleware/request-id.js";

interface LoginRequest {
  password: string;
  username: string;
}

function cookieOptions(config: EnvConfig) {
  return {
    httpOnly: true,
    maxAge: config.sessionHours * 60 * 60 * 1000,
    path: "/",
    sameSite: "lax" as const,
    secure: config.cookieSecure
  };
}

export function createAuthRouter(config: EnvConfig) {
  const router = Router();

  router.post("/login", (req, res) => {
    const requestId = getRequestId(res);
    const body = req.body as Partial<LoginRequest>;
    const username = typeof body.username === "string" ? body.username.trim() : "";
    const password = typeof body.password === "string" ? body.password : "";

    if (!isAuthConfigured(config)) {
      res.status(503).json({
        code: "ERROR",
        message: "Admin login is not configured on the BFF.",
        requestId,
        timestamp: new Date().toISOString()
      });
      return;
    }

    if (!verifyPassword(config, username, password)) {
      res.status(401).json({
        code: "ERROR",
        message: "Invalid admin credentials.",
        requestId,
        timestamp: new Date().toISOString()
      });
      return;
    }

    const admin = createAdminProfile(config);
    const token = createSessionToken(config, admin);
    const expiresAt = new Date(Date.now() + config.sessionHours * 60 * 60 * 1000).toISOString();

    res.cookie(SESSION_COOKIE_NAME, token, cookieOptions(config));
    res.json(ok({ admin, expiresAt }, requestId));
  });

  router.get("/me", (req, res) => {
    const requestId = getRequestId(res);
    const session = readSessionFromRequest(config, req.headers.cookie);

    if (!session) {
      res.status(401).json({
        code: "ERROR",
        message: "Authentication required.",
        requestId,
        timestamp: new Date().toISOString()
      });
      return;
    }

    res.json(
      ok(
        {
          admin: session.admin,
          expiresAt: new Date(session.exp * 1000).toISOString()
        },
        requestId
      )
    );
  });

  router.post("/logout", (_req, res) => {
    const requestId = getRequestId(res);
    res.clearCookie(SESSION_COOKIE_NAME, { path: "/" });
    res.json(ok({ loggedOut: true }, requestId));
  });

  return router;
}
