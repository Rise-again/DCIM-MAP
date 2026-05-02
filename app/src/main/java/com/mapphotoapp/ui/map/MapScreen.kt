package com.mapphotoapp.ui.map

import android.location.Location
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import coil.compose.AsyncImage
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapView
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.MarkerOptions
import com.mapphotoapp.R
import com.mapphotoapp.data.PhotoEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MapScreen(
    photos: List<PhotoEntity>,
    currentLocation: Location?,
    selectedPhoto: PhotoEntity?,
    selectedPhotoGroup: List<PhotoEntity>,
    isLocating: Boolean,
    errorMessage: String?,
    onCaptureClick: () -> Unit,
    onPhotoSelected: (PhotoEntity) -> Unit,
    onPhotoGroupSelected: (List<PhotoEntity>) -> Unit,
    onDismissPhoto: () -> Unit,
    onClearError: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val pinnedPhotoCount = photos.count { it.latitude != null && it.longitude != null }
    val groupedPhotos = remember(photos) { clusterPhotosByLocation(photos) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasInitialCentered by remember { mutableStateOf(false) }
    var hasCenteredOnFreshLocation by remember { mutableStateOf(false) }
    var pendingCenterOnLocation by remember { mutableStateOf(true) }
    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }
    val isUsingPlaceholderKey = remember {
        context.getString(R.string.amap_api_key).contains("YOUR_AMAP_ANDROID_KEY")
    }

    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            snackbarHostState.showSnackbar(errorMessage)
            onClearError()
        }
    }

    DisposableEffect(mapView, lifecycleOwner) {
        val observer = object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                mapView.onResume()
            }

            override fun onPause(owner: LifecycleOwner) {
                mapView.onPause()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                mapView.onDestroy()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { currentMapView ->
                val aMap = currentMapView.map
                aMap.uiSettings.isZoomControlsEnabled = false
                aMap.uiSettings.isScaleControlsEnabled = false
                aMap.uiSettings.isCompassEnabled = false
                aMap.clear()

                currentLocation?.let { location ->
                    val centerCoord = CoordTransform.wgs84ToGcj02(location.latitude, location.longitude)
                    val center = LatLng(centerCoord.latitude, centerCoord.longitude)
                    val isFreshLocation = isFreshMapLocation(location)
                    if (
                        !hasInitialCentered ||
                        pendingCenterOnLocation ||
                        (isFreshLocation && !hasCenteredOnFreshLocation)
                    ) {
                        val currentZoom = aMap.cameraPosition?.zoom ?: 0f
                        val targetZoom = if (currentZoom < 3f) 16f else currentZoom
                        aMap.moveCamera(CameraUpdateFactory.newLatLngZoom(center, targetZoom))
                        hasInitialCentered = true
                        if (isFreshLocation) {
                            hasCenteredOnFreshLocation = true
                        }
                        pendingCenterOnLocation = false
                    }
                    aMap.addMarker(
                        MarkerOptions()
                            .position(center)
                            .title("Current location")
                            .anchor(0.5f, 1f)
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                    )
                }

                val markerGroups = linkedMapOf<String, List<PhotoEntity>>()
                groupedPhotos.forEach { photoGroup ->
                    val anchorPhoto = photoGroup.first()
                    val latitude = anchorPhoto.latitude ?: return@forEach
                    val longitude = anchorPhoto.longitude ?: return@forEach
                    val markerCoord = CoordTransform.wgs84ToGcj02(latitude, longitude)
                    val marker = aMap.addMarker(
                        MarkerOptions()
                            .position(LatLng(markerCoord.latitude, markerCoord.longitude))
                            .title(
                                if (photoGroup.size == 1) {
                                    SimpleDateFormat(
                                        "yyyy-MM-dd HH:mm",
                                        Locale.getDefault()
                                    ).format(Date(anchorPhoto.timestamp))
                                } else {
                                    "${photoGroup.size} photos here"
                                }
                            )
                            .anchor(0.5f, 1f)
                    )
                    if (marker != null) {
                        markerGroups[marker.id] = photoGroup
                    }
                }

                aMap.setOnMarkerClickListener { marker ->
                    val photoGroup = markerGroups[marker.id] ?: return@setOnMarkerClickListener false
                    if (photoGroup.size == 1) {
                        onPhotoSelected(photoGroup.first())
                    } else {
                        onPhotoGroupSelected(photoGroup)
                    }
                    true
                }
            }
        )

        if (currentLocation == null && isLocating) {
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Locating...", style = MaterialTheme.typography.titleMedium)
                    Text("Centering the map on your current location.")
                }
            }
        }

        if (isUsingPlaceholderKey) {
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Amap key required", style = MaterialTheme.typography.titleMedium)
                    Text("Add your Android key to strings.xml so the official Amap SDK can load the map.")
                }
            }
        }

        MapAlbumSwitcher(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        )

        PhotoCountChip(
            count = pinnedPhotoCount,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 24.dp, bottom = 92.dp)
        )

        FloatingActionButton(
            onClick = onCaptureClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 24.dp, bottom = 96.dp),
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Open camera"
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 96.dp)
        )

        if (selectedPhotoGroup.isNotEmpty() || selectedPhoto != null) {
            PhotoDetailDialog(
                photos = selectedPhotoGroup.ifEmpty { listOfNotNull(selectedPhoto) },
                onDismiss = onDismissPhoto
            )
        }
    }
}

