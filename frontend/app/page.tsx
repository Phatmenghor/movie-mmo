import Link from 'next/link';
import { ArrowRight } from 'lucide-react';
import { get, type Movie, type Ad, type Genre } from './catalog';
import { AdSlot } from './components/ad-slot';
import { Hero, MovieGrid } from './components/movie-ui';

export const dynamic = 'force-dynamic';
export default async function Page() {
  const [home, genres, ads] = await Promise.all([
    get<Record<'featured' | 'trending' | 'latest' | 'top', Movie[]>>('/movies/home'),
    get<Genre[]>('/genres'), get<Ad[]>('/ads'),
  ]);
  const sections = [
    ['Trending', home.trending, 'trending'], ['Latest movies', home.latest, 'latest'], ['Top rated', home.top, 'rating'],
  ] as const;
  return <>
    <AdSlot ad={ads.find(ad => ad.placement === 'header')} />
    <Hero movies={home.featured} />
    <nav aria-label="Genres" className="pills"><Link href="/movies" className="pill selected">All movies</Link>{genres.map(genre => <Link key={genre.id} href={'/movies?genre=' + genre.id} className="pill">{genre.name}</Link>)}</nav>
    {sections.map(([title, movies, sort], index) => <section className="catalog-section" key={title}>
      <div className="section-title"><h2>{title}</h2><Link href={'/movies?sort=' + sort}>View all <ArrowRight size={15} /></Link></div>
      <MovieGrid movies={movies} />
      {index === 0 && <AdSlot ad={ads.find(ad => ad.placement === 'inline')} />}
    </section>)}
  </>;
}
