"use client";

import { isAdministrator } from "@/lib/access";

import { PageSkeleton } from "@/components/shared/common/page-skeleton";

import { useEffect, useState } from "react";
import { Film, FolderOpen, HardDrive, Tags, Video } from "lucide-react";
import { CardHeaderSection } from "@/components/layout/card-header-section";
import { StatCard } from "@/components/custom";
import { DataTableWithPagination } from "@/components/shared/common/data-table";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { useI18n } from "@/context/i18n-provider";
import type { Media } from "@/redux/features/resource-details-models";
import { apiGet, apiPost } from "@/utils/axios/api";
import { useServerList } from "@/hooks/use-server-list";
import { getErrorMessage } from "@/lib/errors";
import type { ListFilter, PaginationResponse } from "@/lib/api-contract";
import { ProvidersPanel } from "./panels";

const cards = [
  {
    href: "/admin/movies",
    key: "movies.title",
    icon: Film,
    api: "movies",
  },
  {
    href: "/admin/categories",
    key: "categories.title",
    icon: Tags,
    api: "categories",
  },
  {
    href: "/admin/movie-types",
    key: "movieTypes.title",
    icon: Film,
    api: "movie-types",
  },
  {
    href: "/admin/groups",
    key: "groups.title",
    icon: FolderOpen,
    api: "groups",
  },
  {
    href: "/admin/providers",
    key: "providers.title",
    icon: Video,
    api: "providers",
  },
  {
    href: "/admin/media",
    key: "media.title",
    icon: HardDrive,
    api: "media",
  },
];

export function Dashboard() {
  const { t, formatNumber } = useI18n();
  const [counts, setCounts] = useState<Record<string, number>>();
  const [error, setError] = useState(false);
  useEffect(() => {
    const controller = new AbortController();
    Promise.allSettled(
      cards.map(async (card) => {
        const endpoint =
          card.api === "media" ? "/api/v1/media" : "/api/v1/admin/" + card.api;
        const count =
          card.api === "providers"
            ? (
                await apiGet<readonly { id: number }[]>(
                  endpoint,
                  controller.signal,
                )
              ).length
            : (
                await apiPost<PaginationResponse<{ id: number }>, ListFilter>(
                  endpoint + "/all",
                  { pageNo: 1, pageSize: 1 },
                  controller.signal,
                )
              ).totalElements;
        return [card.api, count] as const;
      }),
    ).then((results) => {
      if (controller.signal.aborted) return;
      setCounts(
        Object.fromEntries(
          results.flatMap((result) =>
            result.status === "fulfilled" ? [result.value] : [],
          ),
        ),
      );
      setError(results.some((result) => result.status === "rejected"));
    });
    return () => controller.abort();
  }, []);

  if (!counts) return <PageSkeleton />;

  return (
    <div className="grid gap-4 px-2">
      <CardHeaderSection title={t("dashboard.title")} />
      {error && (
        <p role="alert" className="text-destructive">
          {t("errors.requestFailed")}
        </p>
      )}
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {cards.map((card) => (
          <StatCard
            key={card.api}
            icon={card.icon}
            href={card.href}
            label={t(card.key)}
            value={
              counts[card.api] === undefined
                ? "—"
                : formatNumber(counts[card.api])
            }
          />
        ))}
      </div>
    </div>
  );
}

export function MediaPage() {
  const { t, formatDate, formatNumber } = useI18n();
  const list = useServerList<Media>({
    endpoint: "/api/v1/media/all",
    idKey: "path",
  });
  const variantSize = (
    bytes?: number | null,
    width?: number | null,
    height?: number | null,
  ) => {
    if (bytes == null) return "—";
    const [value, unit] =
      bytes >= 1024 * 1024
        ? [bytes / (1024 * 1024), "MiB"]
        : bytes >= 1024
          ? [bytes / 1024, "KiB"]
          : [bytes, "B"];
    return (
      <span className="grid whitespace-nowrap tabular-nums">
        <span title={formatNumber(bytes) + " B"}>
          {formatNumber(value, { maximumFractionDigits: 2 })} {unit}
        </span>
        {width != null && height != null && (
          <span className="text-xs text-muted-foreground">
            {formatNumber(width)} × {formatNumber(height)} px
          </span>
        )}
      </span>
    );
  };
  return (
    <div className="grid gap-4 px-2">
      <CardHeaderSection
        title={t("media.title")}
        searchValue={list.search}
        searchPlaceholder={t("common.search")}
        onSearchChange={(event) => list.setSearch(event.target.value)}
        {...list.headerProps}
      />
      {list.error && (
        <p className="text-destructive" role="alert">
          {list.error}
        </p>
      )}
      <DataTableWithPagination
        data={list.items}
        loading={list.loading}
        getRowKey={(image) => image.path}
        emptyMessage={t("common.empty")}
        totalElements={list.totalElements}
        columns={[
          {
            key: "path",
            sortable: true,
            label: t("media.image"),
            render: (image) => (
              <a
                className="text-primary hover:underline"
                href={image.path + "?size=large"}
                target="_blank"
                rel="noreferrer"
              >
                {image.filename || image.path.split("/").pop()}
              </a>
            ),
          },
          {
            key: "smallBytes",
            label: t("media.smallSize"),
            render: (image) =>
              variantSize(image.smallBytes, image.smallWidth, image.smallHeight),
          },
          {
            key: "mediumBytes",
            label: t("media.mediumSize"),
            render: (image) =>
              variantSize(image.mediumBytes, image.mediumWidth, image.mediumHeight),
          },
          {
            key: "originalBytes",
            label: t("media.originalSize"),
            render: (image) =>
              variantSize(image.originalBytes, image.originalWidth, image.originalHeight),
          },
          {
            key: "modified",
            sortable: true,
            label: t("common.updated"),
            render: (image) => formatDate(image.modified),
          },
        ]}
        currentPage={list.page}
        onPageChange={list.setPage}
        totalPages={list.totalPages}
        pageSize={list.pageSize}
        onPageSizeChange={list.setPageSize}
        {...list.sortProps}
      />
    </div>
  );
}

export function ProvidersPage() {
  const { currentUser } = useAuthState();
  return <ProvidersPanel admin={isAdministrator(currentUser)} />;
}
