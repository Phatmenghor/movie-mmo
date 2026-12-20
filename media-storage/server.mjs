import { constants } from 'node:fs';
import http from 'node:http';
import { pathToFileURL } from 'node:url';
import { createHash, randomUUID, timingSafeEqual } from 'node:crypto';
import { mkdir, open, realpath, readdir, rename, rm, stat, statfs, writeFile } from 'node:fs/promises';
import path from 'node:path';
import sharp from 'sharp';

const root = path.resolve(process.env.IMAGE_STORAGE_ROOT || process.env.STORAGE_ROOT || 'storage');
const origin = process.env.PUBLIC_SITE_URL || 'http://localhost:3300';
const authUrl = process.env.AUTH_URL || 'http://localhost:8081/api/v1/admin/media/upload-session';
const key = Buffer.from(process.env.MEDIA_KEY || '');
if (key.length < 32) throw new Error('Set MEDIA_KEY to at least 32 bytes');
if ((process.env.IMAGE_STORAGE_ENCODING || 'base64') !== 'base64') throw new Error('Only IMAGE_STORAGE_ENCODING=base64 is supported');

const maxBytes = Number(process.env.IMAGE_MAX_SIZE_MB || 16) * 1024 ** 2;
const maxPixels = Number(process.env.IMAGE_MAX_PIXELS || 50_000_000);
const optimize = (process.env.IMAGE_OPTIMIZATION_ENABLED || 'true') !== 'false';
const maxWidth = {
  posters: Number(process.env.IMAGE_MAX_WIDTH_POSTER || 1200),
  thumbnails: Number(process.env.IMAGE_MAX_WIDTH_THUMBNAIL || 800),
  banners: Number(process.env.IMAGE_MAX_WIDTH_BANNER || 1920),
  advertisements: Number(process.env.IMAGE_MAX_WIDTH_AD || 1920),
  genres: 800,
  general: 1920,
};
const categories = Object.keys(maxWidth);
const uuid = '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}';
const imagePattern = new RegExp('^/media/images/(' + categories.join('|') + ')/(' + uuid + ')$');
// Compatibility with URLs issued before the Base64 storage migration.
const legacyPattern = new RegExp('^/media/photos/(' + uuid + ')\\.(png|jpg|webp)$');
const mime = { png: 'image/png', jpeg: 'image/jpeg', webp: 'image/webp' };
const pending = path.join(root, '.uploads');
const trash = path.join(root, '.trash');
const metaDir = path.join(root, 'metadata');
const MAX_CONCURRENT_UPLOADS = 4;
let uploading = 0;

await Promise.all([
  ...categories.map(name => mkdir(path.join(root, 'images', name), { recursive: true, mode: 0o750 })),
  mkdir(pending, { recursive: true }), mkdir(trash, { recursive: true }), mkdir(metaDir, { recursive: true }),
]);

const canonicalRoot = await realpath(root);
async function checkDirectory(dir) {
  if (await realpath(dir) !== path.join(canonicalRoot, path.relative(root, dir)))
    throw new Error('Storage directory cannot be a symlink');
}
await Promise.all([pending, trash, metaDir, ...categories.map(c => path.join(root, 'images', c))].map(checkDirectory));

async function readFile(filename, encoding) {
  await checkDirectory(path.dirname(filename));
  const handle = await open(filename, constants.O_RDONLY | constants.O_NOFOLLOW);
  try { return await handle.readFile(encoding); }
  finally { await handle.close(); }
}

