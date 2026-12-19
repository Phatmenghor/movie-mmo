import Link from 'next/link';
import { get, type Ad, type Genre, type Movie } from '@/catalog';
import { MovieGrid } from '@/components/movie-ui';
import { AdSlot } from '@/components/ad-slot';

export const metadata = { title: 'Browse' };
export default async function Browse({ searchParams }: { searchParams: Promise<Record<string, string | string[] | undefined>> }) {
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
    <h1>Browse movies</h1>
    <form id="search" className="filters" action="/movies">
      <label>Search<input type="search" name="q" maxLength={200} placeholder="Search by title" defaultValue={params.get('q') || ''} /></label>
      <label>Genre<select name="genre" defaultValue={params.get('genre') || ''}><option value="">All genres</option>{genres.map(genre => <option key={genre.id} value={genre.id}>{genre.name}</option>)}</select></label>
      <label>Sort by<select name="sort" defaultValue={params.get('sort') || 'latest'}><option value="latest">Latest</option><option value="rating">Top rated</option><option value="trending">Trending</option></select></label>
      <button className="btn primary">Apply filters</button>
    </form>
    <div className={sidebar ? 'with-sidebar' : ''}><MovieGrid movies={movies} /><AdSlot ad={sidebar} /></div>
    <nav className="actions pagination" aria-label="Movie pages">{page > 0 && <Link className="btn" href={pageLink(page - 1)}>Previous</Link>}{movies.length === 24 && page < 99999 && <Link className="btn" href={pageLink(page + 1)}>Next</Link>}</nav>
    <AdSlot ad={ads.find(ad => ad.placement === 'inline')} />
  </>;
}
