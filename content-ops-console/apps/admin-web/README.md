# Admin Web

React + TypeScript 管理后台前端。

## 目标

- 本地开发端口固定为 `3001`。
- 默认使用 Mock 数据，保证演示稳定。
- 通过 `VITE_API_MODE=mock|real` 切换数据来源。
- 云端构建可用 `VITE_PUBLIC_BASE=/ops-console/` 指定子路径。
- 前端不保存任何后端密钥、数据库密码、对象存储密钥或真实 Token。

## 计划页面

- Login
- Dashboard
- Content
- Reports
- Users
- Health
- Audit Logs（可选加分项）

## 数据来源

前端页面通过 `src/services/api.ts` 统一读取数据：

- `VITE_API_MODE=mock`：使用本地脱敏 Mock 数据，不请求 BFF，保证演示稳定。
- `VITE_API_MODE=real`：通过 `VITE_BFF_BASE_URL` 和 `VITE_BFF_API_PREFIX` 指向的 BFF 读取数据。
- Real 模式如果 BFF 不可用，会回退到 shared 包中的本地脱敏 Mock 数据并标记为 fallback。
- 页面组件不直接保存密钥，不直接访问真实后端。
