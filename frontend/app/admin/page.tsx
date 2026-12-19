'use client';
import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { useRouter } from 'next/navigation';
import type { Ad, Genre, Movie } from '@/catalog';
import { request, tokenKey, upload, type ImageCategory } from './client';
import { ProvidersPanel, SourceManager } from './panels';

type User = { id: number; email: string; role: 'ADMIN' | 'EDITOR'; enabled: boolean };
type Tab = 'Movies' | 'Genres' | 'Ads' | 'Users' | 'Providers';
type Row = Movie | Genre | Ad | User;
type Asset = 'poster' | 'backdrop' | 'thumbnail' | 'banner';
type Disk = { images: Record<string, { bytes: number; count: number }>; totalImages: number; availableBytes: number; totalBytes: number };
const endpoints: Record<Tab, string> = { Movies: '/api/admin/movies', Genres: '/api/admin/genres', Ads: '/api/admin/ads', Users: '/api/admin/users', Providers: '/api/admin/providers' };
const tabs: Tab[] = ['Movies', 'Genres', 'Ads', 'Providers', 'Users'];
const size = (bytes: number) => new Intl.NumberFormat(undefined, { maximumFractionDigits: 2 }).format(bytes / 1024 ** 2) + ' MiB';

function UploadInput({ title, active, onUpload, current }: {
  title: string; active: number | undefined; onUpload: (file: File | undefined) => void; current?: string | null;
}) {
  return <div className="stack"><label>{title}<input type="file" aria-label={title} accept="image/png,image/jpeg,image/webp"
    onChange={event => { onUpload(event.target.files?.[0]); event.target.value = ''; }} /></label>
    {active !== undefined && <progress value={active} max={100} aria-label={title + ' upload progress'} />}
    {current && <a className="back" href={current} target="_blank" rel="noreferrer"><img src={current} alt={title + ' preview'} style={{ maxHeight: 96, maxWidth: 160, display: 'block' }} />View uploaded image</a>}
  </div>;
}

