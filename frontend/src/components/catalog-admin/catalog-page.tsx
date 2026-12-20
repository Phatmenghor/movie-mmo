"use client";

import { canAccessAdmin } from "@/lib/access";

import { PageSkeleton } from "@/components/shared/common/page-skeleton";

import { useEffect, useState, type BaseSyntheticEvent } from "react";
import { Film, Edit, Plus, Trash } from "lucide-react";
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
  AppInput,
  AppProgress,
  AppSelect,
  AppTextarea,
} from "@/components/custom";
import { skipToken } from "@reduxjs/toolkit/query";
import { ActionButton } from "@/components/button/action-button";
import { RecordDetailModal } from "@/components/shared/common/row-detail";
import { DetailModal } from "@/components/shared/modal/detail-modal";
import { Label } from "@/components/ui/label";
import { showToast } from "@/components/shared/common/show-toast";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { useI18n } from "@/context/i18n-provider";
import {
  classificationFields,
  classificationKeys,
  type Category,
  type Classification,
  type ClassificationOptions,
  type Movie,
} from "@/catalog";
import { classificationText, movieClassifications } from "@/lib/localized-catalog";
import type { ListFilter, PaginationResponse } from "@/lib/api-contract";
import {
  useGetCategoryByIdQuery,
  useGetGroupByIdQuery,
  useGetMovieByIdQuery,
  useGetMovieTypeByIdQuery,
} from "@/redux/features/resource-details-api";
import { resolveImageUrl } from "@/lib/files";
import { upload } from "@/lib/media-client";
import { apiDelete, apiPost, apiPut } from "@/utils/axios/api";
import { useServerList } from "@/hooks/use-server-list";
import { getErrorMessage } from "@/lib/errors";
import { SourceManager } from "./panels";

type Kind = "movies" | "categories" | "movie-types" | "groups";
type Row = Movie | Category | Classification;
const pages = {
  movies: ["movies.title", "movies.entity"],
  categories: ["categories.title", "categories.entity"],
  "movie-types": ["movieTypes.title", "movieTypes.entity"],
  groups: ["groups.title", "groups.entity"],
};
const catalogFilters = {
  movies: { categoryId: ALL, movieTypeId: ALL, groupId: ALL },
  categories: {},
  "movie-types": {},
  groups: {},
};
const fieldClass = "grid gap-2 text-sm font-medium";

