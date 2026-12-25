package com.turbosaver.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.turbosaver.app.data.model.AppPreferences
import com.turbosaver.app.data.model.AudioFormat
import com.turbosaver.app.data.model.VideoQuality
import com.turbosaver.app.data.model.WallpaperPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.turboDataStore by preferencesDataStore(name = "turbo_saver_prefs")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val DEFAULT_VIDEO_QUALITY = stringPreferencesKey("default_video_quality")
        val DEFAULT_AUDIO_FORMAT = stringPreferencesKey("default_audio_format")
        val USE_COOKIES = booleanPreferencesKey("use_cookies")
        val USE_ARIA2C = booleanPreferencesKey("use_aria2c")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val EMBED_THUMBNAIL = booleanPreferencesKey("embed_thumbnail")
        val EMBED_METADATA = booleanPreferencesKey("embed_metadata")
        val AUTO_ANALYZE_CLIPBOARD = booleanPreferencesKey("auto_analyze_clipboard")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
    }

    val preferences: Flow<AppPreferences> = context.turboDataStore.data.map { prefs ->
        AppPreferences(
            defaultVideoQuality = prefs[Keys.DEFAULT_VIDEO_QUALITY]
                ?.let { runCatching { VideoQuality.valueOf(it) }.getOrNull() }
                ?: VideoQuality.Q720P,
            defaultAudioFormat = prefs[Keys.DEFAULT_AUDIO_FORMAT]
                ?.let { runCatching { AudioFormat.valueOf(it) }.getOrNull() }
                ?: AudioFormat.MP3,
            useCookies = prefs[Keys.USE_COOKIES] ?: false,
            useAria2c = prefs[Keys.USE_ARIA2C] ?: true,
            wifiOnly = prefs[Keys.WIFI_ONLY] ?: false,
            embedThumbnail = prefs[Keys.EMBED_THUMBNAIL] ?: true,
            embedMetadata = prefs[Keys.EMBED_METADATA] ?: true,
            autoAnalyzeClipboard = prefs[Keys.AUTO_ANALYZE_CLIPBOARD] ?: false,
            wallpaperPreset = prefs[Keys.WALLPAPER_PRESET]
                ?.let { runCatching { WallpaperPreset.valueOf(it) }.getOrNull() }
                ?: WallpaperPreset.OBSIDIAN,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI]
        )
    }

    suspend fun updateDefaultVideoQuality(quality: VideoQuality) {
        context.turboDataStore.edit { it[Keys.DEFAULT_VIDEO_QUALITY] = quality.name }
    }

    suspend fun updateDefaultAudioFormat(format: AudioFormat) {
        context.turboDataStore.edit { it[Keys.DEFAULT_AUDIO_FORMAT] = format.name }
    }

    suspend fun updateUseCookies(enabled: Boolean) {
        context.turboDataStore.edit { it[Keys.USE_COOKIES] = enabled }
    }

    suspend fun updateUseAria2c(enabled: Boolean) {
        context.turboDataStore.edit { it[Keys.USE_ARIA2C] = enabled }
    }

    suspend fun updateWifiOnly(enabled: Boolean) {
        context.turboDataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    suspend fun updateEmbedThumbnail(enabled: Boolean) {
        context.turboDataStore.edit { it[Keys.EMBED_THUMBNAIL] = enabled }
    }

    suspend fun updateEmbedMetadata(enabled: Boolean) {
        context.turboDataStore.edit { it[Keys.EMBED_METADATA] = enabled }
    }

    suspend fun updateAutoAnalyzeClipboard(enabled: Boolean) {
        context.turboDataStore.edit { it[Keys.AUTO_ANALYZE_CLIPBOARD] = enabled }
    }

    suspend fun updateWallpaperPreset(preset: WallpaperPreset) {
        context.turboDataStore.edit {
            it[Keys.WALLPAPER_PRESET] = preset.name
            it.remove(Keys.CUSTOM_WALLPAPER_URI)
        }
    }

    suspend fun updateCustomWallpaperUri(uri: String?) {
        context.turboDataStore.edit {
            if (uri == null) {
                it.remove(Keys.CUSTOM_WALLPAPER_URI)
            } else {
                it[Keys.CUSTOM_WALLPAPER_URI] = uri
            }
        }
    }
}
