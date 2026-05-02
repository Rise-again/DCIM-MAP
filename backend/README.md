# 留迹后端服务

阶段 1 目标：在阶段 0 本地基础设施之上，跑通账号注册登录管理后端接口。当前仍是本地开发模式：短信、微信、QQ 均为模拟，但用户、会话、token 都真实写入 PostgreSQL。

## 本地运行

在项目根目录执行：

```powershell
docker compose up --build
```

服务地址：

- 后端 API：http://localhost:8080
- 健康检查：http://localhost:8080/health
- 接口文档：http://localhost:8080/docs
- OpenAPI YAML：http://localhost:8080/openapi.yaml
- MinIO 控制台：http://localhost:9001

## 环境变量

根目录提供 `.env.example`。开发期不复制也可以运行，`docker-compose.yml` 已提供默认值。

如果要自定义端口或密码：

```powershell
Copy-Item .env.example .env
```

然后修改 `.env`。

## 阶段 0 验收点

- `docker compose up --build` 可以启动 backend、postgres、minio。
- Flyway 会自动执行 `src/main/resources/db/migration` 下的 SQL 迁移。
- `/health` 返回统一 JSON 响应，并包含数据库状态。
- `/docs` 和 `/openapi.yaml` 可以访问。
- Android 不直连数据库，后续只通过 HTTPS API 调用后端。

## 阶段 1 账号接口

- `POST /auth/sms/send`：发送手机号验证码，开发期响应会返回 `data.devCode`。
- `POST /auth/phone/login`：手机号验证码注册/登录一体。
- `POST /auth/refresh`：刷新 Access Token，并轮换 Refresh Token。
- `POST /auth/logout`：撤销当前 Refresh Token。
- `POST /auth/oauth/mock`：模拟微信/QQ 授权。
- `POST /auth/oauth/bind-phone`：第三方账号绑定手机号并登录。
- `GET /users/me`：使用 `Authorization: Bearer <accessToken>` 获取当前用户。

详细验收步骤见根目录 `docs/STAGE_1_ACCEPTANCE.md`。
