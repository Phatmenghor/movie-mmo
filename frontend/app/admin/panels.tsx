'use client';
import { useCallback, useEffect, useState } from 'react';
import type { Movie, ProviderCode } from '@/catalog';
import { request } from './client';

export type Provider = {
  id: number; provider_code: ProviderCode; display_name: string; enabled: boolean; priority: number;
  manual_upload_enabled: boolean; auto_upload_available: boolean; connection_status: 'UNTESTED' | 'OK' | 'FAILED';
  last_verified_at: string | null; health_status: 'UNKNOWN' | 'UP' | 'DEGRADED' | 'DOWN'; failure_count: number;
  last_error_code: string | null; last_checked_at: string | null; account_configured: boolean; allowed_origins?: string[];
  capabilities: Record<string, boolean | string>;
};
type Source = {
  id: number; provider: ProviderCode; provider_id: number; display_name: string; source_url: string; embed_url: string;
  priority: number; enabled: boolean; status: 'UNVERIFIED' | 'ACTIVE' | 'BROKEN'; duration_seconds: number | null; last_checked_at: string | null;
};
type Validation = { valid: boolean; embed_url: string; verified?: boolean | null; message?: string; duration_seconds?: number; title?: string };

const when = (value: string | null) => value ? new Date(value).toLocaleString() : 'never';
const PREVIEW_SANDBOX = 'allow-scripts allow-same-origin allow-presentation allow-popups allow-forms';

export function ProvidersPanel({ admin }: { admin: boolean }) {
  const [providers, setProviders] = useState<Provider[]>([]);
  const [origins, setOrigins] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const load = useCallback(async () => {
    const list = await request<Provider[]>('/api/admin/providers');
    setProviders(list);
    setOrigins((list.find(item => item.provider_code === 'PEERTUBE')?.allowed_origins || []).join('\n'));
  }, []);
  useEffect(() => { load().catch(problem => setError(problem.message)); }, [load]);

  async function run(action: () => Promise<string | void>) {
    setBusy(true); setError(''); setMessage('');
    try { const text = await action(); await load(); if (text) setMessage(text); }
    catch (problem) { setError((problem as Error).message); }
    finally { setBusy(false); }
  }
  const save = (provider: Provider, patch: Partial<Provider> & { allowed_origins?: string[] }) => run(async () => {
    await request('/api/admin/providers/' + provider.id, { method: 'PUT', body: JSON.stringify(patch) });
    return provider.display_name + ' saved';
  });
  const test = (provider: Provider) => run(async () => {
    const result = await request<{ ok: boolean; code: string }>('/api/admin/providers/' + provider.id + '/test', { method: 'POST' });
    return provider.display_name + (result.ok ? ' is reachable' : ' check failed (' + result.code + ')');
  });

  return <section className="panel" aria-label="Video providers">
    <div className="section-title"><h2>Video providers</h2></div>
    <p className="muted">Movies can only use these three external providers. Higher priority (lower number) plays first; playback fails over automatically.</p>
    {error && <p className="notice danger" role="alert">{error}</p>}
    {message && <p className="notice" role="status">{message}</p>}
    {!admin && <p className="muted">Only admins can change provider settings.</p>}
    {providers.map(provider => <div key={provider.id} className="source-row" data-provider={provider.provider_code}>
      <div className="actions">
        <strong>{provider.display_name}</strong>
        <span className={'badge ' + provider.health_status.toLowerCase()}>Health: {provider.health_status}</span>
        <span className="badge">Connection: {provider.connection_status}</span>
        <span className="badge">{provider.account_configured ? 'API account configured' : 'No API account'}</span>
      </div>
      <p className="muted">Last health check {when(provider.last_checked_at)}{provider.last_error_code ? ' · ' + provider.last_error_code : ''} · Verified {when(provider.last_verified_at)}</p>
      <p className="muted">Manual upload: {provider.manual_upload_enabled ? 'available' : 'off'} · Automatic API upload: {provider.auto_upload_available ? 'available' : 'not available'} · Player events: {String(provider.capabilities.player_events)} · Resume/seek: {provider.capabilities.seek_resume ? 'yes' : 'no'}</p>
      <div className="actions">
        <label className="check"><input type="checkbox" checked={provider.enabled} disabled={!admin || busy} aria-label={'Enable ' + provider.display_name}
          onChange={event => save(provider, { enabled: event.target.checked })} />Enabled</label>
        <label>Priority <input type="number" min={1} max={1000} defaultValue={provider.priority} disabled={!admin || busy} aria-label={provider.display_name + ' priority'}
          onBlur={event => { const value = Number(event.target.value); if (value !== provider.priority) void save(provider, { priority: value }); }} /></label>
        <button className="btn" disabled={busy} onClick={() => test(provider)}>Test connection</button>
      </div>
      {provider.provider_code === 'PEERTUBE' && <div className="stack">
        <label>Approved PeerTube instances (one https origin per line)
          <textarea rows={3} value={origins} disabled={!admin || busy} onChange={event => setOrigins(event.target.value)} aria-label="Approved PeerTube origins" /></label>
        <div className="actions"><button className="btn" disabled={!admin || busy}
          onClick={() => save(provider, { allowed_origins: origins.split('\n').map(line => line.trim()).filter(Boolean) })}>Save instances</button></div>
      </div>}
    </div>)}
  </section>;
}

