// Idempotent migration of legacy binary images (storage/photos/{uuid}.{png,jpg,webp})
// into Base64 files (storage/images/general/{uuid}.b64). Originals are never deleted:
// they are copied to storage/.legacy-backup after verification.
// Usage: node migrate.mjs [--dry-run]   (STORAGE_ROOT selects the storage directory)
import { createHash } from 'node:crypto';
import { copyFile, mkdir, readFile, readdir, rename, stat, writeFile } from 'node:fs/promises';
import path from 'node:path';

const root = path.resolve(process.env.IMAGE_STORAGE_ROOT || process.env.STORAGE_ROOT || 'storage');
const dry = process.argv.includes('--dry-run');
const legacy = path.join(root, 'photos');
const target = path.join(root, 'images', 'general');
const backup = path.join(root, '.legacy-backup', 'photos');
const types = { png: 'image/png', jpg: 'image/jpeg', webp: 'image/webp' };
const report = { dryRun: dry, discovered: 0, migrated: 0, skipped: 0, failed: [], originalBytes: 0, base64Bytes: 0, checksumVerified: 0 };

const names = await readdir(legacy).catch(error => { if (error.code === 'ENOENT') return []; throw error; });
if (!dry) await Promise.all([mkdir(target, { recursive: true }), mkdir(backup, { recursive: true }), mkdir(path.join(root, 'metadata'), { recursive: true })]);
for (const name of names) {
  const match = /^([0-9a-f-]{36})\.(png|jpg|webp)$/.exec(name);
  if (!match) continue;
  report.discovered++;
  const [, id, ext] = match;
  const out = path.join(target, id + '.b64');
  try {
    const original = await readFile(path.join(legacy, name));
    report.originalBytes += original.length;
    if (await stat(out).then(() => true, () => false)) { report.skipped++; continue; }
    const encoded = original.toString('base64');
    const digest = createHash('sha256').update(original).digest('hex');
    if (createHash('sha256').update(Buffer.from(encoded, 'base64')).digest('hex') !== digest) throw new Error('checksum mismatch');
    report.checksumVerified++;
    report.base64Bytes += Buffer.byteLength(encoded);
    if (dry) continue;
    await writeFile(out + '.part', encoded, { flag: 'wx', mode: 0o640 });
    await rename(out + '.part', out);
    await writeFile(path.join(root, 'metadata', id + '.json'), JSON.stringify({
      id, category: 'general', relative_storage_path: 'images/general/' + id + '.b64', original_filename: name,
      content_type: types[ext], original_size_bytes: original.length, decoded_size_bytes: original.length,
      encoded_size_bytes: Buffer.byteLength(encoded), width: null, height: null, sha256: digest, status: 'active',
      created_at: new Date().toISOString(), updated_at: new Date().toISOString(), migrated: true,
    }));
    await copyFile(path.join(legacy, name), path.join(backup, name));
    report.migrated++;
  } catch (error) {
    report.failed.push({ file: name, error: error.message });
  }
}
report.storageOverhead = report.originalBytes ? (report.base64Bytes / report.originalBytes - 1) : 0;
console.log(JSON.stringify(report, null, 2));
process.exitCode = report.failed.length ? 1 : 0;
