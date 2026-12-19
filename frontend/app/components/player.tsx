'use client';
import { useCallback, useEffect, useRef, useState } from 'react';
import type { PlaybackConfig, PlaybackSource } from '@/catalog';

type Status = 'loading' | 'ready' | 'unavailable';
type Props = { movieId: number; title: string; sources: PlaybackSource[]; config: PlaybackConfig; migration?: boolean };

const ALLOW = 'autoplay; fullscreen; picture-in-picture; encrypted-media';
const SANDBOX = 'allow-scripts allow-same-origin allow-presentation allow-popups allow-popups-to-escape-sandbox allow-forms';

function frameSource(source: PlaybackSource) {
  // Only provider URLs built by the backend from validated identifiers are ever used.
  if (source.provider === 'PEERTUBE') return source.embed_url + '?api=1';
  return source.embed_url;
}

function report(movieId: number, type: string, sourceId?: number, code?: string) {
  void fetch('/api/playback/events', {
    method: 'POST', keepalive: true, headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ movie_id: movieId, source_id: sourceId ?? null, event_type: type, error_code: code ?? null }),
  }).catch(() => {});
}

/** Only resume across sources that are known to be the same cut (durations within 2 s). */
function sameVersion(a?: PlaybackSource, b?: PlaybackSource) {
  return !!a && !!b && a.duration_seconds != null && b.duration_seconds != null && Math.abs(a.duration_seconds - b.duration_seconds) <= 2;
}

