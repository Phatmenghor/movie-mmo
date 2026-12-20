"use client";

import { startTransition, useOptimistic } from "react";
import {
  AppSelect,
  type AppSelectOption,
} from "@/components/custom/app-select";
import { useI18n } from "@/context/i18n-provider";
import { useRouter } from "@/hooks/use-router";

interface BrowseFiltersProps {
  query: string;
  genre: string;
  sort: string;
  genres: AppSelectOption[];
}

export function BrowseFilters({
  query,
  genre,
  sort,
  genres,
}: BrowseFiltersProps) {
  const { t } = useI18n();
  const router = useRouter();
  const [filters, setFilters] = useOptimistic({ genre, sort });

  function update(field: "genre" | "sort", value: string) {
    const next = { ...filters, [field]: value };
    const params = new URLSearchParams();
    if (query) params.set("q", query);
    if (next.genre !== "all") params.set("genre", next.genre);
    if (next.sort !== "latest") params.set("sort", next.sort);
    startTransition(() => {
      setFilters(next);
      router.replace(params.size ? "/movies?" + params : "/movies", {
        scroll: false,
      });
    });
  }

  return (
    <div className="browse-filters">
      <AppSelect
        value={filters.genre}
        aria-label={t("genres.entity")}
        onValueChange={(value) => update("genre", value)}
        className="min-w-0 max-w-none"
        options={[{ value: "all", label: t("genres.all") }, ...genres]}
      />
      <AppSelect
        value={filters.sort}
        aria-label={t("search.sort")}
        onValueChange={(value) => update("sort", value)}
        className="min-w-0 max-w-none"
        options={[
          { value: "latest", label: t("search.latest") },
          { value: "rating", label: t("home.top") },
          { value: "trending", label: t("movies.trending") },
        ]}
      />
    </div>
  );
}
