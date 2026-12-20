import { AppButton } from "@/components/custom";
import { formatLocalizedNumber } from "@/i18n";
import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import { movieText } from "@/lib/localized-catalog";
import Link from "next/link";
import { Play } from "lucide-react";
import { publishedMovie } from "@/movie-page";
import { AdSlot } from "@/components/ad-slot";
import { get, type Ad } from "@/catalog";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const { locale } = await getT();
  const { title, summary } = movieText(await publishedMovie(id), locale);
  return localizedMetadata("/movies/" + id, "movies.details", {
    title: title,
    description: summary,
  });
}

export default async function Detail({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const { t, locale } = await getT();
  const [movie, ads] = await Promise.all([
    publishedMovie(id),
    get<Ad[]>("/ads"),
  ]);
  const text = movieText(movie, locale);
  return (
    <>
      <AdSlot ad={ads.find((ad) => ad.placement === "header")} />
      <div className="detail">
        {movie.poster && (
          <img className="detail-poster" src={movie.poster} alt={text.title} />
        )}
        <div>
          <Link className="back" href="/movies">
            ← {t("home.browse")}
          </Link>
          <h1>{text.title}</h1>
          <p className="muted">
            {formatLocalizedNumber(movie.release_year, locale, {
              useGrouping: false,
            })}{" "}
            · {text.genre || t("movies.entity")} ·{" "}
            {formatLocalizedNumber(movie.rating, locale, {
              minimumFractionDigits: 1,
              maximumFractionDigits: 1,
            })}{" "}
            / 10
          </p>
          <p>{text.synopsis}</p>
          <AppButton asChild>
            <Link href={"/watch/" + movie.id}>
              <Play size={17} /> {t("watch.now")}
            </Link>
          </AppButton>
        </div>
      </div>
      <AdSlot ad={ads.find((ad) => ad.placement === "inline")} />
    </>
  );
}
