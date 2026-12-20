"use client";

import { canAccessAdmin } from "@/lib/access";

import { PageSkeleton } from "@/components/shared/common/page-skeleton";

import { useEffect, useState, type BaseSyntheticEvent } from "react";
import { Plus } from "lucide-react";
import { z } from "zod";
import { CardHeaderSection } from "@/components/layout/card-header-section";
import {
  DataTableWithPagination,
  type TableColumn,
} from "@/components/shared/common/data-table";
import { CustomSelect } from "@/components/shared/common/custom-select";
import { ALL } from "@/constants/filters";
import { DeleteConfirmationModal } from "@/components/shared/modal/delete-confirmation-modal";
import { EntityFormModal } from "@/components/shared/modal/entity-form-modal";
import {
  AppBadge,
  AppButton,
  AppCheckboxField,
  AppInput,
  AppProgress,
  AppSelect,
  AppTextarea,
} from "@/components/custom";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Label } from "@/components/ui/label";
import { showToast } from "@/components/shared/common/show-toast";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { useI18n } from "@/context/i18n-provider";
import type { Ad, Genre, Movie } from "@/catalog";
import { resolveImageUrl } from "@/lib/files";
import { upload, type ImageCategory } from "@/lib/media-client";
import { apiDelete, apiGet, apiPost, apiPut } from "@/utils/axios/api";
import { useServerList } from "@/hooks/use-server-list";
import { getErrorMessage } from "@/lib/errors";
import { SourceManager } from "./panels";

type Kind = "movies" | "genres" | "ads";
type Row = Movie | Genre | Ad;
type Asset = "poster" | "backdrop" | "thumbnail" | "banner" | "image";
const pages = {
  movies: ["movies.title", "movies.entity"],
  genres: ["genres.title", "genres.entity"],
  ads: ["advertisements.title", "advertisements.entity"],
};
const categories: Record<Asset, ImageCategory> = {
  poster: "posters",
  backdrop: "banners",
  thumbnail: "thumbnails",
  banner: "advertisements",
  image: "genres",
};
const title = (row: Row) => ("name" in row ? row.name : row.title);
const catalogFilters = {
  movies: { status: ALL, genreId: ALL },
  genres: {},
  ads: { status: ALL },
};
const fieldClass = "grid gap-2 text-sm font-medium";

