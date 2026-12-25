package com.turbosaver.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.turbosaver.app.ui.TurboSaverViewModel
import com.turbosaver.app.ui.components.WallpaperBackground
import com.turbosaver.app.ui.screens.DownloadScreen
import com.turbosaver.app.ui.screens.QueueSavedScreen
import com.turbosaver.app.ui.screens.SettingsScreen
import com.turbosaver.app.ui.theme.BorderHairline
import com.turbosaver.app.ui.theme.SurfaceCardGlass
import com.turbosaver.app.ui.theme.TextMuted
import com.turbosaver.app.ui.theme.TurboBlue
import com.turbosaver.app.ui.theme.TurboSaverTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TurboSaverViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions are checked dynamically before saving/notifying */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestRuntimePermissions()
        handleIntent(intent)

        setContent {
            TurboSaverTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val engineState by viewModel.engineState.collectAsStateWithLifecycle()
                val prefs by viewModel.preferences.collectAsStateWithLifecycle()
                val queue by viewModel.activeQueue.collectAsStateWithLifecycle()
                val history by viewModel.history.collectAsStateWithLifecycle()

                WallpaperBackground(
                    preset = prefs.wallpaperPreset,
                    customWallpaperUri = prefs.customWallpaperUri
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        when (uiState.selectedTab) {
                            0 -> DownloadScreen(
                                uiState = uiState,
                                engineState = engineState,
                                onUrlChange = viewModel::updateUrlInput,
                                onClearUrl = viewModel::clearUrl,
                                onAnalyze = viewModel::analyzeCurrentUrl,
                                onSelectFormat = viewModel::enqueueFormat
                            )
                            1 -> QueueSavedScreen(
                                queue = queue,
                                history = history,
                                onPauseTask = viewModel::pauseTask,
                                onResumeTask = viewModel::resumeTask,
                                onCancelTask = viewModel::cancelTask,
                                onClearFinished = viewModel::clearFinishedTasks,
                                onOpenItem = viewModel::openHistoryItem,
                                onShareItem = viewModel::shareHistoryItem,
                                onDeleteItem = viewModel::deleteHistoryItem
                            )
                            else -> SettingsScreen(
                                preferences = prefs,
                                engineState = engineState,
                                cacheSizeText = uiState.cacheSizeText,
                                cookieDomains = uiState.cookieDomains,
                                onUpdateEngine = viewModel::updateYtDlp,
                                onSelectVideoQuality = viewModel::setDefaultVideoQuality,
                                onSelectAudioFormat = viewModel::setDefaultAudioFormat,
                                onToggleCookies = viewModel::setUseCookies,
                                onClearCookies = viewModel::clearSavedCookies,
                                onToggleAria2c = viewModel::setUseAria2c,
                                onToggleWifiOnly = viewModel::setWifiOnly,
                                onToggleEmbedThumb = viewModel::setEmbedThumbnail,
                                onToggleEmbedMeta = viewModel::setEmbedMetadata,
                                onToggleAutoClipboard = viewModel::setAutoAnalyzeClipboard,
                                onSelectWallpaperPreset = viewModel::setWallpaperPreset,
                                onSelectCustomWallpaper = viewModel::setCustomWallpaperUri,
                                onClearCache = viewModel::clearCache
                            )
                        }

                        BottomGlassNavigation(
                            selectedIndex = uiState.selectedTab,
                            onSelect = viewModel::selectTab,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.handleIncomingShareText(sharedText)
            }
            return
        }
        val tabIndex = intent.getIntExtra("open_tab", -1)
        if (tabIndex in 0..2) {
            viewModel.selectTab(tabIndex)
        }
    }

    private fun requestRuntimePermissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }
}

@Composable
private fun BottomGlassNavigation(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCardGlass,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabItem(
                label = "Download",
                icon = Icons.Rounded.Download,
                selected = selectedIndex == 0,
                onClick = { onSelect(0) },
                modifier = Modifier.weight(1f)
            )
            NavTabItem(
                label = "Queue / Saved",
                icon = Icons.Rounded.Folder,
                selected = selectedIndex == 1,
                onClick = { onSelect(1) },
                modifier = Modifier.weight(1f)
            )
            NavTabItem(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                selected = selectedIndex == 2,
                onClick = { onSelect(2) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) TurboBlue.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) TurboBlue else TextMuted,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = label,
            color = if (selected) TurboBlue else TextMuted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
