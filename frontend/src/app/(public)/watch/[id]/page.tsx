import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import { movieText } from "@/lib/localized-catalog";
import Link from "next/link";
import { publishedMovie } from "@/movie-page";
import { Player } from "@/components/player";
import { AdSlot } from "@/components/ad-slot";
import {
  get,
  type Ad,
  type PlaybackConfig,
  type PlaybackSource,
} from "@/catalog";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const { t, locale } = await getT();
  const { title, summary } = movieText(await publishedMovie(id), locale);
  return localizedMetadata("/watch/" + id, "movies.details", {
    title: t("watch.title", { title }),
    description: summary,
  });
}

export default async function WatchPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const { t, locale } = await getT();
  const movie = await publishedMovie(id);
  const [ads, playback] = await Promise.all([
    get<Ad[]>("/ads"),
    get<{ config: PlaybackConfig; sources: PlaybackSource[] }>(
      "/movies/" + movie.id + "/sources",
    ),
  ]);
  const sidebar = ads.find((ad) => ad.placement === "sidebar");
  const text = movieText(movie, locale);
  return (
    <>
      <AdSlot ad={ads.find((ad) => ad.placement === "header")} />
      <Link className="back" href={"/movies/" + movie.id}>
        ← {t("movies.details")}
      </Link>
      <h1>{text.title}</h1>
      <div className={sidebar ? "with-sidebar" : ""}>
        <div>
          <Player
            movieId={movie.id}
            title={text.title}
            sources={playback.sources}
            config={playback.config}
            migration={movie.needs_video_migration}
          />
          <p>{text.synopsis}</p>
        </div>
        <AdSlot ad={sidebar} />
      </div>
      <AdSlot ad={ads.find((ad) => ad.placement === "inline")} />
    </>
  );
}
