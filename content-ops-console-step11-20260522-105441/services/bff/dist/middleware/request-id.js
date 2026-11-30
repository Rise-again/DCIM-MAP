import { randomUUID } from "node:crypto";
export function requestId(req, res, next) {
    const incoming = req.header("x-request-id");
    const id = incoming && incoming.trim() ? incoming.trim() : randomUUID();
    res.locals.requestId = id;
    res.setHeader("x-request-id", id);
    next();
}
export function getRequestId(res) {
    return String(res.locals.requestId ?? randomUUID());
}
