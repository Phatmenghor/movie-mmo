"use client";
import Link from "next/link";
import { Clapperboard, Star } from "lucide-react";
import { useI18n } from "@/context/i18n-provider";
import { movieClassifications } from "@/lib/localized-catalog";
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
        const { category, movieType, group } = movieClassifications(movie, locale);
        const classifications = [category, movieType, group].filter(Boolean).join(" · ");
        const rating = formatNumber(movie.rating, {
          minimumFractionDigits: 1,
          maximumFractionDigits: 1,
        });
        return (
          <Link
            key={movie.id}
            className="movie-card"
            href={"/movies/" + movie.id}
          >
            <div className="movie-placeholder">
              <Clapperboard size={32} aria-hidden="true" />
              <span className="rating" aria-label={t("movies.rating") + " " + rating}>
                <Star size={13} aria-hidden="true" />{" "}
                {rating}
              </span>
            </div>
            <div className="movie-card-info">
              <strong>{movie.title}</strong>
              {classifications && <span>{classifications}</span>}
            </div>
          </Link>
        );
      })}
    </div>
  );
}
