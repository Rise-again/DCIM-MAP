package com.mapphotoapp.ui.community

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mapphotoapp.R
import com.mapphotoapp.auth.UserSessionStore
import com.mapphotoapp.community.CommunityApiClient
import com.mapphotoapp.community.CommunityComment
import com.mapphotoapp.community.CommunityPost
import com.mapphotoapp.community.CommunityUser
import com.mapphotoapp.community.UploadedCommunityImage
import com.mapphotoapp.community.communityUserMessage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

private val CommunityBackground = Color(0xFFF9FAFB)
private val CommunityPrimary = Color(0xFF14B8A6)
private val CommunityAccent = Color(0xFF2563EB)
private val CommunityText = Color(0xFF111827)
private val CommunitySubtext = Color(0xFF6B7280)
private val CommunityMuted = Color(0xFF9CA3AF)
private val CommunityBorder = Color(0xFFE5E7EB)
private val CommunityBottomPadding = 76.dp
private const val PageSize = 10

@Composable
fun CommunityScreen() {
    val context = LocalContext.current
    val sessionStore = remember(context) { UserSessionStore(context) }
    val api = remember(context, sessionStore) { CommunityApiClient(context, sessionStore) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var posts by remember { mutableStateOf<List<CommunityPost>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }
    var isInitialLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showComposer by remember { mutableStateOf(false) }
    var detailPost by remember { mutableStateOf<CommunityPost?>(null) }
    var detailComments by remember { mutableStateOf<List<CommunityComment>>(emptyList()) }
    var isDetailLoading by remember { mutableStateOf(false) }
    var profileUser by remember { mutableStateOf<CommunityUser?>(null) }

    fun loadPosts(reset: Boolean) {
        if (isInitialLoading && !reset) return
        if (isRefreshing || isLoadingMore) return
        scope.launch {
            if (reset) {
                isRefreshing = posts.isNotEmpty()
                if (posts.isEmpty()) isInitialLoading = true
                page = 1
            } else {
                if (!hasMore) return@launch
                isLoadingMore = true
            }

            runCatching {
                val targetPage = if (reset) 1 else page + 1
                api.listPosts(targetPage, PageSize)
            }.onSuccess { result ->
                posts = if (reset) result.items else posts + result.items
                page = result.page
                hasMore = result.hasMore
                errorMessage = null
            }.onFailure { error ->
                errorMessage = error.communityUserMessage()
            }
            isInitialLoading = false
            isRefreshing = false
            isLoadingMore = false
        }
    }

    fun openDetail(post: CommunityPost) {
        detailPost = post
        detailComments = emptyList()
        isDetailLoading = true
        scope.launch {
            runCatching {
                val freshPost = api.getPost(post.id)
                val comments = api.listComments(post.id, 1, 50).items
                freshPost to comments
            }.onSuccess { (freshPost, comments) ->
                detailPost = freshPost
                detailComments = comments
                posts = posts.map { if (it.id == freshPost.id) freshPost else it }
                errorMessage = null
            }.onFailure { error ->
                errorMessage = error.communityUserMessage()
            }
            isDetailLoading = false
        }
    }

    fun updatePostLike(postId: String, liked: Boolean, likeCount: Int) {
        posts = posts.map { post ->
            if (post.id == postId) post.copy(likedByMe = liked, likeCount = likeCount) else post
        }
        detailPost = detailPost?.let { post ->
            if (post.id == postId) post.copy(likedByMe = liked, likeCount = likeCount) else post
        }
    }

    LaunchedEffect(Unit) {
        loadPosts(reset = true)
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { lastVisible ->
                if (posts.isNotEmpty() && lastVisible >= posts.lastIndex - 2 && hasMore && !isLoadingMore) {
                    loadPosts(reset = false)
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CommunityBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CommunityHeader(
                isRefreshing = isRefreshing,
                onRefresh = { loadPosts(reset = true) },
                onCreatePost = { showComposer = true }
            )

            errorMessage?.let { message ->
                CommunityInlineError(
                    message = message,
                    onRetry = { loadPosts(reset = true) }
                )
            }

            when {
                isInitialLoading -> CommunityFullLoading()
                posts.isEmpty() -> CommunityEmptyState(
                    onCreatePost = { showComposer = true },
                    onRefresh = { loadPosts(reset = true) }
                )
                else -> {
                    var pullDistance by remember { mutableStateOf(0f) }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(isRefreshing, posts) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (pullDistance > 130f && !isRefreshing && listState.firstVisibleItemIndex == 0) {
                                            loadPosts(reset = true)
                                        }
                                        pullDistance = 0f
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        if (listState.firstVisibleItemIndex == 0 && dragAmount > 0) {
                                            pullDistance += dragAmount
                                        }
                                    }
                                )
                            }
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isRefreshing) {
                            item {
                                Text(
                                    text = "正在刷新...",
                                    color = CommunitySubtext,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                        items(posts, key = { it.id }) { post ->
                            CommunityPostCard(
                                post = post,
                                onClick = { openDetail(post) },
                                onAuthorClick = { profileUser = post.author },
                                onLikeClick = {
                                    scope.launch {
                                        runCatching {
                                            if (post.likedByMe) {
                                                api.unlikePost(post.id) to false
                                            } else {
                                                api.likePost(post.id) to true
                                            }
                                        }.onSuccess { (count, liked) ->
                                            updatePostLike(post.id, liked, count)
                                        }.onFailure { error ->
                                            errorMessage = error.communityUserMessage()
                                        }
                                    }
                                }
                            )
                        }
                        item {
                            LoadMoreRow(
                                hasMore = hasMore,
                                isLoadingMore = isLoadingMore,
                                modifier = Modifier.padding(bottom = CommunityBottomPadding + 18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showComposer) {
            CreatePostDialog(
                api = api,
                onDismiss = { showComposer = false },
                onPostCreated = {
                    showComposer = false
                    loadPosts(reset = true)
                }
            )
        }

        detailPost?.let { post ->
            CommunityDetailScreen(
                post = post,
                comments = detailComments,
                isLoading = isDetailLoading,
                onBack = { detailPost = null },
                onAuthorClick = { profileUser = it },
                onLikePost = {
                    scope.launch {
                        runCatching {
                            if (post.likedByMe) api.unlikePost(post.id) to false else api.likePost(post.id) to true
                        }.onSuccess { (count, liked) ->
                            updatePostLike(post.id, liked, count)
                        }.onFailure { error ->
                            errorMessage = error.communityUserMessage()
                        }
                    }
                },
                onSendComment = { content ->
                    scope.launch {
                        runCatching { api.createComment(post.id, content) }
                            .onSuccess { comment ->
                                detailComments = listOf(comment) + detailComments
                                val nextPost = post.copy(commentCount = post.commentCount + 1)
                                detailPost = nextPost
                                posts = posts.map { if (it.id == post.id) nextPost else it }
                            }
                            .onFailure { error -> errorMessage = error.communityUserMessage() }
                    }
                },
                onLikeComment = { comment ->
                    scope.launch {
                        runCatching {
                            if (comment.likedByMe) api.unlikeComment(comment.id) to false else api.likeComment(comment.id) to true
                        }.onSuccess { (count, liked) ->
                            detailComments = detailComments.map {
                                if (it.id == comment.id) it.copy(likedByMe = liked, likeCount = count) else it
                            }
                        }.onFailure { error ->
                            errorMessage = error.communityUserMessage()
                        }
                    }
                }
            )
        }

        profileUser?.let { user ->
            CommunityProfileDialog(
                user = user,
                postCount = posts.count { it.author.id == user.id },
                onDismiss = { profileUser = null }
            )
        }
    }
}

@Composable
private fun CommunityHeader(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreatePost: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF06B6D4), Color(0xFF14B8A6))
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "社群",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "分享此刻，也看看别人的足迹",
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                Icon(Icons.Outlined.Refresh, contentDescription = "刷新", tint = Color.White)
            }
            Button(
                onClick = onCreatePost,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = CommunityPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("发布", color = CommunityPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPost,
    onClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onLikeClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            AuthorRow(
                author = post.author,
                createdAt = post.createdAt,
                onAuthorClick = onAuthorClick
            )
            Text(
                text = post.content,
                color = CommunityText,
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = 22.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
            PostImages(images = post.images, modifier = Modifier.padding(top = 12.dp))
            Row(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SocialAction(
                    selected = post.likedByMe,
                    selectedIcon = Icons.Outlined.Favorite,
                    icon = Icons.Outlined.FavoriteBorder,
                    text = post.likeCount.toString(),
                    onClick = onLikeClick
                )
                SocialAction(
                    selected = false,
                    selectedIcon = Icons.Outlined.ChatBubbleOutline,
                    icon = Icons.Outlined.ChatBubbleOutline,
                    text = post.commentCount.toString(),
                    onClick = onClick
                )
            }
        }
    }
}

@Composable
private fun AuthorRow(
    author: CommunityUser,
    createdAt: String,
    onAuthorClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAuthorClick),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(author = author)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = author.displayName(),
                color = CommunityText,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatCommunityTime(createdAt),
                color = CommunityMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun Avatar(author: CommunityUser, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color(0xFFE0F2FE)),
        contentAlignment = Alignment.Center
    ) {
        if (!author.avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = author.avatarUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = author.displayName().take(1),
                color = CommunityPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PostImages(images: List<com.mapphotoapp.community.CommunityImage>, modifier: Modifier = Modifier) {
    if (images.isEmpty()) return
    val first = images.sortedBy { it.sortOrder }.first()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (images.size == 1) 210.dp else 170.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFE5E7EB))
    ) {
        AsyncImage(
            model = first.url,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        if (images.size > 1) {
            Text(
                text = "+${images.size - 1}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(CircleShape)
                    .background(Color(0x99000000))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun SocialAction(
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else icon,
            contentDescription = null,
            tint = if (selected) Color(0xFFEF4444) else CommunitySubtext,
            modifier = Modifier.size(20.dp)
        )
        Text(text, color = CommunitySubtext, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CreatePostDialog(
    api: CommunityApiClient,
    onDismiss: () -> Unit,
    onPostCreated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var content by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedImageUri = uri
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("发布新足迹") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextField(
                    value = content,
                    onValueChange = { content = it.take(500) },
                    placeholder = { Text("写下这一刻的故事...") },
                    minLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF8FAFC),
                        unfocusedContainerColor = Color(0xFFF8FAFC)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                selectedImageUri?.let { uri ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFE5E7EB))
                    ) {
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { selectedImageUri = null },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = null, tint = Color.White)
                        }
                    }
                }
                OutlinedButton(onClick = { imagePicker.launch("image/*") }) {
                    Icon(Icons.Outlined.Image, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedImageUri == null) "选择图片" else "更换图片")
                }
                error?.let {
                    Text(
                        text = it,
                        color = Color(0xFFDC2626),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (content.isBlank()) {
                        error = "请输入帖子内容"
                        return@Button
                    }
                    scope.launch {
                        isSubmitting = true
                        error = null
                        runCatching {
                            val uploaded = selectedImageUri?.let { api.uploadImage(it) }
                            api.createPost(content.trim(), uploaded)
                        }.onSuccess {
                            onPostCreated()
                        }.onFailure { throwable ->
                            error = throwable.communityUserMessage()
                        }
                        isSubmitting = false
                    }
                }
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text("发布")
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun CommunityDetailScreen(
    post: CommunityPost,
    comments: List<CommunityComment>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onAuthorClick: (CommunityUser) -> Unit,
    onLikePost: () -> Unit,
    onSendComment: (String) -> Unit,
    onLikeComment: (CommunityComment) -> Unit
) {
    var commentText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
            }
            Text(
                text = "帖子详情",
                color = CommunityText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = CommunityBorder)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CommunityPostCard(
                    post = post,
                    onClick = {},
                    onAuthorClick = { onAuthorClick(post.author) },
                    onLikeClick = onLikePost
                )
            }
            item {
                Text(
                    text = "评论 ${post.commentCount}",
                    color = CommunityText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (isLoading) {
                item { CommunitySmallLoading("正在加载评论...") }
            } else if (comments.isEmpty()) {
                item { Text("还没有评论，来坐第一排。", color = CommunitySubtext) }
            } else {
                items(comments, key = { it.id }) { comment ->
                    CommentRow(
                        comment = comment,
                        onAuthorClick = { onAuthorClick(comment.author) },
                        onLikeClick = { onLikeComment(comment) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CommunityBorder)
                .background(Color.White)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .padding(bottom = CommunityBottomPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = commentText,
                onValueChange = { commentText = it.take(300) },
                placeholder = { Text("写评论...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFF3F4F6),
                    unfocusedContainerColor = Color(0xFFF3F4F6),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
            IconButton(
                onClick = {
                    if (commentText.isNotBlank()) {
                        onSendComment(commentText.trim())
                        commentText = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "发送", tint = CommunityAccent)
            }
        }
    }
}

@Composable
private fun CommentRow(
    comment: CommunityComment,
    onAuthorClick: () -> Unit,
    onLikeClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF9FAFB))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Avatar(author = comment.author, modifier = Modifier.clickable(onClick = onAuthorClick))
        Column(modifier = Modifier.weight(1f)) {
            Text(comment.author.displayName(), color = CommunityText, fontWeight = FontWeight.SemiBold)
            Text(comment.content, color = CommunityText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatCommunityTime(comment.createdAt), color = CommunityMuted, style = MaterialTheme.typography.bodySmall)
                SocialAction(
                    selected = comment.likedByMe,
                    selectedIcon = Icons.Outlined.Favorite,
                    icon = Icons.Outlined.FavoriteBorder,
                    text = comment.likeCount.toString(),
                    onClick = onLikeClick
                )
            }
        }
    }
}

@Composable
private fun CommunityInlineError(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFEE2E2))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(message, color = Color(0xFFB91C1C), modifier = Modifier.weight(1f), maxLines = 2)
        TextButton(onClick = onRetry) { Text("重试") }
    }
}

@Composable
private fun CommunityFullLoading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CommunitySmallLoading("正在加载社群...")
    }
}

