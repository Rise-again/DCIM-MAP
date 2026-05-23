# Interview Notes

Use this file as the entry point for HR-facing and interview-facing material.
Keep wording generic and avoid internal product names, unreleased ideas, real
phone numbers, real server addresses, and real secrets.

## Project Summary

ContentOps Console is a general content operations admin system built with
React, TypeScript, Node.js, Express, and CSS. It demonstrates dashboard
overview, content review, report handling, user status management, and system
health monitoring. Round 2 adds a login shell, protected BFF data APIs,
filtering, simulated audit records, refreshable health checks, and dashboard
trend signals.

## Public Demo

- Demo URL: `<演示地址，面试前手动填写>`
- Public web path: `/ops-console/`
- Public BFF path: `/ops-api/`
- Demo data: redacted sample data.
- Real integration: safe read-only health check through BFF.
- Write boundary: review, follow-up, and user operations are simulated and do
  not mutate a real backend.

## Highlights

- Built a React + TypeScript admin web app with a stable five-page structure.
- Designed a Mock/Real API adapter so demos stay reliable while real read-only
  health checks can be verified through the BFF.
- Used Node.js / Express as a BFF to isolate backend configuration and keep
  secrets away from the browser.
- Added a single-admin login shell and protected BFF data APIs to make the demo
  closer to a real admin workflow without claiming full RBAC.
- Added filtering, empty states, simulated audit records, and dashboard trend
  signals to make the five pages more credible for interviews.
- Deployed the admin web and BFF on a cloud server with Docker/Nginx path
  isolation, avoiding impact on the existing backend.
- Kept write-like actions as clearly labeled front-end simulations in the first
  version to avoid unsafe operations.

## Related Files

- `HR_SHOWCASE.md`: a short HR-facing project page.
- `RESUME_BULLETS.md`: resume bullets and project wording.
- `INTERVIEW_SCRIPT.md`: 1-minute and 3-minute spoken explanations.
- `DEMO_CHECKLIST.md`: pre-interview demo checklist.
