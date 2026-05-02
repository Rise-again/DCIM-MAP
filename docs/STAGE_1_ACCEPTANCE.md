# 阶段 1 验收：账号系统后端本地跑通

本阶段只验收后端账号接口。Android App 对接后端属于阶段 2。

## 1. 启动服务

在项目根目录执行：

```powershell
docker compose up --build -d
```

验收：

- `http://localhost:8080/health` 返回 `code = OK`
- `data.database = up`
- `http://localhost:8080/docs` 可以打开

## 2. 手机号验证码注册/登录

发送验证码：

```powershell
$sms = Invoke-RestMethod -Uri http://localhost:8080/auth/sms/send `
  -Method Post `
  -ContentType 'application/json' `
  -Body '{"phone":"13800138000"}'

$code = $sms.data.devCode
$code
```

验收：

- 返回 `code = OK`
- `data.devCode` 是 6 位数字
- 60 秒内重复发送应返回 `SMS_TOO_FREQUENT`

登录或注册：

```powershell
$loginBody = @{
  phone = "13800138000"
  code = $code
  deviceName = "local-dev"
} | ConvertTo-Json

$login = Invoke-RestMethod -Uri http://localhost:8080/auth/phone/login `
  -Method Post `
  -ContentType 'application/json' `
  -Body $loginBody

$access = $login.data.accessToken
$refresh = $login.data.refreshToken
$login.data.user
```

验收：

- 首次手机号登录会自动创建用户
- 返回 `accessToken`
- 返回 `refreshToken`
- 返回用户 `id`、`phone`、`nickname`

## 3. 获取当前用户

```powershell
Invoke-RestMethod -Uri http://localhost:8080/users/me `
  -Headers @{ Authorization = "Bearer $access" }
```

验收：

- 返回 `code = OK`
- 返回当前登录用户资料

## 4. Refresh Token 刷新

```powershell
$refreshBody = @{ refreshToken = $refresh } | ConvertTo-Json

$refreshed = Invoke-RestMethod -Uri http://localhost:8080/auth/refresh `
  -Method Post `
  -ContentType 'application/json' `
  -Body $refreshBody

$newAccess = $refreshed.data.accessToken
$newRefresh = $refreshed.data.refreshToken
```

验收：

- 返回新的 `accessToken`
- 返回新的 `refreshToken`
- 旧 refresh token 被轮换，后续不应继续使用

## 5. 退出登录

```powershell
$logoutBody = @{ refreshToken = $newRefresh } | ConvertTo-Json

Invoke-RestMethod -Uri http://localhost:8080/auth/logout `
  -Method Post `
  -ContentType 'application/json' `
  -Body $logoutBody
```

退出后再次刷新：

```powershell
Invoke-RestMethod -Uri http://localhost:8080/auth/refresh `
  -Method Post `
  -ContentType 'application/json' `
  -Body $logoutBody
```

验收：

- 退出接口返回成功
- 退出后再次刷新应返回 `AUTH_INVALID_REFRESH_TOKEN`

## 6. 微信 / QQ 模拟授权绑定手机号

模拟微信授权：

```powershell
$oauth = Invoke-RestMethod -Uri http://localhost:8080/auth/oauth/mock `
  -Method Post `
  -ContentType 'application/json' `
  -Body '{"platform":"wechat"}'
```

再次获取手机号验证码，然后绑定：

```powershell
$sms2 = Invoke-RestMethod -Uri http://localhost:8080/auth/sms/send `
  -Method Post `
  -ContentType 'application/json' `
  -Body '{"phone":"13900139000"}'

$bindBody = @{
  platform = "wechat"
  providerOpenId = $oauth.data.providerOpenId
  phone = "13900139000"
  code = $sms2.data.devCode
  deviceName = "oauth-dev"
} | ConvertTo-Json

Invoke-RestMethod -Uri http://localhost:8080/auth/oauth/bind-phone `
  -Method Post `
  -ContentType 'application/json' `
  -Body $bindBody
```

验收：

- 第三方模拟授权不会直接登录
- 绑定手机号后才返回登录 token
- `oauth_accounts` 表有绑定记录

## 7. 错误码验收

必须能稳定返回以下错误码：

- 手机号格式错误：`PHONE_INVALID`
- 验证码错误：`CODE_INVALID`
- 验证码过期：`CODE_EXPIRED`
- 验证码发送太频繁：`SMS_TOO_FREQUENT`
- Refresh Token 无效或已撤销：`AUTH_INVALID_REFRESH_TOKEN`
- Access Token 无效：`AUTH_INVALID_TOKEN`
- 第三方平台不支持：`OAUTH_PLATFORM_INVALID`

## 8. 数据库验收

```powershell
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select count(*) as users from users;"
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select count(*) as sessions from user_sessions;"
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select provider, count(*) from oauth_accounts group by provider;"
```

验收：

- 手机号登录后 `users` 数量增长
- 登录后 `user_sessions` 数量增长
- 微信/QQ 模拟绑定后 `oauth_accounts` 有对应平台记录
