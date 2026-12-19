import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import { genreText } from "@/lib/localized-catalog";
import Link from 'next/link';
import { ArrowRight } from 'lucide-react';
import { get, type Movie, type Ad, type Genre } from '@/catalog';
import { AdSlot } from '@/components/ad-slot';
import { Hero, MovieGrid } from '@/components/movie-ui';

export const generateMetadata = () => localizedMetadata("/", "navigation.home");
export const dynamic = 'force-dynamic';
export default async function Page() {
  const { t, locale } = await getT();
  const [home, genres, ads] = await Promise.all([
    get<Record<'featured' | 'trending' | 'latest' | 'top', Movie[]>>('/movies/home'),
    get<Genre[]>('/genres'), get<Ad[]>('/ads'),
  ]);
  const sections = [
    [t("movies.trending"), home.trending, 'trending'], [t("home.latest"), home.latest, 'latest'], [t("home.top"), home.top, 'rating'],
  ] as const;
  return <>
    <AdSlot ad={ads.find(ad => ad.placement === 'header')} />
    <Hero movies={home.featured} />
    <nav aria-label={t("genres.title")} className="pills"><Link href="/movies" className="pill selected">{t("home.allMovies")}</Link>{genres.map(genre => <Link key={genre.id} href={'/movies?genre=' + genre.id} className="pill">{genreText(genre, locale)}</Link>)}</nav>
    {sections.map(([title, movies, sort], index) => <section className="catalog-section" key={title}>
      <div className="section-title"><h2>{title}</h2><Link href={'/movies?sort=' + sort}>{t("common.viewAll")} <ArrowRight size={15} /></Link></div>
      <MovieGrid movies={movies} />
      {index === 0 && <AdSlot ad={ads.find(ad => ad.placement === 'inline')} />}
    </section>)}
  </>;
}