async function loadClassifications(
  endpoint: string,
  locale: string,
  signal: AbortSignal,
) {
  const rows: Classification[] = [];
  let pageNo = 1;
  let hasNext: boolean;
  do {
    const page = await apiPost<PaginationResponse<Classification>, ListFilter & { locale: string }>(
      "/api/v1/admin/" + endpoint + "/all",
      { pageNo, pageSize: 100, sortBy: "name", sortDirection: "ASC", locale },
      signal,
    );
    rows.push(...page.content);
    hasNext = page.hasNext;
    pageNo++;
  } while (hasNext);
  return rows;
}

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
  const [classifications, setClassifications] = useState<ClassificationOptions>({
    category: [], movieType: [], group: [],
  });
  const [viewing, setViewing] = useState<number>();
  const [editing, setEditing] = useState<Row | "new">();
  const [deleting, setDeleting] = useState<Row>();
  const [deleteBusy, setDeleteBusy] = useState(false);
  const [sourcing, setSourcing] = useState<Movie>();

  useEffect(() => {
    if (kind !== "movies") return;
    const controller = new AbortController();
    Promise.all([
      loadClassifications("categories", locale, controller.signal),
      loadClassifications("movie-types", locale, controller.signal),
      loadClassifications("groups", locale, controller.signal),
    ])
      .then(([category, movieType, group]) => {
        if (!controller.signal.aborted)
          setClassifications({ category, movieType, group });
      })
      .catch((problem) => {
        if (!controller.signal.aborted)
          showToast.error(getErrorMessage(problem));
      });
    return () => controller.abort();
  }, [kind, locale]);

  const localizedTitle = (item: Row) =>
    "name" in item ? classificationText(item, locale) : item.title;
  const isClassification = kind !== "movies";
  const columns: TableColumn<Row>[] = [
    {
      key: isClassification ? "name" : "title",
      label: t(isClassification ? "common.name" : "movies.fieldTitle"),
      sortable: true,
      render: localizedTitle,
    },
    ...(isClassification
      ? [{
          key: "status",
          label: t("common.status"),
          render: (row: Row) => "status" in row && (
            <AppBadge variant={row.status === "ACTIVE" ? "default" : "secondary"}>
              {t(row.status === "ACTIVE" ? "common.active" : "common.inactive")}
            </AppBadge>
          ),
        }]
      : []),
    {
      key: "actions",
      label: t("common.actions"),
      render: (row) => allowed && (
        <div className="flex items-center gap-2">
          {"title" in row && (
            <ActionButton
              icon={<Film className="h-4 w-4" />}
              tooltip={t("player.sources")}
              onClick={() => setSourcing(row)}
            />
          )}
          <ActionButton
            icon={<Edit className="h-4 w-4" />}
            tooltip={t("common.edit")}
            onClick={() => setEditing(row)}
          />
          <ActionButton
            icon={<Trash className="h-4 w-4" />}
            tooltip={t("common.delete")}
            variant="destructive"
            onClick={() => setDeleting(row)}
          />
        </div>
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
            {kind === "movies" && classificationKeys.map((key) => {
              const { adminFilter, labels } = classificationFields[key];
              return (
                <CustomSelect
                  key={key}
                  label=""
                  placeholder={t(labels + ".entity")}
                  value={list.filters[adminFilter]}
                  onValueChange={(value) => list.setFilter(adminFilter, value)}
                  options={[
                    { value: ALL, label: t(labels + ".all") },
                    ...classifications[key].map((item) => ({
                      value: String(item.id),
                      label: classificationText(item, locale),
                    })),
                  ]}
                />
              );
            })}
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
        onView={(row) => setViewing(row.id)}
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
      {viewing !== undefined && (
        <CatalogDetail
          kind={kind}
          id={viewing}
          onClose={() => setViewing(undefined)}
        />
      )}
      {editing && (
        <CatalogEditor
          row={editing === "new" ? undefined : editing}
          kind={kind}
          classifications={classifications}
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

function CatalogDetail({
  kind, id, onClose,
}: { kind: Kind; id: number; onClose: () => void }) {
  const { t, locale } = useI18n();
  const movie = useGetMovieByIdQuery(kind === "movies" ? id : skipToken);
  const category = useGetCategoryByIdQuery(kind === "categories" ? id : skipToken);
  const movieType = useGetMovieTypeByIdQuery(kind === "movie-types" ? id : skipToken);
  const group = useGetGroupByIdQuery(kind === "groups" ? id : skipToken);
  const query = { movies: movie, categories: category, "movie-types": movieType, groups: group }[kind];
  const data = query.currentData;
  const title = t("common.details");
  if (!data) {
    return (
      <DetailModal isOpen title={title} onClose={onClose}>
        {query.isError ? (
          <p role="alert" className="text-destructive">{t("errors.requestFailed")}</p>
        ) : <p role="status">{t("common.loading")}</p>}
      </DetailModal>
    );
  }
  const text = "category_id" in data ? movieClassifications(data, locale) : undefined;
  return (
    <RecordDetailModal
      data={text ? { ...data, category: text.category, movie_type: text.movieType, group: text.group } : data}
      title={title}
      onClose={onClose}
      hide={["category_id", "movie_type_id", "group_id", "category_km", "movie_type_km", "group_km"]}
      auditKeys={["created_at", "updated_at"]}
      fields={{
        labels: {
          category: t("categories.entity"),
          movie_type: t("movieTypes.entity"),
          group: t("groups.entity"),
          sort_order: t("classification.sortOrder"),
        },
      }}
    />
  );
}

function CatalogEditor({
  row,
  kind,
  classifications,
  entity,
  onClose,
  onSaved,
}: {
  row?: Row;
  kind: Kind;
  classifications: ClassificationOptions;
  entity: string;
  onClose: () => void;
  onSaved: () => void;
}) {
  const { t, locale } = useI18n();
  const { currentUser } = useAuthState();
  const canUpload = canAccessAdmin(currentUser);
  const movie = kind === "movies" ? (row as Movie | undefined) : undefined;
  const classification = row && "name" in row ? row : undefined;
  const category = kind === "categories" ? (classification as Category | undefined) : undefined;
  const movieClassification = movie ? movieClassifications(movie, locale) : undefined;
  const isClassification = kind !== "movies";
  const [language, setLanguage] = useState<"en" | "km">("en");
  const [image, setImage] = useState(category?.image_url ?? null);
  const [progress, setProgress] = useState<number>();
  const [saving, setSaving] = useState(false);
  const [dirty, setDirty] = useState(false);
  const [error, setError] = useState("");
  const uploading = progress !== undefined;

  const label = (key: string, input: React.ReactNode) => (
    <Label className={fieldClass}>
      {t(key)}
      {input}
    </Label>
  );
  const categoryImage = (
    <div className="grid gap-2">
      {canUpload &&
        label(
          "media.image",
          <AppInput
            type="file"
            accept="image/jpeg,image/png,image/webp"
            onChange={async (event) => {
              const chosen = event.target.files?.[0];
              event.target.value = "";
              if (!chosen) return;
              setProgress(0);
              setError("");
              try {
                const path = await upload(chosen, "genres", setProgress);
                setImage(path);
                setDirty(true);
              } catch (problem) {
                setError(getErrorMessage(problem));
              } finally {
                setProgress(undefined);
              }
            }}
          />,
        )}
      {progress !== undefined && (
        <AppProgress
          value={progress}
          aria-label={t("media.uploading")}
        />
      )}
      {image && (
        <div className="flex items-center gap-3">
          {/* A direct URL serves decoded image bytes from the storage service. */}
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            src={resolveImageUrl(image, "thumb")}
            alt={t("media.image")}
            className="max-h-24 max-w-40 rounded-md object-contain"
          />
          <AppButton
            type="button"
            size="sm"
            variant="outline"
            onClick={() => {
              setImage(null);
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
    const classificationId = (key: string) => {
      const value = string(key);
      return !value || value === "none" ? null : Number(value);
    };
    const optionalId = z.number().int().positive().nullable();
    const movieSchema = z.object({
      title: required("validation.titleRequired", 200),
      rating: z.number().min(0).max(10),
      category_id: optionalId,
      movie_type_id: optionalId,
      group_id: optionalId,
    });
    const classificationSchema = z.object({
      name: required("validation.nameRequired", 120),
      name_km: z.string().max(120),
      description: z.string().max(500),
      sort_order: z.number().int().min(-2147483648).max(2147483647),
      status: z.enum(["ACTIVE", "INACTIVE"]),
      image_url: z.string().max(255).optional(),
    });
    const result =
      kind === "movies"
        ? movieSchema.safeParse({
            title: string("title"),
            rating: Number(string("rating")),
            category_id: classificationId("category_id"),
            movie_type_id: classificationId("movie_type_id"),
            group_id: classificationId("group_id"),
          })
        : classificationSchema.safeParse({
            name: string("name"),
            name_km: string("name_km"),
            description: string("description"),
            sort_order: Number(string("sort_order")),
            status: string("status"),
            image_url: kind === "categories" ? (image ?? "") : undefined,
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
        {isClassification && (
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
        )}
        {kind === "movies" && (
          <>
            <div className="grid gap-4 sm:grid-cols-2">
              {label(
                "movies.fieldTitle",
                <AppInput
                  name="title"
                  maxLength={200}
                  defaultValue={movie?.title}
                  required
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
                  required
                />,
              )}
            </div>
            <div className="grid gap-4 sm:grid-cols-3">
              {classificationKeys.map((key) => {
                const { id, labels } = classificationFields[key];
                const current = movie?.[id];
                const options = classifications[key].map((item) => ({
                  value: String(item.id),
                  label: classificationText(item, locale),
                }));
                if (current != null && !classifications[key].some((item) => item.id === current)) {
                  options.push({
                    value: String(current),
                    label: movieClassification?.[key] || String(current),
                  });
                }
                return (
                  <div key={key} className={fieldClass}>
                    <Label htmlFor={id}>{t(labels + ".entity")}</Label>
                    <AppSelect
                      id={id}
                      name={id}
                      className="w-full max-w-none"
                      defaultValue={String(current ?? "none")}
                      onValueChange={() => setDirty(true)}
                      options={[{ value: "none", label: t("common.none") }, ...options]}
                    />
                  </div>
                );
              })}
            </div>
          </>
        )}
        {isClassification && (
          <>
            <div hidden={language !== "en"}>
              {label(
                "classification.nameEn",
                <AppInput
                  name="name"
                  maxLength={120}
                  required
                  defaultValue={classification?.name}
                />,
              )}
            </div>
            <div hidden={language !== "km"} lang="km">
              {label(
                "classification.nameKm",
                <AppInput
                  name="name_km"
                  maxLength={120}
                  defaultValue={classification?.name_km ?? ""}
                />,
              )}
            </div>
            {label(
              "common.description",
              <AppTextarea name="description" maxLength={500} defaultValue={classification?.description ?? ""} />,
            )}
            <div className="grid gap-4 sm:grid-cols-2">
              {label(
                "classification.sortOrder",
                <AppInput name="sort_order" type="number" defaultValue={classification?.sort_order ?? 0} />,
              )}
              <div className={fieldClass}>
                <Label htmlFor="classification-status">{t("common.status")}</Label>
                <AppSelect
                  id="classification-status"
                  name="status"
                  defaultValue={classification?.status ?? "ACTIVE"}
                  onValueChange={() => setDirty(true)}
                  options={[
                    { value: "ACTIVE", label: t("common.active") },
                    { value: "INACTIVE", label: t("common.inactive") },
                  ]}
                />
              </div>
            </div>
            {kind === "categories" && categoryImage}
          </>
        )}
      </fieldset>
    </EntityFormModal>
  );
}
