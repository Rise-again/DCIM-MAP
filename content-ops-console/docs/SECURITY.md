# Security Notes

## Redaction Principles

- Do not include real phone numbers, real tokens, real database passwords, real object storage keys, or real server secrets.
- Do not include internal product names, unreleased product ideas, or private positioning.
- Mark sample data as demo data or redacted data.
- Keep real server addresses out of repository documents; fill demo URLs manually when sending material to HR.

## Operation Boundaries

- The first public demo does not call real delete or real restriction APIs.
- Review, handling, and tagging actions are mock or simulated unless clearly upgraded later.
- Real integration starts with safe read-only endpoints such as `/health`.
- BFF configuration remains server-side and is never bundled into the browser.