export function Player({ movieId, title, sources, config, migration }: Props) {
  const [activeId, setActiveId] = useState<number | undefined>(sources[0]?.id);
  const [attempt, setAttempt] = useState(0);
  const [status, setStatus] = useState<Status>(sources.length ? 'loading' : 'unavailable');
  const [notice, setNotice] = useState('');
  const failed = useRef(new Set<number>());
  const position = useRef(0);
  const resumeAt = useRef(0);
  const frame = useRef<HTMLIFrameElement>(null);
  const retryTimer = useRef<ReturnType<typeof setTimeout>>(undefined);
  const current = sources.find(source => source.id === activeId);
  const failRef = useRef<(code: string) => void>(() => {});

  const handoff = useCallback((next: PlaybackSource) => {
    resumeAt.current = sameVersion(current, next) ? position.current : 0;
    clearTimeout(retryTimer.current);
    setActiveId(next.id);
    setAttempt(0);
    setStatus('loading');
  }, [current]);

  failRef.current = (code: string) => {
    if (!current) return;
    report(movieId, 'error', current.id, code);
    if (attempt < config.maxRetries) {
      setNotice('Retrying ' + current.display_name + '…');
      retryTimer.current = setTimeout(() => { setAttempt(value => value + 1); setStatus('loading'); }, 1000 * 2 ** attempt);
      return;
    }
    failed.current.add(current.id);
    const next = sources.find(source => !failed.current.has(source.id));
    if (next) {
      report(movieId, 'failover', next.id, code);
      setNotice(current.display_name + ' could not be played. Switched to ' + next.display_name + '.');
      handoff(next);
    } else {
      setNotice('');
      setStatus('unavailable');
      report(movieId, 'unavailable', current.id, code);
    }
  };

  useEffect(() => {
    const iframe = frame.current;
    if (!current || !iframe) return;
    let cancelled = false;
    let done = false;
    let player: { destroy(): void } | undefined;
    const gates = { preflight: false, load: false, api: current.provider !== 'PEERTUBE' };
    const abort = new AbortController();
    const cleanup: Array<() => void> = [];
    const fail = (code: string) => { if (!cancelled && !done) { cancelled = true; failRef.current(code); } };
    const timer = setTimeout(() => fail('init_timeout'), config.readinessTimeoutMs);
    let seek: ((seconds: number) => void) | undefined;
    const check = () => {
      if (done || cancelled || !gates.preflight || !gates.load || !gates.api) return;
      done = true;
      clearTimeout(timer);
      setStatus('ready');
      setNotice(value => value.startsWith('Retrying') ? '' : value);
      report(movieId, 'ready', current.id);
      if (resumeAt.current > 5) seek?.(resumeAt.current);
    };
    // Reachability check (no-cors: only network failure rejects). Iframe load alone cannot prove the provider answered.
    fetch(current.embed_url, { mode: 'no-cors', cache: 'no-store', credentials: 'omit', referrerPolicy: 'no-referrer', signal: abort.signal })
      .then(() => { gates.preflight = true; check(); }, () => fail('network_error'));
    const onLoad = () => { gates.load = true; check(); };
    iframe.addEventListener('load', onLoad);
    cleanup.push(() => iframe.removeEventListener('load', onLoad));

    if (current.provider === 'PEERTUBE') {
      import('@peertube/embed-api').then(async ({ PeerTubePlayer }) => {
        if (cancelled) return;
        const peertube = new PeerTubePlayer(iframe);
        player = peertube;
        seek = seconds => { void peertube.seek(seconds).catch(() => {}); };
        await peertube.ready;
        if (cancelled) return;
        let playing = false;
        peertube.addEventListener('playbackStatusUpdate', (state: { position: number; playbackState: string }) => {
          position.current = state.position;
          if (state.playbackState === 'playing' && !playing) { playing = true; report(movieId, 'playing', current.id); }
        });
        gates.api = true;
        check();
      }).catch(() => fail('player_error'));
    } else if (current.provider === 'DAILYMOTION') {
      // Best-effort: Dailymotion's legacy iframe postMessage events (not verified against current official docs).
      const origin = 'https://www.dailymotion.com';
      const onMessage = (event: MessageEvent) => {
        if (event.origin !== origin || event.source !== iframe.contentWindow || typeof event.data !== 'string') return;
        const params = new URLSearchParams(event.data);
        const name = params.get('event');
        if (name === 'timeupdate') position.current = Number(params.get('time')) || position.current;
        if (name === 'error') fail('player_error');
        if (name === 'playing') report(movieId, 'playing', current.id);
      };
      window.addEventListener('message', onMessage);
      cleanup.push(() => window.removeEventListener('message', onMessage));
      seek = seconds => iframe.contentWindow?.postMessage('seek=' + seconds, origin);
    }
    return () => {
      cancelled = true;
      clearTimeout(timer);
      abort.abort();
      cleanup.forEach(run => run());
      try { player?.destroy(); } catch { /* player already gone */ }
    };
  }, [current?.id, attempt]);

  useEffect(() => () => clearTimeout(retryTimer.current), []);

  function choose(source: PlaybackSource) {
    failed.current.delete(source.id);
    setNotice('');
    handoff(source);
  }

  function retryAll() {
    failed.current.clear();
    position.current = 0;
    resumeAt.current = 0;
    setNotice('');
    setStatus('loading');
    setAttempt(0);
    setActiveId(sources[0]?.id);
    setReload(value => value + 1);
  }
  const [reload, setReload] = useState(0);

  return <>
    <div className="player-box">
      {status === 'unavailable' || !current
        ? <div className="player player-state" role="alert">
          <p>{migration ? 'This movie’s video is being moved to a new provider.' : 'This movie is temporarily unavailable.'}</p>
          {sources.length > 0 && <button type="button" className="btn primary" onClick={retryAll}>Try again</button>}
        </div>
        : <div className="player-wrap">
          <iframe key={current.id + '-' + attempt + '-' + reload} ref={frame} className="player" title={title + ' on ' + current.display_name}
            src={frameSource(current)} allow={ALLOW} sandbox={SANDBOX} allowFullScreen referrerPolicy="strict-origin-when-cross-origin" />
          {status === 'loading' && <div className="player-loading" role="status">{`Loading ${current.display_name}…`}</div>}
        </div>}
    </div>
    {sources.length > 0 && <div className="actions servers" aria-label="Playback source">
      {sources.map((source, index) => <button key={source.id} type="button" aria-pressed={status !== 'unavailable' && source.id === activeId}
        className={'btn ' + (status !== 'unavailable' && source.id === activeId ? 'primary' : '')} onClick={() => choose(source)}>
        {`Server ${index + 1} · ${source.display_name}`}</button>)}
    </div>}
    {notice && <p role="status" className="muted">{notice}</p>}
  </>;
}
