package com.mapphotoapp.ui

import android.location.Location
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.mapphotoapp.data.PhotoEntity
import com.mapphotoapp.ui.camera.CameraScreen
import com.mapphotoapp.ui.community.CommunityScreen
import com.mapphotoapp.ui.map.MapScreen
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Teal500 = Color(0xFF14B8A6)
private val Cyan500 = Color(0xFF06B6D4)
private val Green400 = Color(0xFF4ADE80)
private val PageBackground = Color(0xFFF9FAFB)
private val BottomBarBorder = Color(0xFFE5E7EB)
private val CardBorder = Color(0xFFF0F2F4)
private val TextPrimary = Color(0xFF111827)
private val TextSecondary = Color(0xFF6B7280)
private val TextMuted = Color(0xFF9CA3AF)
private val BottomBarHeight = 76.dp

private enum class AppTab(
    val label: String,
    val icon: ImageVector
) {
    Home("首页", Icons.Outlined.Home),
    Messages("社群", Icons.Outlined.Groups),
    Gallery("地图相册", Icons.Outlined.Map),
    Mall("商城", Icons.Outlined.ShoppingBag),
    Profile("我的", Icons.Outlined.Person)
}

private enum class RootPage {
    Main,
    Settings
}

@Composable
fun MapPhotoApp(
    photos: List<PhotoEntity>,
    selectedPhoto: PhotoEntity?,
    selectedPhotoGroup: List<PhotoEntity>,
    currentLocation: Location?,
    isLocating: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onPhotoCaptured: (Uri) -> Unit,
    onPhotoSelected: (PhotoEntity) -> Unit,
    onPhotoGroupSelected: (List<PhotoEntity>) -> Unit,
    onDismissPhoto: () -> Unit,
    onRefreshLocation: () -> Unit,
    onClearError: () -> Unit,
    onLogout: (clearLocalData: Boolean) -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "main"
    ) {
        composable("main") {
            var currentPage by remember { mutableStateOf(RootPage.Main) }
            var selectedTab by remember { mutableStateOf(AppTab.Home) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
            ) {
                if (currentPage == RootPage.Settings) {
                    SettingsScreen(
                        onBack = { currentPage = RootPage.Main },
                        onLogout = onLogout
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (selectedTab) {
                            AppTab.Home -> HomeScreen(photos = photos)
                            AppTab.Messages -> CommunityScreen()
                            AppTab.Gallery -> MapScreen(
                                photos = photos,
                                currentLocation = currentLocation,
                                selectedPhoto = selectedPhoto,
                                selectedPhotoGroup = selectedPhotoGroup,
                                isLocating = isLocating,
                                errorMessage = errorMessage,
                                onCaptureClick = { navController.navigate("camera") },
                                onPhotoSelected = onPhotoSelected,
                                onPhotoGroupSelected = onPhotoGroupSelected,
                                onDismissPhoto = onDismissPhoto,
                                onClearError = onClearError
                            )
                            AppTab.Mall -> MallScreen()
                            AppTab.Profile -> ProfileScreen(
                                photos = photos,
                                onNavigateToSettings = { currentPage = RootPage.Settings }
                            )
                        }

                        BottomNavigationBar(
                            selectedTab = selectedTab,
                            onTabSelected = { tab ->
                                selectedTab = tab
                                if (tab == AppTab.Gallery) {
                                    onRefreshLocation()
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }

        composable("camera") {
            CameraScreen(
                isSaving = isSaving,
                onBack = { navController.popBackStack() },
                onImageCaptured = { uri ->
                    onPhotoCaptured(uri)
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
private fun HomeScreen(photos: List<PhotoEntity>) {
    val pinnedCount = photos.count { it.latitude != null && it.longitude != null }
    val recentPhotos = remember(photos) { photos.sortedByDescending(PhotoEntity::timestamp).take(3) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .verticalScroll(rememberScrollState())
            .padding(bottom = BottomBarHeight + 16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Cyan500, Teal500)
                    )
                )
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Text(
                    text = "欢迎回来",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "记录你的精彩瞬间",
                    color = Color(0xFFE6FFFB),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.offset(y = (-24).dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeStatCard(
                    icon = Icons.Outlined.CameraAlt,
                    value = DecimalFormat("#,###").format(photos.size),
                    label = "照片",
                    iconTint = Cyan500,
                    modifier = Modifier.weight(1f)
                )
                HomeStatCard(
                    icon = Icons.Outlined.Groups,
                    value = "89",
                    label = "好友",
                    iconTint = Teal500,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeStatCard(
                    icon = Icons.AutoMirrored.Outlined.TrendingUp,
                    value = pinnedCount.toString(),
                    label = "足迹",
                    iconTint = Color(0xFF22C55E),
                    modifier = Modifier.weight(1f)
                )
                HomeStatCard(
                    icon = Icons.Outlined.CalendarToday,
                    value = activeDays(photos).toString(),
                    label = "天数",
                    iconTint = Color(0xFF10B981),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "最近动态",
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 28.dp, bottom = 14.dp)
            )

            if (recentPhotos.isEmpty()) {
                HomeActivityCard(
                    imageUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=100&h=100&fit=crop",
                    title = "上传了新照片",
                    description = "开始记录你的第一段旅程",
                    time = "刚刚"
                )
            } else {
                recentPhotos.forEachIndexed { index, photo ->
                    HomeActivityCard(
                        imageUrl = photo.uri.toString(),
                        title = if (photo.latitude != null && photo.longitude != null) "添加了位置标记" else "上传了新照片",
                        description = formatDateTime(photo.timestamp),
                        time = when (index) {
                            0 -> "刚刚"
                            1 -> "今天"
                            else -> "最近"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeStatCard(
    icon: ImageVector,
    value: String,
    label: String,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = value,
            color = TextPrimary,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = label,
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun HomeActivityCard(
    imageUrl: String,
    title: String,
    description: String,
    time: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = description,
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = time,
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

private data class Conversation(
    val id: Int,
    val name: String,
    val avatarUrl: String,
    val lastMessage: String,
    val time: String,
    val unread: Int
)

@Composable
private fun MessagesScreen() {
    val conversations = listOf(
        Conversation(1, "张三", "https://i.pravatar.cc/150?img=1", "那张照片很棒！", "10:32", 2),
        Conversation(2, "李四", "https://i.pravatar.cc/150?img=2", "周末一起去拍照吗？", "昨天", 0),
        Conversation(3, "王五", "https://i.pravatar.cc/150?img=3", "已读", "星期三", 0),
        Conversation(4, "摄影俱乐部", "https://i.pravatar.cc/150?img=4", "本周活动通知", "星期二", 5),
        Conversation(5, "赵六", "https://i.pravatar.cc/150?img=5", "收到", "上周", 0)
    )
    var searchQuery by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(bottom = BottomBarHeight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "消息",
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF3F4F6))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                    cursorBrush = SolidColor(Teal500),
                    decorationBox = { innerTextField ->
                        Box {
                            if (searchQuery.isEmpty()) {
                                Text("搜索消息", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(conversations) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        AsyncImage(
                            model = item.avatarUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                        )
                        if (item.unread > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.unread.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.name,
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = item.time,
                                color = TextMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = item.lastMessage,
                            color = if (item.unread > 0) TextPrimary else TextSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFFF3F4F6))
            }
        }
    }
}

@Composable
private fun MallScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .padding(bottom = BottomBarHeight),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE5E7EB)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ShoppingBag,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(44.dp)
                )
            }
            Text(
                text = "商城功能",
                color = TextPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp)
            )
            Text(
                text = "即将上线，敬请期待",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun ProfileScreen(
    photos: List<PhotoEntity>,
    onNavigateToSettings: () -> Unit
) {
    val pinnedCount = photos.count { it.latitude != null && it.longitude != null }
    val menuItems = listOf(
        ProfileMenuItem(Icons.Outlined.CameraAlt, "我的相册", "${DecimalFormat("#,###").format(photos.size)} 张", Color(0xFFCFFAFE), Color(0xFF0891B2)),
        ProfileMenuItem(Icons.Outlined.LocationOn, "足迹地图", "$pinnedCount 个地点", Color(0xFFCCFBF1), Color(0xFF0F766E)),
        ProfileMenuItem(Icons.Outlined.StarOutline, "收藏夹", "89 项", Color(0xFFDCFCE7), Color(0xFF16A34A)),
        ProfileMenuItem(Icons.Outlined.CalendarToday, "打卡记录", "${activeDays(photos)} 天", Color(0xFFD1FAE5), Color(0xFF059669)),
        ProfileMenuItem(Icons.Outlined.Inventory2, "成就徽章", "12 个", Color(0xFFECFCCB), Color(0xFF65A30D)),
        ProfileMenuItem(Icons.Outlined.Groups, "好友管理", "89 位", Color(0xFFCCFBF1), Color(0xFF0F766E))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
            .verticalScroll(rememberScrollState())
            .padding(bottom = BottomBarHeight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Cyan500, Teal500, Green400)
                    )
                )
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    AsyncImage(
                        model = "https://i.pravatar.cc/150?img=33",
                        contentDescription = null,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .border(4.dp, Color.White, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "用户昵称",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("ID: 123456789", color = Color(0xFFE6FFFB), style = MaterialTheme.typography.bodyMedium)
                    Text("138****8888", color = Color(0xFFE6FFFB), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier
                    .offset(y = (-24).dp)
                    .shadow(8.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(vertical = 20.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileStat("1.2K", "照片", Modifier.weight(1f))
                VerticalRule()
                ProfileStat("89", "好友", Modifier.weight(1f))
                VerticalRule()
                ProfileStat(pinnedCount.toString(), "足迹", Modifier.weight(1f))
            }

            Column(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
            ) {
                menuItems.forEachIndexed { index, item ->
                    ProfileMenuRow(item = item)
                    if (index != menuItems.lastIndex) {
                        HorizontalDivider(
                            color = Color(0xFFF3F4F6),
                            modifier = Modifier.padding(start = 68.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .clickable { onNavigateToSettings() }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF3F4F6)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, tint = TextSecondary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("设置", color = TextPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text("账号与安全、语言设置", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = TextMuted)
            }
        }
    }
}

private data class ProfileMenuItem(
    val icon: ImageVector,
    val title: String,
    val value: String,
    val background: Color,
    val tint: Color
)

@Composable
private fun ProfileMenuRow(item: ProfileMenuItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(item.background),
            contentAlignment = Alignment.Center
        ) {
            Icon(item.icon, contentDescription = null, tint = item.tint)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, color = TextPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(item.value, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = TextMuted)
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = TextPrimary,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun VerticalRule() {
    Box(
        modifier = Modifier
            .height(40.dp)
            .width(1.dp)
            .background(Color(0xFFE5E7EB))
    )
}

@Composable
private fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: (clearLocalData: Boolean) -> Unit
) {
    var language by remember { mutableStateOf("简体中文") }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    val languages = listOf("简体中文", "繁體中文", "English", "日本語", "한국어")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { onBack() }
                )
                Text(
                    text = "设置",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                SettingsSectionTitle("账号与安全")
                SettingsCard {
                    SettingsRow(Icons.Outlined.Phone, "绑定手机号", "138****8888")
                    HorizontalDivider(color = Color(0xFFF3F4F6), modifier = Modifier.padding(start = 52.dp))
                    SettingsRow(Icons.Outlined.GppGood, "账号安全", "")
                }

                SettingsSectionTitle("通用")
                SettingsCard {
                    SettingsRow(Icons.Outlined.Language, "语言", language, onClick = { showLanguageSheet = true })
                }

                SettingsSectionTitle("账号操作")
                SettingsCard {
                    SettingsRow(Icons.Outlined.SwapHoriz, "切换账号", "", onClick = { showLogoutDialog = true })
                    HorizontalDivider(color = Color(0xFFF3F4F6), modifier = Modifier.padding(start = 52.dp))
                    SettingsRow(Icons.AutoMirrored.Outlined.ExitToApp, "退出登录", "", onClick = { showLogoutDialog = true })
                    HorizontalDivider(color = Color(0xFFF3F4F6), modifier = Modifier.padding(start = 52.dp))
                    SettingsRow(Icons.Outlined.DeleteOutline, "注销账号", "", textColor = Color(0xFFDC2626))
                }
            }
        }

        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                title = { Text("退出登录") },
                text = {
                    Text("你可以只退出账号并保留本机缓存，也可以同时清除当前账号在本机的照片记录和缓存。清除操作只影响当前账号。")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLogoutDialog = false
                            onLogout(true)
                        }
                    ) {
                        Text("清除本机数据并退出", color = Color(0xFFDC2626))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showLogoutDialog = false
                            onLogout(false)
                        }
                    ) {
                        Text("保留缓存退出")
                    }
                }
            )
        }

        if (showLanguageSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable { showLanguageSheet = false }
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Color.White)
                    .padding(24.dp)
            ) {
                Text(
                    text = "选择语言",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                languages.forEach { item ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (item == language) Color(0xFFF0FDFA) else Color(0xFFF9FAFB))
                            .clickable {
                                language = item
                                showLanguageSheet = false
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = item,
                            color = if (item == language) Teal500 else TextPrimary,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (item == language) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        color = TextSecondary,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 10.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White),
        content = content
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    value: String,
    textColor: Color = TextPrimary,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFEFFCFB)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Teal500)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = textColor, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (value.isNotEmpty()) {
                Text(value, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = TextMuted)
    }
}

@Composable
private fun BottomNavigationBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(BottomBarHeight)
            .navigationBarsPadding()
            .background(Color.White)
            .border(1.dp, BottomBarBorder),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppTab.values().forEach { tab ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onTabSelected(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (tab == selectedTab) Teal500 else TextMuted,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = tab.label,
                    color = if (tab == selectedTab) Teal500 else TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

private fun formatDateTime(timestamp: Long): String {
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
}

private fun activeDays(photos: List<PhotoEntity>): Int {
    if (photos.isEmpty()) return 365
    return photos
        .map { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it.timestamp)) }
        .distinct()
        .size
        .coerceAtLeast(1)
}
