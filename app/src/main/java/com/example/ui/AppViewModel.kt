package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.DownloadDao
import com.example.data.DownloadEntity
import com.example.downloader.MediaDownloaderEngine
import com.example.downloader.MediaParser
import com.example.downloader.MediaStream
import com.example.firebase.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

sealed interface AuthUiState {
    object Idle : AuthUiState
    object Loading : AuthUiState
    data class Success(val user: NoirUser) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

sealed interface SearchUiState {
    object Idle : SearchUiState
    object Searching : SearchUiState
    data class Success(val streams: List<MediaStream>) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val downloadDao: DownloadDao = db.downloadDao()
    
    // Engine and Firebase helpers
    private val downloaderEngine = MediaDownloaderEngine(application, downloadDao)
    val authService = FirebaseAuthService(application)
    val firestoreService = FirebaseFirestoreService(application)
    val remoteConfigHelper = RemoteConfigHelper(application)

    // UI flows: Navigation & System States
    val currentUser: StateFlow<NoirUser?> = authService.currentUser
    val updateStatus: StateFlow<UpdateStatus> = remoteConfigHelper.updateState
    val isFirebaseAvailable: StateFlow<Boolean> = authService.isFirebaseAvailable

    private val _authUiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authUiState: StateFlow<AuthUiState> = _authUiState

    // Downloader Screen Input States
    val inputUrl = MutableStateFlow("")
    
    private val _searchUiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val searchUiState: StateFlow<SearchUiState> = _searchUiState

    private val _downloadHistory = MutableStateFlow<List<DownloadEntity>>(emptyList())
    val downloadHistory: StateFlow<List<DownloadEntity>> = _downloadHistory

    // Preferences
    val userPreferences = MutableStateFlow(DeviceSettings())

    // Active downloading live metrics
    val activeDownloadingTitle = MutableStateFlow<String?>(null)
    val activeDownloadingProgress = MutableStateFlow(0f)
    val activeDownloadingPct = MutableStateFlow("0%")

    init {
        // Collect DB history
        viewModelScope.launch {
            downloadDao.getAllDownloads().collect { list ->
                _downloadHistory.value = list
            }
        }
        
        // Listen to currentUser to fetch firestore configuration settings if loaded
        viewModelScope.launch {
            currentUser.collect { user ->
                if (user != null) {
                    _authUiState.value = AuthUiState.Success(user)
                    // Fetch configurations
                    val config = firestoreService.getPreferences(user.uid)
                    if (config != null) {
                        userPreferences.value = config
                    }
                } else {
                    _authUiState.value = AuthUiState.Idle
                }
            }
        }
    }

    // SEARCH & CRAWL Link
    fun searchMedia() {
        val url = inputUrl.value.trim()
        if (url.isEmpty()) {
            _searchUiState.value = SearchUiState.Error("Please enter a valid URL")
            return
        }

        _searchUiState.value = SearchUiState.Searching
        viewModelScope.launch {
            try {
                val streams = MediaParser.parseUrl(url)
                if (streams.isEmpty()) {
                    _searchUiState.value = SearchUiState.Error("No media stream links discovered at target URL.")
                } else {
                    _searchUiState.value = SearchUiState.Success(streams)
                }
            } catch (e: Exception) {
                _searchUiState.value = SearchUiState.Error("Link parser error: ${e.localizedMessage}")
            }
        }
    }

    fun resetSearch() {
        _searchUiState.value = SearchUiState.Idle
    }

