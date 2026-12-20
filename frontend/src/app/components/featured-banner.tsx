"use client";

import Link from "next/link";
import { ChevronLeft, ChevronRight, Play, Star } from "lucide-react";
import { useId, useRef, useState } from "react";
import { AppButton } from "@/components/custom/app-button";
import { useI18n } from "@/context/i18n-provider";
import { movieText } from "@/lib/localized-catalog";
import type { Movie } from "@/catalog";

export function FeaturedBanner({ movies }: { movies: Movie[] }) {
  const { t, locale, formatNumber } = useI18n();
  const trackId = useId();
  const track = useRef<HTMLDivElement>(null);
  const [active, setActive] = useState(0);

  if (!movies.length) {
    return (
      <section className="hero">
        <div className="hero-content">
          <h1>{t("home.discover")}</h1>
          <AppButton asChild>
            <Link href="/movies">{t("home.browse")}</Link>
          </AppButton>
        </div>
      </section>
    );
  }

  function move(direction: -1 | 1) {
    const rail = track.current;
    if (!rail) return;
    const slide = Math.max(0, Math.min(movies.length - 1, active + direction));
    rail.scrollTo({ left: slide * rail.clientWidth });
  }

  return (
    <section className="featured-banner" aria-label={t("movies.featured")}>
      <div
        id={trackId}
        ref={track}
        className="featured-track"
        onScroll={(event) => {
          const { scrollLeft, clientWidth } = event.currentTarget;
          if (clientWidth)
            setActive(
              Math.max(
                0,
                Math.min(
                  movies.length - 1,
                  Math.round(scrollLeft / clientWidth),
                ),
              ),
            );
        }}
      >
        {movies.map((movie, index) => {
          const text = movieText(movie, locale);
          const backdrop = movie.backdrop || movie.poster;
          const Title = index === 0 ? "h1" : "h2";
          return (
            <article
              key={movie.id}
              className={backdrop ? "hero has-art" : "hero"}
              aria-hidden={index !== active}
            >
              {backdrop && (
                <img
                  className="hero-art"
                  src={backdrop}
                  alt=""
                  loading={index === 0 ? "eager" : "lazy"}
                  fetchPriority={index === 0 ? "high" : undefined}
                />
              )}
              <div className="hero-content">
                <div className="movie-meta">
                  <span>
                    {formatNumber(movie.release_year, { useGrouping: false })}
                  </span>
                  {text.genre && <span>{text.genre}</span>}
                  <span>
                    <Star size={15} aria-hidden="true" />
                    {formatNumber(movie.rating, {
                      minimumFractionDigits: 1,
                      maximumFractionDigits: 1,
                    })}
                  </span>
                </div>
                <Title className="hero-title">{text.title}</Title>
                {text.summary && <p>{text.summary}</p>}
                <div className="actions">
                  <AppButton asChild>
                    <Link
                      tabIndex={index === active ? undefined : -1}
                      href={"/watch/" + movie.id}
                    >
                      <Play aria-hidden="true" />
                      {t("watch.now")}
                    </Link>
                  </AppButton>
                  <AppButton asChild variant="outline">
                    <Link
                      tabIndex={index === active ? undefined : -1}
                      href={"/movies/" + movie.id}
                    >
                      {t("common.details")}
                    </Link>
                  </AppButton>
                </div>
              </div>
            </article>
          );
        })}
      </div>
      {movies.length > 1 && (
        <div className="carousel-controls">
          <AppButton
            type="button"
            size="icon"
            variant="outline"
            aria-controls={trackId}
            aria-label={t("home.previousFeatured")}
            disabled={active === 0}
            onClick={() => move(-1)}
          >
            <ChevronLeft aria-hidden="true" />
          </AppButton>
          <span aria-live="polite">
            {formatNumber(active + 1)} / {formatNumber(movies.length)}
          </span>
          <AppButton
            type="button"
            size="icon"
            variant="outline"
            aria-controls={trackId}
            aria-label={t("home.nextFeatured")}
            disabled={active === movies.length - 1}
            onClick={() => move(1)}
          >
            <ChevronRight aria-hidden="true" />
          </AppButton>
        </div>
      )}
    </section>
  );
}
