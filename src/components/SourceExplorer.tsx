import {useEffect, useMemo, useState} from 'react';
import {Check, Copy, Download, FileCode, Search} from 'lucide-react';
import type {ProjectFileEntry, ProjectFileResponse} from '../types/project';

interface SourceExplorerProps {
  files: ProjectFileEntry[];
  selectedPath: string | null;
  onSelectPath: (path: string) => void;
}

function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  return `${(bytes / 1024).toFixed(1)} KB`;
}

export function SourceExplorer({files, selectedPath, onSelectPath}: SourceExplorerProps) {
  const [searchQuery, setSearchQuery] = useState('');
  const [activeFile, setActiveFile] = useState<ProjectFileResponse | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);

  const groupedFiles = useMemo(() => {
    const query = searchQuery.trim().toLowerCase();
    const filtered = query
      ? files.filter(
          (f) =>
            f.path.toLowerCase().includes(query) ||
            f.name.toLowerCase().includes(query) ||
            f.group.toLowerCase().includes(query)
        )
      : files;

    const groups = new Map<string, ProjectFileEntry[]>();
    for (const file of filtered) {
      const existing = groups.get(file.group) ?? [];
      existing.push(file);
      groups.set(file.group, existing);
    }
    return Array.from(groups.entries());
  }, [files, searchQuery]);

  useEffect(() => {
    if (!selectedPath) return;
    let cancelled = false;
    setLoading(true);
    setError(null);

    fetch(`/api/project/file?path=${encodeURIComponent(selectedPath)}`)
      .then(async (res) => {
        if (!res.ok) throw new Error('Unable to load file');
        return (await res.json()) as ProjectFileResponse;
      })
      .then((data) => {
        if (!cancelled) {
          setActiveFile(data);
          setLoading(false);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setError('Could not load source file.');
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [selectedPath]);

  const handleCopy = async () => {
    if (!activeFile) return;
    try {
      await navigator.clipboard.writeText(activeFile.content);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  };

  const handleDownloadSingle = () => {
    if (!activeFile) return;
    const blob = new Blob([activeFile.content], {type: 'text/plain;charset=utf-8'});
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = activeFile.name;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="rounded-2xl border border-slate-800 bg-[#0F172A]/75 overflow-hidden grid grid-cols-1 lg:grid-cols-12 min-h-[600px]">
      {/* File Tree Sidebar */}
      <aside className="lg:col-span-4 xl:col-span-3 border-b lg:border-b-0 lg:border-r border-slate-800 flex flex-col max-h-[340px] lg:max-h-[660px]">
        <div className="p-3 border-b border-slate-800">
          <div className="relative">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 text-slate-500" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Filter project files..."
              className="w-full rounded-lg border border-slate-800 bg-[#070A10] pl-8 pr-3 py-2 text-xs text-slate-100 placeholder:text-slate-500 focus:border-[#0EA5E9] focus:outline-none"
            />
          </div>
        </div>

        <div className="overflow-y-auto flex-1 p-2 space-y-4">
          {groupedFiles.length === 0 ? (
            <p className="px-2 py-4 text-xs text-slate-500">No files match "{searchQuery}".</p>
          ) : (
            groupedFiles.map(([group, groupFiles]) => (
              <div key={group} className="space-y-1">
                <p className="px-2 text-[11px] font-medium text-slate-500">{group}</p>
                {groupFiles.map((file) => {
                  const isActive = file.path === selectedPath;
                  return (
                    <button
                      key={file.path}
                      type="button"
                      onClick={() => onSelectPath(file.path)}
                      className={`w-full flex items-center gap-2 rounded-lg px-2 py-1.5 text-left text-xs transition-colors ${
                        isActive
                          ? 'bg-[#0EA5E9]/15 text-[#38BDF8] font-medium'
                          : 'text-slate-300 hover:bg-slate-800/70 hover:text-white'
                      }`}
                    >
                      <FileCode className="h-3.5 w-3.5 shrink-0 opacity-75" />
                      <span className="truncate flex-1">{file.name}</span>
                      <span className="text-[11px] text-slate-500 tabular-nums shrink-0">
                        {file.lines}L
                      </span>
                    </button>
                  );
                })}
              </div>
            ))
          )}
        </div>
      </aside>

      {/* Code Viewport */}
      <div className="lg:col-span-8 xl:col-span-9 flex flex-col min-w-0 max-h-[660px]">
        <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-3 border-b border-slate-800 bg-[#070A10]/60">
          <div className="min-w-0">
            <p className="text-xs font-mono text-white truncate">
              {activeFile?.path ?? selectedPath ?? 'Select a file'}
            </p>
            {activeFile && (
              <p className="text-[11px] text-slate-500 tabular-nums">
                {activeFile.language} · {activeFile.lines} lines · {formatBytes(activeFile.sizeBytes)}
              </p>
            )}
          </div>
          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={handleCopy}
              disabled={!activeFile}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs font-medium text-slate-200 hover:bg-slate-800 disabled:opacity-40 transition-colors whitespace-nowrap shrink-0"
            >
              {copied ? <Check className="h-3.5 w-3.5 text-[#10B981]" /> : <Copy className="h-3.5 w-3.5" />}
              {copied ? 'Copied' : 'Copy'}
            </button>
            <button
              type="button"
              onClick={handleDownloadSingle}
              disabled={!activeFile}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs font-medium text-slate-200 hover:bg-slate-800 disabled:opacity-40 transition-colors whitespace-nowrap shrink-0"
            >
              <Download className="h-3.5 w-3.5" />
              Save file
            </button>
          </div>
        </div>

        <div className="flex-1 overflow-auto bg-[#070A10] p-4">
          {loading ? (
            <div className="space-y-2 animate-pulse">
              <div className="h-3.5 w-2/3 rounded bg-slate-800/80" />
              <div className="h-3.5 w-1/2 rounded bg-slate-800/60" />
              <div className="h-3.5 w-5/6 rounded bg-slate-800/80" />
              <div className="h-3.5 w-3/5 rounded bg-slate-800/60" />
            </div>
          ) : error ? (
            <p className="text-sm text-rose-400">{error}</p>
          ) : activeFile ? (
            <pre className="text-xs leading-relaxed text-slate-200 font-mono whitespace-pre overflow-x-auto tabular-nums">
              {activeFile.content}
            </pre>
          ) : (
            <p className="text-sm text-slate-500">Choose any file from the Android project tree to inspect its source code.</p>
          )}
        </div>
      </div>
    </div>
  );
}
