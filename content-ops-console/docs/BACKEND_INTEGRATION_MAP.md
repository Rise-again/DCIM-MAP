# Backend Integration Map

This document describes where future real backend integration would connect.

Round 2 does not implement real business write operations. It only documents the expected interface boundaries and keeps public demo behavior safe.

## Current Round 2 Boundary

- Real: BFF auth shell, protected BFF routes, safe health checks, simulated action audit flow.
- Simulated: content review, report processing, user status changes, destructive actions.
- Not included: complete RBAC, real moderation writes, real user-status writes, production audit database.

## Auth APIs

### `POST /api/auth/login`

Purpose: authenticate a generic admin operator.

Expected request:

```json
{
  "username": "admin",
  "password": "configured-on-server"
}
```

Expected result:

- Sets a server-issued session or signed token.
- Returns redacted admin profile data.
- Does not expose backend secrets to the browser.

### `GET /api/auth/me`

Purpose: read the current authenticated admin profile.

Expected result:

- Returns admin id, display name, role label, and login status.
- Returns `401` when the session is missing or invalid.

### `POST /api/auth/logout`

Purpose: clear the current admin session.

Expected result:

- Invalidates the browser session.
- Does not affect any business data.

## Read APIs

### `GET /api/dashboard`

Purpose: dashboard metrics.

Future query options:

- date range
- business domain
- risk level

### `GET /api/content`

Purpose: content review list.

Future query options:

- page
- page size
- keyword
- status
- risk level

### `GET /api/reports`

Purpose: report ticket list.

Future query options:

- page
- page size
- status
- priority

### `GET /api/users`

Purpose: redacted user management list.

Future query options:

- page
- page size
- account status
- risk tag

### `GET /api/audit-logs`

Purpose: operation audit history.

Future query options:

- actor
- event
- target
- result
- date range

### `GET /api/health`

Purpose: BFF and upstream service health.

Expected probes:

- BFF
- backend
- database
- object storage

## Future Write APIs

These APIs are documented for future work only. Round 2 must not call them against a real backend.

### `PATCH /api/content/:id/review`

Purpose: apply a real content review decision.

Required before implementation:

- admin authentication
- RBAC permission check
- immutable audit log
- rollback or correction flow
- clear review status contract

### `PATCH /api/reports/:id/status`

Purpose: update a real report ticket status.

Required before implementation:

- admin authentication
- RBAC permission check
- handler identity
- audit log
- duplicate handling rule

### `PATCH /api/users/:id/status`

Purpose: update a real user account status.

Required before implementation:

- stricter permission level
- reason code
- audit log
- recovery path
- confirmation UX for risky actions

## Round 2 Simulated Write API

### `POST /api/simulated-actions`

Purpose: record demo-safe operator actions in the BFF layer.

Expected request:

```json
{
  "event": "record-follow-up",
  "target": "rpt_demo_9001",
  "message": "Recorded simulated follow-up"
}
```

Expected result:

- Appends a simulated audit item.
- Does not call real backend write APIs.
- Returns the new audit item and current audit list.

