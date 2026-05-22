# Resume Bullets

## 项目名称

ContentOps Console - 通用内容运营管理后台

## 推荐简历描述

基于 React + TypeScript + Node.js/Express 开发通用内容运营管理后台，覆盖仪表盘、内容审核、举报处理、用户管理、系统健康检查等模块；通过 Mock/Real API Adapter 兼顾演示稳定性与真实服务联调，并将前端静态资源与 BFF 部署到云服务器，通过 Nginx 路径隔离实现公网访问。

## 简历 Bullet 版本

- 使用 React + TypeScript + Vite 搭建内容运营后台，完成仪表盘、内容审核、举报处理、用户管理、系统健康等 5 个核心页面。
- 设计 Mock/Real 双模式 API Adapter，默认使用脱敏 Mock 数据保障演示稳定，Real 模式通过 BFF 接入安全只读健康检查。
- 使用 Node.js + Express 搭建 BFF 层，隔离真实后端地址和敏感配置，避免浏览器直接保存密钥或访问内部服务。
- 将后台前端与 BFF 部署到云服务器，通过 Docker/Nginx 路径隔离新增 `/ops-console/` 和 `/ops-api/`，不影响已有后端服务。
- 建立部署文档、安全边界说明和面试展示材料，明确演示数据、模拟操作和真实接口范围，提高项目可信度。

## 更偏工程化的说法

- 负责从 0 到 1 搭建 Web 管理后台工程结构，拆分 `app/pages/components/services/mocks/styles`，提升页面、数据源和样式维护性。
- 抽象前后端共享类型与 BFF adapter 层，降低 Mock 数据、真实健康检查和页面展示之间的耦合。
- 完成云端部署链路，包括生产构建、BFF systemd 托管、Nginx 反向代理、公网健康检查和浏览器验收。

## 面试中不要夸大的点

- 不要说已经实现完整权限系统。
- 不要说已经接入真实删除、真实封禁、真实审核写接口。
- 不要说页面数据都是真实生产数据。
- 可以说第一版真实联调范围是安全只读健康检查，业务操作在演示阶段保持模拟。
