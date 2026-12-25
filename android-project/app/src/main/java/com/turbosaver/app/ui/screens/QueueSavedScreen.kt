package com.turbosaver.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turbosaver.app.data.model.DownloadStatus
import com.turbosaver.app.data.model.DownloadTask
import com.turbosaver.app.data.model.HistoryItem
import com.turbosaver.app.ui.components.GlassCard
import com.turbosaver.app.ui.theme.AudioPurple
import com.turbosaver.app.ui.theme.ErrorRose
import com.turbosaver.app.ui.theme.ObsidianBg
import com.turbosaver.app.ui.theme.SuccessEmerald
import com.turbosaver.app.ui.theme.SurfaceElevated
import com.turbosaver.app.ui.theme.TextMuted
import com.turbosaver.app.ui.theme.TextPrimary
import com.turbosaver.app.ui.theme.TextSecondary
import com.turbosaver.app.ui.theme.TurboBlue
import com.turbosaver.app.util.FormatUtils

@Composable
fun QueueSavedScreen(
    queue: List<DownloadTask>,
    history: List<HistoryItem>,
    onPauseTask: (String) -> Unit,
    onResumeTask: (String) -> Unit,
    onCancelTask: (String) -> Unit,
    onClearFinished: () -> Unit,
    onOpenItem: (HistoryItem) -> Unit,
    onShareItem: (HistoryItem) -> Unit,
    onDeleteItem: (HistoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var segment by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (segment == 0) "Download Queue" else "Saved Library",
                    style = MaterialTheme.typography.headlineMedium
                )
                if (segment == 0 && queue.any { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.CANCELLED || it.status == DownloadStatus.FAILED }) {
                    TextButton(onClick = onClearFinished) {
                        Text("Clear Done", color = TurboBlue)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceElevated.copy(alpha = 0.7f))
                    .padding(4.dp)
            ) {
                SegmentTab(
                    label = "Queue (${queue.size})",
                    selected = segment == 0,
                    onClick = { segment = 0 },
                    modifier = Modifier.weight(1f)
                )
                SegmentTab(
                    label = "Saved (${history.size})",
                    selected = segment == 1,
                    onClick = { segment = 1 },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (segment == 0) {
            if (queue.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No active downloads",
                        body = "Analyze a link from the Download tab or share directly from another app to start queueing."
                    )
                }
            } else {
                items(queue, key = { it.id }) { task ->
                    QueueTaskCard(
                        task = task,
                        onPause = { onPauseTask(task.id) },
                        onResume = { onResumeTask(task.id) },
                        onCancel = { onCancelTask(task.id) }
                    )
                }
            }
        } else {
            if (history.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Nothing saved yet",
                        body = "Completed files are stored under Downloads/TurboSaver/ and appear here for playback, sharing, or deletion."
                    )
                }
            } else {
                items(history, key = { it.id }) { item ->
                    SavedItemCard(
                        item = item,
                        onOpen = { onOpenItem(item) },
                        onShare = { onShareItem(item) },
                        onDelete = { onDeleteItem(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) TurboBlue else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) ObsidianBg else TextSecondary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun QueueTaskCard(
    task: DownloadTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit
) {
    var logExpanded by remember { mutableStateOf(false) }
    val statusColor = when (task.status) {
        DownloadStatus.COMPLETED -> SuccessEmerald
        DownloadStatus.FAILED -> ErrorRose
        DownloadStatus.MERGING -> AudioPurple
        DownloadStatus.DOWNLOADING, DownloadStatus.PREPARING -> TurboBlue
        else -> TextSecondary
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${task.platform} · ${task.formatLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                Text(
                    text = "${task.progressPercent.toInt()}%",
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
            }

            LinearProgressIndicator(
                progress = { (task.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = statusColor,
                trackColor = SurfaceElevated
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val meta = buildString {
                    append(task.statusMessage)
                    if (task.speedText.isNotBlank()) append(" · ${task.speedText}")
                }
                Text(
                    text = meta,
                    color = if (task.status == DownloadStatus.FAILED) ErrorRose else TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.PREPARING) {
                        IconButton(onClick = onPause, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = TextPrimary)
                        }
                    }
                    if (task.status == DownloadStatus.PAUSED || task.status == DownloadStatus.FAILED) {
                        IconButton(onClick = onResume, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = TurboBlue)
                        }
                    }
                    if (task.status != DownloadStatus.COMPLETED && task.status != DownloadStatus.CANCELLED) {
                        IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Cancel", tint = ErrorRose)
                        }
                    }
                }
            }

            if (!task.errorLog.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { logExpanded = !logExpanded }
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (logExpanded) "Hide error log" else "View error log",
                        color = ErrorRose,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = if (logExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = ErrorRose,
                        modifier = Modifier.size(18.dp)
                    )
                }
                AnimatedVisibility(visible = logExpanded) {
                    Text(
                        text = task.errorLog,
                        color = TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianBg)
                            .padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedItemCard(
    item: HistoryItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.formatLabel} · ${FormatUtils.formatBytes(item.fileSizeBytes)} · ${item.platform}",
                    color = SuccessEmerald,
                    fontSize = 12.sp
                )
                Text(
                    text = "Downloads/TurboSaver/${item.fileName}",
                    color = TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onOpen, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open or Play", tint = TurboBlue)
            }
            IconButton(onClick = onShare, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = TextPrimary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ErrorRose)
            }
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, body: String) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
