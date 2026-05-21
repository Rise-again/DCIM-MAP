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
- 私聊、商城、真实好友关系等非后台核心能力。
- 为了凑技术栈强行加入不稳定 RN/Flutter 模块。

## 目录结构

```text
content-ops-console/
  apps/
    admin-web/        # React + TypeScript 管理后台前端
  services/
    bff/              # Node.js / Express BFF 服务
  packages/
    shared/           # 前后端共享类型、常量和工具
  docs/               # 架构、部署、面试说明等项目文档
```

## 执行顺序

1. 建立项目骨架和 README。
2. 初始化 `apps/admin-web`，固定本地端口 `3001`。
3. 初始化 `services/bff`，固定本地端口 `3002`。
4. 定义共享类型和脱敏 Mock 数据。
5. 实现后台五个核心页面。
6. 通过 BFF 接入真实后端 `/health`。
7. 构建并部署到云服务器，拿到公网 URL。

