package com.turbosaver.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class MediaKind {
    VIDEO,
    AUDIO,
    IMAGE,
    FILE
}

@Serializable
enum class VideoQuality(val label: String, val maxHeight: Int) {
    Q1080P("1080p", 1080),
    Q720P("720p", 720),
    Q480P("480p", 480),
    Q360P("360p", 360)
}

@Serializable
enum class AudioFormat(val extension: String, val label: String) {
    MP3("mp3", "MP3 Audio"),
    M4A("m4a", "M4A Audio")
}

@Serializable
enum class WallpaperPreset(val title: String) {
    OBSIDIAN("Obsidian Glass"),
    AURORA("Deep Aurora"),
    VIOLET("Midnight Violet"),
    SOLID("Pure Obsidian")
}

@Serializable
enum class DownloadStatus {
    QUEUED,
    PREPARING,
    DOWNLOADING,
    MERGING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Serializable
data class MediaFormatOption(
    val id: String,
    val label: String,
    val kind: MediaKind,
    val height: Int? = null,
    val extension: String,
    val approxSizeBytes: Long? = null,
    val isAudioOnly: Boolean = false
)

@Serializable
data class MediaAnalysis(
    val url: String,
    val title: String,
    val uploader: String,
    val platform: String,
    val thumbnailUrl: String? = null,
    val durationSeconds: Long = 0L,
    val isDirectFile: Boolean = false,
    val availableFormats: List<MediaFormatOption> = emptyList()
)

@Serializable
data class DownloadTask(
    val id: String,
    val url: String,
    val title: String,
    val uploader: String = "",
    val platform: String = "",
    val thumbnailUrl: String? = null,
    val kind: MediaKind = MediaKind.VIDEO,
    val formatId: String = "best",
    val formatLabel: String = "720p MP4",
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progressPercent: Float = 0f,
    val speedText: String = "",
    val etaText: String = "",
    val statusMessage: String = "Waiting in queue",
    val errorLog: String? = null,
    val outputUri: String? = null,
    val outputFileName: String? = null,
    val fileSizeBytes: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class HistoryItem(
    val id: String,
    val title: String,
    val sourceUrl: String,
    val platform: String,
    val uploader: String,
    val kind: MediaKind,
    val formatLabel: String,
    val fileName: String,
    val contentUri: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val completedAtMillis: Long
)

@Serializable
data class EngineState(
    val isInitialized: Boolean = false,
    val isInitializing: Boolean = false,
    val isUpdating: Boolean = false,
    val ytDlpVersion: String = "Not initialized",
    val ffmpegAvailable: Boolean = false,
    val aria2cAvailable: Boolean = false,
    val statusText: String = "Initializing background engine…",
    val lastError: String? = null
)

@Serializable
data class AppPreferences(
    val defaultVideoQuality: VideoQuality = VideoQuality.Q720P,
    val defaultAudioFormat: AudioFormat = AudioFormat.MP3,
    val useCookies: Boolean = false,
    val useAria2c: Boolean = true,
    val wifiOnly: Boolean = false,
    val embedThumbnail: Boolean = true,
    val embedMetadata: Boolean = true,
    val autoAnalyzeClipboard: Boolean = false,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.OBSIDIAN,
    val customWallpaperUri: String? = null
)
