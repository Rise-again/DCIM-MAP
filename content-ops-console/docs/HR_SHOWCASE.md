# ContentOps Console 项目展示

## 一句话介绍

ContentOps Console 是一个通用内容运营管理后台，面向内容审核、举报处理、用户状态管理和系统健康监控场景，支持脱敏演示数据与安全只读接口联调。

## 演示信息

- 演示地址：`<演示地址，面试前手动填写>`
- 前端路径：`/ops-console/`
- API 路径：`/ops-api/`
- 数据说明：页面中的业务列表为脱敏演示数据，不代表真实用户数据。

## 技术栈

- Frontend: React, TypeScript, Vite, HTML, CSS.
- BFF: Node.js, Express.
- Deployment: Docker, Nginx reverse proxy, Linux systemd.
- Engineering: Mock/Real API adapter, shared TypeScript types, redacted demo data.

## 可展示页面

- 仪表盘：运营指标、待处理事项、服务状态概览。
- 内容管理：内容审核队列、风险等级、审核状态。
- 举报处理：工单列表、优先级、处理建议。
- 用户管理：脱敏用户信息、状态标签、风险标记。
- 系统健康：BFF、后端、数据库、对象存储健康状态展示。

## 项目亮点

- 快速交付：从需求拆解到公网可访问后台，按小步验收推进。
- 工程分层：前端、BFF、真实后端边界清晰，浏览器不保存后端密钥。
- 稳定演示：Mock-first，保证 HR 演示时页面可稳定打开。
- 安全边界：真实能力先接只读健康检查，危险写操作保持模拟并明确标注。
- 云端部署：通过 Nginx 路径隔离新增后台，不影响已有服务。

## 可信边界说明

第一版重点是可演示、可部署、可解释的后台 MVP。页面中的审核、标记、跟进按钮为前端模拟操作；真实后端联调范围目前限定为系统健康检查。
