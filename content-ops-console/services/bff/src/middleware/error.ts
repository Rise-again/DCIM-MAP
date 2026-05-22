import type { ErrorRequestHandler, RequestHandler } from "express";

export const notFoundHandler: RequestHandler = (_req, res) => {
  res.status(404).json({
    code: "ERROR",
    message: "Route not found.",
    requestId: String(res.locals.requestId),
    timestamp: new Date().toISOString()
  });
};

export const errorHandler: ErrorRequestHandler = (error, _req, res, _next) => {
  const message = error instanceof Error ? error.message : "Unexpected server error.";

  res.status(500).json({
    code: "ERROR",
    message,
    requestId: String(res.locals.requestId),
    timestamp: new Date().toISOString()
  });
};
