# Round 2 Plan

## Goal

Round 2 upgrades the first public demo from a static-friendly MVP into a more credible interview-ready admin console.

The focus is trust and engineering clarity:

- Keep the public story generic: ContentOps Console / UGC Admin Console.
- Enhance the existing Node.js BFF; do not add a second BFF.
- Add a real admin login shell and protect existing BFF data APIs.
- Keep business write actions simulated and clearly labeled.
- Improve filtering, session states, health monitoring, and interview materials.

## Hard Boundaries

- Do not expose internal product ideas, real server addresses, real phone numbers, or secrets.
- Do not connect real delete, ban, review-write, or user-status-write APIs in this round.
- Do not modify real backend business data.
- Do not claim complete RBAC, production moderation, or real production data.
- Browser code must never store backend secrets or direct backend admin credentials.

## Step Plan

1. Freeze Round 1 materials with a dedicated git commit.
2. Create this Round 2 execution document.
3. Create the backend integration map for future real API work.
4. Enhance the existing BFF with an auth shell: login, current admin, logout.
5. Connect the frontend login page to the BFF auth shell.
6. Protect BFF data APIs behind login.
7. Add frontend session, loading, expired-login, and API-failure states.
8. Add simulated action API and audit-log append flow.
9. Enhance content page search, filters, and empty state.
10. Enhance report page filters and simulated follow-up flow.
11. Enhance user page filters and redacted detail view.
12. Enhance health page refresh and degraded-state visibility.
13. Enhance dashboard overview with recent audits and simple trend signals.
14. Update interview, resume, and demo materials.
15. Run local acceptance: lint, build, diff check, sensitive scan, browser check.
16. Prepare cloud deployment update instructions and artifact checklist.
17. Final review and git archive.

## Acceptance Rules Per Step

Every step must end with:

- `git diff --check -- content-ops-console`
- Sensitive wording scan for real product terms, real IPs, phone numbers, and secrets.
- `npm run lint`
- `npm run build`
- A short check against this document before moving forward.

If a step only changes documents, the build still runs because docs and code must remain in a known good repository state.

## Round 2 Completion Criteria

- Unauthenticated users cannot access BFF admin data APIs.
- Authenticated users can load all five admin pages.
- Simulated actions produce visible audit records and never write to the real backend.
- Content, report, and user pages have basic filtering or search.
- Health page can refresh and shows BFF/upstream health clearly.
- Interview materials explain what is real, what is simulated, and what future backend integration requires.
