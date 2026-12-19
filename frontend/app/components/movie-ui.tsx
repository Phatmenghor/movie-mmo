'use client';
import Link from 'next/link';
import { ChevronLeft, ChevronRight, Clapperboard, Play, Star } from 'lucide-react';
import { useState } from 'react';
import type { Movie } from '@/catalog';

export function MovieGrid({ movies }: { movies: Movie[] }) {
  if (!movies.length) return <p className="empty">No movies found.</p>;
  return <div className="movie-grid">{movies.map(movie => <Link key={movie.id} className="movie-card" href={'/movies/' + movie.id}>
    <div className="poster">{movie.poster ? <img loading="lazy" src={movie.poster} alt="" /> : <Clapperboard size={32} />}
      <span className="rating"><Star size={13} /> {movie.rating.toFixed(1)}</span>
    </div>
    <div className="movie-card-info"><strong>{movie.title}</strong><span>{movie.release_year}{movie.genre ? ' · ' + movie.genre : ''}</span></div>
  </Link>)}</div>;
}

export function Hero({ movies }: { movies: Movie[] }) {
  const [index, setIndex] = useState(0);
  const movie = movies[index];
  if (!movie) return <section className="hero"><div className="hero-content"><h1>Find your next movie</h1><Link className="btn primary" href="/movies">Browse movies</Link></div></section>;
  const backdrop = movie.backdrop || movie.poster;
  return <section className={'hero ' + (backdrop ? 'has-art' : '')} aria-label="Featured movies">
    {backdrop && <img className="hero-art" src={backdrop} alt="" />}
    <div className="hero-content">
      <div className="movie-meta"><span>{movie.release_year}</span>{movie.genre && <span>{movie.genre}</span>}<span><Star size={15} /> {movie.rating.toFixed(1)}</span></div>
      <h1>{movie.title}</h1><p>{movie.synopsis}</p>
      <div className="actions"><Link href={'/watch/' + movie.id} className="btn primary"><Play size={17} /> Watch now</Link><Link href={'/movies/' + movie.id} className="btn">Details</Link></div>
    </div>
    {movies.length > 1 && <div className="carousel-controls">
      <button className="icon-button" aria-label="Previous featured movie" onClick={() => setIndex((index + movies.length - 1) % movies.length)}><ChevronLeft size={19} /></button>
      <span aria-live="polite">{index + 1} / {movies.length}</span>
      <button className="icon-button" aria-label="Next featured movie" onClick={() => setIndex((index + 1) % movies.length)}><ChevronRight size={19} /></button>
    </div>}
  </section>;
}
