# Architecture

```text
Browser
  -> React + TypeScript Admin Web
      -> API Adapter
          -> Mock Mode: redacted demo data
          -> Real Mode: Node.js / Express BFF
              -> Existing backend safe read APIs
```

## Core Principles

- The browser only talks to the BFF path and never stores backend secrets.
- The API adapter is controlled by `VITE_API_MODE=mock|real`.
- Mock mode uses local redacted data and keeps demos stable.
- Real mode starts from safe read-only health checks.
- The BFF isolates backend configuration and returns degraded status instead of breaking the UI when an upstream service is unavailable.
- Public wording stays generic: ContentOps, UGC, content review, report handling, user status, and system health.

## Runtime Paths

```text
/ops-console/       Admin Web static assets
/ops-api/health     BFF health proxy
/health             Existing backend health endpoint
```

## Data Boundary

- Dashboard, content, report, user, and audit pages use redacted demo data in the first public demo.
- Write-like actions are front-end simulations and are labeled as simulations.
- Real integration is limited to safe health checks until write permissions and audit requirements are fully designed.
