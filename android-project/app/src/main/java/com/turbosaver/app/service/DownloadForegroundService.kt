package com.turbosaver.app.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.turbosaver.app.TurboSaverApp
import com.turbosaver.app.data.model.DownloadStatus
import com.turbosaver.app.data.model.DownloadTask
import com.turbosaver.app.data.model.HistoryItem
import com.turbosaver.app.util.UrlUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

/**
 * Runs background downloads reliably even when the screen is locked using a
 * PARTIAL_WAKE_LOCK and Android dataSync Foreground Service.
 */
class DownloadForegroundService : Service() {

    companion object {
        const val ACTION_ENQUEUE = "com.turbosaver.app.action.ENQUEUE"
        const val ACTION_CANCEL = "com.turbosaver.app.action.CANCEL"
        const val ACTION_PAUSE = "com.turbosaver.app.action.PAUSE"
        const val ACTION_RESUME = "com.turbosaver.app.action.RESUME"
        const val ACTION_CLEAR_FINISHED = "com.turbosaver.app.action.CLEAR_FINISHED"
        const val EXTRA_TASK_JSON = "extra_task_json"
        const val EXTRA_TASK_ID = "extra_task_id"

        private val json = Json { ignoreUnknownKeys = true }

        private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
        val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

        fun enqueueTask(context: Context, task: DownloadTask) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_ENQUEUE
                putExtra(EXTRA_TASK_JSON, json.encodeToString(task))
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancelTask(context: Context, taskId: String) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_TASK_ID, taskId)
            }
            context.startService(intent)
        }

        fun pauseTask(context: Context, taskId: String) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_PAUSE
                putExtra(EXTRA_TASK_ID, taskId)
            }
            context.startService(intent)
        }

        fun resumeTask(context: Context, taskId: String) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_RESUME
                putExtra(EXTRA_TASK_ID, taskId)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun clearFinished(context: Context) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_CLEAR_FINISHED
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var queueProcessorJob: Job? = null
    private var activeTaskId: String? = null
    private val cancelledFlags = ConcurrentHashMap<String, Boolean>()
    private val pausedFlags = ConcurrentHashMap<String, Boolean>()
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        DownloadNotificationHelper.ensureChannels(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ENQUEUE -> {
                val raw = intent.getStringExtra(EXTRA_TASK_JSON)
                val task = raw?.let { runCatching { json.decodeFromString<DownloadTask>(it) }.getOrNull() }
                if (task != null) {
                    cancelledFlags.remove(task.id)
                    pausedFlags.remove(task.id)
                    _tasks.update { listOf(task) + it.filterNot { existing -> existing.id == task.id } }
                    promoteForeground(task)
                    ensureQueueRunning()
                }
            }

            ACTION_PAUSE -> {
                val id = intent.getStringExtra(EXTRA_TASK_ID) ?: return START_NOT_STICKY
                pausedFlags[id] = true
                if (activeTaskId == id) {
                    (application as TurboSaverApp).engineManager.cancelProcess(id)
                }
                updateTask(id) {
                    it.copy(
                        status = DownloadStatus.PAUSED,
                        speedText = "",
                        etaText = "",
                        statusMessage = "Paused · tap Resume to continue"
                    )
                }
            }

            ACTION_RESUME -> {
                val id = intent.getStringExtra(EXTRA_TASK_ID) ?: return START_NOT_STICKY
                pausedFlags.remove(id)
                cancelledFlags.remove(id)
                updateTask(id) {
                    it.copy(
                        status = DownloadStatus.QUEUED,
                        statusMessage = "Queued to resume…",
                        errorLog = null
                    )
                }
                promoteForeground(_tasks.value.firstOrNull { it.id == id })
                ensureQueueRunning()
            }

            ACTION_CANCEL -> {
                val id = intent.getStringExtra(EXTRA_TASK_ID) ?: return START_NOT_STICKY
                cancelledFlags[id] = true
                if (activeTaskId == id) {
                    (application as TurboSaverApp).engineManager.cancelProcess(id)
                }
                updateTask(id) {
                    it.copy(
                        status = DownloadStatus.CANCELLED,
                        speedText = "",
                        etaText = "",
                        statusMessage = "Cancelled"
                    )
                }
            }

            ACTION_CLEAR_FINISHED -> {
                _tasks.update { list ->
                    list.filter {
                        it.status == DownloadStatus.QUEUED ||
                            it.status == DownloadStatus.PREPARING ||
                            it.status == DownloadStatus.DOWNLOADING ||
                            it.status == DownloadStatus.MERGING ||
                            it.status == DownloadStatus.PAUSED
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun promoteForeground(task: DownloadTask?) {
        val queued = _tasks.value.count { it.status == DownloadStatus.QUEUED }
        val notification = DownloadNotificationHelper.buildProgressNotification(this, task, queued)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                DownloadNotificationHelper.FOREGROUND_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(DownloadNotificationHelper.FOREGROUND_NOTIFICATION_ID, notification)
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TurboSaver::DownloadWakeLock")
            .apply { acquire(60 * 60 * 1000L) }
    }

    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        wakeLock = null
    }

    private fun ensureQueueRunning() {
        if (queueProcessorJob?.isActive == true) return
        queueProcessorJob = serviceScope.launch {
            acquireWakeLock()
            try {
                while (true) {
                    val next = _tasks.value.lastOrNull { it.status == DownloadStatus.QUEUED } ?: break
                    processSingleTask(next)
                }
            } finally {
                activeTaskId = null
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private suspend fun processSingleTask(task: DownloadTask) {
        val app = application as TurboSaverApp
        activeTaskId = task.id
        val prefs = app.preferencesStore.preferences.first()

        if (prefs.wifiOnly && !isOnUnmeteredNetwork()) {
            updateTask(task.id) {
                it.copy(
                    status = DownloadStatus.PAUSED,
                    statusMessage = "Waiting for Wi-Fi (Wi-Fi-only enabled)"
                )
            }
            return
        }

        updateTask(task.id) {
            it.copy(
                status = DownloadStatus.PREPARING,
                statusMessage = "Starting download…",
                errorLog = null
            )
        }

        val workspaceDir = app.storageManager.getTempWorkspaceDir(task.id)
        try {
            val isDirect = UrlUtils.isDirectMediaUrl(task.url)
            val resultFile = if (isDirect) {
                app.directDownloader.download(
                    url = task.url,
                    outputDir = workspaceDir,
                    desiredBaseName = task.title,
                    isCancelled = {
                        cancelledFlags[task.id] == true || pausedFlags[task.id] == true
                    },
                    onProgress = { progress ->
                        val updated = updateTask(task.id) {
                            it.copy(
                                status = DownloadStatus.DOWNLOADING,
                                progressPercent = progress.percent,
                                speedText = progress.speedText,
                                etaText = if (progress.etaSeconds > 0) "${progress.etaSeconds}s" else "",
                                statusMessage = progress.statusLine
                            )
                        }
                        notifyProgress(updated)
                    }
                )
            } else {
                app.engineManager.downloadWithYtDlp(
                    task = task,
                    outputDir = workspaceDir,
                    prefs = prefs,
                    onProgress = { progress ->
                        val updated = updateTask(task.id) {
                            it.copy(
                                status = if (progress.isMerging) DownloadStatus.MERGING else DownloadStatus.DOWNLOADING,
                                progressPercent = progress.percent,
                                speedText = progress.speedText,
                                etaText = if (progress.etaSeconds > 0) "${progress.etaSeconds}s" else "",
                                statusMessage = progress.statusLine
                            )
                        }
                        notifyProgress(updated)
                    }
                )
            }

            if (pausedFlags[task.id] == true || cancelledFlags[task.id] == true) {
                return
            }

            val saved = app.storageManager.saveToPublicDownloads(resultFile, resultFile.name)
            workspaceDir.deleteRecursively()

            app.historyStore.add(
                HistoryItem(
                    id = task.id,
                    title = task.title,
                    sourceUrl = task.url,
                    platform = task.platform,
                    uploader = task.uploader,
                    kind = task.kind,
                    formatLabel = task.formatLabel,
                    fileName = saved.displayName,
                    contentUri = saved.contentUri.toString(),
                    mimeType = saved.mimeType,
                    fileSizeBytes = saved.sizeBytes,
                    completedAtMillis = System.currentTimeMillis()
                )
            )

            updateTask(task.id) {
                it.copy(
                    status = DownloadStatus.COMPLETED,
                    progressPercent = 100f,
                    speedText = "",
                    etaText = "",
                    statusMessage = "Saved to Downloads/TurboSaver/${saved.displayName}",
                    outputUri = saved.contentUri.toString(),
                    outputFileName = saved.displayName,
                    fileSizeBytes = saved.sizeBytes
                )
            }
            DownloadNotificationHelper.showCompletedNotification(this, task.title, saved.displayName)
        } catch (ce: CancellationException) {
            if (pausedFlags[task.id] != true) {
                updateTask(task.id) {
                    it.copy(status = DownloadStatus.CANCELLED, statusMessage = "Cancelled")
                }
            }
            throw ce
        } catch (e: Exception) {
            if (pausedFlags[task.id] == true) {
                updateTask(task.id) {
                    it.copy(
                        status = DownloadStatus.PAUSED,
                        speedText = "",
                        etaText = "",
                        statusMessage = "Paused · tap Resume to continue"
                    )
                }
            } else if (cancelledFlags[task.id] == true || e.message == "CANCELLED_BY_USER") {
                workspaceDir.deleteRecursively()
                updateTask(task.id) {
                    it.copy(
                        status = DownloadStatus.CANCELLED,
                        speedText = "",
                        etaText = "",
                        statusMessage = "Cancelled"
                    )
                }
            } else {
                val trace = buildString {
                    appendLine(e.message ?: e::class.simpleName ?: "Unknown error")
                    e.stackTrace.take(8).forEach { appendLine("  at $it") }
                }
                updateTask(task.id) {
                    it.copy(
                        status = DownloadStatus.FAILED,
                        speedText = "",
                        etaText = "",
                        statusMessage = e.localizedMessage?.take(120) ?: "Download failed",
                        errorLog = trace
                    )
                }
            }
        } finally {
            activeTaskId = null
        }
    }

    private fun updateTask(id: String, transform: (DownloadTask) -> DownloadTask): DownloadTask? {
        var result: DownloadTask? = null
        _tasks.update { list ->
            list.map { item ->
                if (item.id == id) {
                    transform(item).also { result = it }
                } else {
                    item
                }
            }
        }
        return result
    }

    private fun notifyProgress(task: DownloadTask?) {
        val manager = getSystemService(NotificationManager::class.java)
        val queued = _tasks.value.count { it.status == DownloadStatus.QUEUED }
        manager.notify(
            DownloadNotificationHelper.FOREGROUND_NOTIFICATION_ID,
            DownloadNotificationHelper.buildProgressNotification(this, task, queued)
        )
    }

    private fun isOnUnmeteredNetwork(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }
}
