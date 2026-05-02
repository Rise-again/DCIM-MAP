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
import com.mapphotoapp.data.PhotoImportConsentStore
import com.mapphotoapp.data.PhotoRepository
import com.mapphotoapp.location.LocationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class PhotoImportPrompt {
    data class LegacyUnowned(val count: Int) : PhotoImportPrompt()
    data object FirstImport : PhotoImportPrompt()
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PhotoRepository(AppDatabase.getInstance(application).photoDao())
    private val importConsentStore = PhotoImportConsentStore(application)
    private val locationTracker = LocationTracker(application)
    private val activeUserId = MutableStateFlow<String?>(null)
    private var mediaObserver: ContentObserver? = null
    private var mediaObserverOwnerUserId: String? = null
    private var mediaSyncJob: Job? = null
    private var observerDebounceJob: Job? = null
    private var locationUpdatesJob: Job? = null

    val photos: StateFlow<List<PhotoEntity>> = activeUserId.flatMapLatest { ownerUserId ->
        if (ownerUserId == null) {
            flowOf(emptyList())
        } else {
            repository.observePhotos(ownerUserId)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    var photoImportPrompt: PhotoImportPrompt? by mutableStateOf(null)
        private set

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

    fun activateUser(ownerUserId: String) {
        if (activeUserId.value == ownerUserId) return

        clearAccountRuntimeState()
        activeUserId.value = ownerUserId

        viewModelScope.launch {
            val unownedCount = withContext(Dispatchers.IO) {
                repository.countUnownedPhotos()
            }
            photoImportPrompt = when {
                unownedCount > 0 -> PhotoImportPrompt.LegacyUnowned(unownedCount)
                !importConsentStore.hasImportConsent(ownerUserId) -> PhotoImportPrompt.FirstImport
                else -> null
            }

            if (photoImportPrompt == null) {
                startMediaSync()
            }
        }
    }

    fun clearUserData() {
        clearAccountRuntimeState()
        activeUserId.value = null
    }

    suspend fun deleteLocalDataForUser(ownerUserId: String) {
        withContext(Dispatchers.IO) {
            repository.deleteLocalPhotos(ownerUserId)
            importConsentStore.clearImportConsent(ownerUserId)
        }
    }

    fun confirmPhotoImport(assignUnownedPhotos: Boolean) {
        val ownerUserId = activeUserId.value ?: return
        val prompt = photoImportPrompt ?: return

        viewModelScope.launch {
            if (prompt is PhotoImportPrompt.LegacyUnowned && assignUnownedPhotos) {
                withContext(Dispatchers.IO) {
                    repository.claimUnownedPhotos(ownerUserId)
                }
            }
            importConsentStore.markImportConsented(ownerUserId)
            photoImportPrompt = null
            startMediaSync()
        }
    }

    fun skipPhotoImportPrompt() {
        photoImportPrompt = null
    }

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
        val ownerUserId = activeUserId.value ?: return
        if (!importConsentStore.hasImportConsent(ownerUserId)) return

        requestMediaSync(immediate = true)
        if (mediaObserver != null && mediaObserverOwnerUserId == ownerUserId) return

        unregisterMediaObserver()

        mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                requestMediaSync(immediate = false)
            }
        }
        mediaObserverOwnerUserId = ownerUserId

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
        val ownerUserId = activeUserId.value ?: return
        if (!importConsentStore.hasImportConsent(ownerUserId)) return

        observerDebounceJob?.cancel()
        observerDebounceJob = viewModelScope.launch {
            if (!immediate) delay(1_200L)
            runMediaSync(ownerUserId)
        }
    }

    private suspend fun runMediaSync(ownerUserId: String) {
        if (activeUserId.value != ownerUserId) return
        if (mediaSyncJob?.isActive == true) return

        mediaSyncJob = viewModelScope.launch {
            if (activeUserId.value != ownerUserId) return@launch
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
                        ownerUserId = ownerUserId,
                        context = getApplication(),
                        fallbackLocation = fallbackLocation,
                        isUserStillActive = { activeUserId.value == ownerUserId }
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
            val ownerUserId = activeUserId.value
            if (ownerUserId == null) {
                errorMessage = "Please log in before saving photos."
                return@launch
            }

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
                ownerUserId = ownerUserId,
                PhotoEntity(
                    ownerUserId = ownerUserId,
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

    private fun clearAccountRuntimeState() {
        observerDebounceJob?.cancel()
        mediaSyncJob?.cancel()
        unregisterMediaObserver()
        clearSelection()
        photoImportPrompt = null
        errorMessage = null
        isSaving = false
    }

    private fun unregisterMediaObserver() {
        mediaObserver?.let {
            getApplication<Application>().contentResolver.unregisterContentObserver(it)
        }
        mediaObserver = null
        mediaObserverOwnerUserId = null
    }

    override fun onCleared() {
        locationUpdatesJob?.cancel()
        clearAccountRuntimeState()
        super.onCleared()
    }
}
