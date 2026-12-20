import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import { classificationText } from "@/lib/localized-catalog";
import Link from "next/link";
import { AppButton } from "@/components/custom/app-button";
import { BrowseFilters } from "@/components/browse-filters";
import {
  classificationFields,
  classificationKeys,
  get,
  type Category,
  type Group,
  type Movie,
  type MovieType,
} from "@/catalog";
import { MovieGrid } from "@/components/movie-ui";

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
  for (const key of classificationKeys) {
    const value = search[key];
    if (typeof value === "string" && /^\d{1,15}$/.test(value) && Number(value) > 0)
      params.set(key, value);
  }
  if (
    typeof search.sort === "string" &&
    ["latest", "rating"].includes(search.sort)
  )
    params.set("sort", search.sort);
  const page =
    typeof search.page === "string" && /^\d{1,5}$/.test(search.page)
      ? Number(search.page)
      : 0;
  params.set("page", String(page));
  const [movies, categories, movieTypes, groups] = await Promise.all([
    get<Movie[]>("/movies?" + params),
    get<Category[]>("/categories"),
    get<MovieType[]>("/movie-types"),
    get<Group[]>("/groups"),
  ]);
  const classifications = { categories, "movie-types": movieTypes, groups };
  const hasNext = movies.length === 24 && page < 99999;
  const pageLink = (value: number) =>
    "/movies?" +
    new URLSearchParams({ ...Object.fromEntries(params), page: String(value) });
  return (
    <>
      <h1>{t("home.browse")}</h1>
      {params.get("q") && (
        <p className="browse-query">
          {t("search.resultsFor", { query: params.get("q") ?? "" })}
        </p>
      )}
      <BrowseFilters
        query={params.get("q") ?? ""}
        sort={params.get("sort") ?? "latest"}
        classifications={classificationKeys.map((key) => ({
          key,
          value: params.get(key) ?? "all",
          options: classifications[classificationFields[key].endpoint].map((item) => ({
            value: String(item.id),
            label: classificationText(item, locale),
          })),
        }))}
      />
      <MovieGrid movies={movies} />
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
    </>
  );
}
