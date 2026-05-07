# 留迹云端部署说明

本目录用于阶段 5 云服务器部署。云端只开放 80/443，后端、PostgreSQL、MinIO 均通过 Docker 内部网络通信。

## 1. 上传后解压

```bash
mkdir -p ~/liujimap
cd ~/liujimap
unzip liujimap-deploy.zip
```

## 2. 配置环境变量

```bash
cp .env.cloud.example .env
nano .env
```

必须修改：

- `POSTGRES_PASSWORD`
- `JWT_SECRET`
- `MINIO_ROOT_PASSWORD`

## 3. 启动服务

```bash
docker compose -f docker-compose.cloud.yml --env-file .env up -d --build
```

## 4. 验收

```bash
docker compose -f docker-compose.cloud.yml --env-file .env ps
curl http://127.0.0.1/health
curl http://159.75.159.141/health
```

浏览器访问：

- `http://159.75.159.141/health`
- `http://159.75.159.141/docs`

## 5. 注意事项

- 不要在安全组开放 `5432`、`8080`、`9000`、`9001`。
- 当前是 IP + HTTP 测试部署；正式使用时需要域名和 HTTPS。
- `.env` 不要提交到 Git，也不要截图发到公共场合。

## 6. 备份和恢复

创建数据库备份：

```bash
chmod +x deploy/scripts/*.sh
deploy/scripts/backup-postgres.sh
```

备份文件会保存在 `backups/` 目录。若 `.env` 中设置了 `BACKUP_ENCRYPTION_PASSWORD`，备份会保存为加密的 `.sql.gz.enc` 文件。

恢复数据库：

```bash
deploy/scripts/restore-postgres.sh backups/postgres-YYYYmmdd-HHMMSS.sql.gz
# 加密备份：
deploy/scripts/restore-postgres.sh backups/postgres-YYYYmmdd-HHMMSS.sql.gz.enc
```

恢复会覆盖当前数据库内容，只在明确需要回滚或演练时执行。

## 7. 云端健康检查

```bash
deploy/scripts/verify-cloud.sh http://159.75.159.141
```
