import type { Genre, Movie } from "@/catalog";
import type { Locale } from "@/i18n";

export function movieTitle(
  movie: Pick<Movie, "title" | "title_km">,
  locale: Locale,
) {
  return (locale === "km" && movie.title_km) || movie.title;
}

export function movieText(movie: Movie, locale: Locale) {
  return {
    title: movieTitle(movie, locale),
    synopsis: (locale === "km" && movie.synopsis_km) || movie.synopsis,
    summary:
      (locale === "km" && movie.summary_km) ||
      movie.summary_en ||
      (locale === "km" && movie.synopsis_km) ||
      movie.synopsis,
    genre: (locale === "km" && movie.genre_km) || movie.genre,
  };
}

export function genreText(genre: Genre, locale: Locale) {
  return (locale === "km" && genre.name_km) || genre.name;
}
