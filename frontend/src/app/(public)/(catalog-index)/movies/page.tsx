import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import { genreText } from "@/lib/localized-catalog";
import Link from "next/link";
import { AppButton } from "@/components/custom/app-button";
import { BrowseFilters } from "@/components/browse-filters";
import { get, type Ad, type Genre, type Movie } from "@/catalog";
import { MovieGrid } from "@/components/movie-ui";
import { AdSlot } from "@/components/ad-slot";

export const generateMetadata = () =>
  localizedMetadata("/movies", "home.browse");
export default async function Browse({
  searchParams,
}: {
  searchParams: Promise<Record<string, string | string[] | undefined>>;
}) {
  const { t, locale } = await getT();
  const search = await searchParams;
  const params = new URLSearchParams();
  if (typeof search.q === "string") params.set("q", search.q.slice(0, 200));
  if (typeof search.genre === "string" && /^\d{1,15}$/.test(search.genre))
    params.set("genre", search.genre);
  if (
    typeof search.sort === "string" &&
    ["latest", "rating", "trending"].includes(search.sort)
  )
    params.set("sort", search.sort);
  const page =
    typeof search.page === "string" && /^\d{1,5}$/.test(search.page)
      ? Number(search.page)
      : 0;
  params.set("page", String(page));
  const [movies, genres, ads] = await Promise.all([
    get<Movie[]>("/movies?" + params),
    get<Genre[]>("/genres"),
    get<Ad[]>("/ads"),
  ]);
  const hasNext = movies.length === 24 && page < 99999;
  const sidebar = ads.find((ad) => ad.placement === "sidebar");
  const pageLink = (value: number) =>
    "/movies?" +
    new URLSearchParams({ ...Object.fromEntries(params), page: String(value) });
  return (
    <>
      <AdSlot ad={ads.find((ad) => ad.placement === "header")} />
      <h1>{t("home.browse")}</h1>
      {params.get("q") && (
        <p className="browse-query">
          {t("search.resultsFor", { query: params.get("q") ?? "" })}
        </p>
      )}
      <BrowseFilters
        query={params.get("q") ?? ""}
        genre={params.get("genre") ?? "all"}
        sort={params.get("sort") ?? "latest"}
        genres={genres.map((genre) => ({
          value: String(genre.id),
          label: genreText(genre, locale),
        }))}
      />
      <div className={sidebar ? "with-sidebar" : ""}>
        <MovieGrid movies={movies} />
        <AdSlot ad={sidebar} />
      </div>
      {(page > 0 || hasNext) && (
        <nav className="actions pagination" aria-label={t("pagination.pages")}>
          {page > 0 && (
            <AppButton asChild variant="outline">
              <Link href={pageLink(page - 1)}>{t("pagination.previous")}</Link>
            </AppButton>
          )}
          {hasNext && (
            <AppButton asChild variant="outline">
              <Link href={pageLink(page + 1)}>{t("pagination.next")}</Link>
            </AppButton>
          )}
        </nav>
      )}
      <AdSlot ad={ads.find((ad) => ad.placement === "inline")} />
    </>
  );
}
