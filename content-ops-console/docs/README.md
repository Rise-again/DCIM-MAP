# Docs

后台管理系统开发、部署与面试展示文档。

## Planning And Engineering

- `ARCHITECTURE.md`: system architecture and data boundaries.
- `DEPLOYMENT.md`: local build and cloud deployment steps.
- `SECURITY.md`: redaction, secret handling, and operation boundaries.

## Interview Materials

- `INTERVIEW_NOTES.md`: index and general interview notes.
- `HR_SHOWCASE.md`: HR-facing showcase page.
- `RESUME_BULLETS.md`: resume bullets and project wording.
- `INTERVIEW_SCRIPT.md`: spoken explanations for interview use.
- `DEMO_CHECKLIST.md`: pre-interview demo checklist.

## Round 2 Talking Points

- Admin login is a single-admin demo shell, not full RBAC.
- BFF data APIs are protected, while dangerous business writes remain simulated.
- Dashboard, filters, simulated audit records, and health checks are interview credibility features.
- HR-facing material must stay generic and must not include real server addresses, secrets, or internal product ideas.
