package com.mapphotoapp.backend

val openApiYaml = """
openapi: 3.0.3
info:
  title: 留迹 Backend API
  version: 0.6.4
  description: 账号注册登录管理、社群接口、阶段 6 稳定性加固、阶段 6.3 隐私/注销能力与阶段 6.4 社群分页一致性能力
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
                deviceId:
                  type: string
                  description: Android 端本地生成并长期保存的设备 UUID，用于限流和风控。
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
                deviceId:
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
                deviceId:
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
                deviceId:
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
    delete:
      summary: 注销当前账号并撤销所有会话
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 账号已注销，资料已脱敏，session 已撤销，清理任务已入队
        '401':
          description: 未登录或 token 无效
  /users/{id}:
    get:
      summary: 获取公开用户资料
      security:
        - bearerAuth: []
      parameters:
        - name: id
          in: path
          required: true
          schema:
            type: string
      responses:
        '200':
          description: 返回昵称、头像、简介和公开统计，不返回手机号等敏感信息
        '404':
          description: 用户不存在或已注销
        '401':
          description: 未登录或 token 无效
  /sessions:
    get:
      summary: 获取当前用户的登录设备/会话列表
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 返回当前用户所有 session，包含当前 session 标记
  /sessions/{id}:
    delete:
      summary: 撤销指定登录 session
      security:
        - bearerAuth: []
      parameters:
        - name: id
          in: path
          required: true
          schema:
            type: string
      responses:
        '200':
          description: session 已撤销或原本不可用
  /uploads/images:
    post:
      summary: 上传社群图片到本地 MinIO
      description: 使用 multipart/form-data 上传 file 字段，返回可用于发帖的图片 URL。仅允许 jpg/jpeg、png、webp、gif，单文件不超过 8MB，单次仅允许 1 个文件。
      security:
        - bearerAuth: []
      requestBody:
        required: true
        content:
          multipart/form-data:
            schema:
              type: object
              required: [file]
              properties:
                file:
                  type: string
                  format: binary
      responses:
        '200':
          description: 上传成功，返回图片 URL、对象名、Bucket 和大小
        '400':
          description: 非图片、空文件、文件过大、文件数量过多或请求体过大
        '429':
          description: 上传过于频繁
  /posts:
    get:
      summary: 分页获取帖子流
      security:
        - bearerAuth: []
      parameters:
        - name: page
          in: query
          schema: { type: integer, default: 1 }
        - name: size
          in: query
          schema: { type: integer, default: 20 }
        - name: cursor
          in: query
          schema: { type: string }
          description: 新版游标分页；传 cursor 或 limit 时返回 nextCursor。
        - name: limit
          in: query
          schema: { type: integer, default: 20 }
      responses:
        '200':
          description: 返回 page/size 或 cursor/limit 分页帖子列表
    post:
      summary: 发布帖子
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 发布成功，返回帖子详情
        '429':
          description: 发帖过于频繁
  /posts/{id}:
    get:
      summary: 获取帖子详情
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 返回帖子详情
  /posts/{id}/comments:
    get:
      summary: 分页获取评论
      security:
        - bearerAuth: []
      parameters:
        - name: cursor
          in: query
          schema: { type: string }
        - name: limit
          in: query
          schema: { type: integer, default: 20 }
      responses:
        '200':
          description: 返回 page/size 或 cursor/limit 评论分页
    post:
      summary: 发表评论
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 评论成功
        '429':
          description: 评论过于频繁
  /posts/{id}/likes:
    post:
      summary: 点赞帖子
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 点赞成功
    delete:
      summary: 取消点赞帖子
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 取消点赞成功
  /comments/{id}/likes:
    post:
      summary: 点赞评论
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 点赞成功
    delete:
      summary: 取消点赞评论
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 取消点赞成功
  /reports:
    post:
      summary: 举报帖子或评论
      security:
        - bearerAuth: []
      responses:
        '200':
          description: 举报已记录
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
  <p>账号注册登录管理 + 社群接口 + 阶段 6 稳定性加固 + 阶段 6.3 隐私/注销能力 + 阶段 6.4 社群分页一致性能力。本地开发期验证码会返回在 <code>data.devCode</code>，方便验收。</p>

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
      <li><span class="method">GET / DELETE</span><code>/users/me</code> 获取当前用户或注销当前账号。</li>
      <li><span class="method">GET / DELETE</span><code>/sessions</code> 查看和撤销登录设备 session。</li>
    </ul>
    <p>验证码、手机号登录和模拟第三方登录均已加入基础限流，频繁请求会返回 <code>429</code>。</p>
  </div>

  <div class="card">
    <h2>社群接口</h2>
    <ul>
      <li><span class="method">POST</span><code>/uploads/images</code> 上传图片到本地 MinIO，返回可用于发帖的图片 URL。</li>
      <li><span class="method">POST</span><code>/posts</code> 发布文字和图片 URL 帖子。</li>
      <li><span class="method">GET</span><code>/posts?page=&size=</code> 分页获取帖子流。</li>
      <li><span class="method">GET</span><code>/posts/{id}</code> 获取帖子详情。</li>
      <li><span class="method">POST</span><code>/posts/{id}/comments</code> 发表评论。</li>
      <li><span class="method">GET</span><code>/posts/{id}/comments</code> 分页获取评论。</li>
      <li><span class="method">POST / DELETE</span><code>/posts/{id}/likes</code> 点赞或取消点赞帖子。</li>
      <li><span class="method">POST / DELETE</span><code>/comments/{id}/likes</code> 点赞或取消点赞评论。</li>
      <li><span class="method">POST</span><code>/reports</code> 举报帖子或评论。</li>
    </ul>
    <p>图片上传限制：仅允许 jpg/jpeg、png、webp、gif；单文件 8MB 内；单次只传 1 个文件；发帖最多 9 张图片。</p>
    <p>发帖、评论、点赞和上传均已加入基础限流，频繁操作会返回统一 JSON 错误。</p>
  </div>

  <div class="card">
    <h2>验收文档</h2>
    <p>账号接口按 <code>docs/STAGE_1_ACCEPTANCE.md</code> 和 <code>docs/STAGE_2_ACCEPTANCE.md</code> 验收；社群接口按 <code>docs/STAGE_3_ACCEPTANCE.md</code>、<code>docs/STAGE_4_ACCEPTANCE.md</code> 和 <code>docs/STAGE_6_4_ACCEPTANCE.md</code> 验收；稳定性加固按 <code>docs/STAGE_6_ACCEPTANCE.md</code> 验收。</p>
  </div>

  <p><a href="/openapi.yaml">查看 OpenAPI YAML</a></p>
</body>
</html>
""".trimIndent()
