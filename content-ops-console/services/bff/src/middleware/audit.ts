import type { RequestHandler } from "express";

export const auditContext: RequestHandler = (req, res, next) => {
  res.locals.audit = {
    method: req.method,
    path: req.path,
    requestId: res.locals.requestId
  };
  next();
};
