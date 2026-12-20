import { getT } from "@/i18n/server";
import { localizedMetadata } from "@/i18n/metadata";
import Link from "next/link";
import { publicMovie } from "@/movie-page";
import { Player } from "@/components/player";
import {
  get,
  type PlaybackConfig,
  type PlaybackSource,
} from "@/catalog";

export async function generateMetadata({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const { t } = await getT();
  const { title } = await publicMovie(id);
  return localizedMetadata("/watch/" + id, "movies.details", {
    title: t("watch.title", { title }),
  });
}

export default async function WatchPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const { t } = await getT();
  const movie = await publicMovie(id);
  const playback = await get<{ config: PlaybackConfig; sources: PlaybackSource[] }>(
    "/movies/" + movie.id + "/sources",
  );
  return (
    <>
      <Link className="back" href={"/movies/" + movie.id}>
        ← {t("movies.details")}
      </Link>
      <h1>{movie.title}</h1>
      <Player
        movieId={movie.id}
        title={movie.title}
        sources={playback.sources}
        config={playback.config}
      />
    </>
  );
}
