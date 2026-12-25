package com.turbosaver.app.storage

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class SavedMediaResult(
    val contentUri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long
)

/**
 * Handles Android 7.0 through Android 15 (API 24-35) file persistence into
 * Downloads/TurboSaver/ using Scoped Storage MediaStore on Android 10+ and
 * direct public Downloads directory on Android 7-9.
 */
class MediaStorageManager(private val context: Context) {

    companion object {
        const val SUBFOLDER = "TurboSaver"
    }

    fun getTempWorkspaceDir(taskId: String): File {
        val dir = File(context.cacheDir, "downloads/$taskId")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun resolveMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: when (ext) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "opus" -> "audio/opus"
            "ogg" -> "audio/ogg"
            "flac" -> "audio/flac"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "pdf" -> "application/pdf"
            else -> "application/octet-stream"
        }
    }

    suspend fun saveToPublicDownloads(sourceFile: File, desiredName: String): SavedMediaResult =
        withContext(Dispatchers.IO) {
            val mimeType = resolveMimeType(desiredName)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, desiredName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOWNLOADS}/$SUBFOLDER"
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }

                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Unable to create MediaStore entry in Downloads/$SUBFOLDER")

                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(out, bufferSize = 64 * 1024)
                        }
                    } ?: error("Failed to open output stream for $desiredName")

                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)

                    SavedMediaResult(
                        contentUri = itemUri,
                        displayName = desiredName,
                        mimeType = mimeType,
                        sizeBytes = sourceFile.length()
                    )
                } catch (e: Exception) {
                    resolver.delete(itemUri, null, null)
                    throw e
                }
            } else {
                @Suppress("DEPRECATION")
                val downloadsRoot = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS
                )
                val targetDir = File(downloadsRoot, SUBFOLDER)
                if (!targetDir.exists()) targetDir.mkdirs()

                val targetFile = resolveUniqueFile(targetDir, desiredName)
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(targetFile).use { out ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                }

                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(targetFile.absolutePath),
                    arrayOf(mimeType),
                    null
                )

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    targetFile
                )
                SavedMediaResult(
                    contentUri = uri,
                    displayName = targetFile.name,
                    mimeType = mimeType,
                    sizeBytes = targetFile.length()
                )
            }
        }

    fun deleteSavedMedia(contentUriString: String): Boolean {
        return try {
            val uri = Uri.parse(contentUriString)
            context.contentResolver.delete(uri, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }

    fun buildOpenIntent(contentUriString: String, mimeType: String): Intent {
        val uri = Uri.parse(contentUriString)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildShareIntent(contentUriString: String, mimeType: String, title: String): Intent {
        val uri = Uri.parse(contentUriString)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Share $title").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun clearTempCache(): Long {
        val dir = File(context.cacheDir, "downloads")
        val freed = computeFolderSize(dir)
        dir.deleteRecursively()
        return freed
    }

    fun getCacheSizeBytes(): Long = computeFolderSize(context.cacheDir)

    private fun computeFolderSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { computeFolderSize(it) } ?: 0L
    }

    private fun resolveUniqueFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val base = fileName.substringBeforeLast('.')
        val ext = fileName.substringAfterLast('.', "")
        var index = 1
        while (candidate.exists()) {
            val suffix = if (ext.isNotEmpty()) "$base ($index).$ext" else "$base ($index)"
            candidate = File(dir, suffix)
            index++
        }
        return candidate
    }
}
