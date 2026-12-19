'use client';
import { useEffect, useRef } from 'react';
import type { Ad } from '@/catalog';

function track(ad: Ad, event: 'impression' | 'click') {
  void fetch('/api/ads/' + ad.id + '/' + event, { method: 'POST', keepalive: true }).catch(() => {});
}

export function AdSlot({ ad }: { ad?: Ad }) {
  const anchor = useRef<HTMLElement>(null);
  const seen = useRef<number | null>(null);
  useEffect(() => {
    if (!ad || !anchor.current) return;
    const observer = new IntersectionObserver(([entry]) => {
      if (entry?.isIntersecting && seen.current !== ad.id) {
        seen.current = ad.id;
        track(ad, 'impression');
      }
    }, { threshold: 0.5 });
    observer.observe(anchor.current);
    return () => observer.disconnect();
  }, [ad]);
  if (!ad) return null;
  const creative = ad.banner ? <img src={ad.banner} alt={ad.title} /> : <span>Advertisement · {ad.slot_id}</span>;
  const script = ad.script_url?.replaceAll('&', '&amp;').replaceAll('"', '&quot;').replaceAll('<', '&lt;');
  return <aside ref={anchor} className={'ad-slot ad-' + ad.placement} aria-label="Sponsored placement" data-ad-placement={ad.placement} data-ad-slot={ad.slot_id}>
    {script && <iframe title={ad.title} sandbox="allow-scripts" referrerPolicy="no-referrer" loading="lazy" srcDoc={'<!doctype html><meta charset="utf-8"><script src="' + script + '"></script>'} />}
    {ad.target_url
      ? <a href={ad.target_url} target="_blank" rel="noopener noreferrer sponsored" onClick={() => track(ad, 'click')}>{creative}</a>
      : !script || ad.banner ? creative : null}
  </aside>;
}
