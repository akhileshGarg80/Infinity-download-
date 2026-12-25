package com.turbosaver.app.engine

import android.content.Context
import android.util.Log
import com.turbosaver.app.data.local.CookieStore
import com.turbosaver.app.data.model.AppPreferences
import com.turbosaver.app.data.model.AudioFormat
import com.turbosaver.app.data.model.DownloadTask
import com.turbosaver.app.data.model.EngineState
import com.turbosaver.app.data.model.MediaAnalysis
import com.turbosaver.app.data.model.MediaFormatOption
import com.turbosaver.app.data.model.MediaKind
import com.turbosaver.app.util.FormatUtils
import com.turbosaver.app.util.UrlUtils
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.util.regex.Pattern

data class EngineProgress(
    val percent: Float,
    val etaSeconds: Long,
    val speedText: String,
    val statusLine: String,
    val isMerging: Boolean
)

class DownloadEngineManager(
    private val context: Context,
    private val cookieStore: CookieStore
) {
    private val tag = "DownloadEngine"
    private val speedRegex = Pattern.compile("at\\s+([\\d.]+\\s*[KMGTP]?i?B/s)", Pattern.CASE_INSENSITIVE)

    private val _engineState = MutableStateFlow(EngineState())
    val engineState: StateFlow<EngineState> = _engineState.asStateFlow()

    suspend fun initializeInBackground() = withContext(Dispatchers.IO) {
        if (_engineState.value.isInitialized || _engineState.value.isInitializing) return@withContext
        _engineState.update {
            it.copy(isInitializing = true, statusText = "Initializing yt-dlp & FFmpeg…", lastError = null)
        }
        try {
            YoutubeDL.getInstance().init(context)
            val ffmpegReady = runCatching {
                FFmpeg.getInstance().init(context)
                true
            }.getOrElse { e ->
                Log.w(tag, "FFmpeg init failed", e)
                false
            }
            val aria2Ready = runCatching {
                Aria2c.getInstance().init(context)
                true
            }.getOrElse { e ->
                Log.w(tag, "aria2c init failed", e)
                false
            }
            val version = runCatching {
                YoutubeDL.getInstance().version(context) ?: "Unknown"
            }.getOrDefault("Unknown")

            _engineState.update {
                it.copy(
                    isInitialized = true,
                    isInitializing = false,
                    ytDlpVersion = version,
                    ffmpegAvailable = ffmpegReady,
                    aria2cAvailable = aria2Ready,
                    statusText = if (ffmpegReady) "Ready · yt-dlp + FFmpeg" else "Ready · FFmpeg unavailable"
                )
            }
        } catch (e: Exception) {
            Log.e(tag, "Engine initialization failed", e)
            _engineState.update {
                it.copy(
                    isInitialized = false,
                    isInitializing = false,
                    statusText = "Initialization failed",
                    lastError = e.localizedMessage ?: e.toString()
                )
            }
        }
    }

    suspend fun updateEngine(): Result<String> = withContext(Dispatchers.IO) {
        if (!_engineState.value.isInitialized) {
            initializeInBackground()
        }
        _engineState.update { it.copy(isUpdating = true, statusText = "Checking for yt-dlp updates…") }
        return@withContext try {
            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context,
                YoutubeDL.UpdateChannel._STABLE
            )
            val newVersion = YoutubeDL.getInstance().version(context) ?: _engineState.value.ytDlpVersion
            val message = when (status) {
                YoutubeDL.UpdateStatus.DONE -> "Updated to $newVersion"
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "Already up to date ($newVersion)"
                else -> "Engine version $newVersion"
            }
            _engineState.update {
                it.copy(
                    isUpdating = false,
                    ytDlpVersion = newVersion,
                    statusText = message,
                    lastError = null
                )
            }
            Result.success(message)
        } catch (e: Exception) {
            val err = e.localizedMessage ?: "Failed to update yt-dlp"
            _engineState.update {
                it.copy(
                    isUpdating = false,
                    statusText = "Update failed",
                    lastError = err
                )
            }
            Result.failure(e)
        }
    }

    suspend fun analyzeUrl(url: String, prefs: AppPreferences): MediaAnalysis =
        withContext(Dispatchers.IO) {
            val cleanUrl = url.trim()
            val platform = UrlUtils.detectPlatformLabel(cleanUrl)

            if (UrlUtils.isDirectMediaUrl(cleanUrl)) {
                val ext = UrlUtils.guessExtension(cleanUrl, "mp4")
                val kind = when (ext) {
                    "mp3", "m4a", "aac", "ogg", "flac", "wav", "opus" -> MediaKind.AUDIO
                    "jpg", "jpeg", "png", "webp", "gif", "bmp" -> MediaKind.IMAGE
                    "mp4", "mkv", "webm", "mov", "avi", "m4v" -> MediaKind.VIDEO
                    else -> MediaKind.FILE
                }
                val fileName = UrlUtils.sanitizeFileName(
                    cleanUrl.substringBefore('?').substringAfterLast('/').ifBlank { "direct_file.$ext" }
                )
                return@withContext MediaAnalysis(
                    url = cleanUrl,
                    title = fileName,
                    uploader = platform,
                    platform = platform,
                    thumbnailUrl = if (kind == MediaKind.IMAGE) cleanUrl else null,
                    durationSeconds = 0L,
                    isDirectFile = true,
                    availableFormats = listOf(
                        MediaFormatOption(
                            id = "direct",
                            label = "Original ${ext.uppercase()}",
                            kind = kind,
                            extension = ext
                        )
                    )
                )
            }

            if (!_engineState.value.isInitialized) {
                initializeInBackground()
                if (!_engineState.value.isInitialized) {
                    error(_engineState.value.lastError ?: "Download engine is not ready yet.")
                }
            }

            val runWithCookie: suspend (File?) -> VideoInfo = { cookieFile ->
                val request = YoutubeDLRequest(cleanUrl).apply {
                    addOption("--no-playlist")
                    addOption("--no-warnings")
                    if (cookieFile != null) {
                        addOption("--cookies", cookieFile.absolutePath)
                    }
                }
                YoutubeDL.getInstance().getInfo(request)
            }

            val info = if (prefs.useCookies && cookieStore.hasSavedCookies()) {
                cookieStore.withTemporaryCookieFile(runWithCookie)
            } else {
                runWithCookie(null)
            }

            val formats = info.formats.orEmpty()
            val heightsAvailable = formats
                .map { it.height }
                .filter { it > 0 }
                .toSet()

            val videoOptions = listOf(1080, 720, 480, 360)
                .filter { target -> heightsAvailable.isEmpty() || heightsAvailable.any { it >= target } }
                .map { height ->
                    val matchingSize = formats
                        .filter { it.height in (height - 80)..(height + 20) }
                        .maxOfOrNull { it.fileSize }
                        ?.takeIf { it > 0L }
                    MediaFormatOption(
                        id = "video_$height",
                        label = "${height}p MP4",
                        kind = MediaKind.VIDEO,
                        height = height,
                        extension = "mp4",
                        approxSizeBytes = matchingSize
                    )
                }
                .ifEmpty {
                    listOf(
                        MediaFormatOption(
                            id = "video_best",
                            label = "Best Video MP4",
                            kind = MediaKind.VIDEO,
                            extension = "mp4"
                        )
                    )
                }

            val audioOptions = listOf(
                MediaFormatOption(
                    id = "audio_mp3",
                    label = "MP3 Audio (192 kbps)",
                    kind = MediaKind.AUDIO,
                    extension = "mp3",
                    isAudioOnly = true
                ),
                MediaFormatOption(
                    id = "audio_m4a",
                    label = "M4A Audio (Best)",
                    kind = MediaKind.AUDIO,
                    extension = "m4a",
                    isAudioOnly = true
                )
            )

            MediaAnalysis(
                url = cleanUrl,
                title = info.title?.takeIf { it.isNotBlank() } ?: "$platform Media",
                uploader = info.uploader?.takeIf { it.isNotBlank() } ?: platform,
                platform = platform,
                thumbnailUrl = info.thumbnail,
                durationSeconds = info.duration.toLong().coerceAtLeast(0L),
                isDirectFile = false,
                availableFormats = videoOptions + audioOptions
            )
        }

    suspend fun downloadWithYtDlp(
        task: DownloadTask,
        outputDir: File,
        prefs: AppPreferences,
        onProgress: (EngineProgress) -> Unit
    ): File = withContext(Dispatchers.IO) {
        if (!_engineState.value.isInitialized) {
            initializeInBackground()
        }
        val executeBlock: suspend (File?) -> File = { cookieFile ->
            val request = YoutubeDLRequest(task.url).apply {
                addOption("--no-playlist")
                addOption("--continue") // Enables reliable pause/resume on .part files
                addOption("--newline")
                addOption("--no-mtime")
                addOption("-o", "${outputDir.absolutePath}/%(title).80B [%(id)s].%(ext)s")

                if (cookieFile != null) {
                    addOption("--cookies", cookieFile.absolutePath)
                }

                if (prefs.embedMetadata) {
                    addOption("--embed-metadata")
                }

                if (prefs.useAria2c && _engineState.value.aria2cAvailable) {
                    addOption("--downloader", "libaria2c.so")
                    addOption("--downloader-args", "aria2c:\"--max-connection-per-server=8 --min-split-size=1M\"")
                }

                when (task.kind) {
                    MediaKind.AUDIO -> {
                        val audioExt = if (task.formatId == "audio_m4a" || task.audioFormat == AudioFormat.M4A) {
                            "m4a"
                        } else {
                            "mp3"
                        }
                        addOption("-x")
                        addOption("--audio-format", audioExt)
                        addOption("--audio-quality", "0")
                        if (prefs.embedThumbnail && _engineState.value.ffmpegAvailable) {
                            addOption("--embed-thumbnail")
                        }
                    }

                    MediaKind.VIDEO -> {
                        val maxHeight = task.formatId.removePrefix("video_").toIntOrNull()
                        val selector = if (maxHeight != null) {
                            "bestvideo[height<=$maxHeight]+bestaudio/best[height<=$maxHeight]/best"
                        } else {
                            "bestvideo+bestaudio/best"
                        }
                        addOption("-f", selector)
                        addOption("--merge-output-format", "mp4")
                        if (prefs.embedThumbnail && _engineState.value.ffmpegAvailable) {
                            addOption("--embed-thumbnail")
                        }
                    }

                    else -> {
                        addOption("-f", "best")
                    }
                }
            }

            YoutubeDL.getInstance().execute(request, task.id) { progress, etaInSeconds, line ->
                val merging = line.contains("[Merger]", ignoreCase = true) ||
                    line.contains("[ExtractAudio]", ignoreCase = true) ||
                    line.contains("Merging formats", ignoreCase = true)
                val speedMatcher = speedRegex.matcher(line)
                val speedText = if (speedMatcher.find()) speedMatcher.group(1).orEmpty() else ""
                val safePercent = when {
                    merging -> 98f
                    progress >= 0f -> progress.coerceIn(0f, 99f)
                    else -> 0f
                }
                val statusLabel = when {
                    merging -> "Merging streams with FFmpeg…"
                    etaInSeconds > 0 -> "ETA ${FormatUtils.formatEta(etaInSeconds)}"
                    else -> "Downloading…"
                }
                onProgress(
                    EngineProgress(
                        percent = safePercent,
                        etaSeconds = etaInSeconds,
                        speedText = speedText,
                        statusLine = statusLabel,
                        isMerging = merging
                    )
                )
            }

            val outputFile = outputDir.listFiles()
                ?.filter { file ->
                    file.isFile &&
                        !file.name.endsWith(".part") &&
                        !file.name.endsWith(".ytdl") &&
                        !file.name.endsWith(".temp")
                }
                ?.maxByOrNull { it.lastModified() }
                ?: error("Download completed but output file was not found in temporary workspace.")

            outputFile
        }

        if (prefs.useCookies && cookieStore.hasSavedCookies()) {
            cookieStore.withTemporaryCookieFile(executeBlock)
        } else {
            executeBlock(null)
        }
    }

    fun cancelProcess(taskId: String) {
        runCatching {
            YoutubeDL.getInstance().destroyProcessById(taskId)
        }
    }
}
