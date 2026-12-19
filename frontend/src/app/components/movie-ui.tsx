'use client';
import Link from 'next/link';
import { ChevronLeft, ChevronRight, Clapperboard, Play, Star } from 'lucide-react';
import { useState } from 'react';
import { useI18n } from "@/context/i18n-provider";
import { movieText } from "@/lib/localized-catalog";
import type { Movie } from '@/catalog';

export function MovieGrid({ movies }: { movies: Movie[] }) {
  const { t, locale, formatNumber } = useI18n();
  if (!movies.length) return <p className="empty">{t("movies.empty")}</p>;
  return <div className="movie-grid">{movies.map(movie => { const text = movieText(movie, locale); return <Link key={movie.id} className="movie-card" href={'/movies/' + movie.id}>
    <div className="poster">{movie.poster ? <img loading="lazy" src={movie.poster} alt="" /> : <Clapperboard size={32} />}
      <span className="rating"><Star size={13} /> {formatNumber(movie.rating, { minimumFractionDigits: 1, maximumFractionDigits: 1 })}</span>
    </div>
    <div className="movie-card-info"><strong>{text.title}</strong><span>{formatNumber(movie.release_year, { useGrouping: false })}{text.genre ? ' · ' + text.genre : ''}</span></div>
  </Link>; })}</div>;
}

export function Hero({ movies }: { movies: Movie[] }) {
  const { t, locale, formatNumber } = useI18n();
  const [index, setIndex] = useState(0);
  const movie = movies[index];
  if (!movie) return <section className="hero"><div className="hero-content"><h1>{t("home.discover")}</h1><Link className="btn primary" href="/movies">{t("home.browse")}</Link></div></section>;
  const text = movieText(movie, locale);
  const backdrop = movie.backdrop || movie.poster;
  return <section className={'hero ' + (backdrop ? 'has-art' : '')} aria-label={t("movies.featured")}>
    {backdrop && <img className="hero-art" src={backdrop} alt="" />}
    <div className="hero-content">
      <div className="movie-meta"><span>{formatNumber(movie.release_year, { useGrouping: false })}</span>{text.genre && <span>{text.genre}</span>}<span><Star size={15} /> {formatNumber(movie.rating, { minimumFractionDigits: 1, maximumFractionDigits: 1 })}</span></div>
      <h1>{text.title}</h1><p>{text.summary}</p>
      <div className="actions"><Link href={'/watch/' + movie.id} className="btn primary"><Play size={17} /> {t("watch.now")}</Link><Link href={'/movies/' + movie.id} className="btn">{t("common.details")}</Link></div>
    </div>
    {movies.length > 1 && <div className="carousel-controls">
      <button className="icon-button" aria-label={t("home.previousFeatured")} onClick={() => setIndex((index + movies.length - 1) % movies.length)}><ChevronLeft size={19} /></button>
      <span aria-live="polite">{index + 1} / {movies.length}</span>
      <button className="icon-button" aria-label={t("home.nextFeatured")} onClick={() => setIndex((index + 1) % movies.length)}><ChevronRight size={19} /></button>
    </div>}
  </section>;
}
