import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import { genreText } from "@/lib/localized-catalog";
import Link from 'next/link';
import { get, type Ad, type Genre, type Movie } from '@/catalog';
import { MovieGrid } from '@/components/movie-ui';
import { AdSlot } from '@/components/ad-slot';

export const generateMetadata = () => localizedMetadata("/movies", "home.browse");
export default async function Browse({ searchParams }: { searchParams: Promise<Record<string, string | string[] | undefined>> }) {
  const { t, locale } = await getT();
  const search = await searchParams;
  const params = new URLSearchParams();
  if (typeof search.q === 'string') params.set('q', search.q.slice(0, 200));
  if (typeof search.genre === 'string' && /^\d{1,15}$/.test(search.genre)) params.set('genre', search.genre);
  if (typeof search.sort === 'string' && ['latest', 'rating', 'trending'].includes(search.sort)) params.set('sort', search.sort);
  const page = typeof search.page === 'string' && /^\d{1,5}$/.test(search.page) ? Number(search.page) : 0;
  params.set('page', String(page));
  const [movies, genres, ads] = await Promise.all([get<Movie[]>('/movies?' + params), get<Genre[]>('/genres'), get<Ad[]>('/ads')]);
  const sidebar = ads.find(ad => ad.placement === 'sidebar');
  const pageLink = (value: number) => '/movies?' + new URLSearchParams({ ...Object.fromEntries(params), page: String(value) });
  return <>
    <AdSlot ad={ads.find(ad => ad.placement === 'header')} />
    <h1>{t("home.browse")}</h1>
    <form data-route-progress id="search" className="filters" action="/movies">
      <label>{t("common.search")}<input type="search" name="q" maxLength={200} placeholder={t("search.byTitle")} defaultValue={params.get('q') || ''} /></label>
      <label>{t("genres.entity")}<select name="genre" defaultValue={params.get('genre') || ''}><option value="">{t("genres.all")}</option>{genres.map(genre => <option key={genre.id} value={genre.id}>{genreText(genre, locale)}</option>)}</select></label>
      <label>{t("search.sort")}<select name="sort" defaultValue={params.get('sort') || 'latest'}><option value="latest">{t("search.latest")}</option><option value="rating">{t("home.top")}</option><option value="trending">{t("movies.trending")}</option></select></label>
      <button className="btn primary">{t("search.apply")}</button>
    </form>
    <div className={sidebar ? 'with-sidebar' : ''}><MovieGrid movies={movies} /><AdSlot ad={sidebar} /></div>
    <nav className="actions pagination" aria-label={t("pagination.pages")}>{page > 0 && <Link className="btn" href={pageLink(page - 1)}>{t("pagination.previous")}</Link>}{movies.length === 24 && page < 99999 && <Link className="btn" href={pageLink(page + 1)}>{t("pagination.next")}</Link>}</nav>
    <AdSlot ad={ads.find(ad => ad.placement === 'inline')} />
  </>;
}
