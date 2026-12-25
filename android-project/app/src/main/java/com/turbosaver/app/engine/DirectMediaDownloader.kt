package com.turbosaver.app.engine

import com.turbosaver.app.util.FormatUtils
import com.turbosaver.app.util.UrlUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

/**
 * Streams direct media URLs (MP4, MP3, M4A, JPG, PNG, WebP, GIF, PDF) with
 * HTTP Range resume support and real byte-rate progress callbacks.
 */
class DirectMediaDownloader(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    suspend fun download(
        url: String,
        outputDir: File,
        desiredBaseName: String,
        isCancelled: () -> Boolean,
        onProgress: (EngineProgress) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val ext = UrlUtils.guessExtension(url, "bin")
        val cleanName = UrlUtils.sanitizeFileName(
            if (desiredBaseName.contains('.')) desiredBaseName else "$desiredBaseName.$ext"
        )
        val partFile = File(outputDir, "$cleanName.part")
        val existingBytes = if (partFile.exists()) partFile.length() else 0L

        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 TurboSaver/1.0")
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        val response = client.newCall(reqBuilder.build()).execute()
        response.use { resp ->
            if (!resp.isSuccessful && resp.code != 206) {
                error("Server returned HTTP ${resp.code}: ${resp.message}")
            }
            val resumed = resp.code == 206
            val startOffset = if (resumed) existingBytes else 0L
            val contentLength = resp.body?.contentLength() ?: -1L
            val totalSize = if (contentLength > 0L) startOffset + contentLength else -1L
            val bodyStream = resp.body?.byteStream() ?: error("Empty response body from server")

            RandomAccessFile(partFile, "rw").use { raf ->
                if (resumed) {
                    raf.seek(startOffset)
                } else {
                    raf.setLength(0L)
                }

                val buffer = ByteArray(32 * 1024)
                var downloaded = startOffset
                var windowBytes = 0L
                var lastTick = System.currentTimeMillis()

                while (true) {
                    if (isCancelled()) {
                        error("CANCELLED_BY_USER")
                    }
                    val read = bodyStream.read(buffer)
                    if (read == -1) break
                    raf.write(buffer, 0, read)
                    downloaded += read
                    windowBytes += read

                    val now = System.currentTimeMillis()
                    val elapsed = now - lastTick
                    if (elapsed >= 350L) {
                        val bytesPerSec = (windowBytes * 1000.0) / elapsed.coerceAtLeast(1L)
                        val percent = if (totalSize > 0L) {
                            (downloaded * 100f) / totalSize
                        } else {
                            0f
                        }
                        val eta = if (totalSize > 0L && bytesPerSec > 0.0) {
                            ((totalSize - downloaded) / bytesPerSec).toLong()
                        } else {
                            0L
                        }
                        onProgress(
                            EngineProgress(
                                percent = percent.coerceIn(0f, 100f),
                                etaSeconds = eta,
                                speedText = FormatUtils.formatSpeed(bytesPerSec),
                                statusLine = if (totalSize > 0L) {
                                    "${FormatUtils.formatBytes(downloaded)} / ${FormatUtils.formatBytes(totalSize)}"
                                } else {
                                    FormatUtils.formatBytes(downloaded)
                                },
                                isMerging = false
                            )
                        )
                        windowBytes = 0L
                        lastTick = now
                    }
                }
            }
        }

        val finalFile = File(outputDir, cleanName)
        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
        }
        finalFile
    }
}
