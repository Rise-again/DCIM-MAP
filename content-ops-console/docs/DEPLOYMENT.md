# Deployment

This document is the Step 11 deployment guide for ContentOps Console. It avoids
real product details, real server addresses, and secret values.

## Target Shape

- Admin Web: static assets served under `/ops-console/`.
- BFF: Node.js service listens on `127.0.0.1:3002`.
- Public API path: Nginx exposes BFF through `/ops-api/`.
- Real backend: configured only in BFF environment variables.
- Secrets: never stored in browser code, screenshots, public notes, or Git.

## Build

```bash
cd content-ops-console
npm install
cp apps/admin-web/.env.production.example apps/admin-web/.env.production
npm run build
```

The web artifact is generated at:

```text
apps/admin-web/dist/
```

The BFF artifact is generated at:

```text
services/bff/dist/
```

## BFF Runtime Environment

Create `services/bff/.env` on the server. Do not commit this file.

```bash
PORT=3002
NODE_ENV=production
BFF_MODE=real
REAL_BACKEND_BASE_URL=
HEALTH_PROXY_TIMEOUT_MS=3000
ADMIN_API_SECRET=
BFF_SESSION_SECRET=
```

For local demo fallback, keep `BFF_MODE=mock`. For server integration, set
`BFF_MODE=real` and fill `REAL_BACKEND_BASE_URL` on the server only.

## Nginx Reverse Proxy

Use the template in `docs/cloud-deploy/nginx-content-ops.conf`, or copy this
location block. Replace only the static asset path with the actual server path.

```nginx
location /ops-console/ {
    alias /opt/content-ops-console/admin-web/;
    try_files $uri $uri/ /ops-console/index.html;
}

location /ops-api/ {
    proxy_pass http://127.0.0.1:3002/api/;
    proxy_http_version 1.1;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
}
```

The trailing slash in `proxy_pass http://127.0.0.1:3002/api/;` is intentional:
`/ops-api/health` is forwarded to the BFF route `/api/health`.

## Start BFF

Minimal start command:

```bash
cd /opt/content-ops-console
npm ci --omit=dev
npm run start -w @content-ops/bff
```

For a first cloud MVP, it is acceptable to keep the process under `systemd`,
`pm2`, or the existing server process manager. The acceptance point is a stable
JSON response from `/ops-api/health`.

The systemd template is available at:

```text
docs/cloud-deploy/content-ops-bff.service
```

The command checklist is available at:

```text
docs/cloud-deploy/SERVER_COMMANDS.md
```

## Acceptance

- Public `/ops-console/` opens in a mobile browser.
- Public `/ops-api/health` returns JSON.
- Health page displays BFF, backend, database, and media storage status.
- Mock and demo labels remain visible for non-real management actions.
- No real product name, real server IP, phone number, or secret value appears in
  the public bundle or documentation.
