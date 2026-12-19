"use client";

import { PageSkeleton } from "@/components/shared/common/page-skeleton";

import { useEffect, useState } from "react";
import { Film, HardDrive, Megaphone, Tags, Video } from "lucide-react";
import { CardHeaderSection } from "@/components/layout/card-header-section";
import { AppButton, AppCard, AppCardContent, StatCard } from "@/components/custom";
import { DataTableWithPagination } from "@/components/shared/common/data-table";
import { showToast } from "@/components/shared/common/show-toast";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { useI18n } from "@/context/i18n-provider";
import { request } from "./client";
import { ProvidersPanel } from "./panels";

const cards = [
  { href: "/admin/movies", key: "movies.title", icon: Film, api: "movies", permission: "MOVIE_VIEW" },
  { href: "/admin/genres", key: "genres.title", icon: Tags, api: "genres", permission: "GENRE_VIEW" },
  { href: "/admin/providers", key: "providers.title", icon: Video, api: "providers", permission: "VIDEO_PROVIDER_VIEW" },
  { href: "/admin/advertisements", key: "advertisements.title", icon: Megaphone, api: "ads", permission: "ADVERTISEMENT_VIEW" },
  { href: "/admin/media", key: "media.title", icon: HardDrive, api: "media", permission: "MEDIA_VIEW" },
];

export function Dashboard() {
  const { t, formatNumber } = useI18n();
  const { currentUser } = useAuthState();
  const permissions = currentUser?.permissions;
  const [counts, setCounts] = useState<Record<string, number>>();
  const [error, setError] = useState(false);
  useEffect(() => {
    const controller = new AbortController();
    const available = cards.filter(card => permissions?.includes(card.permission));
    Promise.allSettled(available.map(async card => [card.api, (await request<unknown[]>("/api/admin/" + card.api, { signal: controller.signal })).length] as const))
      .then(results => {
        if (controller.signal.aborted) return;
        setCounts(Object.fromEntries(results.flatMap(result => result.status === "fulfilled" ? [result.value] : [])));
        setError(results.some(result => result.status === "rejected"));
      });
    return () => controller.abort();
  }, [permissions]);

  if (!counts) return <PageSkeleton />;

  return <div className="grid gap-4 px-2">
    <CardHeaderSection title={t("dashboard.title")} />
    {error && <p role="alert" className="text-destructive">{t("errors.requestFailed")}</p>}
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
      {cards.filter(card => permissions?.includes(card.permission)).map(card => <StatCard key={card.api} icon={card.icon} href={card.href}
        label={t(card.key)} value={counts[card.api] === undefined ? "—" : formatNumber(counts[card.api])} />)}
    </div>
  </div>;
}

type Media = { path: string; bytes: number; modified: string };
type Storage = { metrics: { totalImages: number; availableBytes: number }; pendingCleanup: number };

export function MediaPage() {
  const { t, formatDate, formatNumber } = useI18n();
  const [images, setImages] = useState<Media[]>([]);
  const [storage, setStorage] = useState<Storage>();
  const [error, setError] = useState("");
  const [page, setPage] = useState(1);
  const [search, setSearch] = useState("");
  useEffect(() => {
    const controller = new AbortController();
    const init = { signal: controller.signal };
    Promise.all([request<Media[]>("/api/admin/media", init), request<Storage>("/api/admin/storage", init)])
      .then(([items, disk]) => { setImages(items); setStorage(disk); })
      .catch(problem => { if (!controller.signal.aborted) setError(problem.message); });
    return () => controller.abort();
  }, []);
  if (!storage && !error) return <PageSkeleton />;

  const size = (bytes: number) => formatNumber(bytes / (1024 * 1024), { maximumFractionDigits: 2 }) + " MiB";
  const filtered = images.filter(image => image.path.toLowerCase().includes(search.trim().toLowerCase()));
  return <div className="grid gap-4 px-2">
    <CardHeaderSection title={t("media.title")} searchValue={search} searchPlaceholder={t("common.search")}
      onSearchChange={event => { setSearch(event.target.value); setPage(1); }} />
    {error && <p className="text-destructive" role="alert">{error}</p>}
    {storage && <div className="grid gap-4 sm:grid-cols-3">
      <StatCard icon={HardDrive} label={t("media.images")} value={formatNumber(storage.metrics.totalImages)} />
      <StatCard icon={HardDrive} label={t("media.available")} value={size(storage.metrics.availableBytes)} />
      <StatCard icon={HardDrive} label={t("media.pending")} value={formatNumber(storage.pendingCleanup)} />
    </div>}
    <DataTableWithPagination data={filtered.slice((page - 1) * 15, page * 15)} getRowKey={image => image.path} viewable={false}
      emptyMessage={t("common.empty")} totalElements={filtered.length}
      columns={[
        { key: "path", label: t("media.image"), render: image => <a className="text-primary hover:underline" href={image.path} target="_blank" rel="noreferrer">{image.path.split("/").pop()}</a> },
        { key: "category", label: t("media.category"), render: image => t("media.categories." + image.path.split("/")[3]) },
        { key: "size", label: t("media.size"), render: image => size(image.bytes) },
        { key: "modified", label: t("common.updated"), render: image => formatDate(image.modified) },
      ]} currentPage={page} onPageChange={setPage} totalPages={Math.ceil(filtered.length / 15)} />
  </div>;
}

export function SettingsPage() {
  const { t } = useI18n();
  const [enabled, setEnabled] = useState<boolean>();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  useEffect(() => {
    const controller = new AbortController();
    request<{ enabled: boolean }>("/api/admin/ads/settings", { signal: controller.signal })
      .then(settings => setEnabled(settings.enabled))
      .catch(problem => { if (!controller.signal.aborted) setError(problem.message); });
    return () => controller.abort();
  }, []);
  const toggle = async () => {
    setBusy(true);
    try {
      const settings = await request<{ enabled: boolean }>("/api/admin/ads/settings", { method: "PUT", body: JSON.stringify({ enabled: !enabled }) });
      setEnabled(settings.enabled);
      showToast.success(t("notifications.saved"));
    } catch (problem) { showToast.error((problem as Error).message); }
    finally { setBusy(false); }
  };

  if (enabled === undefined && !error) return <PageSkeleton />;

  return <div className="grid gap-4 px-2">
    <CardHeaderSection title={t("settings.title")} />
    <AppCard><AppCardContent className="flex flex-wrap items-center justify-between gap-4 p-5">
      <h2 className="font-semibold">{t("settings.publicAds")}</h2>
      {error && <p className="text-destructive" role="alert">{error}</p>}
      <AppButton disabled={enabled === undefined} loading={busy} onClick={toggle}>
        {t(enabled ? "settings.disableAds" : "settings.enableAds")}
      </AppButton>
    </AppCardContent></AppCard>
  </div>;
}

export function ProvidersPage() {
  const { currentUser } = useAuthState();
  return <ProvidersPanel admin={!!currentUser?.permissions?.includes("VIDEO_PROVIDER_UPDATE")} />;
}
