# Demo Checklist

## Before Sending To HR

- Fill the demo URL manually in the message, not in repository files.
- Open `/ops-console/` in a desktop browser.
- Open `/ops-console/` in a phone browser.
- Open `/ops-api/health` and confirm JSON is returned.
- Open the existing backend health path and confirm it still works.
- Confirm login works with the configured demo admin account.
- Click each sidebar page: Dashboard, Content, Reports, Users, Health.
- On Dashboard, confirm metrics, trend signals, recent audit records, and health summary are visible.
- On Content, Reports, and Users, test one filter and one empty-state path.
- Confirm all sample data is labeled as demo or redacted data.
- Confirm write-like buttons create simulated audit messages and do not claim real writes.

## Demo Flow

1. Start from the dashboard and explain the system scope.
2. Switch to Content and explain review queue design.
3. Switch to Reports and explain ticket handling.
4. Switch to Users and explain redacted user status management.
5. Switch to Health and explain BFF/backend/database/object storage health display.
6. Mention the safety boundary: public demo uses redacted data, real read-only health checks, and simulated write-like actions.

## Red Flags To Avoid

- Do not say the demo data is production data.
- Do not show server `.env` files.
- Do not show internal product planning documents.
- Do not promise complete permission management if it is not implemented.
- Do not describe the single-admin login shell as full RBAC.
- Do not trigger destructive commands on the server during a live interview.
