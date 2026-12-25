package com.turbosaver.app.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.turbosaver.app.data.model.WallpaperPreset
import com.turbosaver.app.ui.theme.AudioPurple
import com.turbosaver.app.ui.theme.ObsidianBg
import com.turbosaver.app.ui.theme.SuccessEmerald
import com.turbosaver.app.ui.theme.TurboBlue

@Composable
fun WallpaperBackground(
    preset: WallpaperPreset,
    customWallpaperUri: String?,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        if (!customWallpaperUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(customWallpaperUri),
                contentDescription = "Custom wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.68f))
            )
        } else {
            val ambientBrush = when (preset) {
                WallpaperPreset.OBSIDIAN -> Brush.radialGradient(
                    colors = listOf(TurboBlue.copy(alpha = 0.16f), ObsidianBg),
                    center = Offset(250f, 200f),
                    radius = 1100f
                )
                WallpaperPreset.AURORA -> Brush.linearGradient(
                    colors = listOf(
                        SuccessEmerald.copy(alpha = 0.14f),
                        ObsidianBg,
                        TurboBlue.copy(alpha = 0.16f)
                    )
                )
                WallpaperPreset.VIOLET -> Brush.radialGradient(
                    colors = listOf(AudioPurple.copy(alpha = 0.18f), ObsidianBg),
                    center = Offset(820f, 400f),
                    radius = 1150f
                )
                WallpaperPreset.SOLID -> Brush.verticalGradient(listOf(ObsidianBg, ObsidianBg))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ambientBrush)
            )
            if (preset != WallpaperPreset.SOLID) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.85f))
                            )
                        )
                )
            }
        }
        content()
    }
}