export function CatalogPage({ kind }: { kind: Kind }) {
  const { t, locale } = useI18n();
  const { currentUser } = useAuthState();
  const [heading, entity] = pages[kind];
  const allowed = canAccessAdmin(currentUser);
  const endpoint = "/api/v1/admin/" + kind;
  const list = useServerList<Row>({
    endpoint: endpoint + "/all",
    locale,
    filters: catalogFilters[kind],
  });
  const [genres, setGenres] = useState<Genre[]>([]);
  const [editing, setEditing] = useState<Row | "new">();
  const [deleting, setDeleting] = useState<Row>();
  const [deleteBusy, setDeleteBusy] = useState(false);
  const [sourcing, setSourcing] = useState<Movie>();

  useEffect(() => {
    if (kind !== "movies") return;
    const controller = new AbortController();
    apiGet<Genre[]>("/api/v1/genres", controller.signal)
      .then(setGenres)
      .catch((problem) => {
        if (!controller.signal.aborted)
          showToast.error(getErrorMessage(problem));
      });
    return () => controller.abort();
  }, [kind]);

  const localizedTitle = (item: Row) =>
    locale === "km"
      ? ("name" in item ? item.name_km : item.title_km) || title(item)
      : title(item);
  const columns: TableColumn<Row>[] = [
    {
      key: "title",
      label: t(kind === "genres" ? "common.name" : "movies.fieldTitle"),
      sortable: true,
      render: localizedTitle,
    },
    {
      key: "status",
      label: t("common.status"),
      render: (row) =>
        "published" in row ? (
          <AppBadge variant={row.published ? "default" : "secondary"}>
            {t(row.published ? "common.published" : "common.draft")}
          </AppBadge>
        ) : "enabled" in row ? (
          <AppBadge variant={row.enabled ? "default" : "secondary"}>
            {t(row.enabled ? "common.enabled" : "common.disabled")}
          </AppBadge>
        ) : (
          "—"
        ),
    },
    {
      key: "actions",
      label: t("common.actions"),
      render: (row) => (
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <AppButton variant="ghost" size="sm">
              {t("common.actions")}
            </AppButton>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end">
            {"source_count" in row &&
              allowed && (
                <DropdownMenuItem onSelect={() => setSourcing(row)}>
                  {t("player.sources")}
                </DropdownMenuItem>
              )}
            {allowed && (
              <DropdownMenuItem onSelect={() => setEditing(row)}>
                {t("common.edit")}
              </DropdownMenuItem>
            )}
            {allowed && (
              <DropdownMenuItem onSelect={() => setDeleting(row)}>
                {t("common.delete")}
              </DropdownMenuItem>
            )}
          </DropdownMenuContent>
        </DropdownMenu>
      ),
    },
  ];

  const remove = async () => {
    if (!deleting) return;
    setDeleteBusy(true);
    try {
      await apiDelete<Row>(endpoint + "/" + deleting.id);
      setDeleting(undefined);
      showToast.success(t("notifications.deleted"));
      void list.reload();
    } catch (problem) {
      showToast.error(getErrorMessage(problem));
    } finally {
      setDeleteBusy(false);
    }
  };

  if (list.loading && !list.data && !list.search) return <PageSkeleton />;

  const statusOptions =
    kind === "movies"
      ? [
          { value: "PUBLISHED", label: t("common.published") },
          { value: "DRAFT", label: t("common.draft") },
        ]
      : [
          { value: "ENABLED", label: t("common.enabled") },
          { value: "DISABLED", label: t("common.disabled") },
        ];
  return (
    <div className="flex flex-col gap-4 px-2">
      <CardHeaderSection
        title={t(heading)}
        searchPlaceholder={t("common.search")}
        searchValue={list.search}
        onSearchChange={(event) => list.setSearch(event.target.value)}
        {...list.headerProps}
        customSelect={
          <>
            {kind !== "genres" && (
              <CustomSelect
                label=""
                placeholder={t("common.status")}
                value={list.filters.status}
                onValueChange={(value) => list.setFilter("status", value)}
                options={[
                  { value: ALL, label: t("common.all") },
                  ...statusOptions,
                ]}
              />
            )}
            {kind === "movies" && (
              <CustomSelect
                label=""
                placeholder={t("genres.entity")}
                value={list.filters.genreId}
                onValueChange={(value) => list.setFilter("genreId", value)}
                options={[
                  { value: ALL, label: t("genres.all") },
                  ...genres.map((genre) => ({
                    value: String(genre.id),
                    label: localizedTitle(genre),
                  })),
                ]}
              />
            )}
          </>
        }
        buttonText={allowed ? t("common.new") : undefined}
        buttonIcon={<Plus />}
        openModal={allowed ? () => setEditing("new") : undefined}
      />
      {list.error && (
        <p role="alert" className="text-destructive">
          {list.error}
        </p>
      )}
      <DataTableWithPagination
        columns={columns}
        data={list.items}
        loading={list.loading}
        viewable={false}
        tableTitle={t(heading)}
        emptyMessage={t("common.empty")}
        totalElements={list.totalElements}
        totalPages={list.totalPages}
        currentPage={list.page}
        pageSize={list.pageSize}
        onPageSizeChange={list.setPageSize}
        onPageChange={list.setPage}
        getRowKey={(row) => row.id}
        {...list.sortProps}
      />
      {editing && (
        <CatalogEditor
          row={editing === "new" ? undefined : editing}
          kind={kind}
          genres={genres}
          entity={t(entity)}
          onClose={() => setEditing(undefined)}
          onSaved={() => {
            setEditing(undefined);
            void list.reload();
          }}
        />
      )}
      {sourcing && (
        <SourceManager
          movie={sourcing}
          close={() => {
            setSourcing(undefined);
            void list.reload();
          }}
        />
      )}
      {deleting && (
        <DeleteConfirmationModal
          isOpen
          onClose={() => setDeleting(undefined)}
          onDelete={remove}
          isSubmitting={deleteBusy}
          title={t("dialogs.delete")}
          description={t("dialogs.deleteRecord")}
          itemName={localizedTitle(deleting)}
        />
      )}
    </div>
  );
}

