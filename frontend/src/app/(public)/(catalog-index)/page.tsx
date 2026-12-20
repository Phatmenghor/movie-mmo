import { AppButton } from "@/components/custom/app-button";
import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import { genreText } from "@/lib/localized-catalog";
import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { get, type Movie, type Ad, type Genre } from "@/catalog";
import { AdSlot } from "@/components/ad-slot";
import { MovieGrid } from "@/components/movie-ui";
import { FeaturedBanner } from "@/components/featured-banner";

export const generateMetadata = () => localizedMetadata("/", "navigation.home");
export const dynamic = "force-dynamic";
export default async function Page() {
  const { t, locale } = await getT();
  const [home, genres, ads] = await Promise.all([
    get<Record<"featured" | "trending" | "latest" | "top", Movie[]>>(
      "/movies/home",
    ),
    get<Genre[]>("/genres"),
    get<Ad[]>("/ads"),
  ]);
  const sections = [
    [t("movies.trending"), home.trending, "trending"],
    [t("home.latest"), home.latest, "latest"],
    [t("home.top"), home.top, "rating"],
  ] as const;
  return (
    <>
      <AdSlot ad={ads.find((ad) => ad.placement === "header")} />
      <FeaturedBanner
        movies={home.featured.length ? home.featured : home.latest}
      />
      <nav aria-label={t("genres.title")} className="pills">
        <AppButton variant="soft" size="sm" asChild>
          <Link href="/movies">{t("home.allMovies")}</Link>
        </AppButton>
        {genres.map((genre) => (
          <AppButton key={genre.id} variant="outline" size="sm" asChild>
            <Link href={"/movies?genre=" + genre.id}>
              {genreText(genre, locale)}
            </Link>
          </AppButton>
        ))}
      </nav>
      {sections.map(([title, movies, sort], index) => (
        <section className="catalog-section" key={title}>
          <div className="section-title">
            <h2>{title}</h2>
            <Link href={"/movies?sort=" + sort}>
              {t("common.viewAll")} <ArrowRight size={15} />
            </Link>
          </div>
          <MovieGrid movies={movies} scrollOnMobile />
          {index === 0 && (
            <AdSlot ad={ads.find((ad) => ad.placement === "inline")} />
          )}
        </section>
      ))}
    </>
  );
}
