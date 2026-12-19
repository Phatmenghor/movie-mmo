import Link from 'next/link';
import { Play } from 'lucide-react';
import { publishedMovie } from '@/movie-page';
import { AdSlot } from '@/components/ad-slot';
import { get, type Ad } from '@/catalog';

export default async function Detail({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const [movie, ads] = await Promise.all([publishedMovie(id), get<Ad[]>('/ads')]);
  return <>
    <AdSlot ad={ads.find(ad => ad.placement === 'header')} />
    <div className="detail">
      {movie.poster && <img className="detail-poster" src={movie.poster} alt={movie.title + ' poster'} />}
      <div><Link className="back" href="/movies">← Browse movies</Link><h1>{movie.title}</h1>
        <p className="muted">{movie.release_year} · {movie.genre || 'Movie'} · {movie.rating.toFixed(1)} / 10</p>
        <p>{movie.synopsis}</p><Link className="btn primary" href={'/watch/' + movie.id}><Play size={17} /> Watch now</Link>
      </div>
    </div>
    <AdSlot ad={ads.find(ad => ad.placement === 'inline')} />
  </>;
}
