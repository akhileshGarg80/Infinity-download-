import {useState} from 'react';
import {
  AudioLines,
  Check,
  ClipboardPaste,
  Cookie,
  Download,
  Film,
  FolderOpen,
  RefreshCw,
  Search,
  Settings,
  X,
} from 'lucide-react';
import type {WallpaperId} from '../types/project';

const WALLPAPER_ASSETS: Record<WallpaperId, {label: string; src: string | null}> = {
  obsidian: {
    label: 'Obsidian Glass',
    src: '/src/assets/images/turbo_wallpaper_obsidian_1798167960902.jpg',
  },
  aurora: {
    label: 'Deep Aurora',
    src: '/src/assets/images/turbo_wallpaper_aurora_1798167960321.jpg',
  },
  violet: {
    label: 'Midnight Violet',
    src: '/src/assets/images/turbo_wallpaper_violet_1798167962160.jpg',
  },
  solid: {
    label: 'Pure Obsidian',
    src: null,
  },
};

function detectPlatform(raw: string): string | null {
  try {
    const parsed = new URL(raw.trim());
    if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') return null;
    const host = parsed.hostname.toLowerCase();
    if (host.includes('youtu')) return parsed.pathname.includes('/shorts/') ? 'YouTube Shorts' : 'YouTube';
    if (host.includes('instagram')) return parsed.pathname.includes('/reel/') ? 'Instagram Reels' : 'Instagram';
    if (host.includes('facebook') || host.includes('fb.watch')) return 'Facebook';
    if (host.includes('twitter.com') || host.includes('x.com')) return 'X (Twitter)';
    if (host.includes('reddit') || host.includes('redd.it')) return 'Reddit';
    if (host.includes('pinterest') || host.includes('pin.it')) return 'Pinterest';
    if (host.includes('tiktok')) return 'TikTok';
    if (host.includes('vimeo')) return 'Vimeo';
    if (/\.(mp4|mkv|webm|mov|mp3|m4a|jpg|jpeg|png|webp|gif|pdf)$/i.test(parsed.pathname)) {
      return 'Direct Media Link';
    }
    return host.replace(/^www\./, '');
  } catch {
    return null;
  }
}

interface MobilePreviewProps {
  onInspectFile: (path: string) => void;
}

