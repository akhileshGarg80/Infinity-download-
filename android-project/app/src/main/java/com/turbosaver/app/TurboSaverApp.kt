package com.turbosaver.app

import android.app.Application
import com.turbosaver.app.data.local.CookieStore
import com.turbosaver.app.data.local.HistoryStore
import com.turbosaver.app.data.local.PreferencesStore
import com.turbosaver.app.engine.DirectMediaDownloader
import com.turbosaver.app.engine.DownloadEngineManager
import com.turbosaver.app.service.DownloadNotificationHelper
import com.turbosaver.app.storage.MediaStorageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TurboSaverApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var cookieStore: CookieStore
        private set
    lateinit var historyStore: HistoryStore
        private set
    lateinit var preferencesStore: PreferencesStore
        private set
    lateinit var storageManager: MediaStorageManager
        private set
    lateinit var engineManager: DownloadEngineManager
        private set
    lateinit var directDownloader: DirectMediaDownloader
        private set

    override fun onCreate() {
        super.onCreate()
        cookieStore = CookieStore(this)
        historyStore = HistoryStore(this)
        preferencesStore = PreferencesStore(this)
        storageManager = MediaStorageManager(this)
        engineManager = DownloadEngineManager(this, cookieStore)
        directDownloader = DirectMediaDownloader()

        DownloadNotificationHelper.ensureChannels(this)

        applicationScope.launch {
            historyStore.load()
            engineManager.initializeInBackground()
        }
    }
}
