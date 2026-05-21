# BFF Service

Node.js / Express Backend For Frontend 服务。

## 目标

- 本地端口固定为 `3002`。
- 对前端暴露统一的 `/api/*` 接口。
- 真实后端地址、管理密钥、会话密钥只放在服务端环境变量。
- 第一版优先代理真实后端 `/health`，危险写操作默认只做 Mock 或模拟。

## 计划接口

- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/health`
- `GET /api/dashboard`
- `GET /api/content`
- `PATCH /api/content/:id/review`
- `GET /api/reports`
- `PATCH /api/reports/:id/resolve`
- `GET /api/users`
- `GET /api/audit-logs`

## 当前已实现

- `GET /api/health`：BFF 自身健康检查，后续用于代理真实后端健康状态。
- `GET /api/dashboard`：仪表盘脱敏 Mock 数据。
- `GET /api/content`：内容审核队列脱敏 Mock 数据。
- `GET /api/reports`：举报工单脱敏 Mock 数据。
- `GET /api/users`：用户管理脱敏 Mock 数据。
- `GET /api/audit-logs`：操作日志脱敏 Mock 数据。
