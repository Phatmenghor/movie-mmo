import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { symlink, rename, mkdtemp, readFile, readdir, rm, writeFile, mkdir } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { Readable, Writable } from 'node:stream';
import { execFile } from 'node:child_process';
import { promisify } from 'node:util';
import { after, mock, test } from 'node:test';

const root = await mkdtemp(join(tmpdir(), 'shadowmovies-media-'));
const key = 'test-only-key-at-least-thirty-two-characters';
process.env.STORAGE_ROOT = root;
process.env.MEDIA_KEY = key;
process.env.IMAGE_MAX_SIZE_MB = '1';
const { handler, sweepTemporary } = await import('../media-storage/server.mjs');
import { createRequire } from 'node:module';
const sharp = createRequire(new URL('../media-storage/package.json', import.meta.url))('sharp');
const fixture = name => readFile(new URL('./fixtures/images/' + name, import.meta.url));
mock.method(globalThis, 'fetch', async (_url, options) => {
  const value = options.headers.Authorization;
  if (value === 'Bearer admin') return Response.json({ id: '1', role: 'ADMIN' });
  return new Response(null, { status: 401 });
});
after(() => rm(root, { recursive: true, force: true }));

async function call(method, url, body, headers = {}) {
  const req = Readable.from(body ? [body] : []);
  Object.assign(req, { method, url, headers });
  const parts = [];
  const res = new Writable({ write(chunk, _e, next) { parts.push(Buffer.from(chunk)); next(); } });
  const result = { headers: {}, status: 0 };
  res.setHeader = (name, value) => { result.headers[name.toLowerCase()] = value; };
  res.writeHead = (status, values) => {
    result.status = status;
    res.headersSent = true;
    for (const [k, v] of Object.entries(values || {})) res.setHeader(k, v);
    return res;
  };
  await handler(req, res);
  const bytes = Buffer.concat(parts);
  return { ...result, bytes, json: () => JSON.parse(bytes.toString()) };
}
async function upload(bytes, category, name = 'x.png', auth = { authorization: 'Bearer admin' }) {
  const form = new FormData();
  form.set('category', category);
  form.set('file', new Blob([bytes]), name);
  const encoded = new Response(form);
  return call('POST', '/uploads', Buffer.from(await encoded.arrayBuffer()), { ...auth, 'content-type': encoded.headers.get('content-type') });
}
const internal = { 'x-media-key': key };
const uuidRe = /^\/media\/images\/(posters|thumbnails|banners|advertisements|genres|general)\/[0-9a-f-]{36}$/;

test('health, authentication and internal key', async () => {
  assert.equal((await call('GET', '/health')).json().status, 'UP');
  assert.equal((await call('POST', '/uploads')).status, 401);
  assert.equal((await call('POST', '/uploads', null, { authorization: 'Bearer expired' })).status, 401);
  assert.equal((await call('GET', '/internal/metrics')).status, 403);
  assert.equal((await call('GET', '/internal/metrics', null, { 'x-media-key': 'wrong' })).status, 403);
});

test('PNG, JPEG and WEBP are stored as Base64 text and served as binary images', async () => {
  for (const [name, category, type] of [['poster.png', 'posters', 'image/webp'], ['thumbnail.jpg', 'thumbnails', 'image/webp'], ['banner.webp', 'banners', 'image/webp']]) {
    const response = await upload(await fixture(name), category, name);
    assert.equal(response.status, 201, name);
    const { path, id } = response.json();
    assert.match(path, uuidRe);
    // physical file is Base64 text
    const stored = await readFile(join(root, 'images', category, id + '.b64'), 'utf8');
    assert.match(stored, /^[A-Za-z0-9+/]+={0,2}$/);
    assert.ok(!stored.startsWith('RIFF'));
    const decoded = Buffer.from(stored, 'base64');
    assert.equal(decoded.toString('ascii', 0, 4), 'RIFF');
    // public response is binary
    const served = await call('GET', path);
    assert.equal(served.status, 200);
    assert.equal(served.headers['content-type'], type);
    assert.ok(served.bytes.equals(decoded));
    assert.equal(Number(served.headers['content-length']), decoded.length);
    assert.equal(served.headers['x-content-type-options'], 'nosniff');
    assert.match(served.headers['cache-control'], /immutable/);
    // conditional request
    const cached = await call('GET', path, null, { 'if-none-match': served.headers.etag });
    assert.equal(cached.status, 304);
    assert.equal((await call('HEAD', path)).status, 200);
  }
});

test('transparency survives optimization and dimensions are limited per category', async () => {
  const response = await upload(await fixture('transparent.png'), 'general');
  const image = await call('GET', response.json().path);
  const meta = await sharp(image.bytes).metadata();
  assert.equal(meta.hasAlpha, true);
  const { data } = await sharp(image.bytes).raw().ensureAlpha().toBuffer({ resolveWithObject: true });
  assert.equal(data[3], 0, 'corner pixel stays transparent');
  const banner = await upload(await fixture('banner.webp'), 'banners');
  assert.ok((await sharp((await call('GET', banner.json().path)).bytes).metadata()).width <= 1920);
  const poster = await upload(await sharp({ create: { width: 3000, height: 3000, channels: 3, background: '#336' } }).png().toBuffer(), 'posters');
  assert.equal((await sharp((await call('GET', poster.json().path)).bytes).metadata()).width, 1200);
  const small = await upload(await fixture('advertisement.png'), 'advertisements');
  assert.equal(small.json().width, 728, 'small images are not enlarged');
});

