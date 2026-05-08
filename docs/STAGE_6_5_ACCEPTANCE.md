# 阶段 6.5 验收说明：内容安全、图片生命周期与上传安全

本文件用于验收细分阶段 6.5，范围只包括：

- 图片上传不信任客户端，后端做二次校验。
- 帖子和评论具备审核状态。
- 被拒绝的内容可以被隐藏。
- 删除帖子时，相关图片进入清理队列。
- 用户更新头像时，旧头像进入清理队列。
- 举报可以由管理员处理为已处理或驳回。

## 一、验收前准备

启动本地服务：

```powershell
docker compose up -d --build
$BASE = "http://localhost:8080"
$ADMIN_SECRET = "local-dev-admin-secret"
```

如果本地 Docker 拉镜像失败，也可以只让 PostgreSQL 和 MinIO 用 Docker，后端用本机 Gradle 运行。验收时只看一个标准：

```powershell
Invoke-RestMethod -Uri "$BASE/health" | ConvertTo-Json -Depth 5
```

预期结果：

- `code = OK`
- `data.database = up`
- `data.objectStorage = configured`
- `data.stage = 6.5-content-upload-lifecycle`

## 二、登录并保存 Token

```powershell
$PHONE = "13900006501"
$DEVICE = [guid]::NewGuid().ToString()

$sms = Invoke-RestMethod -Method Post -Uri "$BASE/auth/sms/send" -ContentType "application/json" -Body (@{
  phone = $PHONE
  deviceId = $DEVICE
} | ConvertTo-Json)

$code = $sms.data.devCode

$login = Invoke-RestMethod -Method Post -Uri "$BASE/auth/phone/login" -ContentType "application/json" -Body (@{
  phone = $PHONE
  code = $code
  deviceName = "stage-6-5-local"
  deviceId = $DEVICE
} | ConvertTo-Json)

$access = $login.data.accessToken
$headers = @{ Authorization = "Bearer $access" }
```

预期结果：

- `$login.code = OK`
- `$access` 不为空

## 三、验收 1：伪装图片上传必须失败

创建一个假 jpg 文件：

```powershell
"not an image" | Set-Content -Path .\fake.jpg -Encoding ASCII

curl.exe -s -X POST "$BASE/uploads/images" `
  -H "Authorization: Bearer $access" `
  -F "file=@fake.jpg;type=image/jpeg"
```

预期结果：

- 返回 `UPLOAD_INVALID_IMAGE`
- 或返回 `UPLOAD_IMAGE_TYPE_MISMATCH`

这说明后端没有只相信 `image/jpeg`，而是真的检查了文件内容。

## 四、验收 2：帖子审核状态可用

创建帖子：

```powershell
$post = Invoke-RestMethod -Method Post -Uri "$BASE/posts" -Headers $headers -ContentType "application/json" -Body (@{
  content = "阶段6.5审核测试帖子"
  visibility = "public"
} | ConvertTo-Json)

$post.data.reviewStatus
```

预期结果：

- 默认本地模式返回 `approved`

管理员把帖子改成拒绝：

```powershell
$postId = $post.data.id

Invoke-RestMethod -Method Patch -Uri "$BASE/admin/content/review" -Headers @{
  "X-Admin-Secret" = $ADMIN_SECRET
} -ContentType "application/json" -Body (@{
  targetType = "post"
  targetId = $postId
  reviewStatus = "rejected"
  reason = "阶段6.5验收测试"
} | ConvertTo-Json)
```

重新查询帖子列表：

```powershell
$list = Invoke-RestMethod -Method Get -Uri "$BASE/posts?limit=20" -Headers $headers
$list.data.items.id -contains $postId
```

预期结果：

- 返回 `False`

这说明被拒绝的帖子已经从列表中隐藏。

## 五、验收 3：评论审核状态可用

创建另一个帖子和一条评论：

```powershell
$p2 = Invoke-RestMethod -Method Post -Uri "$BASE/posts" -Headers $headers -ContentType "application/json" -Body (@{
  content = "阶段6.5评论审核父帖子"
  visibility = "public"
} | ConvertTo-Json)

$comment = Invoke-RestMethod -Method Post -Uri "$BASE/posts/$($p2.data.id)/comments" -Headers $headers -ContentType "application/json" -Body (@{
  content = "待拒绝评论"
} | ConvertTo-Json)

$commentId = $comment.data.id
```

管理员把评论改成拒绝：

