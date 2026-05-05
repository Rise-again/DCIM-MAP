# 阶段 6 验收：稳定性与上线前加固

本阶段目标不是新增大功能，而是确认账号、社群、上传、云端部署在异常和边界情况下仍然可控。阶段 5 的域名、HTTPS、真实短信、微信/QQ 若尚未完成，本阶段先验收当前云端基础联通版能落地的加固项。

## 1. 限流策略

验收：

- 验证码发送过于频繁时返回 `SMS_RATE_LIMITED` 或 `SMS_TOO_FREQUENT`。
- 手机号登录或第三方绑定手机号频繁尝试时返回 `LOGIN_RATE_LIMITED`。
- 发帖过于频繁时返回 `POST_RATE_LIMITED`。
- 评论过于频繁时返回 `COMMENT_RATE_LIMITED`。
- 点赞/取消点赞高频操作时返回 `LIKE_RATE_LIMITED`。
- 图片上传过于频繁时返回 `UPLOAD_RATE_LIMITED`。
- 所有限流错误都使用统一 JSON 响应，并且 HTTP 状态码为 `429`。

## 2. 图片上传安全

验收：

- 只允许上传 `jpg/jpeg`、`png`、`webp`、`gif`。
- 非图片或不支持格式返回 `UPLOAD_IMAGE_TYPE_UNSUPPORTED`。
- 空文件返回 `UPLOAD_EMPTY`。
- 单文件超过 8MB 返回 `UPLOAD_TOO_LARGE`。
- multipart 请求超过 9MB 返回 `UPLOAD_REQUEST_TOO_LARGE`。
- 单次上传超过 1 个文件返回 `UPLOAD_TOO_MANY_FILES`。
- 帖子最多关联 9 张图片，超限返回 `POST_IMAGES_TOO_MANY`。

## 3. 敏感配置安全

验收：

- 云端 `.env` 不在 Git 仓库中。
- `.env.cloud.example` 只保留模板，不包含真实密码。
- 数据库密码、JWT Secret、MinIO 密码均来自环境变量。
- Android 客户端不保存数据库密码、MinIO 密码、短信 AccessKey、微信/QQ Secret。
- Git 工作区内不存在真实 `.env`、服务器密钥或数据库备份文件。

## 4. 数据库迁移验证

验收：

- 空数据库启动时，Flyway 能完整执行全部迁移。
- 已有测试数据的数据库重启时，Flyway 不重复执行已完成迁移。
- 迁移失败时后端容器不应静默成功，日志中能看到明确错误。

## 5. 备份恢复演练

在云服务器部署目录执行：

```bash
chmod +x deploy/scripts/*.sh
deploy/scripts/backup-postgres.sh
```

验收：

- `backups/` 目录下生成 `postgres-*.sql.gz`。
- 备份文件大小大于 0。
- 可在测试窗口执行恢复脚本：

```bash
deploy/scripts/restore-postgres.sh backups/postgres-YYYYmmdd-HHMMSS.sql.gz
```

- 恢复后 `/health` 正常，账号和社群基础数据可读。

## 6. 云端健康检查和日志

验收：

- `deploy/scripts/verify-cloud.sh http://159.75.159.141` 能返回容器状态和 `/health`。
- `docker compose -f docker-compose.cloud.yml --env-file .env ps` 中 `postgres` 为 healthy，`backend`、`nginx`、`minio` 为 running。
- 后端错误响应包含 `requestId`。
- 出现问题时可通过 `docker logs liujimap-backend` 查看后端日志。

## 7. Android 回归测试

验收：

- 手机不插数据线也能连接云端账号服务。
- 手机号注册/登录正常。
- 退出登录后重新进入登录页。
- 社群列表刷新正常。
- 发布纯文字帖子正常。
- 发布带图片帖子正常，图片可在帖子里显示。
- 评论、点赞、取消点赞正常。
- 断网或服务器停止时 App 有明确错误提示，不崩溃。

## 阶段 6 完成标准

- 限流、上传安全、备份恢复、健康检查、Android 回归测试全部通过。
- 云端部署说明、备份恢复说明和验收文档完整。
- 阶段 5 中未完成的域名、HTTPS、真实短信、微信/QQ 真实登录不得被标记为已完成，应继续作为阶段 5 后续项处理。