@Composable
private fun MapAlbumSwitcher(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(CircleShape)
            .background(Color(0xFFF1F2F6))
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, Color(0xFFE9ECF2), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "地图",
                color = Color(0xFF00BFAE),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "列表",
                color = Color(0xFF06142E),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun PhotoCountChip(
    count: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.92f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$count photos",
            color = Color(0xFF344054),
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
private fun JourneyHeader(
    pinnedPhotoCount: Int,
    syncedPhotoCount: Int,
    isLocating: Boolean,
    modifier: Modifier = Modifier,
    onRefreshLocation: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xE61D2433)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF13C7D4).copy(alpha = 0.18f))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(18.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Timeline,
                    contentDescription = null,
                    tint = Color(0xFF7CE7E5),
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "留迹",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "所到之处 皆有留迹",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        icon = Icons.Default.Timeline,
                        text = "$pinnedPhotoCount 已标记"
                    )
                    StatusPill(
                        icon = Icons.Default.Collections,
                        text = "$syncedPhotoCount 已同步"
                    )
                }
            }

            IconButton(onClick = onRefreshLocation) {
                if (isLocating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Refresh location",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.11f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF8DF4EA),
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.86f),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}

@Composable
private fun RecentPhotoRail(
    photos: List<PhotoEntity>,
    modifier: Modifier = Modifier,
    onPhotoSelected: (PhotoEntity) -> Unit
) {
    val scrollState = rememberScrollState()

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xE61D2433)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Collections,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.size(24.dp)
                )
            }

            photos.forEach { photo ->
                AsyncImage(
                    model = Uri.parse(photo.uri),
                    contentDescription = "Recent photo",
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF2D3444))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onPhotoSelected(photo) },
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

@Composable
private fun PhotoDetailDialog(
    photos: List<PhotoEntity>,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (photos.size > 1) {
                    Text("${photos.size} photos at this spot")
                }
                Row(
                    modifier = Modifier.horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    photos.forEach { photo ->
                        val timeText = remember(photo.timestamp) {
                            SimpleDateFormat(
                                "yyyy-MM-dd HH:mm:ss",
                                Locale.getDefault()
                            ).format(Date(photo.timestamp))
                        }
                        Column(
                            modifier = Modifier.width(260.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = Uri.parse(photo.uri),
                                contentDescription = "Photo preview",
                                modifier = Modifier
                                    .width(260.dp)
                                    .height(240.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.LightGray),
                                contentScale = ContentScale.Crop
                            )
                            Text("Captured at: $timeText")
                            Text(
                                "Lat/Lng: ${photo.latitude ?: "Unavailable"}, ${photo.longitude ?: "Unavailable"}"
                            )
                        }
                    }
                }
            }
        }
    )
}

private fun clusterPhotosByLocation(photos: List<PhotoEntity>): List<List<PhotoEntity>> {
    val precision = 4
    return photos
        .filter { it.latitude != null && it.longitude != null }
        .groupBy { photo ->
            val latKey = String.format(Locale.US, "%.${precision}f", photo.latitude)
            val lngKey = String.format(Locale.US, "%.${precision}f", photo.longitude)
            "$latKey,$lngKey"
        }
        .values
        .map { it.sortedByDescending(PhotoEntity::timestamp) }
}

private fun isFreshMapLocation(location: Location): Boolean {
    val locationTime = location.time
    return locationTime > 0L && System.currentTimeMillis() - locationTime <= 2 * 60 * 1_000L
}