export function MobilePreview({onInspectFile}: MobilePreviewProps) {
  const [activeTab, setActiveTab] = useState<'download' | 'queue' | 'settings'>('download');
  const [queueSegment, setQueueSegment] = useState<'queue' | 'saved'>('queue');
  const [wallpaper, setWallpaper] = useState<WallpaperId>('obsidian');
  const [urlInput, setUrlInput] = useState('');
  const [detectedPlatform, setDetectedPlatform] = useState<string | null>(null);
  const [urlError, setUrlError] = useState<string | null>(null);
  const [clipboardNotice, setClipboardNotice] = useState<string | null>(null);
  const [defaultQuality, setDefaultQuality] = useState<'1080p' | '720p' | '480p' | '360p'>('720p');
  const [defaultAudio, setDefaultAudio] = useState<'MP3' | 'M4A'>('MP3');
  const [useCookies, setUseCookies] = useState(false);
  const [wifiOnly, setWifiOnly] = useState(false);
  const [useAria2c, setUseAria2c] = useState(true);
  const [embedThumb, setEmbedThumb] = useState(true);

  const activeWallpaper = WALLPAPER_ASSETS[wallpaper];

  const handlePaste = async () => {
    setClipboardNotice(null);
    try {
      const text = await navigator.clipboard.readText();
      if (text.trim()) {
        setUrlInput(text.trim());
        setUrlError(null);
        setDetectedPlatform(detectPlatform(text.trim()));
      } else {
        setClipboardNotice('Clipboard is empty.');
      }
    } catch {
      setClipboardNotice('Paste with Ctrl+V / Cmd+V if clipboard access is blocked.');
    }
  };

  const handleAnalyze = () => {
    const platform = detectPlatform(urlInput);
    if (!platform) {
      setDetectedPlatform(null);
      setUrlError('Enter a valid http:// or https:// media URL.');
      return;
    }
    setUrlError(null);
    setDetectedPlatform(platform);
  };

  const architectureLinks = [
    {
      title: 'DownloadEngineManager.kt',
      desc: 'Initializes yt-dlp, FFmpeg, and aria2c on-device, parses formats, and merges video + audio streams.',
      path: 'app/src/main/java/com/turbosaver/app/engine/DownloadEngineManager.kt',
    },
    {
      title: 'DownloadForegroundService.kt',
      desc: 'Keeps multi-link queue downloads running reliably behind a locked screen with WakeLock and live notifications.',
      path: 'app/src/main/java/com/turbosaver/app/service/DownloadForegroundService.kt',
    },
    {
      title: 'CookieStore.kt & WebViewLoginActivity.kt',
      desc: 'Captures optional session cookies locally and encrypts them with AES-256-GCM excluded from cloud backup.',
      path: 'app/src/main/java/com/turbosaver/app/data/local/CookieStore.kt',
    },
    {
      title: 'MediaStorageManager.kt',
      desc: 'Persists files into Downloads/TurboSaver/ using MediaStore on Android 10–15 and legacy storage on Android 7–9.',
      path: 'app/src/main/java/com/turbosaver/app/storage/MediaStorageManager.kt',
    },
  ];

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 items-start">
      {/* Interactive Android UI Frame */}
      <div className="lg:col-span-5 flex flex-col items-center">
        <div className="w-full max-w-[360px] rounded-[36px] border border-slate-700/80 bg-[#070A10] p-2.5 shadow-2xl">
          <div className="relative h-[660px] w-full overflow-hidden rounded-[28px] bg-[#070A10] flex flex-col">
            {/* Wallpaper Layer */}
            {activeWallpaper.src ? (
              <img
                src={activeWallpaper.src}
                alt={`${activeWallpaper.label} wallpaper preview`}
                referrerPolicy="no-referrer"
                className="absolute inset-0 h-full w-full object-cover opacity-55"
              />
            ) : null}
            <div className="absolute inset-0 bg-gradient-to-b from-[#070A10]/45 via-[#070A10]/72 to-[#070A10]/95" />

            {/* Status Bar */}
            <div className="relative z-10 flex items-center justify-between px-5 pt-3 pb-2 text-[11px] font-medium text-slate-300 tabular-nums">
              <span>9:41</span>
              <span className="h-4 w-16 rounded-full bg-black/75" aria-hidden="true" />
              <span>5G · 100%</span>
            </div>

            {/* Active Screen Content */}
            <div className="relative z-10 flex-1 overflow-y-auto px-4 pt-2 pb-24 space-y-3">
              {activeTab === 'download' && (
                <>
                  <div className="space-y-0.5 pt-1">
                    <h3 className="text-xl font-bold text-white tracking-tight">Turbo Saver</h3>
                    <p className="text-[11px] text-[#10B981]">
                      yt-dlp + FFmpeg local engine · Ad-free APK UI preview
                    </p>
                  </div>

                  <div className="rounded-2xl border border-slate-400/15 bg-[#0F172A]/75 p-3.5 backdrop-blur-md space-y-2.5">
                    <p className="text-xs font-semibold text-slate-100">
                      Paste a video, reel, image, or audio link
                    </p>
                    <div className="relative flex items-center">
                      <input
                        type="url"
                        value={urlInput}
                        onChange={(e) => {
                          setUrlInput(e.target.value);
                          setUrlError(null);
                          setClipboardNotice(null);
                        }}
                        placeholder="https://youtube.com/shorts/..."
                        className="w-full rounded-xl border border-slate-700/80 bg-[#070A10]/80 pl-3 pr-9 py-2.5 text-xs text-slate-100 placeholder:text-slate-500 focus:border-[#0EA5E9] focus:outline-none"
                      />
                      {urlInput && (
                        <button
                          type="button"
                          onClick={() => {
                            setUrlInput('');
                            setDetectedPlatform(null);
                            setUrlError(null);
                          }}
                          aria-label="Clear URL"
                          className="absolute right-2 p-1 text-slate-400 hover:text-white"
                        >
                          <X className="h-3.5 w-3.5" />
                        </button>
                      )}
                    </div>

                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={handlePaste}
                        className="inline-flex items-center justify-center gap-1.5 rounded-xl border border-slate-700/80 bg-slate-800/60 px-3 py-2 text-xs font-medium text-slate-100 hover:bg-slate-800 transition-colors whitespace-nowrap shrink-0"
                      >
                        <ClipboardPaste className="h-3.5 w-3.5" />
                        Paste
                      </button>
                      <button
                        type="button"
                        onClick={handleAnalyze}
                        disabled={!urlInput.trim()}
                        className="flex-1 inline-flex items-center justify-center gap-1.5 rounded-xl bg-[#0EA5E9] px-3 py-2 text-xs font-semibold text-[#070A10] hover:bg-[#38BDF8] disabled:opacity-45 transition-colors whitespace-nowrap shrink-0"
                      >
                        <Search className="h-3.5 w-3.5" />
                        Check Link
                      </button>
                    </div>

                    {clipboardNotice && (
                      <p className="text-[11px] text-slate-400">{clipboardNotice}</p>
                    )}
                    {urlError && (
                      <p className="text-[11px] text-rose-400">{urlError}</p>
                    )}
                  </div>

                  {detectedPlatform ? (
                    <div className="rounded-2xl border border-slate-400/15 bg-[#0F172A]/80 p-3.5 backdrop-blur-md space-y-2.5">
                      <div className="flex items-center justify-between gap-2">
                        <div className="min-w-0">
                          <p className="text-[11px] font-medium text-[#0EA5E9]">
                            {detectedPlatform} detected
                          </p>
                          <p className="text-xs text-slate-300 truncate">{urlInput}</p>
                        </div>
                      </div>
                      <p className="text-[11px] text-slate-400 leading-relaxed">
                        On Android, Turbo Saver invokes <code className="text-slate-200">yt-dlp</code> locally to extract metadata, thumbnail, and real streams. Available target profiles:
                      </p>
                      <div className="grid grid-cols-2 gap-1.5">
                        {['1080p MP4', '720p MP4', '480p MP4', '360p MP4'].map((q) => (
                          <div
                            key={q}
                            className="flex items-center gap-1.5 rounded-lg bg-[#070A10]/70 px-2.5 py-2 text-[11px] font-medium text-slate-200"
                          >
                            <Film className="h-3.5 w-3.5 text-[#0EA5E9]" />
                            {q}
                          </div>
                        ))}
                        {['MP3 Audio', 'M4A Audio'].map((a) => (
                          <div
                            key={a}
                            className="flex items-center gap-1.5 rounded-lg bg-[#070A10]/70 px-2.5 py-2 text-[11px] font-medium text-slate-200"
                          >
                            <AudioLines className="h-3.5 w-3.5 text-[#8B5CF6]" />
                            {a}
                          </div>
                        ))}
                      </div>
                    </div>
                  ) : (
                    <div className="rounded-2xl border border-slate-400/15 bg-[#0F172A]/72 p-3.5 backdrop-blur-md space-y-2">
                      <p className="text-xs font-semibold text-slate-100">Supported extractors</p>
                      <p className="text-[11px] leading-relaxed text-slate-400">
                        YouTube · Shorts · Instagram Reels · Facebook · X · Reddit · Pinterest · TikTok · Vimeo · Direct URLs · 1,000+ yt-dlp sites
                      </p>
                      <p className="text-[11px] text-slate-500">
                        Try pasting any link above to test real client-side URL detection.
                      </p>
                    </div>
                  )}
                </>
              )}

              {activeTab === 'queue' && (
                <>
                  <h3 className="text-xl font-bold text-white tracking-tight pt-1">
                    {queueSegment === 'queue' ? 'Download Queue' : 'Saved Library'}
                  </h3>

                  <div className="flex items-center gap-1 rounded-xl bg-[#0F172A]/80 p-1 border border-slate-400/15">
                    <button
                      type="button"
                      onClick={() => setQueueSegment('queue')}
                      className={`flex-1 rounded-lg py-2 text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                        queueSegment === 'queue'
                          ? 'bg-[#0EA5E9] text-[#070A10]'
                          : 'text-slate-400 hover:text-white'
                      }`}
                    >
                      Queue (0)
                    </button>
                    <button
                      type="button"
                      onClick={() => setQueueSegment('saved')}
                      className={`flex-1 rounded-lg py-2 text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                        queueSegment === 'saved'
                          ? 'bg-[#0EA5E9] text-[#070A10]'
                          : 'text-slate-400 hover:text-white'
                      }`}
                    >
                      Saved (0)
                    </button>
                  </div>

                  <div className="rounded-2xl border border-slate-400/15 bg-[#0F172A]/78 p-5 backdrop-blur-md space-y-2 text-center">
                    <p className="text-sm font-semibold text-white">
                      {queueSegment === 'queue' ? 'Queue is empty in preview' : 'No saved files in preview'}
                    </p>
                    <p className="text-[11px] leading-relaxed text-slate-400">
                      {queueSegment === 'queue'
                        ? 'Install the compiled Android APK to run real Foreground Service downloads with live percentage, speed, ETA, pause/resume, cancel, and expandable error logs.'
                        : 'On Android, finished downloads are saved to Downloads/TurboSaver/ with Play, Open, Share, and Delete actions persisted locally.'}
                    </p>
                  </div>
                </>
              )}

              {activeTab === 'settings' && (
                <>
                  <h3 className="text-xl font-bold text-white tracking-tight pt-1">Settings</h3>

                  <div className="rounded-2xl border border-slate-400/15 bg-[#0F172A]/78 p-3.5 backdrop-blur-md space-y-2">
                    <p className="text-xs font-semibold text-white">Download Engine</p>
                    <p className="text-[11px] text-[#10B981]">
                      youtubedl-android 0.17.2 · FFmpeg · aria2c
                    </p>
                    <div className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl bg-[#0EA5E9]/20 py-2 text-[11px] font-semibold text-[#38BDF8]">
                      <RefreshCw className="h-3.5 w-3.5" />
                      In-app update wired in SettingsScreen.kt
                    </div>
                  </div>

                  <div className="rounded-2xl border border-slate-400/15 bg-[#0F172A]/78 p-3.5 backdrop-blur-md space-y-2.5">
                    <p className="text-xs font-semibold text-white">Default Formats</p>
                    <div className="grid grid-cols-4 gap-1">
                      {(['1080p', '720p', '480p', '360p'] as const).map((q) => (
                        <button
                          key={q}
                          type="button"
                          onClick={() => setDefaultQuality(q)}
                          className={`rounded-lg py-1.5 text-[11px] font-semibold transition-colors ${
                            defaultQuality === q
                              ? 'bg-[#0EA5E9] text-[#070A10]'
                              : 'bg-slate-800/80 text-slate-300 hover:text-white'
                          }`}
                        >
                          {q}
                        </button>
                      ))}
                    </div>
                    <div className="grid grid-cols-2 gap-1.5">
                      {(['MP3', 'M4A'] as const).map((fmt) => (
                        <button
                          key={fmt}
                          type="button"
                          onClick={() => setDefaultAudio(fmt)}
                          className={`rounded-lg py-1.5 text-[11px] font-semibold transition-colors ${
                            defaultAudio === fmt
                              ? 'bg-[#8B5CF6] text-white'
                              : 'bg-slate-800/80 text-slate-300 hover:text-white'
                          }`}
                        >
                          {fmt} Audio
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="rounded-2xl border border-slate-400/15 bg-[#0F172A]/78 p-3.5 backdrop-blur-md space-y-2.5">
                    <p className="text-xs font-semibold text-white">Wallpaper Theme</p>
                    <div className="grid grid-cols-2 gap-1.5">
                      {(Object.keys(WALLPAPER_ASSETS) as WallpaperId[]).map((id) => (
                        <button
                          key={id}
                          type="button"
                          onClick={() => setWallpaper(id)}
                          className={`flex items-center justify-between rounded-lg px-2.5 py-2 text-[11px] font-medium transition-colors ${
                            wallpaper === id
                              ? 'bg-[#0EA5E9] text-[#070A10]'
                              : 'bg-slate-800/75 text-slate-300 hover:text-white'
                          }`}
                        >
                          <span className="truncate">{WALLPAPER_ASSETS[id].label}</span>
                          {wallpaper === id && <Check className="h-3 w-3 shrink-0" />}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="rounded-2xl border border-slate-400/15 bg-[#0F172A]/78 p-3.5 backdrop-blur-md space-y-2.5">
                    {[
                      {
                        label: 'Use local cookies',
                        value: useCookies,
                        toggle: () => setUseCookies((v) => !v),
                      },
                      {
                        label: 'aria2c acceleration',
                        value: useAria2c,
                        toggle: () => setUseAria2c((v) => !v),
                      },
                      {
                        label: 'Wi-Fi only downloads',
                        value: wifiOnly,
                        toggle: () => setWifiOnly((v) => !v),
                      },
                      {
                        label: 'Embed cover art',
                        value: embedThumb,
                        toggle: () => setEmbedThumb((v) => !v),
                      },
                    ].map((row) => (
                      <button
                        key={row.label}
                        type="button"
                        onClick={row.toggle}
                        className="flex w-full items-center justify-between text-left"
                      >
                        <span className="text-xs text-slate-200 flex items-center gap-2">
                          {row.label === 'Use local cookies' && (
                            <Cookie className="h-3.5 w-3.5 text-slate-400" />
                          )}
                          {row.label}
                        </span>
                        <span
                          className={`h-5 w-9 rounded-full p-0.5 transition-colors ${
                            row.value ? 'bg-[#0EA5E9]' : 'bg-slate-700'
                          }`}
                        >
                          <span
                            className={`block h-4 w-4 rounded-full bg-white transition-transform ${
                              row.value ? 'translate-x-4' : 'translate-x-0'
                            }`}
                          />
                        </span>
                      </button>
                    ))}
                  </div>
                </>
              )}
            </div>

            {/* Bottom Glass Navigation Bar */}
            <div className="absolute bottom-3 left-3 right-3 z-20 rounded-2xl border border-slate-400/15 bg-[#0F172A]/85 p-1.5 backdrop-blur-xl">
              <div className="grid grid-cols-3 gap-1">
                {[
                  {id: 'download' as const, label: 'Download', icon: Download},
                  {id: 'queue' as const, label: 'Queue / Saved', icon: FolderOpen},
                  {id: 'settings' as const, label: 'Settings', icon: Settings},
                ].map(({id, label, icon: Icon}) => {
                  const selected = activeTab === id;
                  return (
                    <button
                      key={id}
                      type="button"
                      onClick={() => setActiveTab(id)}
                      className={`flex flex-col items-center justify-center gap-1 rounded-xl py-2 transition-colors ${
                        selected ? 'bg-[#0EA5E9]/15 text-[#0EA5E9]' : 'text-slate-400 hover:text-slate-200'
                      }`}
                    >
                      <Icon className="h-4 w-4" />
                      <span className="text-[10px] font-medium whitespace-nowrap">{label}</span>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </div>
        <p className="mt-4 text-xs text-slate-500 text-center max-w-xs">
          Interactive preview of the Jetpack Compose screens. Switch tabs, test link detection, and preview wallpaper presets.
        </p>
      </div>

      {/* Right Column: Architecture & Direct Links to Kotlin Source */}
      <div className="lg:col-span-7 space-y-6">
        <div className="space-y-2">
          <h2 className="text-2xl sm:text-3xl font-semibold text-white tracking-tight">
            Native Kotlin architecture, zero mock layers
          </h2>
          <p className="text-slate-400 leading-relaxed max-w-2xl">
            Every screen in the preview maps directly to a modular Kotlin package inside the downloadable Android Studio project. Downloads execute directly on the phone via bundled ARM64 binaries with no proxy server or ads.
          </p>
        </div>

        <div className="divide-y divide-slate-800/80 border-t border-b border-slate-800/80">
          {architectureLinks.map((item) => (
            <button
              key={item.path}
              type="button"
              onClick={() => onInspectFile(item.path)}
              className="w-full py-5 text-left flex items-start justify-between gap-4 group transition-colors hover:bg-slate-900/40 px-2 -mx-2 rounded-lg"
            >
              <div className="space-y-1">
                <p className="text-sm font-semibold text-white group-hover:text-[#0EA5E9] transition-colors font-mono">
                  {item.title}
                </p>
                <p className="text-sm text-slate-400 leading-relaxed">{item.desc}</p>
              </div>
              <span className="text-xs font-medium text-[#0EA5E9] whitespace-nowrap shrink-0 pt-0.5">
                View code
              </span>
            </button>
          ))}
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-6 pt-2">
          <div className="space-y-1.5">
            <h3 className="text-sm font-semibold text-white">Share-to-Download Intent</h3>
            <p className="text-sm text-slate-400 leading-relaxed">
              Registered for <code className="text-slate-200 text-xs">ACTION_SEND</code> plain text so links shared from YouTube, Instagram, Facebook, X, or Reddit open directly inside Turbo Saver and analyze immediately.
            </p>
          </div>
          <div className="space-y-1.5">
            <h3 className="text-sm font-semibold text-white">Screen-locked reliability</h3>
            <p className="text-sm text-slate-400 leading-relaxed">
              <code className="text-slate-200 text-xs">DownloadForegroundService</code> uses <code className="text-slate-200 text-xs">dataSync</code> foreground type and a bounded partial WakeLock so active transfers continue after locking the phone.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
