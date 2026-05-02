package com.mapphotoapp.backend

val openApiYaml = """
openapi: 3.0.3
info:
  title: 留迹 Backend API
  version: 0.2.0
  description: 阶段 1：账号注册登录管理本地后端接口
servers:
  - url: http://localhost:8080
paths:
  /health:
    get:
      summary: 服务健康检查
      responses:
        '200':
          description: 服务和数据库正常
        '503':
          description: 数据库不可用或服务降级
  /auth/sms/send:
    post:
      summary: 发送手机号验证码
      description: 开发期会在响应 data.devCode 中返回验证码，正式接短信服务后移除。
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [phone]
              properties:
                phone:
                  type: string
                  example: '13800138000'
      responses:
        '200':
          description: 验证码已生成
        '400':
          description: 手机号格式错误
        '429':
          description: 发送太频繁
  /auth/phone/login:
    post:
      summary: 手机号验证码注册/登录一体
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [phone, code]
              properties:
                phone:
                  type: string
                code:
                  type: string
                deviceName:
                  type: string
      responses:
        '200':
          description: 注册或登录成功，返回用户和 token
        '400':
          description: 验证码错误、过期或参数错误
  /auth/refresh:
    post:
      summary: 刷新登录态
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [refreshToken]
              properties:
                refreshToken:
                  type: string
      responses:
        '200':
          description: 返回新的 access token 和 refresh token
        '401':
          description: Refresh Token 无效或已撤销
  /auth/logout:
    post:
      summary: 退出登录并撤销当前 refresh token
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [refreshToken]
              properties:
                refreshToken:
                  type: string
      responses:
        '200':
          description: 退出登录完成
  /auth/oauth/mock:
    post:
      summary: 模拟微信/QQ 授权
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [platform]
              properties:
                platform:
                  type: string
                  enum: [wechat, qq]
      responses:
        '200':
          description: 返回模拟第三方 openId
  /auth/oauth/bind-phone:
    post:
      summary: 第三方账号绑定手机号后完成注册/登录
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              required: [platform, providerOpenId, phone, code]
              properties:
                platform:
                  type: string
                  enum: [wechat, qq]
                providerOpenId:
                  type: string
                phone:
                  type: string
                code:
                  type: string
                deviceName:
                  type: string
      responses:
        '200':
          description: 绑定手机号并登录成功
  /users/me:
    get:
      summary: 获取当前登录用户资料
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 返回当前用户
        '401':
          description: 未登录或 token 无效
components:
  securitySchemes:
    bearerAuth:
      type: http
      scheme: bearer
      bearerFormat: JWT
  schemas:
    ApiResponse:
      type: object
      properties:
        code:
          type: string
        message:
          type: string
        data:
          nullable: true
        requestId:
          type: string
        timestamp:
          type: string
""".trimIndent()

val apiDocsHtml = """
<!doctype html>
<html lang="zh-CN">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>留迹 Backend API</title>
  <style>
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; margin: 40px; color: #0f172a; background: #f8fafc; }
    h1 { margin-bottom: 4px; }
    code { background: #eff6ff; border-radius: 6px; padding: 2px 6px; color: #1d4ed8; }
    .card { background: white; border: 1px solid #cbd5e1; border-radius: 12px; padding: 18px; margin: 14px 0; box-shadow: 0 8px 26px rgba(15, 23, 42, 0.06); }
    .method { display: inline-block; min-width: 54px; color: white; background: #2563eb; padding: 3px 8px; border-radius: 6px; font-size: 12px; text-align: center; margin-right: 8px; }
    a { color: #2563eb; }
    li { margin: 8px 0; }
  </style>
</head>
<body>
  <h1>留迹 Backend API</h1>
  <p>阶段 1：账号注册登录管理。本地开发期验证码会返回在 <code>data.devCode</code>，方便验收。</p>

  <div class="card">
    <h2>基础接口</h2>
    <p><span class="method">GET</span><code>/health</code> 服务健康检查，包含数据库状态。</p>
    <p><span class="method">GET</span><code>/openapi.yaml</code> OpenAPI 描述文件。</p>
  </div>

  <div class="card">
    <h2>账号接口</h2>
    <ul>
      <li><span class="method">POST</span><code>/auth/sms/send</code> 发送手机号验证码。</li>
      <li><span class="method">POST</span><code>/auth/phone/login</code> 手机号验证码注册/登录一体。</li>
      <li><span class="method">POST</span><code>/auth/refresh</code> 刷新 Access Token 并轮换 Refresh Token。</li>
      <li><span class="method">POST</span><code>/auth/logout</code> 撤销当前 Refresh Token。</li>
      <li><span class="method">POST</span><code>/auth/oauth/mock</code> 模拟微信/QQ 授权。</li>
      <li><span class="method">POST</span><code>/auth/oauth/bind-phone</code> 第三方账号绑定手机号并登录。</li>
      <li><span class="method">GET</span><code>/users/me</code> 使用 Bearer Token 获取当前用户。</li>
    </ul>
  </div>

  <div class="card">
    <h2>阶段 1 验收</h2>
    <p>按 <code>docs/STAGE_1_ACCEPTANCE.md</code> 执行手机号登录、刷新、退出登录、第三方模拟绑定和错误码验证。</p>
  </div>

  <p><a href="/openapi.yaml">查看 OpenAPI YAML</a></p>
</body>
</html>
""".trimIndent()
