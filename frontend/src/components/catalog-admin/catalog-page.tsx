"use client";

import { PageSkeleton } from "@/components/shared/common/page-skeleton";

import { useEffect, useState, type BaseSyntheticEvent } from "react";
import { Plus } from "lucide-react";
import { z } from "zod";
import { CardHeaderSection } from "@/components/layout/card-header-section";
import { DataTableWithPagination, type TableColumn } from "@/components/shared/common/data-table";
import { DeleteConfirmationModal } from "@/components/shared/modal/delete-confirmation-modal";
import { EntityFormModal } from "@/components/shared/modal/entity-form-modal";
import { AppBadge, AppButton, AppInput, AppProgress, AppTextarea } from "@/components/custom";
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from "@/components/ui/dropdown-menu";
import { Label } from "@/components/ui/label";
import { showToast } from "@/components/shared/common/show-toast";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { useI18n } from "@/context/i18n-provider";
import type { Ad, Genre, Movie } from "@/catalog";
import { request, upload, type ImageCategory } from "./client";
import { SourceManager } from "./panels";

type Kind = "movies" | "genres" | "ads";
type Row = Movie | Genre | Ad;
type Asset = "poster" | "backdrop" | "thumbnail" | "banner" | "image";
const pages = { movies: ["MOVIE", "movies.title", "movies.entity"], genres: ["GENRE", "genres.title", "genres.entity"], ads: ["ADVERTISEMENT", "advertisements.title", "advertisements.entity"] };
const categories: Record<Asset, ImageCategory> = { poster: "posters", backdrop: "banners", thumbnail: "thumbnails", banner: "advertisements", image: "genres" };
const title = (row: Row) => "name" in row ? row.name : row.title;
const fieldClass = "grid gap-2 text-sm font-medium";