function Editor({ tab, row, genres, saved, close }: {
  tab: Tab; row?: Row; genres: Genre[]; saved: () => Promise<void>; close: () => void;
}) {
  const movie = row as Movie | undefined;
  const ad = row as Ad | undefined;
  const user = row as User | undefined;
  const [values, setValues] = useState<Partial<Record<Asset, string | null>>>({});
  const [progress, setProgress] = useState<Partial<Record<Asset, number>>>({});
  const [uploads, setUploads] = useState(0);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const busy = uploads > 0 || saving;
  function asset(name: Asset) {
    if (name in values) return values[name];
    return name === 'banner' ? ad?.banner : movie?.[name];
  }
  const categories: Record<Asset, ImageCategory> = { poster: 'posters', backdrop: 'banners', thumbnail: 'thumbnails', banner: 'advertisements' };
  function uploadField(name: Asset, title: string) {
    return <div><UploadInput title={title} active={progress[name]} current={asset(name)} onUpload={async file => {
      if (!file || saving) return;
      setError('');
      setUploads(count => count + 1);
      setProgress(old => ({ ...old, [name]: 0 }));
      try {
        const path = await upload(file, categories[name], value => setProgress(old => ({ ...old, [name]: value })));
        setValues(old => ({ ...old, [name]: path }));
      } catch (problem) { setError((problem as Error).message); }
      finally {
        setUploads(count => count - 1);
        setProgress(old => ({ ...old, [name]: undefined }));
      }
    }} />
    {asset(name) && <button className="btn" type="button" disabled={busy} onClick={() => setValues(old => ({ ...old, [name]: null }))}>Remove {title.toLowerCase()}</button>}</div>;
  }
  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    const fields = new FormData(event.currentTarget);
    const text = (name: string) => String(fields.get(name) || '');
    const payload: Record<string, unknown> = Object.fromEntries(fields);
    if (tab === 'Movies') Object.assign(payload, {
      release_year: Number(text('release_year')), rating: Number(text('rating')), genre_id: text('genre_id') ? Number(text('genre_id')) : null,
      featured: fields.has('featured'), trending: fields.has('trending'), published: fields.has('published'),
      poster: asset('poster'), backdrop: asset('backdrop'), thumbnail: asset('thumbnail'),
    });
    if (tab === 'Ads') Object.assign(payload, { banner: asset('banner'), enabled: fields.has('enabled') });
    if (tab === 'Users') payload.enabled = fields.has('enabled');
    setSaving(true);
    setError('');
    try {
      await request(endpoints[tab] + (row ? '/' + row.id : ''), { method: row ? 'PUT' : 'POST', body: JSON.stringify(payload) });
      await saved();
    } catch (problem) { setError((problem as Error).message); }
    finally { setSaving(false); }
  }
  const flag = (name: string, title: string, checked?: boolean) => <label className="check"><input type="checkbox" name={name} defaultChecked={checked} />{title}</label>;
  return <form className="panel" onSubmit={save}>
    <h2>{row ? 'Edit' : 'New'} {tab === 'Movies' ? 'movie' : tab === 'Genres' ? 'genre' : tab === 'Ads' ? 'ad' : 'user'}</h2>
    <fieldset className="form-grid" disabled={saving}>
      {tab === 'Movies' && <>
        <label className="span-all">Title<input name="title" defaultValue={movie?.title} maxLength={200} required /></label>
        <label className="span-all">Synopsis<textarea rows={4} name="synopsis" defaultValue={movie?.synopsis} maxLength={12000} required /></label>
        <label>Release year<input name="release_year" type="number" min={1888} max={2200} defaultValue={movie?.release_year ?? new Date().getFullYear()} required /></label>
        <label>Rating<input name="rating" type="number" min={0} max={10} step={0.1} defaultValue={movie?.rating ?? 0} required /></label>
        <label>Genre<select name="genre_id" defaultValue={movie?.genre_id ?? ''}><option value="">Uncategorized</option>{genres.map(genre => <option key={genre.id} value={genre.id}>{genre.name}</option>)}</select></label>
        {uploadField('poster', 'Poster')}{uploadField('backdrop', 'Banner')}{uploadField('thumbnail', 'Thumbnail')}
        {!movie && <p className="muted span-all">Save the movie as a draft first, then use Sources to add Dailymotion, Rumble or PeerTube videos and publish.</p>}
        <div className="stack">{flag('featured', 'Featured', movie?.featured)}{flag('trending', 'Trending', movie?.trending)}{flag('published', 'Published', movie?.published)}</div>
      </>}
      {tab === 'Genres' && <label>Genre name<input name="name" maxLength={80} defaultValue={(row as Genre | undefined)?.name} required /></label>}
      {tab === 'Ads' && <>
        <label>Title<input name="title" maxLength={150} defaultValue={ad?.title} required /></label>
        <label>Slot ID<input name="slot_id" maxLength={100} defaultValue={ad?.slot_id} required /></label>
        <label>Placement<select name="placement" defaultValue={ad?.placement || 'header'}><option value="header">Header</option><option value="sidebar">Sidebar</option><option value="inline">Inline</option></select></label>
        <label>Click destination<input name="target_url" type="url" defaultValue={ad?.target_url || ''} /></label>
        <label>Ad script URL<input name="script_url" type="url" defaultValue={ad?.script_url || ''} /></label>
        {uploadField('banner', 'Banner')}{flag('enabled', 'Active', ad?.enabled)}
      </>}
      {tab === 'Users' && <>
        <label>Email<input name="email" type="email" defaultValue={user?.email} required /></label>
        <label>Role<select name="role" defaultValue={user?.role || 'EDITOR'}><option value="EDITOR">Editor</option><option value="ADMIN">Admin</option></select></label>
        <label>{user ? 'New password (optional)' : 'Password'}<input type="password" name="password" autoComplete="new-password" minLength={12} required={!user} /></label>
        {flag('enabled', 'Enabled', user?.enabled ?? true)}
      </>}
    </fieldset>
    {error && <p className="notice danger" role="alert">{error}</p>}
    <div className="actions"><button className="btn primary" disabled={busy}>{saving ? 'Saving…' : 'Save'}</button><button className="btn" type="button" disabled={busy} onClick={close}>Cancel</button></div>
  </form>;
}

