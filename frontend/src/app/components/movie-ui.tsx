"use client";
import Link from "next/link";
import { Clapperboard, Star } from "lucide-react";
import { useI18n } from "@/context/i18n-provider";
import { resolveImageUrl } from "@/lib/files";
import { movieText } from "@/lib/localized-catalog";
import type { Movie } from "@/catalog";

export function MovieGrid({
  movies,
  scrollOnMobile = false,
}: {
  movies: Movie[];
  scrollOnMobile?: boolean;
}) {
  const { t, locale, formatNumber } = useI18n();
  if (!movies.length) return <p className="empty">{t("movies.empty")}</p>;
  return (
    <div className={scrollOnMobile ? "movie-grid movie-rail" : "movie-grid"}>
      {movies.map((movie) => {
        const text = movieText(movie, locale);
        return (
          <Link
            key={movie.id}
            className="movie-card"
            href={"/movies/" + movie.id}
          >
            <div className="poster">
              {movie.poster ? (
                <img
                  loading="lazy"
                  src={resolveImageUrl(movie.poster, "thumb")}
                  alt=""
                />
              ) : (
                <Clapperboard size={32} />
              )}
              <span className="rating">
                <Star size={13} />{" "}
                {formatNumber(movie.rating, {
                  minimumFractionDigits: 1,
                  maximumFractionDigits: 1,
                })}
              </span>
            </div>
            <div className="movie-card-info">
              <strong>{text.title}</strong>
              <span>
                {formatNumber(movie.release_year, { useGrouping: false })}
                {text.genre ? " · " + text.genre : ""}
              </span>
            </div>
          </Link>
        );
      })}
    </div>
  );
}