export function SourceManager({ movie, canEdit, close }: { movie: Movie; canEdit: boolean; close: () => void }) {
  const [sources, setSources] = useState<Source[]>([]);
  const [providers, setProviders] = useState<Provider[]>([]);
  const [provider, setProvider] = useState<ProviderCode>('DAILYMOTION');
  const [url, setUrl] = useState('');
  const [name, setName] = useState('');
  const [priority, setPriority] = useState('');
  const [check, setCheck] = useState<Validation>();
  const [preview, setPreview] = useState<string>();
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const load = useCallback(async () => {
    const [list, available] = await Promise.all([
      request<Source[]>('/api/admin/movies/' + movie.id + '/sources'), request<Provider[]>('/api/admin/providers'),
    ]);
    setSources(list); setProviders(available);
  }, [movie.id]);
  useEffect(() => { load().catch(problem => setError(problem.message)); }, [load]);

  async function run(action: () => Promise<string | void>) {
    setBusy(true); setError(''); setMessage('');
    try { const text = await action(); await load(); if (text) setMessage(text); }
    catch (problem) { setError((problem as Error).message); }
    finally { setBusy(false); }
  }
  const base = '/api/admin/movies/' + movie.id + '/sources';
  const validate = () => run(async () => {
    const result = await request<Validation>('/api/admin/sources/validate', { method: 'POST', body: JSON.stringify({ provider, url, check: true }) });
    setCheck(result); setPreview(result.embed_url);
  });
  const add = () => run(async () => {
    await request(base, { method: 'POST', body: JSON.stringify({ provider, url, display_name: name || undefined, priority: priority ? Number(priority) : undefined }) });
    setUrl(''); setName(''); setPriority(''); setCheck(undefined); setPreview(undefined);
    return 'Source added';
  });
  const patch = (source: Source, body: Partial<Source>) => run(async () => {
    await request(base + '/' + source.id, { method: 'PUT', body: JSON.stringify(body) });
  });
  const verify = (source: Source) => run(async () => {
    const result = await request<{ message?: string }>(base + '/' + source.id + '/verify', { method: 'POST' });
    return result.message || 'Checked';
  });
  const remove = (source: Source) => {
    if (!window.confirm('Remove this video source?')) return;
    return run(async () => { await request(base + '/' + source.id, { method: 'DELETE' }); return 'Source removed'; });
  };

  return <section className="panel" aria-label="Video sources">
    <div className="section-title"><h2>Video sources · {movie.title}</h2><button className="btn" onClick={close}>Back to movies</button></div>
    <p className="muted">Upload the video on Dailymotion, Rumble or PeerTube, then paste its URL (Rumble: the embed URL). Only provider IDs are stored; embed HTML is never accepted.</p>
    {error && <p className="notice danger" role="alert">{error}</p>}
    {message && <p className="notice" role="status">{message}</p>}
    {sources.length === 0 && <p className="empty">No video sources yet. {movie.published ? '' : 'Add one before publishing.'}</p>}
    {sources.map(source => <div key={source.id} className="source-row" data-source={source.id}>
      <div className="actions"><strong>{source.display_name}</strong><span className="badge">{source.provider}</span>
        <span className="badge">{source.status}</span><span className="badge">{source.enabled ? 'Enabled' : 'Disabled'}</span></div>
      <p className="muted">{source.source_url}{source.duration_seconds != null ? ' · ' + source.duration_seconds + ' s' : ''} · checked {when(source.last_checked_at)}</p>
      <div className="actions">
        <label>Priority <input type="number" min={1} max={1000} defaultValue={source.priority} disabled={!canEdit || busy} aria-label={'Priority for ' + source.display_name}
          onBlur={event => { const value = Number(event.target.value); if (value !== source.priority) void patch(source, { priority: value }); }} /></label>
        <button className="btn" disabled={!canEdit || busy} onClick={() => patch(source, { enabled: !source.enabled })}>{source.enabled ? 'Disable' : 'Enable'}</button>
        <button className="btn" disabled={busy} onClick={() => verify(source)}>Verify</button>
        <button className="btn" onClick={() => setPreview(preview === source.embed_url ? undefined : source.embed_url)}>{preview === source.embed_url ? 'Hide preview' : 'Preview'}</button>
        <button className="btn danger" disabled={!canEdit || busy} onClick={() => remove(source)}>Remove</button>
      </div>
    </div>)}
    {preview && <iframe className="preview-frame" title="Source preview" src={preview + (preview.includes('/videos/embed/') ? '?api=0' : '')}
      sandbox={PREVIEW_SANDBOX} allow="fullscreen; picture-in-picture; encrypted-media" allowFullScreen referrerPolicy="strict-origin-when-cross-origin" />}
    {canEdit && <form className="form-grid" onSubmit={event => { event.preventDefault(); void add(); }}>
      <h3 className="span-all">Add video source</h3>
      <label>Provider<select value={provider} onChange={event => { setProvider(event.target.value as ProviderCode); setCheck(undefined); }} aria-label="Provider">
        {providers.map(item => <option key={item.id} value={item.provider_code}>{item.display_name}{item.enabled ? '' : ' (disabled)'}</option>)}</select></label>
      <label>Video URL or ID<input value={url} onChange={event => { setUrl(event.target.value); setCheck(undefined); }} aria-label="Video URL" required /></label>
      <label>Display name (optional)<input value={name} maxLength={80} onChange={event => setName(event.target.value)} aria-label="Display name" /></label>
      <label>Priority (optional)<input type="number" min={1} max={1000} value={priority} onChange={event => setPriority(event.target.value)} aria-label="New source priority" /></label>
      {check && <p className="span-all notice" role="status">Recognized {provider} video {check.title ? '“' + check.title + '” ' : ''}· {check.message || 'format valid'}</p>}
      <div className="actions span-all"><button type="button" className="btn" disabled={busy || !url} onClick={validate}>Validate &amp; preview</button>
        <button className="btn primary" disabled={busy || !url}>Add source</button></div>
    </form>}
  </section>;
}
