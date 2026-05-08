# 阶段 6.6 验收说明

阶段 6.6 聚焦运维、日志、健康检查与迁移纪律，目标是在阶段 6.5 的内容安全和上传链路基础上，补齐最小可运维闭环。

## 本阶段新增内容

- 后端接入 `X-Request-Id`，请求链路日志可按 `requestId` 串联。
- `/health` 同时检查 PostgreSQL 与 MinIO bucket 可达性，不再只回数据库状态。
- 对登录、登出、注销账号、撤销 session、删帖、举报、内容审核、举报处理等关键动作输出审计日志。
- 新增备份、恢复、迁移守卫脚本，明确日常运维和发布前检查动作。
- 新增 GitHub Actions 最小 CI，覆盖后端测试、Android 构建、Flyway 迁移守卫。

## 健康检查验收

本地启动 `docker-compose.yml` 后，访问 `GET /health`。

期望结果：

- `status=up` 时同时包含 `database=up` 与 `objectStorage=up` 或 `objectStorage=configured`
- 返回体包含 `requestId`
- 当 MinIO 不可访问时，接口降级为 `503`

## 日志与审计验收

检查后端日志，确认普通请求日志带 `requestId`，并且以下动作会输出独立审计行：

- `POST /auth/phone/login`
- `POST /auth/logout`
- `DELETE /users/me`
- `DELETE /sessions/{id}`
- `DELETE /posts/{id}`
- `POST /reports`
- `PATCH /admin/content/review`
- `PATCH /admin/reports/{id}`

要求：

- 不记录验证码、refresh token、手机号明文
- 审计日志至少包含 `event`、`requestId`、`path`、`outcome`

## 备份与恢复验收

使用 `tools/ops/backup_postgres.ps1` 与 `tools/ops/restore_postgres.ps1` 对运行中的 PostgreSQL 容器执行一次备份和恢复演练。

验收标准：

- 生成 `.sql.gz` 备份文件
- 恢复后 `/health` 为正常
- 核心表结构和基础数据可读

## 迁移纪律验收

执行：

```powershell
pwsh ./tools/ops/check_migration_guard.ps1
```

验收标准：

- 未发现 `drop column`、`alter column ... type` 等高风险直接变更时返回通过
- 如存在高风险迁移，脚本明确提示先备份再走双写或分阶段迁移

## CI 验收

推送代码后，GitHub Actions 应至少包含以下任务：

- `backend-test`
- `android-build`
- `migration-guard`

只要任一任务失败，本阶段代码不应作为稳定阶段存档。
