# 阶段 2 验收：Android 对接后端登录

本阶段验收 Android App 是否真正调用本地后端账号接口。后端仍运行在电脑本地 `http://localhost:8080`。

## 1. 启动本地后端

在项目根目录执行：

```powershell
docker compose up --build -d backend
```

验收：

- 打开 `http://localhost:8080/health`
- 返回 `code = OK`
- `data.database = up`

## 2. 真机连接本地后端

如果用安卓真机调试，手机里的 `127.0.0.1` 指的是手机自己，不是电脑。

所以每次插上手机后，先执行：

```powershell
adb reverse tcp:8080 tcp:8080
```

如果你用的是本机 Android Studio 的 adb，可能路径是：

```powershell
D:\Android_studio\platform-tools\adb.exe reverse tcp:8080 tcp:8080
```

验收：

- 命令没有报错
- 手机 App 登录时不会提示“无法连接账号服务”

## 3. 手机号验证码

在 App 登录页：

1. 输入手机号，例如 `13800138000`
2. 点击“获取验证码”

验收：

- 页面提示 `验证码：xxxxxx（开发阶段后端返回）`
- 这个验证码来自后端 `/auth/sms/send`
- 60 秒内重复点击会提示发送太频繁

## 4. 手机号注册 / 登录

在 App 登录页：

1. 输入刚才返回的 6 位验证码
2. 点击“注册 / 登录”

验收：

- 首次手机号会自动创建账号
- 登录成功后进入 App 主界面
- 重新打开 App 时，如果 token 仍有效，应直接进入主界面
- 数据库 `users` 表会出现对应手机号
- 数据库 `user_sessions` 表会出现 session 记录

数据库检查：

```powershell
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select phone, created_at from users order by created_at desc limit 5;"
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select user_id, revoked_at, expires_at from user_sessions order by created_at desc limit 5;"
```

## 5. 微信 / QQ 模拟授权绑定手机号

在 App 登录页：

1. 切换到“微信 / QQ”
2. 点击微信登录或 QQ 登录
3. 进入绑定手机号页
4. 输入手机号
5. 点击获取验证码
6. 输入验证码并完成绑定

验收：

- 第三方按钮会先调用后端 `/auth/oauth/mock`
- 绑定手机号后调用 `/auth/oauth/bind-phone`
- 成功后进入 App 主界面
- 数据库 `oauth_accounts` 表出现 `wechat` 或 `qq` 记录

数据库检查：

```powershell
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select provider, provider_open_id, created_at from oauth_accounts order by created_at desc limit 5;"
```

## 6. Token 自动保存和刷新

验收方式：

1. 成功登录后，直接杀掉 App 进程
2. 重新打开 App

预期：

- 如果 Access Token 仍有效，直接进入主界面
- 如果 Access Token 过期但 Refresh Token 有效，App 会自动刷新后进入主界面
- 如果 Refresh Token 失效，App 回到登录页

## 7. 退出登录

在 App 主界面进入设置 / 我的页面，执行退出登录。

验收：

- App 回到登录页
- 本地 token 被清除
- 后端 `/auth/logout` 被调用
- 数据库对应 session 的 `revoked_at` 不为空

数据库检查：

```powershell
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select revoked_at, updated_at from user_sessions order by updated_at desc limit 5;"
```

## 8. 网络错误提示

关闭后端：

```powershell
docker compose stop backend
```

然后在 App 登录页点击“获取验证码”。

验收：

- App 不崩溃
- 页面提示无法连接账号服务

恢复后端：

```powershell
docker compose up -d backend
```

## 阶段 2 完成标准

- App 获取验证码调用真实后端，不再使用本地随机验证码。
- App 手机号注册/登录调用真实后端。
- App 微信/QQ 模拟登录和绑定手机号调用真实后端。
- token 保存到 Android 本地。
- App 启动会检查 token，已登录直接进入主界面。
- 退出登录会调用后端并清除本地 token。
- 网络错误、验证码错误、频繁发送都有友好提示。
