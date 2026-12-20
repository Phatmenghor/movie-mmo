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
        const endpoint = "/api/v1/admin/" + card.api;
        const count =
          card.api === "providers"
            ? (
                await apiGet<readonly { id: number }[]>(
                  endpoint,
                  controller.signal,
                )
              ).length
            : card.api === "media"
              ? (
                  await apiGet<Storage>(
                    "/api/v1/media/storage",
                    controller.signal,
                  )
                ).metrics.totalImages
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

type Storage = {
  metrics: { totalImages: number; availableBytes: number };
  pendingCleanup: number;
};

export function MediaPage() {
  const { t, formatDate, formatNumber } = useI18n();
  const list = useServerList<Media>({
    endpoint: "/api/v1/media/all",
    idKey: "path",
  });
  const [storage, setStorage] = useState<Storage>();
  const [error, setError] = useState("");
  useEffect(() => {
    const controller = new AbortController();
    apiGet<Storage>("/api/v1/media/storage", controller.signal)
      .then(setStorage)
      .catch((problem) => {
        if (!controller.signal.aborted) setError(getErrorMessage(problem));
      });
    return () => controller.abort();
  }, []);
  if (!storage && !error) return <PageSkeleton />;

  const size = (bytes: number) =>
    formatNumber(bytes / (1024 * 1024), { maximumFractionDigits: 2 }) + " MiB";
  return (
    <div className="grid gap-4 px-2">
      <CardHeaderSection
        title={t("media.title")}
        searchValue={list.search}
        searchPlaceholder={t("common.search")}
        onSearchChange={(event) => list.setSearch(event.target.value)}
        {...list.headerProps}
      />
      {(error || list.error) && (
        <p className="text-destructive" role="alert">
          {error || list.error}
        </p>
      )}
      {storage && (
        <div className="grid gap-4 sm:grid-cols-3">
          <StatCard
            icon={HardDrive}
            label={t("media.images")}
            value={formatNumber(storage.metrics.totalImages)}
          />
          <StatCard
            icon={HardDrive}
            label={t("media.available")}
            value={size(storage.metrics.availableBytes)}
          />
          <StatCard
            icon={HardDrive}
            label={t("media.pending")}
            value={formatNumber(storage.pendingCleanup)}
          />
        </div>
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
            key: "category",
            label: t("media.category"),
            render: (image) => t("media.categories." + image.category),
          },
          {
            key: "size",
            sortable: true,
            label: t("media.size"),
            render: (image) => size(image.bytes),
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
