package com.turbosaver.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turbosaver.app.data.model.AppPreferences
import com.turbosaver.app.data.model.AudioFormat
import com.turbosaver.app.data.model.EngineState
import com.turbosaver.app.data.model.VideoQuality
import com.turbosaver.app.data.model.WallpaperPreset
import com.turbosaver.app.ui.components.GlassCard
import com.turbosaver.app.ui.login.WebViewLoginActivity
import com.turbosaver.app.ui.theme.AudioPurple
import com.turbosaver.app.ui.theme.ErrorRose
import com.turbosaver.app.ui.theme.ObsidianBg
import com.turbosaver.app.ui.theme.SuccessEmerald
import com.turbosaver.app.ui.theme.SurfaceElevated
import com.turbosaver.app.ui.theme.TextMuted
import com.turbosaver.app.ui.theme.TextPrimary
import com.turbosaver.app.ui.theme.TextSecondary
import com.turbosaver.app.ui.theme.TurboBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    engineState: EngineState,
    cacheSizeText: String,
    cookieDomains: Set<String>,
    onUpdateEngine: () -> Unit,
    onSelectVideoQuality: (VideoQuality) -> Unit,
    onSelectAudioFormat: (AudioFormat) -> Unit,
    onToggleCookies: (Boolean) -> Unit,
    onClearCookies: () -> Unit,
    onToggleAria2c: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onToggleEmbedThumb: (Boolean) -> Unit,
    onToggleEmbedMeta: (Boolean) -> Unit,
    onToggleAutoClipboard: (Boolean) -> Unit,
    onSelectWallpaperPreset: (WallpaperPreset) -> Unit,
    onSelectCustomWallpaper: (String?) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSelectCustomWallpaper(uri.toString())
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)
        }

        // Engine Status & Updater
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Download Engine", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "yt-dlp ${engineState.ytDlpVersion} · FFmpeg ${if (engineState.ffmpegAvailable) "Ready" else "Missing"} · aria2c ${if (engineState.aria2cAvailable) "Ready" else "Off"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (engineState.isInitialized) SuccessEmerald else TextSecondary
                    )
                    Button(
                        onClick = onUpdateEngine,
                        enabled = !engineState.isUpdating,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TurboBlue, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (engineState.isUpdating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = ObsidianBg,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (engineState.isUpdating) "Updating yt-dlp…" else "Update yt-dlp Engine", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Defaults
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Default Formats", style = MaterialTheme.typography.titleMedium)
                    Text("Preferred video quality", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoQuality.entries.forEach { q ->
                            SelectableButton(
                                label = q.label,
                                selected = preferences.defaultVideoQuality == q,
                                accent = TurboBlue,
                                onClick = { onSelectVideoQuality(q) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text("Preferred audio format", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioFormat.entries.forEach { fmt ->
                            SelectableButton(
                                label = fmt.label,
                                selected = preferences.defaultAudioFormat == fmt,
                                accent = AudioPurple,
                                onClick = { onSelectAudioFormat(fmt) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Login & Cookies
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Login & Local Cookies", style = MaterialTheme.typography.titleMedium)
                    SettingSwitchRow(
                        title = "Use saved cookies",
                        subtitle = if (cookieDomains.isEmpty()) "No local cookies stored" else "Domains: ${cookieDomains.joinToString(", ")}",
                        checked = preferences.useCookies,
                        onCheckedChange = onToggleCookies
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val intent = Intent(context, WebViewLoginActivity::class.java)
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated, contentColor = TextPrimary)
                        ) {
                            Icon(Icons.Rounded.Cookie, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Browser")
                        }
                        OutlinedButton(
                            onClick = onClearCookies,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Clear", color = ErrorRose)
                        }
                    }
                }
            }
        }

        // Wallpaper & Theme
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Theme & Wallpaper", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WallpaperPreset.entries.forEach { preset ->
                            SelectableButton(
                                label = preset.title,
                                selected = preferences.customWallpaperUri == null && preferences.wallpaperPreset == preset,
                                accent = TurboBlue,
                                onClick = { onSelectWallpaperPreset(preset) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            wallpaperPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Choose Custom Wallpaper", color = TextPrimary)
                    }
                }
            }
        }

        // Download Preferences & Storage
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Download Preferences", style = MaterialTheme.typography.titleMedium)
                    SettingSwitchRow(
                        title = "Multi-thread acceleration",
                        subtitle = "Use bundled aria2c when supported",
                        checked = preferences.useAria2c,
                        onCheckedChange = onToggleAria2c
                    )
                    SettingSwitchRow(
                        title = "Wi-Fi only downloads",
                        subtitle = "Pause queue on metered cellular networks",
                        checked = preferences.wifiOnly,
                        onCheckedChange = onToggleWifiOnly
                    )
                    SettingSwitchRow(
                        title = "Embed cover art",
                        subtitle = "Attach thumbnails to audio and video files",
                        checked = preferences.embedThumbnail,
                        onCheckedChange = onToggleEmbedThumb
                    )
                    SettingSwitchRow(
                        title = "Embed metadata",
                        subtitle = "Write title, uploader, and tags into files",
                        checked = preferences.embedMetadata,
                        onCheckedChange = onToggleEmbedMeta
                    )
                    SettingSwitchRow(
                        title = "Auto-analyze clipboard",
                        subtitle = "Check copied URLs when returning to the app",
                        checked = preferences.autoAnalyzeClipboard,
                        onCheckedChange = onToggleAutoClipboard
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onClearCache,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear Temporary Cache ($cacheSizeText)", color = TextPrimary)
                    }
                    Text(
                        text = "Files are saved in Downloads/TurboSaver/ · Zero ads · No external servers",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else SurfaceElevated.copy(alpha = 0.72f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) ObsidianBg else TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = TextSecondary, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = TurboBlue
            )
        )
    }
}
