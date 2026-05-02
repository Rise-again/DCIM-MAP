package com.mapphotoapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mapphotoapp.auth.PhoneAuthStore
import com.mapphotoapp.auth.UserSessionStore
import com.amap.api.maps.MapsInitializer
import com.mapphotoapp.ui.MapPhotoApp
import com.mapphotoapp.ui.MainViewModel
import com.mapphotoapp.ui.auth.LoginScreen
import com.mapphotoapp.ui.theme.MapPhotoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapsInitializer.updatePrivacyShow(this, true, true)
        MapsInitializer.updatePrivacyAgree(this, true)
        enableEdgeToEdge()

        setContent {
            MapPhotoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0097F5)
                ) {
                    val context = LocalContext.current
                    val permissions = buildList {
                        add(Manifest.permission.CAMERA)
                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                        add(Manifest.permission.ACCESS_FINE_LOCATION)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            add(Manifest.permission.READ_MEDIA_IMAGES)
                        } else {
                            add(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                    }
                    val permissionState = remember(permissions) {
                        mutableStateMapOf<String, Boolean>().apply {
                            permissions.forEach { permission ->
                                this[permission] = ContextCompat.checkSelfPermission(
                                    context,
                                    permission
                                ) == PackageManager.PERMISSION_GRANTED
                            }
                        }
                    }
                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestMultiplePermissions()
                    ) { results ->
                        permissionState.putAll(results)
                    }
                    var showLaunchImage by remember { mutableStateOf(true) }

                    LaunchedEffect(Unit) {
                        delay(1_000L)
                        showLaunchImage = false
                    }

                    val missingPermissions = permissions.filter { permissionState[it] != true }
                    LaunchedEffect(missingPermissions) {
                        if (missingPermissions.isNotEmpty()) {
                            permissionLauncher.launch(missingPermissions.toTypedArray())
                        }
                    }

                    val allGranted = permissions.all { permissionState[it] == true }

                    if (showLaunchImage) {
                        Image(
                            painter = painterResource(R.drawable.splash_loading),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (allGranted) {
                        val userSessionStore = remember(context) { UserSessionStore(context) }
                        val phoneAuthStore = remember(context, userSessionStore) {
                            PhoneAuthStore(context, userSessionStore)
                        }
                        val coroutineScope = rememberCoroutineScope()
                        var isAuthChecked by remember { mutableStateOf(false) }
                        var isLoggedIn by remember { mutableStateOf(false) }

                        LaunchedEffect(Unit) {
                            isLoggedIn = phoneAuthStore.validateStoredSession()
                            isAuthChecked = true
                        }

                        if (!isAuthChecked) {
                            Image(
                                painter = painterResource(R.drawable.splash_loading),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (isLoggedIn) {
                            val viewModel: MainViewModel = viewModel()
                            val photos by viewModel.photos.collectAsStateWithLifecycle()

                            LaunchedEffect(allGranted) {
                                viewModel.startLocationUpdates()
                                viewModel.startMediaSync()
                            }

                            MapPhotoApp(
                                photos = photos,
                                selectedPhoto = viewModel.selectedPhoto,
                                selectedPhotoGroup = viewModel.selectedPhotoGroup,
                                currentLocation = viewModel.currentLocation,
                                isLocating = viewModel.isLocating,
                                isSaving = viewModel.isSaving,
                                errorMessage = viewModel.errorMessage,
                                onPhotoCaptured = viewModel::saveCapturedPhoto,
                                onPhotoSelected = viewModel::selectPhoto,
                                onPhotoGroupSelected = viewModel::selectPhotoGroup,
                                onDismissPhoto = viewModel::clearSelection,
                                onRefreshLocation = viewModel::refreshLocation,
                                onClearError = viewModel::clearError,
                                onLogout = {
                                    coroutineScope.launch {
                                        phoneAuthStore.logout()
                                        isLoggedIn = false
                                    }
                                }
                            )
                        } else {
                            LoginScreen(
                                onSendVerificationCode = phoneAuthStore::sendVerificationCode,
                                onPhoneLogin = { phone, code ->
                                    val result = phoneAuthStore.loginOrRegister(phone, code)
                                    if (result.success) {
                                        isLoggedIn = true
                                    }
                                    result
                                },
                                onSocialLoginStarted = phoneAuthStore::startSocialLogin,
                                onSocialPhoneBound = { socialSession, phone, code ->
                                    val result = phoneAuthStore.bindSocialPhone(socialSession, phone, code)
                                    if (result.success) {
                                        isLoggedIn = true
                                    }
                                    result
                                }
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Please grant camera, location, and photo permissions.")
                        }
                    }
                }
            }
        }
    }
}
