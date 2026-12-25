# Turbo Saver — Native Android Media Downloader

Turbo Saver is a fast, completely ad-free, native Kotlin Android application for downloading videos, YouTube Shorts, Instagram Reels, social media posts, images, audio (MP3 / M4A), and direct media links. It runs entirely on-device using **yt-dlp**, **FFmpeg**, and **aria2c** with zero external servers or paid APIs.

## Key Features

- **Universal Downloader**: Supports YouTube, Instagram, Facebook, X (Twitter), Reddit, Pinterest, TikTok, Vimeo, and 1,000+ yt-dlp extractors plus direct HTTP media URLs (MP4, WebM, MP3, M4A, JPG, PNG, WebP, GIF, PDF).
- **Real On-Device Engine**: Bundles `io.github.junkfood02.youtubedl-android` (`library`, `ffmpeg`, `aria2c`) for ARM64-v8a and armeabi-v7a with background initialization and in-app yt-dlp updates.
- **Format & Quality Selector**: Automatically parses title, uploader, thumbnail, duration, and available streams (1080p, 720p, 480p, 360p video merged with best audio via FFmpeg, plus MP3 and M4A audio extraction).
- **Share-to-Download**: Registered Android `ACTION_SEND` (`text/plain`) intent receiver lets you share any link directly from YouTube, Instagram, X, Reddit, or a browser into Turbo Saver.
- **Optional WebView Login & Local Cookies**: Sign into sites that require authentication inside an isolated in-app WebView; Netscape-format cookies are encrypted at rest inside app-private storage using AndroidX Security Crypto (`EncryptedFile` / AES-256-GCM) and excluded from cloud backups.
- **Foreground Download Manager**: Reliable lockscreen downloads via Android `ForegroundService` (`dataSync`) with a multi-item queue, live progress percentage, speed, ETA, cancel/retry/pause-resume controls, and expandable error logs.
- **Android 7–15 Storage Compatibility**: Saves completed media into `Downloads/TurboSaver/` using `MediaStore` on Android 10–15 and legacy external storage on Android 7–9. Includes persistent local download history with Play, Open, Share, and Delete actions.
- **Dark Glassmorphism UI**: Built with Jetpack Compose and Material 3 using `#070A10` obsidian canvas, `#0F172A` glass cards, `#0EA5E9` primary blue, `#8B5CF6` audio accent, and `#10B981` emerald success states with customizable wallpapers.

## Project Structure

```
TurboSaver/
├── .github/workflows/build-apk.yml   # Automatic GitHub Actions APK builder
├── build.gradle.kts                  # Root Gradle plugins
├── settings.gradle.kts               # Repositories & modules
└── app/
    ├── build.gradle.kts              # Dependencies, ABI filters, Compose
    ├── proguard-rules.pro            # Keep rules for yt-dlp / FFmpeg / serialization
    └── src/main/
        ├── AndroidManifest.xml       # Permissions, Share Intent, Service, Provider
        ├── res/                      # Colors, themes, adaptive icons, FileProvider paths
        └── java/com/turbosaver/app/
            ├── TurboSaverApp.kt      # Background engine bootstrap
            ├── MainActivity.kt       # Edge-to-edge Compose host & Share Intent router
            ├── data/
            │   ├── local/            # Encrypted CookieStore, HistoryStore, PreferencesStore
            │   └── model/            # Serializable domain models
            ├── engine/               # DownloadEngineManager (yt-dlp + FFmpeg) & DirectMediaDownloader
            ├── service/              # DownloadForegroundService & Notifications
            ├── storage/              # MediaStorageManager (Downloads/TurboSaver/)
            ├── ui/
            │   ├── components/       # Glass surfaces, wallpaper backdrop, format sheet
            │   ├── login/            # WebViewLoginActivity
            │   ├── screens/          # Download, Queue/Saved, Settings
            │   ├── theme/            # Color, Typography, Theme
            │   └── TurboSaverViewModel.kt
            └── util/                 # UrlUtils, FormatUtils
```

## Build Automatically with GitHub Actions

1. Create a new GitHub repository and push all files in this folder to `main`.
2. Open the **Actions** tab in your repository.
3. GitHub Actions runs **Build Turbo Saver APK** automatically on every push (or manually via **Run workflow**).
4. Once complete, open the workflow run and download the **TurboSaver-Debug-APK** artifact zip, extract the `.apk`, and install it on your Android 7.0+ device.

## Build Locally in Android Studio

1. Open this folder in **Android Studio Ladybug (2024.2+)** with **JDK 17** installed.
2. Allow Gradle sync to download dependencies (including `youtubedl-android`, `ffmpeg`, and `aria2c`).
3. Ensure Android SDK 35 and Build Tools `35.0.0` are installed via SDK Manager.
4. Run **Build → Build Bundle(s) / APK(s) → Build APK(s)** or execute:
   ```bash
   gradle :app:assembleDebug
   ```
5. Find the generated APK at `app/build/outputs/apk/debug/app-debug.apk`.

## Privacy & Security

- Zero ads, zero analytics, zero third-party telemetry, zero external backend servers.
- Cookies are exported only when you sign in via the optional WebView helper and toggle cookie usage on.
- Cookie files are encrypted on-device and excluded from Android Auto Backup and device-to-device transfers.
- Clear cookies or cache anytime from **Settings**.
