import { AppButton } from "@/components/custom/app-button";
import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import { classificationText } from "@/lib/localized-catalog";
import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { get, type Movie, type Category } from "@/catalog";
import { MovieGrid } from "@/components/movie-ui";
import { FeaturedBanner } from "@/components/featured-banner";

export const generateMetadata = () => localizedMetadata("/", "navigation.home");
export const dynamic = "force-dynamic";
export default async function Page() {
  const { t, locale } = await getT();
  const [home, categories] = await Promise.all([
    get<Record<"featured" | "trending" | "latest" | "top", Movie[]>>(
      "/movies/home",
    ),
    get<Category[]>("/categories"),
  ]);
  const trendingGroup = home.trending[0]?.group_id;
  const sections = [
    [t("movies.trending"), home.trending, trendingGroup == null
      ? undefined
      : "/movies?group=" + trendingGroup],
    [t("home.latest"), home.latest, "/movies?sort=latest"],
    [t("home.top"), home.top, "/movies?sort=rating"],
  ] as const;
  return (
    <>
      <FeaturedBanner
        movies={home.featured.length ? home.featured : home.latest}
      />
      <nav aria-label={t("categories.title")} className="pills">
        <AppButton variant="soft" size="sm" asChild>
          <Link href="/movies">{t("home.allMovies")}</Link>
        </AppButton>
        {categories.map((category) => (
          <AppButton key={category.id} variant="outline" size="sm" asChild>
            <Link href={"/movies?category=" + category.id}>
              {classificationText(category, locale)}
            </Link>
          </AppButton>
        ))}
      </nav>
      {sections.map(([title, movies, href]) => (
        <section className="catalog-section" key={title}>
          <div className="section-title">
            <h2>{title}</h2>
            {href && (
              <Link href={href}>
                {t("common.viewAll")} <ArrowRight size={15} />
              </Link>
            )}
          </div>
          <MovieGrid movies={movies} scrollOnMobile />
        </section>
      ))}
    </>
  );
}
