export interface ProjectFileEntry {
  path: string;
  name: string;
  sizeBytes: number;
  lines: number;
  language: string;
  group: string;
}

export interface ProjectTreeResponse {
  projectName: string;
  packageName: string;
  minSdk: number;
  targetSdk: number;
  totalFiles: number;
  totalBytes: number;
  totalLines: number;
  files: ProjectFileEntry[];
}

export interface ProjectFileResponse {
  path: string;
  name: string;
  language: string;
  sizeBytes: number;
  lines: number;
  content: string;
}

export type WallpaperId = 'obsidian' | 'aurora' | 'violet' | 'solid';
