import Link from 'next/link';
import { publishedMovie } from '@/movie-page';
import { Player } from '@/components/player';
import { AdSlot } from '@/components/ad-slot';
import { get, type Ad, type PlaybackConfig, type PlaybackSource } from '@/catalog';

export default async function WatchPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const movie = await publishedMovie(id);
  const [ads, playback] = await Promise.all([
    get<Ad[]>('/ads'), get<{ config: PlaybackConfig; sources: PlaybackSource[] }>('/movies/' + movie.id + '/sources'),
  ]);
  const sidebar = ads.find(ad => ad.placement === 'sidebar');
  return <>
    <AdSlot ad={ads.find(ad => ad.placement === 'header')} />
    <Link className="back" href={'/movies/' + movie.id}>← Movie details</Link>
    <h1>{movie.title}</h1>
    <div className={sidebar ? 'with-sidebar' : ''}><div>
      <Player movieId={movie.id} title={movie.title} sources={playback.sources} config={playback.config} migration={movie.needs_video_migration} />
      <p>{movie.synopsis}</p></div><AdSlot ad={sidebar} /></div>
    <AdSlot ad={ads.find(ad => ad.placement === 'inline')} />
  </>;
}
