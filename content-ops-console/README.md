# ContentOps Console

通用内容运营管理后台，用于快速完成可演示、可部署、可写入简历的 Web 管理系统。

## 项目定位

本项目对外口径为“通用内容平台运营管理后台 / UGC Admin Console”，不暴露原 App 的真实业务创意。第一版优先完成可访问、可演示、可信的数据闭环：

- 前端使用 React + TypeScript + HTML/CSS 构建后台页面。
- BFF 使用 Node.js + Express 代理后端接口并隔离敏感配置。
- 默认使用脱敏 Mock 数据，保证 HR 演示稳定。
- Real 模式第一阶段只接安全读接口，例如系统健康检查。

## 第一阶段边界

必须完成：

- 登录页、仪表盘、内容管理、举报处理、用户管理、系统健康页。
- Mock/Real 双模式 API Adapter。
- Node.js BFF 基础接口。
- 云服务器部署说明和公网访问路径。

暂不完成：

- 真实删除、真实封禁等危险写操作。
- 完整 RBAC 权限系统。
- 与后台审核、运营、健康检查无关的完整业务功能。
- 为了凑技术栈强行加入不稳定 RN/Flutter 模块。

## 目录结构

```text
content-ops-console/
  apps/admin-web/
    src/app/              # 路由、布局、全局状态
    src/pages/            # Dashboard, Content, Reports, Users, Health
    src/components/       # Table, Card, Badge, EmptyState, Shell
    src/services/         # apiClient, mockClient, realClient
    src/mocks/            # 脱敏演示数据出口
    src/styles/           # tokens.css, layout.css, pages.css
  services/bff/
    src/routes/           # health, dashboard, content, reports, users
    src/adapters/         # backend adapter, mock adapter
    src/middleware/       # auth, error, audit
    src/config/           # env config
  packages/shared/
    src/types.ts          # 前后端共享类型
  docs/
    ARCHITECTURE.md
    DEPLOYMENT.md
    INTERVIEW_NOTES.md
```

## 执行顺序

1. 创建项目骨架。
2. 初始化前端。
3. 建立视觉基础。
4. 定义共享类型。
5. 写 Mock 数据。
6. 搭建 Node BFF。
7. 搭建前端 API Adapter，通过 `VITE_API_MODE=mock|real` 切换 mockClient / realClient。
8. 实现核心页面。
9. 真实健康检查联调。
10. 本地验收。
11. 云端部署。
12. 面试材料收口。

## 云端路径

- 前端静态资源：`/ops-console/`
- BFF 公网反代：`/ops-api/`
- 本地开发默认仍使用 `http://localhost:3001` 和 `http://localhost:3002/api/*`