class RequestError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function json(res, status, value) {
  res.writeHead(status, { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' });
  res.end(JSON.stringify(value));
}

async function authorize(req) {
  if (!req.headers.authorization?.startsWith('Bearer ')) throw new RequestError(401, 'Sign in required');
  let result;
  try {
    result = await fetch(authUrl, { headers: { Authorization: req.headers.authorization }, signal: AbortSignal.timeout(5000) });
  } catch {
    throw new RequestError(503, 'Authentication service unavailable');
  }
  if (!result.ok) throw new RequestError(result.status === 401 || result.status === 403 ? result.status : 503, 'Upload authorization failed');
  await result.body?.cancel();
}

function internal(req) {
  const supplied = Buffer.from(req.headers['x-media-key'] || '');
  if (supplied.length !== key.length || !timingSafeEqual(supplied, key)) throw new RequestError(403, 'Forbidden');
}

async function body(req, cap) {
  if (Number(req.headers['content-length']) > cap) throw new RequestError(413, 'Request is too large');
  const chunks = [];
  let size = 0;
  for await (const chunk of req.iterator({ destroyOnReturn: false })) {
    size += chunk.length;
    if (size > cap) {
      req.resume();
      throw new RequestError(413, 'Request is too large');
    }
    chunks.push(chunk);
  }
  return Buffer.concat(chunks);
}

/** Signature check on the real bytes; the declared MIME type and filename are never trusted. */
function signature(bytes) {
  if (bytes.length >= 8 && bytes.subarray(0, 8).equals(Buffer.from('89504e470d0a1a0a', 'hex'))) return 'png';
  if (bytes.length >= 3 && bytes.subarray(0, 3).equals(Buffer.from('ffd8ff', 'hex'))) return 'jpeg';
  if (bytes.length >= 12 && bytes.toString('ascii', 0, 4) === 'RIFF' && bytes.toString('ascii', 8, 12) === 'WEBP') return 'webp';
  throw new RequestError(415, 'Supported image formats are JPG, PNG and WebP');
}

const file = (category, id) => path.join(root, 'images', category, id + '.b64');
const metaFile = id => path.join(metaDir, id + '.json');
const publicPath = (category, id) => '/media/images/' + category + '/' + id;

/** Validates, strips metadata, optionally optimizes, and returns the bytes to encode. */
export async function prepare(bytes, category) {
  const declared = signature(bytes);
  let info;
  try {
    info = await sharp(bytes, { limitInputPixels: maxPixels, failOn: 'error' }).metadata();
  } catch {
    throw new RequestError(415, 'The file is not a valid image or exceeds the allowed dimensions');
  }
  if (!info.width || !info.height || info.width * info.height > maxPixels) throw new RequestError(413, 'Image dimensions are too large');
  if ((info.pages || 1) > 1) throw new RequestError(415, 'Animated images are not supported');
  let pipeline = sharp(bytes, { limitInputPixels: maxPixels }).rotate(); // applies EXIF orientation, drops EXIF/GPS on output
  if (optimize) {
    pipeline = pipeline.resize({ width: maxWidth[category], withoutEnlargement: true }).webp({ quality: 85, effort: 4 });
  } else if (declared === 'png') pipeline = pipeline.png();
  else if (declared === 'jpeg') pipeline = pipeline.jpeg({ quality: 90 });
  else pipeline = pipeline.webp({ quality: 90 });
  const { data, info: out } = await pipeline.toBuffer({ resolveWithObject: true });
  const format = out.format === 'jpg' ? 'jpeg' : out.format;
  if (!mime[format]) throw new RequestError(415, 'Unsupported image format');
  return { data, format, width: out.width, height: out.height, originalFormat: declared };
}

export async function store(bytes, category, originalName) {
  const image = await prepare(bytes, category);
  await Promise.all([pending, metaDir, path.join(root, "images", category)].map(checkDirectory));
  const id = randomUUID();
  const encoded = image.data.toString('base64');
  if (!Buffer.from(encoded, 'base64').equals(image.data)) throw new Error('Base64 round-trip failed');
  const meta = {
    id, category, relative_storage_path: 'images/' + category + '/' + id + '.b64',
    original_filename: String(originalName || '').replace(/[^\w. -]/g, '_').slice(0, 120),
    content_type: mime[image.format], original_size_bytes: bytes.length, decoded_size_bytes: image.data.length,
    encoded_size_bytes: Buffer.byteLength(encoded), width: image.width, height: image.height,
    sha256: createHash('sha256').update(image.data).digest('hex'), status: 'active',
    created_at: new Date().toISOString(), updated_at: new Date().toISOString(),
  };
  const tempData = path.join(pending, id + '.b64.part');
  const tempMeta = path.join(pending, id + '.json.part');
  try {
    await writeFile(tempData, encoded, { flag: 'wx', mode: 0o640 });
    await writeFile(tempMeta, JSON.stringify(meta), { flag: 'wx', mode: 0o640 });
    await rename(tempData, file(category, id));
    await rename(tempMeta, metaFile(id));
  } catch (error) {
    await rm(file(category, id), { force: true });
    throw error;
  } finally {
    await rm(tempData, { force: true });
    await rm(tempMeta, { force: true });
  }
  return { path: publicPath(category, id), id, category, width: meta.width, height: meta.height, content_type: meta.content_type };
}

async function readMeta(id) {
  try {
    return JSON.parse(await readFile(metaFile(id), 'utf8'));
  } catch (error) {
    if (error.code === 'ENOENT') return null;
    throw error;
  }
}

async function serve(req, res, category, id) {
  const meta = await readMeta(id);
  if (!meta || meta.category !== category || meta.status !== 'active') throw new RequestError(404, 'Not found');
  const etag = '"' + meta.sha256 + '"';
  const headers = {
    'Content-Type': meta.content_type, 'Cache-Control': 'public, max-age=31536000, immutable', ETag: etag,
    'Content-Disposition': 'inline', 'Content-Security-Policy': "default-src 'none'; sandbox",
    'Cross-Origin-Resource-Policy': 'same-site',
  };
  const supplied = req.headers['if-none-match'];
  if (supplied && supplied.split(',').map(value => value.trim().replace(/^W\//, '')).includes(etag)) {
    res.writeHead(304, { ETag: etag, 'Cache-Control': headers['Cache-Control'] });
    return res.end();
  }
  headers['Content-Length'] = meta.decoded_size_bytes;
  if (req.method === 'HEAD') {
    await stat(file(category, id));
    res.writeHead(200, headers);
    return res.end();
  }
  const decoded = Buffer.from(await readFile(file(category, id), 'utf8'), 'base64');
  if (decoded.length !== meta.decoded_size_bytes) throw new Error('Stored image is corrupt: ' + id);
  res.writeHead(200, headers);
  res.end(decoded);
}

async function remove(category, id) {
  await Promise.all([metaDir, path.join(root, "images", category)].map(checkDirectory));
  await rm(file(category, id), { force: true });
  await rm(metaFile(id), { force: true });
}

async function listImages() {
  const items = [];
  for (const category of categories) {
    for (const name of await readdir(path.join(root, 'images', category))) {
      const match = new RegExp('^(' + uuid + ')\\.b64$').exec(name);
      if (!match) continue;
      const info = await stat(path.join(root, 'images', category, name)).catch(() => null);
      if (info) items.push({ path: publicPath(category, match[1]), modified: info.mtime.toISOString(), bytes: info.size });
    }
  }
  return items;
}

async function metrics() {
  const result = { images: {} };
  let total = 0;
  for (const category of categories) {
    let bytes = 0;
    let count = 0;
    for (const name of await readdir(path.join(root, 'images', category))) {
      const info = await stat(path.join(root, 'images', category, name)).catch(() => null);
      if (info?.isFile() && name.endsWith('.b64')) { count++; bytes += info.size; }
    }
    result.images[category] = { bytes, count };
    total += count;
  }
  const disk = await statfs(root);
  return { ...result, totalImages: total, encoding: 'base64', availableBytes: disk.bavail * disk.bsize, totalBytes: disk.blocks * disk.bsize };
}

/** Removes abandoned temp uploads. */
export async function sweepTemporary(maxAgeMs = 3600_000) {
  for (const name of await readdir(pending)) {
    const info = await stat(path.join(pending, name)).catch(() => null);
    if (info && Date.now() - info.mtimeMs > maxAgeMs) await rm(path.join(pending, name), { force: true });
  }
}

export async function handler(req, res) {
  try {
    const pathname = (req.url || '/').split('?')[0];
    const method = req.method;
    res.setHeader('X-Content-Type-Options', 'nosniff');
    if (req.headers.origin === origin) {
      res.setHeader('Access-Control-Allow-Origin', origin);
      res.setHeader('Vary', 'Origin');
      res.setHeader('Access-Control-Allow-Methods', 'GET, HEAD, POST, DELETE, OPTIONS');
      res.setHeader('Access-Control-Allow-Headers', 'Authorization, Content-Type, If-None-Match');
    }
    if (method === 'OPTIONS') return res.writeHead(204).end();
    if (pathname === '/health' && method === 'GET') {
      await statfs(root);
      return json(res, 200, { status: 'UP' });
    }
    if (pathname.startsWith('/internal/')) {
      internal(req);
      if (pathname === '/internal/metrics' && method === 'GET') return json(res, 200, await metrics());
      if (pathname === '/internal/images' && method === 'GET') return json(res, 200, await listImages());
      const target = imagePattern.exec(pathname.slice('/internal'.length));
      if (target && method === 'DELETE') {
        await remove(target[1], target[2]);
        return res.writeHead(204).end();
      }
      const old = legacyPattern.exec(pathname.slice('/internal'.length));
      if (old && method === 'DELETE') {
        await remove('general', old[1]);
        return res.writeHead(204).end();
      }
      throw new RequestError(404, 'Not found');
    }
    const match = imagePattern.exec(pathname);
    if (match && (method === 'GET' || method === 'HEAD')) return await serve(req, res, match[1], match[2]);
    const legacy = legacyPattern.exec(pathname);
    if (legacy && (method === 'GET' || method === 'HEAD')) return await serve(req, res, 'general', legacy[1]);
    if (pathname !== '/uploads') throw new RequestError(404, 'Not found');
    if (method !== 'POST') throw new RequestError(405, 'Unsupported method');
    await authorize(req);
    const type = req.headers['content-type'] || '';
    if (!type.startsWith('multipart/form-data;')) throw new RequestError(415, 'Send the image as multipart form data');
    if (uploading >= MAX_CONCURRENT_UPLOADS) throw new RequestError(429, 'Too many uploads in progress');
    uploading++;
    try {
      const raw = await body(req, maxBytes + 65536);
      const form = await new Response(raw, { headers: { 'Content-Type': type } }).formData()
        .catch(() => { throw new RequestError(400, 'Malformed multipart upload'); });
      const upload = form.get('file');
      const category = String(form.get('category') || form.get('kind') || '');
      if (category === 'videos') throw new RequestError(415, 'Video uploads are not supported; use an external video provider');
      if (!Object.hasOwn(maxWidth, category) || !upload?.size || typeof upload === 'string') throw new RequestError(400, 'Select an image and a valid category');
      if (upload.size > maxBytes) throw new RequestError(413, 'File is too large');
      const stored = await store(Buffer.from(await upload.arrayBuffer()), category, upload.name);
      return json(res, 201, stored);
    } finally {
      uploading--;
    }
  } catch (error) {
    if (res.headersSent || res.destroyed) return res.destroy();
    const status = error.status || (error.code === 'ENOENT' ? 404 : error.code === 'ENOSPC' ? 507 : 500);
    if (status === 500) console.error(error);
    json(res, status, { message: status === 500 ? 'Storage request failed' : status === 404 ? 'Not found' : error.message });
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const server = http.createServer(handler);
  server.requestTimeout = 120000;
  server.listen(Number(process.env.PORT || 8090), '0.0.0.0');
  setInterval(() => sweepTemporary().catch(console.error), 600_000).unref();
  const stop = () => server.close(() => process.exit(0));
  process.on('SIGTERM', stop);
  process.on('SIGINT', stop);
}
