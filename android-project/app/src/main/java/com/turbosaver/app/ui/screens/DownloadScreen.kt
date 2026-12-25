package com.turbosaver.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.turbosaver.app.data.model.EngineState
import com.turbosaver.app.data.model.MediaFormatOption
import com.turbosaver.app.data.model.MediaKind
import com.turbosaver.app.ui.DownloadUiState
import com.turbosaver.app.ui.components.GlassCard
import com.turbosaver.app.ui.theme.AudioPurple
import com.turbosaver.app.ui.theme.BorderHairline
import com.turbosaver.app.ui.theme.ErrorRose
import com.turbosaver.app.ui.theme.ObsidianBg
import com.turbosaver.app.ui.theme.SuccessEmerald
import com.turbosaver.app.ui.theme.SurfaceElevated
import com.turbosaver.app.ui.theme.TextMuted
import com.turbosaver.app.ui.theme.TextPrimary
import com.turbosaver.app.ui.theme.TextSecondary
import com.turbosaver.app.ui.theme.TurboBlue
import com.turbosaver.app.util.FormatUtils
import com.turbosaver.app.util.UrlUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadScreen(
    uiState: DownloadUiState,
    engineState: EngineState,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onAnalyze: () -> Unit,
    onSelectFormat: (MediaFormatOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Turbo Saver",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "${engineState.statusText} · Ad-free on-device engine",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (engineState.isInitialized) SuccessEmerald else TextSecondary
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Paste a video, reel, image, or audio link",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = uiState.urlInput,
                        onValueChange = onUrlChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "https://youtube.com/... or direct media link",
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TurboBlue,
                            unfocusedBorderColor = BorderHairline,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = ObsidianBg.copy(alpha = 0.65f),
                            unfocusedContainerColor = ObsidianBg.copy(alpha = 0.45f)
                        ),
                        trailingIcon = {
                            if (uiState.urlInput.isNotEmpty()) {
                                IconButton(onClick = onClearUrl) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = "Clear link",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val text = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                val extracted = UrlUtils.extractFirstUrl(text) ?: text.trim()
                                if (extracted.isNotBlank()) {
                                    onUrlChange(extracted)
                                }
                            },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paste", color = TextPrimary)
                        }

                        Button(
                            onClick = onAnalyze,
                            enabled = !uiState.isAnalyzing && uiState.urlInput.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TurboBlue,
                                contentColor = ObsidianBg
                            )
                        ) {
                            if (uiState.isAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = ObsidianBg,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyzing…", fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyze Link", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    AnimatedVisibility(visible = uiState.analysisError != null) {
                        uiState.analysisError?.let { errorMsg ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ErrorRose.copy(alpha = 0.14f))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = ErrorRose,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = errorMsg,
                                    color = ErrorRose,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(
                visible = uiState.analysis != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                uiState.analysis?.let { media ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (!media.thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = media.thumbnailUrl,
                                    contentDescription = media.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SurfaceElevated)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${media.platform} · ${media.uploader} · ${FormatUtils.formatDuration(media.durationSeconds)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TurboBlue
                                )
                                Text(
                                    text = media.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val videoFormats = media.availableFormats.filter { it.kind != MediaKind.AUDIO }
                            val audioFormats = media.availableFormats.filter { it.kind == MediaKind.AUDIO }

                            if (videoFormats.isNotEmpty()) {
                                Text(
                                    text = if (media.isDirectFile) "Direct file" else "Video & media quality (FFmpeg merged)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    videoFormats.forEach { option ->
                                        FormatActionRow(
                                            option = option,
                                            accent = TurboBlue,
                                            onClick = { onSelectFormat(option) }
                                        )
                                    }
                                }
                            }

                            if (audioFormats.isNotEmpty()) {
                                Text(
                                    text = "Audio extraction",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AudioPurple
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    audioFormats.forEach { option ->
                                        FormatActionRow(
                                            option = option,
                                            accent = AudioPurple,
                                            onClick = { onSelectFormat(option) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.analysis == null) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Supported sources",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Share directly from any app to Turbo Saver, or paste links from YouTube, Shorts, Instagram Reels, Facebook, X, Reddit, Pinterest, TikTok, Vimeo, and 1,000+ yt-dlp extractors.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "YouTube", "Shorts", "Instagram", "Facebook",
                                "X", "Reddit", "Pinterest", "TikTok", "Vimeo", "Direct URL"
                            ).forEach { name ->
                                Text(
                                    text = name,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatActionRow(
    option: MediaFormatOption,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated.copy(alpha = 0.72f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (option.isAudioOnly) Icons.Rounded.AudioFile else Icons.Rounded.Movie,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.label,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                val sizeHint = option.approxSizeBytes?.let { "Approx. ${FormatUtils.formatBytes(it)}" }
                    ?: option.extension.uppercase()
                Text(
                    text = sizeHint,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = ObsidianBg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Save",
                        color = ObsidianBg,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