    // EXECUTE DOWNLOAD
    fun startDownload(stream: MediaStream, forceBackground: Boolean = false) {
        viewModelScope.launch {
            val uid = currentUser.value?.uid ?: "anonymous_user"
            
            if (forceBackground) {
                // Background Download via system manager
                try {
                    val localId = downloaderEngine.downloadViaSystemManager(
                        url = stream.url,
                        title = stream.title,
                        format = stream.format,
                        quality = stream.quality
                    )
                    
                    // Retrieve inserting row to upload to Firestore
                    val loaded = DownloadEntity(
                        id = localId.toInt(),
                        url = stream.url,
                        title = stream.title,
                        format = stream.format,
                        quality = stream.quality,
                        status = "DOWNLOADING",
                        progress = 0.1f,
                        filePath = File(getApplication<Application>().getExternalFilesDir(null), "downloads").absolutePath,
                        timestamp = System.currentTimeMillis(),
                        fileSize = stream.sizeBytes
                    )
                    firestoreService.syncDownloadToCloud(uid, loaded)
                    Log.d("AppViewModel", "Launched background system download task.")
                } catch (e: Exception) {
                    Log.e("AppViewModel", "Failed background system download", e)
                }
            } else {
                // In-App Live progress download using custom thread connection
                activeDownloadingTitle.value = stream.title
                activeDownloadingProgress.value = 0f
                activeDownloadingPct.value = "0%"

                val extension = if (stream.format.lowercase().contains("mp3") || stream.format.lowercase().contains("audio")) "mp3" else "mp4"
                val fileName = "${stream.title.replace(Regex("[^a-zA-Z0-9.\\-]"), "_")}_${stream.quality}.$extension"
                val destinationPath = File(getApplication<Application>().getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS), fileName).absolutePath

                // Bootstrap local entity
                val localEntity = DownloadEntity(
                    url = stream.url,
                    title = stream.title,
                    format = stream.format,
                    quality = stream.quality,
                    status = "DOWNLOADING",
                    progress = 0f,
                    filePath = destinationPath,
                    timestamp = System.currentTimeMillis(),
                    fileSize = stream.sizeBytes
                )
                val dbId = downloadDao.insertDownload(localEntity).toInt()
                val activeEntity = localEntity.copy(id = dbId)

                try {
                    val downloadedFile = downloaderEngine.downloadWithLiveProgress(
                        url = stream.url,
                        title = stream.title,
                        format = stream.format,
                        quality = stream.quality
                    ) { progressValue, totalSize ->
                        activeDownloadingProgress.value = progressValue
                        val percentage = (progressValue * 100).toInt()
                        activeDownloadingPct.value = "$percentage%"

                        // Update local DB occasionally for smoothness
                        if (percentage % 10 == 0 || percentage == 100) {
                            val updated = activeEntity.copy(
                                progress = progressValue,
                                status = if (percentage == 100) "COMPLETED" else "DOWNLOADING",
                                fileSize = totalSize,
                                filePath = destinationPath
                            )
                            downloadDao.updateDownload(updated)
                            firestoreService.syncDownloadToCloud(uid, updated)
                        }
                    }

                    // Complete download database task
                    val finalEntity = activeEntity.copy(
                        status = "COMPLETED",
                        progress = 1.0f,
                        filePath = downloadedFile.absolutePath,
                        fileSize = downloadedFile.length()
                    )
                    downloadDao.updateDownload(finalEntity)
                    firestoreService.syncDownloadToCloud(uid, finalEntity)

                    activeDownloadingTitle.value = null
                    resetSearch()
                    inputUrl.value = ""
                } catch (e: Exception) {
                    Log.e("AppViewModel", "Live connection download failed", e)
                    val failedEntity = activeEntity.copy(
                        status = "FAILED",
                        progress = 0.5f,
                        filePath = "Error: ${e.localizedMessage}"
                    )
                    downloadDao.updateDownload(failedEntity)
                    firestoreService.syncDownloadToCloud(uid, failedEntity)
                    
                    activeDownloadingTitle.value = null
                    _searchUiState.value = SearchUiState.Error("Media stream capture broke: ${e.localizedMessage}")
                }
            }
        }
    }

    // AUTH ACTIONS
    fun login(email: String, password: String) {
        _authUiState.value = AuthUiState.Loading
        viewModelScope.launch {
            authService.signIn(email, password)
                .onSuccess { user ->
                    _authUiState.value = AuthUiState.Success(user)
                }
                .onFailure { error ->
                    _authUiState.value = AuthUiState.Error(error.localizedMessage ?: "Authenticatation failed")
                }
        }
    }

    fun register(email: String, password: String) {
        _authUiState.value = AuthUiState.Loading
        viewModelScope.launch {
            authService.signUp(email, password)
                .onSuccess { user ->
                    _authUiState.value = AuthUiState.Success(user)
                    // Setup default firestore preferences
                    firestoreService.savePreferences(user.uid, DeviceSettings())
                }
                .onFailure { error ->
                    _authUiState.value = AuthUiState.Error(error.localizedMessage ?: "Registration failed")
                }
        }
    }

    fun logout() {
        authService.signOut()
        _authUiState.value = AuthUiState.Idle
    }

    fun clearAuthError() {
        if (_authUiState.value is AuthUiState.Error) {
            _authUiState.value = AuthUiState.Idle
        }
    }

    // LIST OPERATIONS
    fun deleteDownload(download: DownloadEntity) {
        viewModelScope.launch {
            downloadDao.deleteDownload(download)
            try {
                // Delete actual local file to be clean!
                val file = File(download.filePath)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                Log.e("AppViewModel", "Failed to delete local downloaded file", e)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            downloadDao.clearAllHistory()
        }
    }

    // PREFERENCES
    fun updatePreferences(newSettings: DeviceSettings) {
        userPreferences.value = newSettings
        viewModelScope.launch {
            currentUser.value?.let { user ->
                firestoreService.savePreferences(userId = user.uid, settings = newSettings)
            }
        }
    }

    // REMOTE CONFIG SIMULATION TRIGGERS
    fun simulateRemoteUpdate(type: UpdateType) {
        remoteConfigHelper.simulateUpdate(type)
    }

    fun resetRemoteUpdate() {
        remoteConfigHelper.resetSimulation()
    }
}
