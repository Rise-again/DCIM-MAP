import type { RequestHandler } from "express";

export const optionalDemoAuth: RequestHandler = (_req, res, next) => {
  res.locals.authMode = "demo";
  next();
};
