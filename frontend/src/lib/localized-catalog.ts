import type { Classification, Movie } from "@/catalog";
import type { Locale } from "@/i18n";

export function movieClassifications(movie: Movie, locale: Locale) {
  return {
    category: (locale === "km" && movie.category_km) || movie.category,
    movieType: (locale === "km" && movie.movie_type_km) || movie.movie_type,
    group: (locale === "km" && movie.group_km) || movie.group,
  };
}

export function classificationText(classification: Classification, locale: Locale) {
  return (locale === "km" && classification.name_km) || classification.name;
}