```powershell
Invoke-RestMethod -Method Patch -Uri "$BASE/admin/content/review" -Headers @{
  "X-Admin-Secret" = $ADMIN_SECRET
} -ContentType "application/json" -Body (@{
  targetType = "comment"
  targetId = $commentId
  reviewStatus = "rejected"
  reason = "阶段6.5验收测试"
} | ConvertTo-Json)
```

重新查询评论列表：

```powershell
$comments = Invoke-RestMethod -Method Get -Uri "$BASE/posts/$($p2.data.id)/comments?limit=20" -Headers $headers
$comments.data.items.id -contains $commentId
```

预期结果：

- 返回 `False`

这说明被拒绝的评论已经从评论列表中隐藏。

## 六、验收 4：删除帖子时图片进入清理队列

创建带图片信息的帖子：

```powershell
$p3 = Invoke-RestMethod -Method Post -Uri "$BASE/posts" -Headers $headers -ContentType "application/json" -Body (@{
  content = "阶段6.5删除图片测试"
  visibility = "public"
  images = @(
    @{
      url = "http://localhost:9000/liujimap-dev/community/test/stage65.jpg"
      width = 100
      height = 100
      objectName = "community/test/stage65.jpg"
      bucket = "liujimap-dev"
      contentType = "image/jpeg"
      sizeBytes = 1234
    }
  )
} | ConvertTo-Json -Depth 5)
```

删除帖子：

```powershell
$delete = Invoke-RestMethod -Method Delete -Uri "$BASE/posts/$($p3.data.id)" -Headers $headers
$delete.data
```

预期结果：

- `deleted = true`
- `queuedCleanupObjects >= 1`

数据库确认：

```powershell
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select object_kind, status, object_name from media_cleanup_tasks order by created_at desc limit 5;"
```

预期结果：

- 能看到 `object_kind = post_image`
- `status = pending`

## 七、验收 5：更新头像时旧头像进入清理队列

先设置一个旧头像：

```powershell
Invoke-RestMethod -Method Patch -Uri "$BASE/users/me" -Headers $headers -ContentType "application/json" -Body (@{
  nickname = "stage65-user"
  avatarUrl = "http://localhost:9000/liujimap-dev/avatar/old.png"
  bio = "stage65"
} | ConvertTo-Json)
```

再换成新头像：

```powershell
Invoke-RestMethod -Method Patch -Uri "$BASE/users/me" -Headers $headers -ContentType "application/json" -Body (@{
  avatarUrl = "http://localhost:9000/liujimap-dev/avatar/new.png"
} | ConvertTo-Json)
```

数据库确认：

```powershell
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select object_kind, object_url, status from media_cleanup_tasks where object_kind='avatar' order by created_at desc limit 3;"
```

预期结果：

- 能看到旧头像 URL
- `object_kind = avatar`
- `status = pending`

## 八、验收 6：举报闭环可处理

创建举报：

```powershell
$report = Invoke-RestMethod -Method Post -Uri "$BASE/reports" -Headers $headers -ContentType "application/json" -Body (@{
  targetType = "post"
  targetId = $p2.data.id
  reason = "阶段6.5举报测试"
} | ConvertTo-Json)
```

管理员处理举报：

```powershell
$resolved = Invoke-RestMethod -Method Patch -Uri "$BASE/admin/reports/$($report.data.id)" -Headers @{
  "X-Admin-Secret" = $ADMIN_SECRET
} -ContentType "application/json" -Body (@{
  status = "resolved"
  note = "阶段6.5验收已处理"
} | ConvertTo-Json)

$resolved.data.status
```

预期结果：

- 返回 `resolved`

数据库确认：

```powershell
docker exec liujimap-postgres psql -U liujimap -d liujimap -c "select status, count(*) from content_reports group by status order by status;"
```

预期结果：

- 能看到 `resolved` 状态记录

## 九、阶段 6.5 完成标准

全部满足以下条件，即阶段 6.5 通过：

- 伪装图片上传失败。
- 正常帖子/评论可以创建，并带有 `reviewStatus`。
- 管理员可以把帖子/评论改成 `rejected`。
- 被拒绝的帖子/评论不会出现在普通列表中。
- 删除帖子后，图片进入 `media_cleanup_tasks`。
- 更新头像后，旧头像进入 `media_cleanup_tasks`。
- 举报可以从 `pending` 变成 `resolved` 或 `rejected`。
- `/health` 返回 `stage = 6.5-content-upload-lifecycle`。
- Flyway 迁移表中存在 V7 且 `success = true`。