function CatalogEditor({
  row,
  kind,
  genres,
  entity,
  onClose,
  onSaved,
}: {
  row?: Row;
  kind: Kind;
  genres: Genre[];
  entity: string;
  onClose: () => void;
  onSaved: () => void;
}) {
  const { t } = useI18n();
  const { currentUser } = useAuthState();
  const canUpload = canAccessAdmin(currentUser);
  const movie = kind === "movies" ? (row as Movie | undefined) : undefined;
  const genre = kind === "genres" ? (row as Genre | undefined) : undefined;
  const ad = kind === "ads" ? (row as Ad | undefined) : undefined;
  const [language, setLanguage] = useState<"en" | "km">("en");
  const [assets, setAssets] = useState<Partial<Record<Asset, string | null>>>({
    poster: movie?.poster,
    backdrop: movie?.backdrop,
    thumbnail: movie?.thumbnail,
    banner: ad?.banner,
    image: genre?.image,
  });
  const [progress, setProgress] = useState<Partial<Record<Asset, number>>>({});
  const [saving, setSaving] = useState(false);
  const [dirty, setDirty] = useState(false);
  const [error, setError] = useState("");
  const uploading = Object.keys(progress).length > 0;

  const label = (key: string, input: React.ReactNode) => (
    <Label className={fieldClass}>
      {t(key)}
      {input}
    </Label>
  );
  const checkbox = (key: string, name: string, checked?: boolean) => (
    <AppCheckboxField
      name={name}
      label={t(key)}
      defaultChecked={checked}
      disabled={saving}
      onChange={() => setDirty(true)}
      onLabel={t("common.enabled")}
      offLabel={t("common.disabled")}
    />
  );
  const file = (asset: Asset, key: string) => (
    <div className="grid gap-2">
      {canUpload &&
        label(
          key,
          <AppInput
            type="file"
            accept="image/jpeg,image/png,image/webp"
            onChange={async (event) => {
              const chosen = event.target.files?.[0];
              event.target.value = "";
              if (!chosen) return;
              setProgress((old) => ({ ...old, [asset]: 0 }));
              setError("");
              try {
                const path = await upload(chosen, categories[asset], (value) =>
                  setProgress((old) => ({ ...old, [asset]: value })),
                );
                setAssets((old) => ({ ...old, [asset]: path }));
                setDirty(true);
              } catch (problem) {
                setError(getErrorMessage(problem));
              } finally {
                setProgress((old) => {
                  const next = { ...old };
                  delete next[asset];
                  return next;
                });
              }
            }}
          />,
        )}
      {progress[asset] !== undefined && (
        <AppProgress
          value={progress[asset]}
          aria-label={t("media.uploading")}
        />
      )}
      {assets[asset] && (
        <div className="flex items-center gap-3">
          {/* A direct URL serves decoded image bytes from the storage service. */}
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            src={resolveImageUrl(assets[asset], "thumb")}
            alt={t(key)}
            className="max-h-24 max-w-40 rounded-md object-contain"
          />
          <AppButton
            type="button"
            size="sm"
            variant="outline"
            onClick={() => {
              setAssets((old) => ({ ...old, [asset]: null }));
              setDirty(true);
            }}
          >
            {t("common.remove")}
          </AppButton>
        </div>
      )}
    </div>
  );

  async function save(event?: BaseSyntheticEvent) {
    event?.preventDefault();
    if (saving || uploading || !event) return;
    const form = new FormData(event.currentTarget);
    const string = (key: string) => String(form.get(key) ?? "");
    const required = (key: string, limit: number) =>
      z.string().trim().min(1, t(key)).max(limit);
    const movieSchema = z.object({
      title: required("validation.titleRequired", 200),
      synopsis: required("validation.synopsisRequired", 12000),
      title_km: z.string().max(200),
      synopsis_km: z.string().max(12000),
      summary_en: z.string().max(1000),
      summary_km: z.string().max(1000),
      release_year: z.number().int().min(1888).max(2200),
      rating: z.number().min(0).max(10),
      genre_id: z.number().int().positive().nullable(),
      featured: z.boolean(),
      trending: z.boolean(),
      published: z.boolean(),
      poster: z.string().nullable(),
      backdrop: z.string().nullable(),
      thumbnail: z.string().nullable(),
    });
    const genreSchema = z.object({
      name: required("validation.nameRequired", 80),
      name_km: z.string().max(80),
      image: z.string(),
    });
    const adSchema = z.object({
      title: required("validation.titleRequired", 150),
      title_km: z.string().max(150),
      slot_id: required("validation.slotRequired", 100),
      placement: z.enum(["header", "sidebar", "inline"]),
      target_url: z.string(),
      script_url: z.string(),
      banner: z.string().nullable(),
      enabled: z.boolean(),
    });
    const result =
      kind === "movies"
        ? movieSchema.safeParse({
            title: string("title"),
            synopsis: string("synopsis"),
            title_km: string("title_km"),
            synopsis_km: string("synopsis_km"),
            summary_en: string("summary_en"),
            summary_km: string("summary_km"),
            release_year: Number(string("release_year")),
            rating: Number(string("rating")),
            genre_id:
              string("genre_id") === "none" ? null : Number(string("genre_id")),
            featured: form.has("featured"),
            trending: form.has("trending"),
            published: form.has("published"),
            poster: assets.poster ?? null,
            backdrop: assets.backdrop ?? null,
            thumbnail: assets.thumbnail ?? null,
          })
        : kind === "genres"
          ? genreSchema.safeParse({
              name: string("name"),
              name_km: string("name_km"),
              image: assets.image ?? "",
            })
          : adSchema.safeParse({
              title: string("title"),
              title_km: string("title_km"),
              slot_id: string("slot_id"),
              placement: string("placement"),
              target_url: string("target_url"),
              script_url: string("script_url"),
              banner: assets.banner ?? null,
              enabled: form.has("enabled"),
            });
    if (!result.success) {
      setLanguage("en");
      setError(
        t("validation.correctFields") +
          " " +
          (result.error.issues[0]?.code === "too_small" &&
          result.error.issues[0].minimum === 1
            ? result.error.issues[0].message
            : ""),
      );
      return;
    }
    setSaving(true);
    setError("");
    try {
      const endpoint = "/api/v1/admin/" + kind;
      if (row)
        await apiPut<Row, typeof result.data>(
          endpoint + "/" + row.id,
          result.data,
        );
      else await apiPost<Row, typeof result.data>(endpoint, result.data);
      showToast.success(t("notifications.saved"));
      onSaved();
    } catch (problem) {
      setError(getErrorMessage(problem));
    } finally {
      setSaving(false);
    }
  }

  return (
    <EntityFormModal
      isOpen
      onClose={onClose}
      isCreate={!row}
      entityName={entity}
      isSubmitting={saving || uploading}
      isDirty={dirty}
      error={error}
      onSubmit={save}
    >
      <fieldset
        disabled={saving}
        className="grid gap-4"
        onChange={() => setDirty(true)}
      >
        {
          <div
            className="flex gap-2"
            role="group"
            aria-label={t("common.contentLanguage")}
          >
            <AppButton
              type="button"
              size="sm"
              variant={language === "en" ? "default" : "outline"}
              aria-pressed={language === "en"}
              onClick={() => setLanguage("en")}
            >
              English
            </AppButton>
            <AppButton
              type="button"
              size="sm"
              variant={language === "km" ? "default" : "outline"}
              aria-pressed={language === "km"}
              onClick={() => setLanguage("km")}
            >
              ខ្មែរ
            </AppButton>
          </div>
        }
        {kind === "movies" && (
          <>
            <div hidden={language !== "en"}>
              <div className="grid gap-4">
                {label(
                  "movies.titleEn",
                  <AppInput
                    name="title"
                    maxLength={200}
                    defaultValue={movie?.title}
                    required
                  />,
                )}
                {label(
                  "movies.synopsisEn",
                  <AppTextarea
                    name="synopsis"
                    maxLength={12000}
                    defaultValue={movie?.synopsis}
                    required
                  />,
                )}
                {label(
                  "movies.summaryEn",
                  <AppTextarea
                    name="summary_en"
                    maxLength={1000}
                    defaultValue={movie?.summary_en ?? ""}
                  />,
                )}
              </div>
            </div>
            <div hidden={language !== "km"}>
              <div className="grid gap-4" lang="km">
                {label(
                  "movies.titleKm",
                  <AppInput
                    name="title_km"
                    maxLength={200}
                    defaultValue={movie?.title_km ?? ""}
                  />,
                )}
                {label(
                  "movies.synopsisKm",
                  <AppTextarea
                    name="synopsis_km"
                    maxLength={12000}
                    defaultValue={movie?.synopsis_km ?? ""}
                  />,
                )}
                {label(
                  "movies.summaryKm",
                  <AppTextarea
                    name="summary_km"
                    maxLength={1000}
                    defaultValue={movie?.summary_km ?? ""}
                  />,
                )}
              </div>
            </div>
            <div className="grid gap-4 sm:grid-cols-3">
              {label(
                "movies.releaseYear",
                <AppInput
                  type="number"
                  name="release_year"
                  min={1888}
                  max={2200}
                  defaultValue={movie?.release_year ?? new Date().getFullYear()}
                />,
              )}
              {label(
                "movies.rating",
                <AppInput
                  type="number"
                  name="rating"
                  min={0}
                  max={10}
                  step={0.1}
                  defaultValue={movie?.rating ?? 0}
                />,
              )}
              <div className={fieldClass}>
                <Label htmlFor="movie-genre">{t("genres.entity")}</Label>
                <AppSelect
                  id="movie-genre"
                  name="genre_id"
                  className="w-full max-w-none"
                  defaultValue={String(movie?.genre_id ?? "none")}
                  onValueChange={() => setDirty(true)}
                  options={[
                    { value: "none", label: t("genres.uncategorized") },
                    ...genres.map((genre) => ({
                      value: String(genre.id),
                      label: genre.name,
                    })),
                  ]}
                />
              </div>
            </div>
            <div className="grid gap-4 sm:grid-cols-3">
              {file("poster", "media.poster")}
              {file("backdrop", "media.banner")}
              {file("thumbnail", "media.thumbnail")}
            </div>
            {!movie && (
              <p className="text-sm text-muted-foreground">
                {t("movies.draftHint")}
              </p>
            )}
            <div className="flex flex-wrap gap-4">
              {checkbox("movies.featured", "featured", movie?.featured)}
              {checkbox("movies.trending", "trending", movie?.trending)}
              {checkbox("common.published", "published", movie?.published)}
            </div>
          </>
        )}
        {kind === "genres" && (
          <>
            <div hidden={language !== "en"}>
              {label(
                "genres.nameEn",
                <AppInput
                  name="name"
                  maxLength={80}
                  required
                  defaultValue={genre?.name}
                />,
              )}
            </div>
            <div hidden={language !== "km"} lang="km">
              {label(
                "genres.nameKm",
                <AppInput
                  name="name_km"
                  maxLength={80}
                  defaultValue={genre?.name_km ?? ""}
                />,
              )}
            </div>
            {file("image", "media.image")}
          </>
        )}
        {kind === "ads" && (
          <>
            <div hidden={language !== "en"}>
              {label(
                "movies.titleEn",
                <AppInput
                  name="title"
                  maxLength={150}
                  required
                  defaultValue={ad?.title}
                />,
              )}
            </div>
            <div hidden={language !== "km"} lang="km">
              {label(
                "movies.titleKm",
                <AppInput
                  name="title_km"
                  maxLength={150}
                  defaultValue={ad?.title_km ?? ""}
                />,
              )}
            </div>
            {label(
              "advertisements.slot",
              <AppInput
                name="slot_id"
                maxLength={100}
                required
                defaultValue={ad?.slot_id}
              />,
            )}
            <div className={fieldClass}>
              <Label htmlFor="advertisement-placement">
                {t("advertisements.placement")}
              </Label>
              <AppSelect
                id="advertisement-placement"
                name="placement"
                className="w-full max-w-none"
                defaultValue={ad?.placement ?? "header"}
                onValueChange={() => setDirty(true)}
                options={["header", "sidebar", "inline"].map((value) => ({
                  value,
                  label: t("advertisements." + value),
                }))}
              />
            </div>
            {label(
              "advertisements.destination",
              <AppInput
                type="url"
                name="target_url"
                defaultValue={ad?.target_url ?? ""}
              />,
            )}
            {label(
              "advertisements.script",
              <AppInput
                type="url"
                name="script_url"
                defaultValue={ad?.script_url ?? ""}
              />,
            )}
            {file("banner", "media.banner")}
            {checkbox("common.enabled", "enabled", ad?.enabled)}
          </>
        )}
      </fieldset>
    </EntityFormModal>
  );
}