export default function Admin() {
  const router = useRouter();
  const [session, setSession] = useState<{ id: string; role: User['role'] }>();
  const [tab, setTab] = useState<Tab>('Movies');
  const [rows, setRows] = useState<Row[]>([]);
  const [genres, setGenres] = useState<Genre[]>([]);
  const [editing, setEditing] = useState<Row | 'new'>();
  const [sourcing, setSourcing] = useState<Movie>();
  const [disk, setDisk] = useState<Disk>();
  const [cleanup, setCleanup] = useState(0);
  const [storageError, setStorageError] = useState('');
  const [adsEnabled, setAdsEnabled] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!sessionStorage.getItem(tokenKey)) { router.replace('/admin/login'); return; }
    request<{ id: string; role: User['role'] }>('/api/admin/session').then(setSession).catch(problem => setError(problem.message));
  }, [router]);

  const refreshStorage = useCallback(async () => {
    try {
      const result = await request<{ metrics: Disk; pendingCleanup: number }>('/api/admin/storage');
      setDisk(result.metrics); setCleanup(result.pendingCleanup); setStorageError('');
    } catch (problem) { setStorageError((problem as Error).message); }
  }, []);

  const refresh = useCallback(async (signal?: AbortSignal) => {
    const [records, available, settings] = await Promise.all([
      tab === 'Providers' ? Promise.resolve([] as Row[]) : request<Row[]>(tab === 'Genres' ? '/api/genres' : endpoints[tab], { signal }),
      request<Genre[]>('/api/genres', { signal }),
      tab === 'Ads' ? request<{ enabled: boolean }>('/api/admin/ads/settings', { signal }) : Promise.resolve(null),
    ]);
    if (signal?.aborted) return;
    setRows(records); setGenres(available);
    if (settings) setAdsEnabled(settings.enabled);
  }, [tab]);

  useEffect(() => {
    if (!session) return;
    const controller = new AbortController();
    setBusy(true);
    refresh(controller.signal).catch(problem => {
      if (!controller.signal.aborted) setError(problem.message);
    }).finally(() => { if (!controller.signal.aborted) setBusy(false); });
    return () => controller.abort();
  }, [session, refresh]);
  useEffect(() => { if (session) void refreshStorage(); }, [session, refreshStorage]);

  async function remove(row: Row) {
    if (!window.confirm('Delete this record?')) return;
    setBusy(true); setError('');
    try { await request(endpoints[tab] + '/' + row.id, { method: 'DELETE' }); await refresh(); void refreshStorage(); }
    catch (problem) { setError((problem as Error).message); }
    finally { setBusy(false); }
  }

  async function toggleAds() {
    setBusy(true); setError('');
    try {
      const settings = await request<{ enabled: boolean }>('/api/admin/ads/settings', {
        method: 'PUT', body: JSON.stringify({ enabled: !adsEnabled }),
      });
      setAdsEnabled(settings.enabled);
    } catch (problem) { setError((problem as Error).message); }
    finally { setBusy(false); }
  }

  if (!session) return <p role={error ? 'alert' : 'status'}>{error || 'Checking your session…'}</p>;
  return <>
    <div className="admin-intro"><h1>Admin dashboard</h1><button className="btn" onClick={() => {
      sessionStorage.removeItem(tokenKey); router.replace('/admin/login');
    }}>Sign out</button></div>
    <section className="panel">
      <div className="section-title"><h2>Image storage</h2><button className="btn" onClick={refreshStorage}>Refresh</button></div>
      {storageError ? <p role="alert">{storageError}</p> : disk ? <div className="actions">
        <span>Images {disk.totalImages} · {size(Object.values(disk.images).reduce((sum, item) => sum + item.bytes, 0))} (Base64)</span><span>Available {size(disk.availableBytes)}</span><span>Pending cleanup {cleanup}</span>
      </div> : <p>Loading disk usage…</p>}
    </section>
    <nav className="actions admin-tabs" aria-label="Admin sections">{tabs.filter(value => value !== 'Users' || session.role === 'ADMIN').map(value =>
      <button key={value} aria-pressed={tab === value} disabled={!!editing || busy} className={'btn ' + (tab === value ? 'primary' : '')} onClick={() => {
        if (tab !== value) { setRows([]); setError(''); setTab(value); }
      }}>{value}</button>)}</nav>
    {error && <p className="notice danger" role="alert">{error}</p>}
    {tab === 'Providers' ? <ProvidersPanel admin={session.role === 'ADMIN'} /> : sourcing ? <SourceManager movie={sourcing} canEdit close={() => { setSourcing(undefined); void refresh(); }} /> : editing ? <Editor key={tab + (editing === 'new' ? 'new' : editing.id)} tab={tab} row={editing === 'new' ? undefined : editing} genres={genres}
      close={() => setEditing(undefined)} saved={async () => {
        setEditing(undefined);
        try { await refresh(); } catch (problem) { setError((problem as Error).message); }
        void refreshStorage();
      }} /> : <section className="panel">
        <div className="section-title"><h2>{tab}</h2><div className="actions">
          {tab === 'Ads' && <button className="btn" disabled={busy} onClick={toggleAds}>{adsEnabled ? 'Disable public ads' : 'Enable public ads'}</button>}
          <button className="btn primary" disabled={busy} onClick={() => setEditing('new')}>Add {tab === 'Movies' ? 'movie' : tab === 'Genres' ? 'genre' : tab === 'Ads' ? 'ad' : 'user'}</button>
        </div></div>
        <div className="admin-table"><table><thead><tr><th scope="col">Name</th><th scope="col">Status</th><th scope="col">Actions</th></tr></thead>
          <tbody>{rows.map(row => <tr key={row.id}><td>{'email' in row ? row.email : 'name' in row ? row.name : row.title}</td>
            <td>{'published' in row ? (row.published ? 'Published' : 'Draft') + ' · ' + row.source_count + ' source' + (row.source_count === 1 ? '' : 's') + (row.needs_video_migration && !row.source_count ? ' · needs new video source' : '') : 'impressions' in row
              ? row.placement + ' · ' + (row.enabled ? 'Active' : 'Disabled') + ' · ' + row.impressions + ' impressions · ' + row.clicks + ' clicks'
              : 'role' in row ? row.role + ' · ' + (row.enabled ? 'Enabled' : 'Disabled') : '—'}</td>
            <td><div className="actions">{tab === 'Movies' && 'source_count' in row && <button className="btn" disabled={busy} onClick={() => setSourcing(row)}>Sources</button>}<button className="btn" disabled={busy} onClick={() => setEditing(row)}>Edit</button>
              <button className="btn danger" disabled={busy || (tab === 'Users' && String(row.id) === session.id)} onClick={() => remove(row)}>Delete</button></div></td>
          </tr>)}</tbody></table></div>
        {!rows.length && <p className="empty">{busy ? 'Loading…' : 'No records yet.'}</p>}
      </section>}
  </>;
}
