package com.turbosaver.app.data.local

import android.content.Context
import android.webkit.CookieManager
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

/**
 * Stores user-authorized cookies strictly on-device inside app-private storage,
 * encrypted at rest using AndroidX Security Crypto (AES-256-GCM).
 * Plaintext Netscape cookie files are materialized briefly in no-backup cache only
 * during an active yt-dlp invocation and immediately wiped in a finally block.
 */
class CookieStore(private val context: Context) {

    private val cookieDir = File(context.noBackupFilesDir, "secure_cookies").apply {
        if (!exists()) mkdirs()
    }
    private val encryptedFile = File(cookieDir, "cookies.netscape.enc")
    private val metaPrefs = context.getSharedPreferences("cookie_meta", Context.MODE_PRIVATE)

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private fun buildEncryptedFile(): EncryptedFile =
        EncryptedFile.Builder(
            context,
            encryptedFile,
            masterKey,
            EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
        ).build()

    fun hasSavedCookies(): Boolean = encryptedFile.exists() && encryptedFile.length() > 0L

    fun getSavedDomains(): Set<String> =
        metaPrefs.getStringSet("domains", emptySet())?.toSet().orEmpty()

    fun getLastUpdatedMillis(): Long = metaPrefs.getLong("updated_at", 0L)

    suspend fun captureFromWebView(urls: List<String>): Int = withContext(Dispatchers.IO) {
        val manager = CookieManager.getInstance()
        manager.flush()

        val existing = readPlaintextCookies().orEmpty()
        val lines = existing.lines().filter { it.isNotBlank() && !it.startsWith("#") }.toMutableList()
        val knownDomains = getSavedDomains().toMutableSet()
        var addedCount = 0

        for (rawUrl in urls.distinct()) {
            val host = try {
                URI(rawUrl).host?.lowercase() ?: continue
            } catch (_: Exception) {
                continue
            }
            val cookieHeader = manager.getCookie(rawUrl).orEmpty()
            if (cookieHeader.isBlank()) continue

            val domain = if (host.startsWith("www.")) host.removePrefix("www.") else host
            val dotDomain = ".$domain"
            knownDomains.add(domain)

            // Replace old entries for this domain
            lines.removeAll { it.contains(domain) }

            cookieHeader.split(";").forEach { pair ->
                val parts = pair.trim().split("=", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank()) {
                    val name = parts[0].trim()
                    val value = parts[1].trim()
                    val expiry = (System.currentTimeMillis() / 1000L) + (86400L * 90L)
                    lines.add("$dotDomain\tTRUE\t/\tTRUE\t$expiry\t$name\t$value")
                    addedCount++
                }
            }
        }

        val content = buildString {
            appendLine("# Netscape HTTP Cookie File")
            appendLine("# Exported locally by Turbo Saver — never leaves this device")
            lines.distinct().forEach { appendLine(it) }
        }

        writePlaintextCookies(content)
        metaPrefs.edit()
            .putStringSet("domains", knownDomains)
            .putLong("updated_at", System.currentTimeMillis())
            .apply()
        addedCount
    }

    suspend fun writePlaintextCookies(netscapeContent: String) = withContext(Dispatchers.IO) {
        if (encryptedFile.exists()) encryptedFile.delete()
        buildEncryptedFile().openFileOutput().use { output ->
            output.write(netscapeContent.toByteArray(Charsets.UTF_8))
            output.flush()
        }
    }

    suspend fun readPlaintextCookies(): String? = withContext(Dispatchers.IO) {
        if (!encryptedFile.exists()) return@withContext null
        return@withContext try {
            buildEncryptedFile().openFileInput().use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun <T> withTemporaryCookieFile(block: suspend (File?) -> T): T {
        val content = readPlaintextCookies()
        if (content.isNullOrBlank()) {
            return block(null)
        }
        val tempFile = File.createTempFile("ts_ck_", ".txt", context.cacheDir)
        return try {
            tempFile.writeText(content, Charsets.UTF_8)
            block(tempFile)
        } finally {
            if (tempFile.exists()) {
                tempFile.writeText("")
                tempFile.delete()
            }
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        if (encryptedFile.exists()) encryptedFile.delete()
        metaPrefs.edit().clear().apply()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
    }
}
