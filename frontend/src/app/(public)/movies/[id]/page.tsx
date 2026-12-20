import { AppButton } from "@/components/custom";
import { formatLocalizedNumber } from "@/i18n";
import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import { movieClassifications } from "@/lib/localized-catalog";
import Link from "next/link";
import { Clapperboard, Play } from "lucide-react";
import { publicMovie } from "@/movie-page";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const { title } = await publicMovie(id);
  return localizedMetadata("/movies/" + id, "movies.details", {
    title,
  });
}

export default async function Detail({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const { t, locale } = await getT();
  const movie = await publicMovie(id);
  const text = movieClassifications(movie, locale);
  return (
    <>
      <div className="detail">
        <div className="movie-placeholder detail-placeholder" aria-hidden="true">
          <Clapperboard size={40} />
        </div>
        <div>
          <Link className="back" href="/movies">
            ← {t("home.browse")}
          </Link>
          <h1>{movie.title}</h1>
          <p className="muted">
            {[text.category, text.movieType, text.group].filter(Boolean).join(" · ") || t("movies.entity")} ·{" "}
            {formatLocalizedNumber(movie.rating, locale, {
              minimumFractionDigits: 1,
              maximumFractionDigits: 1,
            })}{" "}
            / 10
          </p>
          <AppButton asChild>
            <Link href={"/watch/" + movie.id}>
              <Play size={17} /> {t("watch.now")}
            </Link>
          </AppButton>
        </div>
      </div>
    </>
  );
}
