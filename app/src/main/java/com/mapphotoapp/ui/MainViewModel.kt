package com.mapphotoapp.ui

import android.app.Application
import android.database.ContentObserver
import android.location.Location
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mapphotoapp.data.AppDatabase
import com.mapphotoapp.data.PhotoEntity
import com.mapphotoapp.data.PhotoRepository
import com.mapphotoapp.location.LocationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PhotoRepository(AppDatabase.getInstance(application).photoDao())
    private val locationTracker = LocationTracker(application)
    private var mediaObserver: ContentObserver? = null
    private var mediaSyncJob: Job? = null
    private var observerDebounceJob: Job? = null
    private var locationUpdatesJob: Job? = null

    val photos: StateFlow<List<PhotoEntity>> = repository.observePhotos().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    var selectedPhoto: PhotoEntity? by mutableStateOf(null)
        private set

    var selectedPhotoGroup: List<PhotoEntity> by mutableStateOf(emptyList())
        private set

    var currentLocation: Location? by mutableStateOf(null)
        private set

    var isLocating: Boolean by mutableStateOf(false)
        private set

    var isSaving: Boolean by mutableStateOf(false)
        private set

    var errorMessage: String? by mutableStateOf(null)
        private set

    fun startLocationUpdates() {
        if (locationUpdatesJob?.isActive == true) return

        currentLocation = currentLocation ?: locationTracker.getSavedLocation()
        isLocating = currentLocation == null ||
            !LocationTracker.isLocationFresh(
                currentLocation!!,
                LocationTracker.PHOTO_LOCATION_MAX_AGE_MS
            )

        locationUpdatesJob = viewModelScope.launch {
            locationTracker.observeLocationUpdates().collect { location ->
                currentLocation = location
                isLocating = false
            }
        }
    }

    fun refreshLocation() {
        startLocationUpdates()
        viewModelScope.launch {
            isLocating = true
            val location = locationTracker.getCurrentLocation()
            if (location != null) {
                currentLocation = location
            }
            isLocating = false
            if (currentLocation == null) {
                errorMessage = "Unable to get location. Check GPS and permissions."
            }
        }
    }

    fun startMediaSync() {
        requestMediaSync(immediate = true)
        if (mediaObserver != null) return

        mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                requestMediaSync(immediate = false)
            }
        }

        getApplication<Application>().contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            mediaObserver!!
        )
    }

    fun syncSystemPhotos() {
        requestMediaSync(immediate = true)
    }

    private fun requestMediaSync(immediate: Boolean) {
        observerDebounceJob?.cancel()
        observerDebounceJob = viewModelScope.launch {
            if (!immediate) delay(1_200L)
            runMediaSync()
        }
    }

    private suspend fun runMediaSync() {
        if (mediaSyncJob?.isActive == true) return

        mediaSyncJob = viewModelScope.launch {
            val fallbackLocation = currentLocation
                ?.takeIf {
                    LocationTracker.isLocationFresh(
                        it,
                        LocationTracker.PHOTO_LOCATION_MAX_AGE_MS
                    )
                }
                ?: locationTracker.getCurrentLocation()?.also {
                    currentLocation = it
                }

            val result = runCatching {
                withContext(Dispatchers.IO) {
                    repository.syncSystemPhotos(
                        context = getApplication(),
                        fallbackLocation = fallbackLocation
                    )
                }
            }

            result.onFailure {
                errorMessage = "Unable to sync system photos right now."
            }
        }
        mediaSyncJob?.join()
    }

    fun saveCapturedPhoto(uri: Uri) {
        viewModelScope.launch {
            isSaving = true
            val location = currentLocation
                ?.takeIf {
                    LocationTracker.isLocationFresh(
                        it,
                        LocationTracker.PHOTO_LOCATION_MAX_AGE_MS
                    )
                }
                ?: locationTracker.getCurrentLocation()
            if (location == null) {
                errorMessage = "Photo saved, but location was unavailable."
                isSaving = false
                return@launch
            }

            repository.addPhoto(
                PhotoEntity(
                    uri = uri.toString(),
                    latitude = location.latitude,
                    longitude = location.longitude,
                    timestamp = System.currentTimeMillis()
                )
            )
            currentLocation = location
            isSaving = false
        }
    }

    fun selectPhoto(photo: PhotoEntity) {
        selectedPhoto = photo
        selectedPhotoGroup = listOf(photo)
    }

    fun selectPhotoGroup(photos: List<PhotoEntity>) {
        selectedPhotoGroup = photos.sortedByDescending(PhotoEntity::timestamp)
        selectedPhoto = selectedPhotoGroup.firstOrNull()
    }

    fun clearSelection() {
        selectedPhoto = null
        selectedPhotoGroup = emptyList()
    }

    fun clearError() {
        errorMessage = null
    }

    override fun onCleared() {
        locationUpdatesJob?.cancel()
        observerDebounceJob?.cancel()
        mediaSyncJob?.cancel()
        mediaObserver?.let {
            getApplication<Application>().contentResolver.unregisterContentObserver(it)
        }
        mediaObserver = null
        super.onCleared()
    }
}
