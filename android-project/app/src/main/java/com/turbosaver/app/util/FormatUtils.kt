package com.turbosaver.app.util

import java.util.Locale
import kotlin.math.max

object FormatUtils {
    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return "Live / Unknown"
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatSpeed(bytesPerSec: Double): String {
        if (bytesPerSec <= 0.0) return "—"
        return "${formatBytes(bytesPerSec.toLong())}/s"
    }

    fun formatEta(seconds: Long): String {
        if (seconds <= 0L) return "—"
        val safe = max(0L, seconds)
        val m = safe / 60
        val s = safe % 60
        return if (m >= 60) {
            String.format(Locale.US, "%dh %dm", m / 60, m % 60)
        } else if (m > 0) {
            String.format(Locale.US, "%dm %02ds", m, s)
        } else {
            "${s}s"
        }
    }
}