@Composable
private fun CommunitySmallLoading(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CommunityPrimary)
        Text(text, color = CommunitySubtext, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CommunityEmptyState(onCreatePost: () -> Unit, onRefresh: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher),
            contentDescription = null,
            modifier = Modifier.size(82.dp)
        )
        Text(
            text = "还没有社群动态",
            color = CommunityText,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 18.dp)
        )
        Text(
            text = "发布第一条足迹，阶段 4 的社群链路就从这里开始。",
            color = CommunitySubtext,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp)
        )
        Row(modifier = Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onCreatePost, shape = RoundedCornerShape(16.dp)) { Text("发布帖子") }
            OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(16.dp)) { Text("刷新") }
        }
    }
}

@Composable
private fun LoadMoreRow(
    hasMore: Boolean,
    isLoadingMore: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoadingMore -> CommunitySmallLoading("正在加载更多...")
            hasMore -> Text("继续上滑加载更多", color = CommunityMuted, style = MaterialTheme.typography.bodySmall)
            else -> Text("已经到底了", color = CommunityMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CommunityProfileDialog(
    user: CommunityUser,
    postCount: Int,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("用户资料") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Avatar(author = user, modifier = Modifier.size(72.dp))
                Text(
                    text = user.displayName(),
                    color = CommunityText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    text = "喜欢把照片变成地图上的故事",
                    color = CommunitySubtext,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF3F4F6))
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ProfileMetric("帖子", postCount.toString())
                    ProfileMetric("评论", "0")
                    ProfileMetric("获赞", "0")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
private fun ProfileMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = CommunityText, fontWeight = FontWeight.Bold)
        Text(label, color = CommunitySubtext, style = MaterialTheme.typography.bodySmall)
    }
}

private fun CommunityUser.displayName(): String {
    return nickname?.takeIf { it.isNotBlank() } ?: "留迹用户"
}

private fun formatCommunityTime(raw: String): String {
    return try {
        val time = OffsetDateTime.parse(raw)
        "${time.monthValue}月${time.dayOfMonth}日 ${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
    } catch (_: DateTimeParseException) {
        raw.take(16).ifBlank { "刚刚" }
    }
}