export function CatalogPage({ kind }: { kind: Kind }) {
  const { t, locale } = useI18n();
  const { currentUser } = useAuthState();
  const [domain, heading, entity] = pages[kind];
  const allowed = (action: string) => currentUser?.permissions?.includes(domain + "_" + action);
  const [rows, setRows] = useState<Row[]>([]);
  const [genres, setGenres] = useState<Genre[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [revision, reload] = useState(0);
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(15);
  const [sort, setSort] = useState<"asc" | "desc">("asc");
  const [editing, setEditing] = useState<Row | "new">();
  const [deleting, setDeleting] = useState<Row>();
  const [deleteBusy, setDeleteBusy] = useState(false);
  const [sourcing, setSourcing] = useState<Movie>();

  useEffect(() => {
    const controller = new AbortController();
    const init = { signal: controller.signal };
    Promise.all([request<Row[]>("/api/admin/" + kind, init), kind === "movies" ? request<Genre[]>("/api/genres", init) : []])
      .then(([items, available]) => { setRows(items); setGenres(available); setError(""); })
      .catch(problem => { if (!controller.signal.aborted) setError(problem.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [kind, revision]);

  const localizedTitle = (item: Row) => locale === "km"
    ? ("name" in item ? item.name_km : "title_km" in item ? item.title_km : null) || title(item)
    : title(item);
  const filtered = rows.filter(row => [title(row), localizedTitle(row)].some(value => value.toLowerCase().includes(search.trim().toLowerCase())))
    .sort((a, b) => localizedTitle(a).localeCompare(localizedTitle(b), locale) * (sort === "asc" ? 1 : -1));
  const totalPages = Math.ceil(filtered.length / pageSize);
  const currentPage = Math.min(page, Math.max(1, totalPages));
  const columns: TableColumn<Row>[] = [
    { key: "title", label: t(kind === "genres" ? "common.name" : "movies.fieldTitle"), sortable: true, render: localizedTitle },
    { key: "status", label: t("common.status"), render: row => "published" in row
      ? <AppBadge variant={row.published ? "default" : "secondary"}>{t(row.published ? "common.published" : "common.draft")}</AppBadge>
      : "enabled" in row ? <AppBadge variant={row.enabled ? "default" : "secondary"}>{t(row.enabled ? "common.enabled" : "common.disabled")}</AppBadge> : "—" },
    { key: "actions", label: t("common.actions"), render: row => <DropdownMenu>
      <DropdownMenuTrigger asChild><AppButton variant="ghost" size="sm">{t("common.actions")}</AppButton></DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        {"source_count" in row && currentUser?.permissions?.includes("VIDEO_SOURCE_VIEW") && <DropdownMenuItem onSelect={() => setSourcing(row)}>{t("player.sources")}</DropdownMenuItem>}
        {allowed("UPDATE") && <DropdownMenuItem onSelect={() => setEditing(row)}>{t("common.edit")}</DropdownMenuItem>}
        {allowed("DELETE") && <DropdownMenuItem onSelect={() => setDeleting(row)}>{t("common.delete")}</DropdownMenuItem>}
      </DropdownMenuContent>
    </DropdownMenu> },
  ];

  const remove = async () => {
    if (!deleting) return;
    setDeleteBusy(true);
    try {
      await request("/api/admin/" + kind + "/" + deleting.id, { method: "DELETE" });
      setDeleting(undefined);
      showToast.success(t("notifications.deleted"));
      reload(value => value + 1);
    } catch (problem) { showToast.error((problem as Error).message); }
    finally { setDeleteBusy(false); }
  };

  if (loading) return <PageSkeleton />;

  return <div className="flex flex-col gap-4 px-2">
    <CardHeaderSection title={t(heading)} searchPlaceholder={t("common.search")} searchValue={search}
      onSearchChange={event => { setSearch(event.target.value); setPage(1); }}
      buttonText={allowed("CREATE") ? t("common.new") : undefined} buttonIcon={<Plus />} openModal={allowed("CREATE") ? () => setEditing("new") : undefined} />
    {error && <p role="alert" className="text-destructive">{error}</p>}
    <DataTableWithPagination columns={columns} data={filtered.slice((currentPage - 1) * pageSize, currentPage * pageSize)}
      viewable={false} tableTitle={t(heading)} emptyMessage={t("common.empty")}
      totalElements={filtered.length} totalPages={totalPages} currentPage={currentPage} pageSize={pageSize}
      onPageSizeChange={size => { setPageSize(size); setPage(1); }} onPageChange={setPage}
      getRowKey={row => row.id} sortKey="title" sortOrder={sort} onSortChange={() => setSort(old => old === "asc" ? "desc" : "asc")} />
    {editing && <CatalogEditor row={editing === "new" ? undefined : editing} kind={kind} genres={genres} entity={t(entity)} onClose={() => setEditing(undefined)}
      onSaved={() => { setEditing(undefined); reload(value => value + 1); }} />}
    {sourcing && <SourceManager movie={sourcing}
      close={() => { setSourcing(undefined); reload(value => value + 1); }} />}
    {deleting && <DeleteConfirmationModal isOpen onClose={() => setDeleting(undefined)} onDelete={remove} isSubmitting={deleteBusy}
      title={t("dialogs.delete")} description={t("dialogs.deleteRecord")} itemName={localizedTitle(deleting)} />}
  </div>;
}

function CatalogEditor({ row, kind, genres, entity, onClose, onSaved }: {
  row?: Row; kind: Kind; genres: Genre[]; entity: string; onClose: () => void; onSaved: () => void;
}) {
  const { t } = useI18n();
  const { currentUser } = useAuthState();
  const canUpload = currentUser?.permissions?.includes("MEDIA_CREATE");
  const movie = kind === "movies" ? row as Movie | undefined : undefined;
  const genre = kind === "genres" ? row as Genre | undefined : undefined;
  const ad = kind === "ads" ? row as Ad | undefined : undefined;
  const [language, setLanguage] = useState<"en" | "km">("en");
  const [assets, setAssets] = useState<Partial<Record<Asset, string | null>>>({
    poster: movie?.poster, backdrop: movie?.backdrop, thumbnail: movie?.thumbnail, banner: ad?.banner, image: genre?.image,
  });
  const [progress, setProgress] = useState<Partial<Record<Asset, number>>>({});
  const [saving, setSaving] = useState(false);
  const [dirty, setDirty] = useState(false);
  const [error, setError] = useState("");
  const uploading = Object.keys(progress).length > 0;

  const label = (key: string, input: React.ReactNode) => <Label className={fieldClass}>{t(key)}{input}</Label>;
  const checkbox = (key: string, name: string, checked?: boolean) => <Label className="flex items-center gap-2">
    <input type="checkbox" name={name} defaultChecked={checked} />{t(key)}
  </Label>;
  const file = (asset: Asset, key: string) => <div className="grid gap-2">
    {canUpload && label(key, <AppInput type="file" accept="image/jpeg,image/png,image/webp" onChange={async event => {
      const chosen = event.target.files?.[0];
      event.target.value = "";
      if (!chosen) return;
      setProgress(old => ({ ...old, [asset]: 0 }));
      setError("");
      try {
        const path = await upload(chosen, categories[asset], value => setProgress(old => ({ ...old, [asset]: value })));
        setAssets(old => ({ ...old, [asset]: path }));
        setDirty(true);
      } catch (problem) { setError((problem as Error).message); }
      finally { setProgress(old => { const next = { ...old }; delete next[asset]; return next; }); }
    }} />)}
    {progress[asset] !== undefined && <AppProgress value={progress[asset]} aria-label={t("media.uploading")} />}
    {assets[asset] && <div className="flex items-center gap-3">
      {/* A direct URL serves decoded image bytes from the storage service. */}
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img src={assets[asset]} alt={t(key)} className="max-h-24 max-w-40 rounded-md object-contain" />
      <AppButton type="button" size="sm" variant="outline" onClick={() => { setAssets(old => ({ ...old, [asset]: null })); setDirty(true); }}>{t("common.remove")}</AppButton>
    </div>}
  </div>;

  async function save(event?: BaseSyntheticEvent) {
    event?.preventDefault();
    if (saving || uploading || !event) return;
    const form = new FormData(event.currentTarget);
    const payload: Record<string, unknown> = Object.fromEntries(Array.from(form).filter(([, value]) => typeof value === "string"));
    const required = (key: string, limit: number) => z.string().trim().min(1, t(key)).max(limit);
    let result;
    if (kind === "movies") {
      Object.assign(payload, assets, {
        genre_id: payload.genre_id ? Number(payload.genre_id) : null, release_year: Number(payload.release_year), rating: Number(payload.rating),
        featured: form.has("featured"), trending: form.has("trending"), published: form.has("published"),
      });
      result = z.object({
        title: required("validation.titleRequired", 200), synopsis: required("validation.synopsisRequired", 12000),
        release_year: z.number().int().min(1888).max(2200), rating: z.number().min(0).max(10),
      }).safeParse(payload);
    } else if (kind === "genres") {
      Object.assign(payload, { image: assets.image ?? "" });
      result = z.object({ name: required("validation.nameRequired", 80) }).safeParse(payload);
    } else {
      Object.assign(payload, { banner: assets.banner ?? null, enabled: form.has("enabled") });
      result = z.object({ title: required("validation.titleRequired", 150), slot_id: required("validation.slotRequired", 100) }).safeParse(payload);
    }
    if (!result.success) {
      setLanguage("en");
      setError(t("validation.correctFields") + " " + (result.error.issues[0]?.code === "too_small" && result.error.issues[0].minimum === 1 ? result.error.issues[0].message : ""));
      return;
    }
    setSaving(true);
    setError("");
    try {
      await request("/api/admin/" + kind + (row ? "/" + row.id : ""), { method: row ? "PUT" : "POST", body: JSON.stringify(payload) });
      showToast.success(t("notifications.saved"));
      onSaved();
    } catch (problem) { setError((problem as Error).message); }
    finally { setSaving(false); }
  }

  return <EntityFormModal isOpen onClose={onClose} isCreate={!row} entityName={entity} isSubmitting={saving || uploading} isDirty={dirty} error={error} onSubmit={save}>
    <fieldset disabled={saving} className="grid gap-4" onChange={() => setDirty(true)}>
      {<div className="flex gap-2" role="group" aria-label={t("common.contentLanguage")}>
        <AppButton type="button" size="sm" variant={language === "en" ? "default" : "outline"} aria-pressed={language === "en"} onClick={() => setLanguage("en")}>English</AppButton>
        <AppButton type="button" size="sm" variant={language === "km" ? "default" : "outline"} aria-pressed={language === "km"} onClick={() => setLanguage("km")}>ខ្មែរ</AppButton>
      </div>}
      {kind === "movies" && <>
        <div hidden={language !== "en"}><div className="grid gap-4">
          {label("movies.titleEn", <AppInput name="title" maxLength={200} defaultValue={movie?.title} required />)}
          {label("movies.synopsisEn", <AppTextarea name="synopsis" maxLength={12000} defaultValue={movie?.synopsis} required />)}
          {label("movies.summaryEn", <AppTextarea name="summary_en" maxLength={1000} defaultValue={movie?.summary_en ?? ""} />)}
        </div></div>
        <div hidden={language !== "km"}><div className="grid gap-4" lang="km">
          {label("movies.titleKm", <AppInput name="title_km" maxLength={200} defaultValue={movie?.title_km ?? ""} />)}
          {label("movies.synopsisKm", <AppTextarea name="synopsis_km" maxLength={12000} defaultValue={movie?.synopsis_km ?? ""} />)}
          {label("movies.summaryKm", <AppTextarea name="summary_km" maxLength={1000} defaultValue={movie?.summary_km ?? ""} />)}
        </div></div>
        <div className="grid gap-4 sm:grid-cols-3">
          {label("movies.releaseYear", <AppInput type="number" name="release_year" min={1888} max={2200} defaultValue={movie?.release_year ?? new Date().getFullYear()} />)}
          {label("movies.rating", <AppInput type="number" name="rating" min={0} max={10} step={0.1} defaultValue={movie?.rating ?? 0} />)}
          {label("genres.entity", <select name="genre_id" defaultValue={movie?.genre_id ?? ""} className="h-10 rounded-md border border-input bg-background px-3">
            <option value="">{t("genres.uncategorized")}</option>{genres.map(genre => <option key={genre.id} value={genre.id}>{genre.name}</option>)}
          </select>)}
        </div>
        <div className="grid gap-4 sm:grid-cols-3">{file("poster", "media.poster")}{file("backdrop", "media.banner")}{file("thumbnail", "media.thumbnail")}</div>
        {!movie && <p className="text-sm text-muted-foreground">{t("movies.draftHint")}</p>}
        <div className="flex flex-wrap gap-4">
          {checkbox("movies.featured", "featured", movie?.featured)}{checkbox("movies.trending", "trending", movie?.trending)}
          {checkbox("common.published", "published", movie?.published)}
        </div>
      </>}
      {kind === "genres" && <>
        <div hidden={language !== "en"}>{label("genres.nameEn", <AppInput name="name" maxLength={80} required defaultValue={genre?.name} />)}</div>
        <div hidden={language !== "km"} lang="km">{label("genres.nameKm", <AppInput name="name_km" maxLength={80} defaultValue={genre?.name_km ?? ""} />)}</div>
        {file("image", "media.image")}
      </>}
      {kind === "ads" && <>
        <div hidden={language !== "en"}>{label("movies.titleEn", <AppInput name="title" maxLength={150} required defaultValue={ad?.title} />)}</div>
        <div hidden={language !== "km"} lang="km">{label("movies.titleKm", <AppInput name="title_km" maxLength={150} defaultValue={ad?.title_km ?? ""} />)}</div>
        {label("advertisements.slot", <AppInput name="slot_id" maxLength={100} required defaultValue={ad?.slot_id} />)}
        {label("advertisements.placement", <select name="placement" defaultValue={ad?.placement ?? "header"} className="h-10 rounded-md border border-input bg-background px-3">
          {["header", "sidebar", "inline"].map(value => <option key={value} value={value}>{t("advertisements." + value)}</option>)}
        </select>)}
        {label("advertisements.destination", <AppInput type="url" name="target_url" defaultValue={ad?.target_url ?? ""} />)}
        {label("advertisements.script", <AppInput type="url" name="script_url" defaultValue={ad?.script_url ?? ""} />)}
        {file("banner", "media.banner")}{checkbox("common.enabled", "enabled", ad?.enabled)}
      </>}
    </fieldset>
  </EntityFormModal>;
}
