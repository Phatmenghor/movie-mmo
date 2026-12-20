"use client";

import { startTransition, useOptimistic } from "react";
import {
  AppSelect,
  type AppSelectOption,
} from "@/components/custom/app-select";
import { classificationFields, type ClassificationKey } from "@/catalog";
import { useI18n } from "@/context/i18n-provider";
import { useRouter } from "@/hooks/use-router";

interface BrowseFiltersProps {
  query: string;
  sort: string;
  classifications: { key: ClassificationKey; value: string; options: AppSelectOption[] }[];
}

export function BrowseFilters({
  query,
  sort,
  classifications,
}: BrowseFiltersProps) {
  const { t } = useI18n();
  const router = useRouter();
  const [filters, setFilters] = useOptimistic({
    ...Object.fromEntries(classifications.map(({ key, value }) => [key, value])),
    sort,
  } as Record<ClassificationKey | "sort", string>);

  function update(field: ClassificationKey | "sort", value: string) {
    const next = { ...filters, [field]: value };
    const params = new URLSearchParams();
    if (query) params.set("q", query);
    for (const { key } of classifications) {
      if (next[key] !== "all") params.set(key, next[key]);
    }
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
      {classifications.map(({ key, options }) => {
        const { labels } = classificationFields[key];
        return (
          <AppSelect
            key={key}
            value={filters[key]}
            aria-label={t(labels + ".entity")}
            onValueChange={(value) => update(key, value)}
            className="min-w-0 max-w-none"
            options={[{ value: "all", label: t(labels + ".all") }, ...options]}
          />
        );
      })}
      <AppSelect
        value={filters.sort}
        aria-label={t("search.sort")}
        onValueChange={(value) => update("sort", value)}
        className="min-w-0 max-w-none"
        options={[
          { value: "latest", label: t("search.latest") },
          { value: "rating", label: t("home.top") },
        ]}
      />
    </div>
  );
}
