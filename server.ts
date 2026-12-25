import express from 'express';
import fs from 'fs';
import path from 'path';
import JSZip from 'jszip';
import {fileURLToPath} from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PROJECT_ROOT = path.resolve(__dirname, 'android-project');
const PORT = Number(process.env.PORT) || 3000;

interface ProjectFileEntry {
  path: string;
  name: string;
  sizeBytes: number;
  lines: number;
  language: string;
  group: string;
}

function detectLanguage(filePath: string): string {
  const lower = filePath.toLowerCase();
  if (lower.endsWith('.kt')) return 'kotlin';
  if (lower.endsWith('.kts')) return 'gradle';
  if (lower.endsWith('.xml')) return 'xml';
  if (lower.endsWith('.yml') || lower.endsWith('.yaml')) return 'yaml';
  if (lower.endsWith('.md')) return 'markdown';
  if (lower.endsWith('.pro')) return 'proguard';
  if (lower.endsWith('.properties')) return 'properties';
  return 'text';
}

function detectGroup(relPath: string): string {
  if (relPath.startsWith('.github/')) return 'GitHub Actions';
  if (relPath.includes('/engine/')) return 'Download Engine';
  if (relPath.includes('/service/')) return 'Background Service';
  if (relPath.includes('/storage/')) return 'Storage Manager';
  if (relPath.includes('/data/')) return 'Local Data & Security';
  if (relPath.includes('/ui/')) return 'Compose UI & Login';
  if (relPath.includes('/util/')) return 'Utilities';
  if (relPath.includes('/res/')) return 'Android Resources';
  if (relPath.endsWith('AndroidManifest.xml')) return 'Manifest & Config';
  if (relPath.endsWith('.kt')) return 'App Entry';
  return 'Gradle & Docs';
}

function collectFiles(dir: string, baseDir: string = dir): ProjectFileEntry[] {
  if (!fs.existsSync(dir)) return [];
  const entries = fs.readdirSync(dir, {withFileTypes: true});
  const results: ProjectFileEntry[] = [];

  for (const entry of entries) {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      results.push(...collectFiles(fullPath, baseDir));
    } else if (entry.isFile()) {
      const relPath = path.relative(baseDir, fullPath).replace(/\\/g, '/');
      const content = fs.readFileSync(fullPath, 'utf8');
      const stats = fs.statSync(fullPath);
      results.push({
        path: relPath,
        name: entry.name,
        sizeBytes: stats.size,
        lines: content.split(/\r?\n/).length,
        language: detectLanguage(relPath),
        group: detectGroup(relPath),
      });
    }
  }

  return results.sort((a, b) => a.path.localeCompare(b.path));
}

function resolveSafeProjectPath(requestedPath: string): string | null {
  if (!requestedPath || typeof requestedPath !== 'string') return null;
  if (requestedPath.includes('\0')) return null;
  const normalized = requestedPath.replace(/\\/g, '/').replace(/^\/+/, '');
  const resolved = path.resolve(PROJECT_ROOT, normalized);
  if (resolved !== PROJECT_ROOT && !resolved.startsWith(PROJECT_ROOT + path.sep)) {
    return null;
  }
  return resolved;
}

async function createServer() {
  const app = express();
  app.disable('x-powered-by');

  app.get('/api/project/tree', (_req, res) => {
    try {
      const files = collectFiles(PROJECT_ROOT);
      const totalBytes = files.reduce((acc, file) => acc + file.sizeBytes, 0);
      const totalLines = files.reduce((acc, file) => acc + file.lines, 0);
      res.json({
        projectName: 'TurboSaver',
        packageName: 'com.turbosaver.app',
        minSdk: 24,
        targetSdk: 35,
        totalFiles: files.length,
        totalBytes,
        totalLines,
        files,
      });
    } catch (error) {
      console.error('Failed to read project tree:', error);
      res.status(500).json({error: 'Unable to read Android project files.'});
    }
  });

  app.get('/api/project/file', (req, res) => {
    const requestedPath = String(req.query.path ?? '');
    const safePath = resolveSafeProjectPath(requestedPath);
    if (!safePath || !fs.existsSync(safePath) || !fs.statSync(safePath).isFile()) {
      res.status(404).json({error: 'Requested file not found.'});
      return;
    }
    try {
      const content = fs.readFileSync(safePath, 'utf8');
      const relPath = path.relative(PROJECT_ROOT, safePath).replace(/\\/g, '/');
      res.json({
        path: relPath,
        name: path.basename(safePath),
        language: detectLanguage(relPath),
        sizeBytes: Buffer.byteLength(content, 'utf8'),
        lines: content.split(/\r?\n/).length,
        content,
      });
    } catch (error) {
      console.error('Failed to read project file:', error);
      res.status(500).json({error: 'Unable to read file contents.'});
    }
  });

  app.get('/api/project/download-zip', async (_req, res) => {
    try {
      const zip = new JSZip();
      const rootFolder = zip.folder('TurboSaver');
      if (!rootFolder) {
        res.status(500).json({error: 'Failed to initialize ZIP archive.'});
        return;
      }

      const files = collectFiles(PROJECT_ROOT);
      for (const file of files) {
        const fullPath = path.join(PROJECT_ROOT, file.path);
        const content = fs.readFileSync(fullPath);
        rootFolder.file(file.path, content);
      }

      const buffer = await zip.generateAsync({
        type: 'nodebuffer',
        compression: 'DEFLATE',
        compressionOptions: {level: 9},
      });

      res.setHeader('Content-Type', 'application/zip');
      res.setHeader('Content-Disposition', 'attachment; filename="TurboSaver-Android-Project.zip"');
      res.setHeader('Content-Length', String(buffer.length));
      res.send(buffer);
    } catch (error) {
      console.error('Failed to build ZIP archive:', error);
      res.status(500).json({error: 'Unable to generate ZIP archive.'});
    }
  });

  const isProduction = process.env.NODE_ENV === 'production';

  if (isProduction) {
    const distDir = path.resolve(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  } else {
    const {createServer: createViteServer} = await import('vite');
    const vite = await createViteServer({
      server: {middlewareMode: true},
      appType: 'spa',
    });
    app.use(vite.middlewares);
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Turbo Saver Studio server listening on http://localhost:${PORT}`);
  });
}

createServer().catch((err) => {
  console.error('Server failed to start:', err);
  process.exit(1);
});
