# 阶段 6.4 验收清单：社群接口、分页和数据一致性

## 前置条件

1. 本地后端已启动，`http://localhost:8080/health` 返回 `code=OK`。
2. PowerShell 中设置：

```powershell
$BASE = "http://localhost:8080"
```

3. 已通过手机号登录拿到 `$access`。

## 1. 游标分页

### 帖子列表

```powershell
$page1 = Invoke-RestMethod -Method Get -Uri "$BASE/posts?limit=2" -Headers @{ Authorization = "Bearer $access" }
$page1.data.items.Count
$page1.data.nextCursor

$cursor = $page1.data.nextCursor
$page2 = Invoke-RestMethod -Method Get -Uri "$BASE/posts?limit=2&cursor=$cursor" -Headers @{ Authorization = "Bearer $access" }
$page2.data.items.Count
$page2.data.nextCursor
```

验收标准：

- 响应包含 `items`、`nextCursor`、`limit`、`hasMore`。
- 如果还有下一页，`nextCursor` 非空。
- 第二页不重复返回第一页最后一条。

### 评论列表

```powershell
$comments1 = Invoke-RestMethod -Method Get -Uri "$BASE/posts/$postId/comments?limit=2" -Headers @{ Authorization = "Bearer $access" }
$comments1.data.nextCursor
```

验收标准：

- 评论列表也支持 `cursor/limit`。
- 不传 `cursor/limit` 时，旧的 `page/size` 仍可用。

## 2. 点赞计数和重复点赞

```powershell
$like1 = Invoke-RestMethod -Method Post -Uri "$BASE/posts/$postId/likes" -Headers @{ Authorization = "Bearer $access" }
$like2 = Invoke-RestMethod -Method Post -Uri "$BASE/posts/$postId/likes" -Headers @{ Authorization = "Bearer $access" }
$like1.data.likeCount
$like2.data.likeCount
```

验收标准：

- 重复点赞不会重复增加 `likeCount`。
- 数据库存在 `idx_likes_target` 索引。

## 3. 公开用户资料

```powershell
$userId = $login.data.user.id
$profile = Invoke-RestMethod -Method Get -Uri "$BASE/users/$userId" -Headers @{ Authorization = "Bearer $access" }
$profile.data.user
```

验收标准：

- 返回 `id`、`nickname`、`avatarUrl`、`bio`、`postCount`、`commentCount`。
- 不返回手机号、Token、验证码等敏感信息。

## 4. 二级回复约束

```powershell
$rootComment = Invoke-RestMethod -Method Post -Uri "$BASE/posts/$postId/comments" -Headers @{ Authorization = "Bearer $access" } -ContentType "application/json" -Body (@{ content = "一级评论" } | ConvertTo-Json)
$reply = Invoke-RestMethod -Method Post -Uri "$BASE/posts/$postId/comments" -Headers @{ Authorization = "Bearer $access" } -ContentType "application/json" -Body (@{ content = "回复一级评论"; parentId = $rootComment.data.id } | ConvertTo-Json)
```

再尝试回复 `$reply.data.id`。

验收标准：

- 回复一级评论成功。
- 回复“回复”失败，返回 `COMMENT_PARENT_NOT_TOP_LEVEL`。

## 5. 举报规范

```powershell
$report1 = Invoke-RestMethod -Method Post -Uri "$BASE/reports" -Headers @{ Authorization = "Bearer $access" } -ContentType "application/json" -Body (@{ targetType = "post"; targetId = $postId; reason = "测试举报" } | ConvertTo-Json)
$report2 = Invoke-RestMethod -Method Post -Uri "$BASE/reports" -Headers @{ Authorization = "Bearer $access" } -ContentType "application/json" -Body (@{ targetType = "post"; targetId = $postId; reason = "重复举报测试" } | ConvertTo-Json)
```

验收标准：

- 同一用户重复举报同一目标不会产生多条记录。
- 高频举报会触发 `REPORT_RATE_LIMITED`。

## 6. 数据库迁移验收

```powershell
docker exec -it liujimap-postgres psql -U liujimap -d liujimap -c "\di idx_posts_public_created_id"
docker exec -it liujimap-postgres psql -U liujimap -d liujimap -c "\di idx_comments_post_created_id"
docker exec -it liujimap-postgres psql -U liujimap -d liujimap -c "\di idx_likes_target"
docker exec -it liujimap-postgres psql -U liujimap -d liujimap -c "\di idx_content_reports_target"
```

验收标准：

- 四个索引均存在。

