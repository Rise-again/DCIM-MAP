# 服务器部署与手机联调清单

本文用于把当前版本部署到云服务器，并让 Android 手机通过无线网络访问服务器后台。

## 1. 服务器入口

当前测试服务器默认地址：

```text
http://159.75.159.141
```

服务器安全组只需要开放：

```text
80/tcp
```

不要开放 PostgreSQL、后端容器和 MinIO 内部端口：

```text
5432
8080
9000
9001
```

## 2. 服务器 .env 必填项

把 `.env.cloud.example` 复制为服务器上的 `.env`，至少修改这些值：

```text
POSTGRES_PASSWORD=强密码
JWT_SECRET=至少 32 位随机字符串
ADMIN_API_SECRET=至少 32 位随机字符串
MINIO_ROOT_PASSWORD=强密码
MINIO_PUBLIC_BASE_URL=http://159.75.159.141/minio
```

`MINIO_PUBLIC_BASE_URL` 必须是手机能访问到的公网地址。当前 Nginx 已把 `/minio/` 代理到 MinIO，因此这里使用 `http://服务器IP/minio`。

## 3. 启动服务器服务

在服务器项目目录执行：

```bash
docker compose -f docker-compose.cloud.yml --env-file .env up -d --build
docker compose -f docker-compose.cloud.yml --env-file .env ps
```

验收：

```bash
curl http://127.0.0.1/health
curl http://159.75.159.141/health
```

两个请求都应返回 `status=up`，并包含 `database=up` 与 `objectStorage=up` 或 `objectStorage=configured`。

## 4. Android 指向服务器

Android 端后端地址现在由 Gradle 参数控制，默认是：

```text
http://159.75.159.141
```

构建默认服务器包：

```powershell
.\gradlew.bat --no-daemon :app:assembleDebug
```

临时指定其他服务器地址：

```powershell
.\gradlew.bat --no-daemon :app:assembleDebug -PBACKEND_BASE_URL=http://你的服务器IP
```

也可以先设置环境变量：

```powershell
$env:BACKEND_BASE_URL="http://你的服务器IP"
.\gradlew.bat --no-daemon :app:assembleDebug
```

## 5. 手机无线验收

手机不需要连接电脑 USB，也不需要 `adb reverse`。手机只要能访问公网或与服务器在同一可达网络即可。

验收顺序：

```text
1. 手机浏览器打开 http://159.75.159.141/health
2. 安装新打包的 APK
3. App 里获取验证码
4. App 登录
5. 打开社群列表
6. 发布带图片的帖子
7. 确认帖子图片能在手机上显示
```

如果第 7 步图片不显示，优先检查服务器 `.env`：

```text
MINIO_PUBLIC_BASE_URL=http://159.75.159.141/minio
```

## 6. 后续正式化

当前方案是 IP + HTTP，适合测试联调。正式使用前应升级为：

```text
域名 + HTTPS
```

升级后同步调整：

```text
BACKEND_BASE_URL=https://你的域名
MINIO_PUBLIC_BASE_URL=https://你的域名/minio
```
