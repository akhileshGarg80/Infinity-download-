package com.turbosaver.app.data.local

import android.content.Context
import com.turbosaver.app.data.model.HistoryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class HistoryStore(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
    }
    private val historyFile = File(context.filesDir, "download_history.json")
    private val mutex = Mutex()

    private val _items = MutableStateFlow<List<HistoryItem>>(emptyList())
    val items: StateFlow<List<HistoryItem>> = _items.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!historyFile.exists()) {
                _items.value = emptyList()
                return@withLock
            }
            _items.value = try {
                json.decodeFromString<List<HistoryItem>>(historyFile.readText())
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    suspend fun add(item: HistoryItem) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = listOf(item) + _items.value.filterNot { it.id == item.id }
            persist(updated)
        }
    }

    suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = _items.value.filterNot { it.id == id }
            persist(updated)
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        mutex.withLock {
            persist(emptyList())
        }
    }

    private fun persist(list: List<HistoryItem>) {
        historyFile.writeText(json.encodeToString(list), Charsets.UTF_8)
        _items.value = list
    }
}