test('EXIF/GPS metadata is stripped', async () => {
  const withExif = await sharp({ create: { width: 64, height: 64, channels: 3, background: '#f00' } })
    .withExif({ IFD0: { Copyright: 'secret-owner' } }).jpeg().toBuffer();
  assert.ok(withExif.includes(Buffer.from('secret-owner')));
  const response = await upload(withExif, 'general');
  const meta = await sharp((await call('GET', response.json().path)).bytes).metadata();
  assert.equal(meta.exif, undefined);
});

test('rejections: invalid, unsupported, video, oversize, category, auth, traversal', async () => {
  assert.equal((await upload(Buffer.from('not an image at all'), 'general')).status, 415);
  assert.equal((await upload(Buffer.from('<svg xmlns="http://www.w3.org/2000/svg"/>'), 'general', 'a.png')).status, 415);
  assert.equal((await upload(Buffer.from('GIF89a......'), 'general')).status, 415);
  assert.equal((await upload(Buffer.concat([Buffer.from('89504e470d0a1a0a', 'hex'), Buffer.alloc(40)]), 'general')).status, 415, 'valid signature, corrupt body');
  const mp4 = Buffer.concat([Buffer.alloc(4), Buffer.from('ftypisom'), Buffer.alloc(64)]);
  assert.equal((await upload(mp4, 'videos', 'x.mp4')).status, 415);
  assert.equal((await upload(mp4, 'general', 'x.png')).status, 415);
  assert.equal((await upload(await fixture('poster.png'), 'nonsense')).status, 400);
  assert.equal((await upload(await fixture('poster.png'), '../../etc')).status, 400);
  assert.equal((await upload(Buffer.alloc(2 * 1024 ** 2, 1), 'general')).status, 413);
  assert.equal((await upload(await fixture('poster.png'), 'posters', 'x.png', {})).status, 401);
  assert.equal((await upload(await fixture('poster.png'), 'posters', 'x.png', { authorization: 'Bearer nope' })).status, 401);
  for (const url of ['/media/images/posters/../../../etc/passwd', '/media/images/posters/%2e%2e%2f%2e%2e%2fmetadata', '/media/images/general/not-a-uuid',
    '/media/images/other/00000000-0000-4000-8000-000000000000', '/media/videos/00000000-0000-4000-8000-000000000000.mp4']) {
    assert.equal((await call('GET', url)).status, 404, url);
  }
  assert.equal((await call('GET', '/media/images/general/00000000-0000-4000-8000-000000000000')).status, 404);
  // wrong category for an existing id is not served
  const stored = (await upload(await fixture('poster.png'), 'posters')).json();
  assert.equal((await call('GET', stored.path.replace('/posters/', '/banners/'))).status, 404);
});

test('internal listing, reference-agnostic deletion and idempotency', async () => {
  const { path } = (await upload(await fixture('poster.png'), 'genres')).json();
  const list = (await call('GET', '/internal/images', null, internal)).json();
  assert.ok(list.some(item => item.path === path));
  assert.equal((await call('DELETE', '/internal' + path, null, { 'x-media-key': 'x' })).status, 403);
  assert.equal((await call('DELETE', '/internal' + path, null, internal)).status, 204);
  assert.equal((await call('DELETE', '/internal' + path, null, internal)).status, 204);
  assert.equal((await call('GET', path)).status, 404);
  const metrics = (await call('GET', '/internal/metrics', null, internal)).json();
  assert.equal(metrics.encoding, 'base64');
  assert.ok(metrics.totalImages > 0);
});

test('legacy migration is idempotent, lossless and supports dry-run', async () => {
  const dir = await mkdtemp(join(tmpdir(), 'shadowmovies-legacy-'));
  const id = '11111111-2222-4333-8444-555555555555';
  const original = await fixture('poster.png');
  await mkdir(join(dir, 'photos'), { recursive: true });
  await writeFile(join(dir, 'photos', id + '.png'), original);
  const run = args => promisify(execFile)(process.execPath, [new URL('../media-storage/migrate.mjs', import.meta.url).pathname, ...args], { env: { ...process.env, STORAGE_ROOT: dir } });
  const dry = JSON.parse((await run(['--dry-run'])).stdout);
  assert.equal(dry.discovered, 1); assert.equal(dry.migrated, 0);
  assert.deepEqual(await readdir(dir), ['photos']);
  const first = JSON.parse((await run([])).stdout);
  assert.equal(first.migrated, 1); assert.equal(first.failed.length, 0); assert.ok(first.storageOverhead > 0.3 && first.storageOverhead < 0.35);
  const second = JSON.parse((await run([])).stdout);
  assert.equal(second.migrated, 0); assert.equal(second.skipped, 1);
  const decoded = Buffer.from(await readFile(join(dir, 'images', 'general', id + '.b64'), 'utf8'), 'base64');
  assert.equal(createHash('sha256').update(decoded).digest('hex'), createHash('sha256').update(original).digest('hex'));
  assert.ok((await readFile(join(dir, '.legacy-backup', 'photos', id + '.png'))).equals(original), 'original preserved in backup');
  await rm(dir, { recursive: true, force: true });
});

test('stale temporary uploads are swept', async () => {
  await writeFile(join(root, '.uploads', 'stale.part'), 'x');
  await sweepTemporary(-1);
  assert.deepEqual(await readdir(join(root, '.uploads')), []);
});

test('a symbolic link cannot substitute for stored image data', async () => {
  const response = await upload(await fixture('poster.png'), 'general');
  const { path, id } = response.json();
  const filename = join(root, 'images', 'general', id + '.b64');
  const target = join(root, 'other.b64');
  await rename(filename, target);
  await symlink(target, filename);
  const result = await call('GET', path);
  assert.ok(result.status >= 400);
  assert.ok(!result.bytes.equals(Buffer.from(await readFile(target, 'utf8'), 'base64')));
});
