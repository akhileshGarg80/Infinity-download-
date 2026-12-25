import {useEffect, useState} from 'react';
import {ArrowUpRight, Download, FolderArchive} from 'lucide-react';
import {MobilePreview} from './components/MobilePreview';
import {SourceExplorer} from './components/SourceExplorer';
import type {ProjectTreeResponse} from './types/project';

const HERO_IMAGE = '/src/assets/images/turbo_hero_backdrop_1798167963216.jpg';

export default function App() {
  const [tree, setTree] = useState<ProjectTreeResponse | null>(null);
  const [selectedPath, setSelectedPath] = useState<string | null>(
    'app/src/main/java/com/turbosaver/app/engine/DownloadEngineManager.kt'
  );
  const [treeError, setTreeError] = useState<string | null>(null);

  useEffect(() => {
    fetch('/api/project/tree')
      .then(async (res) => {
        if (!res.ok) throw new Error('Failed to load Android project tree');
        return (await res.json()) as ProjectTreeResponse;
      })
      .then((data) => {
        setTree(data);
        if (data.files.length > 0 && !data.files.some((f) => f.path === selectedPath)) {
          setSelectedPath(data.files[0].path);
        }
      })
      .catch(() => setTreeError('Unable to load the Android Studio project files.'));
  }, []);

  const handleInspectFile = (path: string) => {
    setSelectedPath(path);
    const el = document.getElementById('source');
    if (el) {
      el.scrollIntoView({behavior: 'smooth', block: 'start'});
    }
  };

  const handleDownloadZip = () => {
    window.location.href = '/api/project/download-zip';
  };

  const buildSteps = [
    {
      index: '01.',
      title: 'Download the Android Studio project',
      body: 'Click Download ZIP to grab the complete TurboSaver Kotlin repository including Gradle configs, resources, and GitHub Actions CI.',
    },
    {
      index: '02.',
      title: 'Push to a new GitHub repository',
      body: 'Unzip TurboSaver-Android-Project.zip and push the contents to the main branch of your GitHub repository.',
    },
    {
      index: '03.',
      title: 'Automatic APK build runs in CI',
      body: 'GitHub Actions sets up JDK 17, Android SDK 35, and Gradle 8.9, then compiles :app:assembleDebug with ARM64 and ARMv7 binaries.',
    },
    {
      index: '04.',
      title: 'Install TurboSaver-Debug-APK',
      body: 'Open the Actions run summary, download the TurboSaver-Debug-APK artifact, extract it, and install on any Android 7.0–15 device.',
    },
  ];

  return (
    <div className="min-h-screen bg-[#070A10] text-slate-100">
      {/* Top Bar Contract: Brand — 4 nav links — 1 primary action */}
      <header className="sticky top-0 z-40 border-b border-slate-800/80 bg-[#070A10]/85 backdrop-blur-xl">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-8 px-6">
          <a
            href="#overview"
            className="text-lg font-bold tracking-tight text-white whitespace-nowrap shrink-0"
            style={{fontFamily: 'var(--font-display)'}}
          >
            Turbo Saver
          </a>

          <nav className="hidden md:flex items-center gap-7 text-sm font-medium text-slate-400">
            <a href="#overview" className="hover:text-white transition-colors whitespace-nowrap shrink-0">
              Overview
            </a>
            <a href="#preview" className="hover:text-white transition-colors whitespace-nowrap shrink-0">
              UI Preview
            </a>
            <a href="#source" className="hover:text-white transition-colors whitespace-nowrap shrink-0">
              Source Code
            </a>
            <a href="#build" className="hover:text-white transition-colors whitespace-nowrap shrink-0">
              Build APK
            </a>
          </nav>

          <button
            type="button"
            onClick={handleDownloadZip}
            className="inline-flex items-center gap-2 rounded-xl bg-[#0EA5E9] px-4 py-2 text-xs font-semibold text-[#070A10] hover:bg-[#38BDF8] transition-colors whitespace-nowrap shrink-0"
          >
            <Download className="h-3.5 w-3.5" />
            Download ZIP
          </button>
        </div>
      </header>

      <main>
        {/* Hero Overview */}
        <section id="overview" className="relative overflow-hidden border-b border-slate-800/70">
          <img
            src={HERO_IMAGE}
            alt="Smoked dark glass architectural layers"
            referrerPolicy="no-referrer"
            className="absolute inset-0 h-full w-full object-cover opacity-50"
          />
          <div className="absolute inset-0 bg-gradient-to-r from-[#070A10] via-[#070A10]/85 to-[#070A10]/40" />
          <div className="absolute inset-0 bg-gradient-to-t from-[#070A10] via-transparent to-[#070A10]/50" />

          <div className="relative mx-auto max-w-7xl px-6 py-20 lg:py-24 space-y-12">
            <div className="max-w-2xl space-y-6">
              <p className="text-xs font-medium text-[#0EA5E9]">
                Native Kotlin · Jetpack Compose · GitHub Actions APK
              </p>
              <h1 className="text-4xl sm:text-5xl lg:text-6xl font-bold tracking-tight text-white leading-[1.08]">
                Complete Android project for universal media downloads
              </h1>
              <p className="text-base sm:text-lg text-slate-300 leading-relaxed max-w-xl">
                Turbo Saver is an ad-free, on-device Android downloader built with yt-dlp, FFmpeg, aria2c, Foreground Service queueing, encrypted local cookies, and scoped Downloads/TurboSaver storage.
              </p>
              <div className="flex flex-wrap items-center gap-4 pt-2">
                <button
                  type="button"
                  onClick={handleDownloadZip}
                  className="inline-flex items-center gap-2.5 rounded-xl bg-[#0EA5E9] px-5 py-3 text-sm font-semibold text-[#070A10] hover:bg-[#38BDF8] transition-colors whitespace-nowrap shrink-0"
                >
                  <FolderArchive className="h-4 w-4" />
                  Download Android Project ZIP
                </button>
                <a
                  href="#source"
                  className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-200 hover:text-[#0EA5E9] transition-colors whitespace-nowrap shrink-0 px-2 py-2"
                >
                  Browse source code
                  <ArrowUpRight className="h-4 w-4" />
                </a>
              </div>
            </div>

            {/* Full-width 4-column specs row */}
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-8 border-t border-slate-800/80 pt-8">
              <div className="space-y-1">
                <p className="text-xs text-slate-500">Android compatibility</p>
                <p className="text-lg font-semibold text-white tabular-nums">API 24 – 35</p>
                <p className="text-xs text-slate-400">Android 7.0 through 15</p>
              </div>
              <div className="space-y-1">
                <p className="text-xs text-slate-500">Bundled native engine</p>
                <p className="text-lg font-semibold text-white">yt-dlp + FFmpeg</p>
                <p className="text-xs text-slate-400">ARM64-v8a & ARMv7 + aria2c</p>
              </div>
              <div className="space-y-1">
                <p className="text-xs text-slate-500">Project files</p>
                <p className="text-lg font-semibold text-white tabular-nums">
                  {tree ? `${tree.totalFiles} files` : 'Loading...'}
                </p>
                <p className="text-xs text-slate-400 tabular-nums">
                  {tree ? `${tree.totalLines.toLocaleString()} lines of source` : 'Reading workspace'}
                </p>
              </div>
              <div className="space-y-1">
                <p className="text-xs text-slate-500">Privacy & automation</p>
                <p className="text-lg font-semibold text-[#10B981]">Zero ads or servers</p>
                <p className="text-xs text-slate-400">GitHub Actions debug APK</p>
              </div>
            </div>
          </div>
        </section>

        {/* Interactive Compose UI Preview */}
        <section id="preview" className="mx-auto max-w-7xl px-6 py-20 lg:py-24">
          <MobilePreview onInspectFile={handleInspectFile} />
        </section>

        {/* Real Source Code Explorer */}
        <section id="source" className="border-t border-slate-800/70 bg-[#0A0F1A]/60">
          <div className="mx-auto max-w-7xl px-6 py-20 lg:py-24 space-y-8">
            <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
              <div className="space-y-2">
                <h2 className="text-2xl sm:text-3xl font-semibold text-white tracking-tight">
                  Android Studio source explorer
                </h2>
                <p className="text-sm text-slate-400 max-w-2xl">
                  Inspect every Kotlin file, Gradle script, Android manifest, adaptive icon XML, and GitHub Actions workflow included in the export archive.
                </p>
              </div>
              <button
                type="button"
                onClick={() => handleInspectFile('.github/workflows/build-apk.yml')}
                className="text-xs font-medium text-[#0EA5E9] hover:text-[#38BDF8] transition-colors whitespace-nowrap shrink-0 self-start sm:self-auto"
              >
                Open GitHub Actions workflow
              </button>
            </div>

            {treeError ? (
              <p className="text-sm text-rose-400">{treeError}</p>
            ) : (
              <SourceExplorer
                files={tree?.files ?? []}
                selectedPath={selectedPath}
                onSelectPath={setSelectedPath}
              />
            )}
          </div>
        </section>

        {/* Automated APK Build Guide */}
        <section id="build" className="border-t border-slate-800/70">
          <div className="mx-auto max-w-7xl px-6 py-20 lg:py-24 space-y-12">
            <div className="max-w-2xl space-y-2">
              <h2 className="text-2xl sm:text-3xl font-semibold text-white tracking-tight">
                Automated APK build via GitHub Actions
              </h2>
              <p className="text-sm text-slate-400 leading-relaxed">
                No local Android SDK setup required. Push the generated project to GitHub and download the compiled debug APK artifact automatically.
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-8">
              {buildSteps.map((step) => (
                <div key={step.index} className="space-y-2.5 border-t border-slate-800 pt-5">
                  <p className="text-xs font-mono text-[#0EA5E9] tabular-nums">{step.index}</p>
                  <h3 className="text-base font-semibold text-white">{step.title}</h3>
                  <p className="text-sm text-slate-400 leading-relaxed">{step.body}</p>
                </div>
              ))}
            </div>

            <div className="flex flex-wrap items-center justify-between gap-4 border-t border-slate-800/80 pt-8">
              <p className="text-xs text-slate-500">
                Turbo Saver · Package <span className="font-mono text-slate-300">com.turbosaver.app</span> · Local-only AES-256-GCM cookie storage
              </p>
              <button
                type="button"
                onClick={handleDownloadZip}
                className="inline-flex items-center gap-2 rounded-xl border border-slate-700 bg-slate-900 px-4 py-2 text-xs font-semibold text-white hover:bg-slate-800 transition-colors whitespace-nowrap shrink-0"
              >
                <Download className="h-3.5 w-3.5" />
                Download TurboSaver-Android-Project.zip
              </button>
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}
