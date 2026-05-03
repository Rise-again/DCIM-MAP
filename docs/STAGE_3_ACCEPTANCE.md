# 阶段 3 验收：社群后端本地跑通

本阶段只验收后端社群接口。Android 社群页面接入属于后续阶段。所有社群接口都必须使用 Bearer Token，未登录不能发帖、评论、点赞或举报。

## 1. 启动后端并确认迁移

在项目根目录执行：

```powershell
docker compose up --build -d backend
```

验收：

- `http://localhost:8080/health` 返回 `code = OK`
- `data.database = up`
- PostgreSQL 中存在 `posts`、`post_images`、`comments`、`likes`、`content_reports` 表

数据库检查：

```powershell
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "\dt"
```

## 2. 获取登录 Token

先按阶段 1 的流程发送验证码并登录，得到 `accessToken`。

验收：

- `/auth/phone/login` 返回 `accessToken`
- 后续社群接口使用请求头：`Authorization: Bearer <accessToken>`

## 3. 发布帖子

先上传图片：

```http
POST /uploads/images
Authorization: Bearer <accessToken>
Content-Type: multipart/form-data
```

字段：

- `file`：图片文件，开发期大小不超过 8MB。

验收：

- 返回 `code = OK`
- 返回 `url`
- MinIO 控制台 `http://localhost:9001` 中可以看到 `liujimap-dev` bucket 和上传对象
- 返回的 `url` 可以直接用于发帖图片元数据

调用：

```http
POST /posts
Authorization: Bearer <accessToken>
Content-Type: application/json
```

示例请求：

```json
{
  "content": "阶段3社群测试帖",
  "images": [
    {
      "url": "<上传接口返回的 url>",
      "width": 1080,
      "height": 1440,
      "sortOrder": 0
    }
  ],
  "latitude": 39.9042,
  "longitude": 116.4074
}
```

验收：

- 返回 `code = OK`
- 返回帖子 `id`
- `posts` 表新增记录
- `post_images` 表新增对应图片元数据

## 4. 帖子列表分页

调用：

```http
GET /posts?page=1&size=10
Authorization: Bearer <accessToken>
```

验收：

- 返回 `items`
- 返回 `page`、`size`、`hasMore`
- 不一次性返回全部数据
- 最新帖子排在前面

## 5. 帖子详情

调用：

```http
GET /posts/{id}
Authorization: Bearer <accessToken>
```

验收：

- 返回作者信息
- 返回图片列表
- 返回 `likeCount`
- 返回 `commentCount`
- 返回当前用户是否已点赞 `likedByMe`

## 6. 评论分页

发表评论：

```http
POST /posts/{id}/comments
Authorization: Bearer <accessToken>
Content-Type: application/json
```

```json
{
  "content": "这是一条阶段3测试评论"
}
```

获取评论：

```http
GET /posts/{id}/comments?page=1&size=10
Authorization: Bearer <accessToken>
```

验收：

- 评论成功写入 `comments` 表
- 帖子的 `comment_count` 增长
- 评论列表分页返回
- `parentId` 字段预留回复扩展

## 7. 点赞和取消点赞

点赞帖子：

```http
POST /posts/{id}/likes
Authorization: Bearer <accessToken>
```

取消点赞帖子：

```http
DELETE /posts/{id}/likes
Authorization: Bearer <accessToken>
```

点赞评论：

```http
POST /comments/{id}/likes
Authorization: Bearer <accessToken>
```

验收：

- 同一用户重复点赞不会重复增加数量
- 取消点赞后数量减少但不会小于 0
- `likes` 表有唯一约束，防止重复点赞

## 8. 举报

调用：

```http
POST /reports
Authorization: Bearer <accessToken>
Content-Type: application/json
```

```json
{
  "targetType": "post",
  "targetId": "<postId>",
  "reason": "阶段3举报接口测试"
}
```

验收：

- 返回 `status = pending`
- `content_reports` 表新增或更新记录
- 同一用户重复举报同一内容不会生成多条重复记录

## 阶段 3 完成标准

- 社群表结构全部由 Flyway 迁移创建。
- 图片上传接口可将图片写入本地 MinIO，并返回可用于发帖的 URL。
- 发帖、列表、详情、评论、点赞、取消点赞、举报接口均可通过 Postman/Swagger/PowerShell 验证。
- 所有社群接口都要求登录态。
- 列表和评论均支持分页。
- 点赞具备唯一约束，不会重复计数。
- 删除字段采用软删除预留，不做物理误删。
