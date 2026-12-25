package com.turbosaver.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.turbosaver.app.MainActivity
import com.turbosaver.app.R
import com.turbosaver.app.data.model.DownloadTask

object DownloadNotificationHelper {
    const val CHANNEL_ACTIVE = "turbo_saver_active"
    const val CHANNEL_DONE = "turbo_saver_done"
    const val FOREGROUND_NOTIFICATION_ID = 4201

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val activeChannel = NotificationChannel(
            CHANNEL_ACTIVE,
            context.getString(R.string.channel_downloads_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_downloads_desc)
            setShowBadge(false)
        }
        val doneChannel = NotificationChannel(
            CHANNEL_DONE,
            context.getString(R.string.channel_completed_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_completed_desc)
        }
        manager.createNotificationChannel(activeChannel)
        manager.createNotificationChannel(doneChannel)
    }

    fun buildProgressNotification(
        context: Context,
        task: DownloadTask?,
        queuedCount: Int
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_tab", 1)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val cancelIntent = task?.let {
            PendingIntent.getService(
                context,
                it.id.hashCode(),
                Intent(context, DownloadForegroundService::class.java).apply {
                    action = DownloadForegroundService.ACTION_CANCEL
                    putExtra(DownloadForegroundService.EXTRA_TASK_ID, it.id)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        val title = task?.title ?: "Turbo Saver queue ready"
        val subtitle = when {
            task == null -> "Preparing downloads…"
            task.speedText.isNotBlank() -> "${task.progressPercent.toInt()}% · ${task.speedText} · ${task.statusMessage}"
            else -> "${task.progressPercent.toInt()}% · ${task.statusMessage}"
        }
        val extraQueue = if (queuedCount > 0) " (+$queuedCount queued)" else ""

        return NotificationCompat.Builder(context, CHANNEL_ACTIVE)
            .setSmallIcon(R.drawable.ic_notification_download)
            .setContentTitle(title)
            .setContentText(subtitle + extraQueue)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(
                100,
                task?.progressPercent?.toInt()?.coerceIn(0, 100) ?: 0,
                task == null || task.progressPercent <= 0f
            )
            .apply {
                if (cancelIntent != null) {
                    addAction(0, "Cancel", cancelIntent)
                }
            }
            .build()
    }

    fun showCompletedNotification(context: Context, title: String, fileName: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val openIntent = PendingIntent.getActivity(
            context,
            title.hashCode(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_tab", 1)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_notification_download)
            .setContentTitle("Saved to Downloads/TurboSaver")
            .setContentText(fileName.ifBlank { title })
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()
        manager.notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), notification)
    }
}
