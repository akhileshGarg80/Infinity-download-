package com.turbosaver.app.ui

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.turbosaver.app.TurboSaverApp
import com.turbosaver.app.data.model.AppPreferences
import com.turbosaver.app.data.model.AudioFormat
import com.turbosaver.app.data.model.DownloadTask
import com.turbosaver.app.data.model.EngineState
import com.turbosaver.app.data.model.HistoryItem
import com.turbosaver.app.data.model.MediaAnalysis
import com.turbosaver.app.data.model.MediaFormatOption
import com.turbosaver.app.data.model.VideoQuality
import com.turbosaver.app.data.model.WallpaperPreset
import com.turbosaver.app.service.DownloadForegroundService
import com.turbosaver.app.util.FormatUtils
import com.turbosaver.app.util.UrlUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class DownloadUiState(
    val urlInput: String = "",
    val isAnalyzing: Boolean = false,
    val analysis: MediaAnalysis? = null,
    val analysisError: String? = null,
    val selectedTab: Int = 0,
    val cacheSizeText: String = "0 B",
    val cookieDomains: Set<String> = emptySet(),
    val statusBanner: String? = null
)

class TurboSaverViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as TurboSaverApp

    val engineState: StateFlow<EngineState> = app.engineManager.engineState
    val preferences: StateFlow<AppPreferences> = app.preferencesStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())
    val activeQueue: StateFlow<List<DownloadTask>> = DownloadForegroundService.tasks
    val history: StateFlow<List<HistoryItem>> = app.historyStore.items

    private val _uiState = MutableStateFlow(DownloadUiState())
    val uiState: StateFlow<DownloadUiState> = _uiState.asStateFlow()

    init {
        refreshStorageInfo()
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index.coerceIn(0, 2)) }
        if (index == 2) refreshStorageInfo()
    }

    fun updateUrlInput(value: String) {
        _uiState.update { it.copy(urlInput = value, analysisError = null) }
    }

    fun clearUrl() {
        _uiState.update { it.copy(urlInput = "", analysis = null, analysisError = null) }
    }

    fun handleIncomingShareText(sharedText: String) {
        val extracted = UrlUtils.extractFirstUrl(sharedText) ?: return
        _uiState.update {
            it.copy(
                urlInput = extracted,
                selectedTab = 0,
                analysis = null,
                analysisError = null
            )
        }
        analyzeCurrentUrl()
    }

    fun analyzeCurrentUrl() {
        val raw = _uiState.value.urlInput.trim()
        val url = UrlUtils.extractFirstUrl(raw) ?: raw
        if (!UrlUtils.isValidHttpUrl(url)) {
            _uiState.update {
                it.copy(analysisError = "Enter a valid HTTP or HTTPS media link.")
            }
            return
        }
        _uiState.update { it.copy(urlInput = url, isAnalyzing = true, analysisError = null, analysis = null) }
        viewModelScope.launch {
            try {
                val result = app.engineManager.analyzeUrl(url, preferences.value)
                _uiState.update { it.copy(isAnalyzing = false, analysis = result) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        analysisError = e.localizedMessage ?: "Failed to analyze link."
                    )
                }
            }
        }
    }

    fun enqueueFormat(option: MediaFormatOption) {
        val analysis = _uiState.value.analysis ?: return
        val task = DownloadTask(
            id = UUID.randomUUID().toString(),
            url = analysis.url,
            title = analysis.title,
            uploader = analysis.uploader,
            platform = analysis.platform,
            thumbnailUrl = analysis.thumbnailUrl,
            kind = option.kind,
            formatId = option.id,
            formatLabel = option.label,
            audioFormat = preferences.value.defaultAudioFormat
        )
        DownloadForegroundService.enqueueTask(app, task)
        _uiState.update {
            it.copy(
                selectedTab = 1,
                statusBanner = "Added \"${analysis.title.take(36)}\" to queue"
            )
        }
        Toast.makeText(app, "Queued ${option.label}", Toast.LENGTH_SHORT).show()
    }

    fun pauseTask(id: String) = DownloadForegroundService.pauseTask(app, id)
    fun resumeTask(id: String) = DownloadForegroundService.resumeTask(app, id)
    fun cancelTask(id: String) = DownloadForegroundService.cancelTask(app, id)
    fun clearFinishedTasks() = DownloadForegroundService.clearFinished(app)

    fun openHistoryItem(item: HistoryItem) {
        runCatching {
            app.startActivity(app.storageManager.buildOpenIntent(item.contentUri, item.mimeType))
        }.onFailure {
            Toast.makeText(app, "No compatible app found to open ${item.fileName}", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareHistoryItem(item: HistoryItem) {
        runCatching {
            app.startActivity(app.storageManager.buildShareIntent(item.contentUri, item.mimeType, item.title))
        }.onFailure {
            Toast.makeText(app, "Unable to share file", Toast.LENGTH_SHORT).show()
        }
    }

    fun deleteHistoryItem(item: HistoryItem) {
        viewModelScope.launch {
            app.storageManager.deleteSavedMedia(item.contentUri)
            app.historyStore.remove(item.id)
        }
    }

    fun updateYtDlp() {
        viewModelScope.launch {
            val result = app.engineManager.updateEngine()
            val msg = result.getOrElse { it.localizedMessage ?: "Update failed" }
            Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
        }
    }

    fun setDefaultVideoQuality(quality: VideoQuality) {
        viewModelScope.launch { app.preferencesStore.updateDefaultVideoQuality(quality) }
    }

    fun setDefaultAudioFormat(format: AudioFormat) {
        viewModelScope.launch { app.preferencesStore.updateDefaultAudioFormat(format) }
    }

    fun setUseCookies(enabled: Boolean) {
        viewModelScope.launch { app.preferencesStore.updateUseCookies(enabled) }
    }

    fun setUseAria2c(enabled: Boolean) {
        viewModelScope.launch { app.preferencesStore.updateUseAria2c(enabled) }
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch { app.preferencesStore.updateWifiOnly(enabled) }
    }

    fun setEmbedThumbnail(enabled: Boolean) {
        viewModelScope.launch { app.preferencesStore.updateEmbedThumbnail(enabled) }
    }

    fun setEmbedMetadata(enabled: Boolean) {
        viewModelScope.launch { app.preferencesStore.updateEmbedMetadata(enabled) }
    }

    fun setAutoAnalyzeClipboard(enabled: Boolean) {
        viewModelScope.launch { app.preferencesStore.updateAutoAnalyzeClipboard(enabled) }
    }

    fun setWallpaperPreset(preset: WallpaperPreset) {
        viewModelScope.launch { app.preferencesStore.updateWallpaperPreset(preset) }
    }

    fun setCustomWallpaperUri(uri: String?) {
        viewModelScope.launch { app.preferencesStore.updateCustomWallpaperUri(uri) }
    }

    fun clearSavedCookies() {
        viewModelScope.launch {
            app.cookieStore.clearAll()
            app.preferencesStore.updateUseCookies(false)
            refreshStorageInfo()
            Toast.makeText(app, "Cleared all saved local cookies", Toast.LENGTH_SHORT).show()
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            val freed = app.storageManager.clearTempCache()
            refreshStorageInfo()
            Toast.makeText(app, "Cleared ${FormatUtils.formatBytes(freed)} cache", Toast.LENGTH_SHORT).show()
        }
    }

    fun refreshStorageInfo() {
        val bytes = app.storageManager.getCacheSizeBytes()
        _uiState.update {
            it.copy(
                cacheSizeText = FormatUtils.formatBytes(bytes),
                cookieDomains = app.cookieStore.getSavedDomains()
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }
}
