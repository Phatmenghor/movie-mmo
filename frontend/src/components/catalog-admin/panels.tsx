"use client";

import { canAccessAdmin } from "@/lib/access";

import { PageSkeleton } from "@/components/shared/common/page-skeleton";

import { useCallback, useEffect, useState } from "react";
import { Plus } from "lucide-react";
import {
  AppBadge,
  AppButton,
  AppCheckboxField,
  AppInput,
  AppSelect,
  AppTextarea,
} from "@/components/custom";
import { CardHeaderSection } from "@/components/layout/card-header-section";
import { DataTableWithPagination } from "@/components/shared/common/data-table";
import { DeleteConfirmationModal } from "@/components/shared/modal/delete-confirmation-modal";
import { EntityFormModal } from "@/components/shared/modal/entity-form-modal";
import { showToast } from "@/components/shared/common/show-toast";
import { Label } from "@/components/ui/label";
import { useI18n } from "@/context/i18n-provider";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { movieText } from "@/lib/localized-catalog";
import type { Movie, ProviderCode } from "@/catalog";
import { apiDelete, apiGet, apiPost, apiPut } from "@/utils/axios/api";
import type { ApiResponse } from "@/lib/api-contract";
import { axiosClientWithAuth } from "@/utils/axios";
import { getErrorMessage } from "@/lib/errors";

type Provider = {
  id: number;
  provider_code: ProviderCode;
  display_name: string;
  enabled: boolean;
  priority: number;
  manual_upload_enabled: boolean;
  auto_upload_available: boolean;
  connection_status: string;
  last_verified_at: string | null;
  health_status: string;
  last_error_code: string | null;
  last_checked_at: string | null;
  account_configured: boolean;
  allowed_origins?: string[];
  capabilities: {
    seek_resume: boolean;
    player_events: string;
    api_upload: boolean;
  };
};
type Source = {
  id: number;
  provider: ProviderCode;
  display_name: string;
  source_url: string;
  embed_url: string;
  priority: number;
  enabled: boolean;
  status: string;
  duration_seconds: number | null;
  last_checked_at: string | null;
};
type Validation = {
  valid: boolean;
  embed_url: string;
  verified?: boolean | null;
  title?: string;
};

const PREVIEW_SANDBOX =
  "allow-scripts allow-same-origin allow-presentation allow-popups allow-forms";
const field = "grid gap-2 text-sm font-medium";
const rowActions = "flex flex-wrap items-center gap-2";

export function ProvidersPanel({ admin }: { admin: boolean }) {
  const { t, formatDate, formatNumber } = useI18n();
  const [providers, setProviders] = useState<Provider[]>([]);
  const [editing, setEditing] = useState<Provider>();
  const [search, setSearch] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [testing, setTesting] = useState<number>();
  const load = useCallback(async (signal?: AbortSignal) => {
    const list = await apiGet<Provider[]>("/api/v1/admin/providers", signal);
    if (!signal?.aborted) setProviders(list);
  }, []);
  useEffect(() => {
    const controller = new AbortController();
    Promise.resolve()
      .then(() => load(controller.signal))
      .catch((problem) => {
        if (!controller.signal.aborted) setError(getErrorMessage(problem));
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [load]);

  async function test(provider: Provider) {
    setTesting(provider.id);
    try {
      const result = await apiPost<{ ok: boolean; code: string }>(
        "/api/v1/admin/providers/" + provider.id + "/test",
      );
      const text = t(result.ok ? "providers.success" : "providers.failure", {
        name: provider.display_name,
        code: result.code,
      });
      if (result.ok) showToast.success(text);
      else showToast.error(text);
      await load();
    } catch (problem) {
      showToast.error(getErrorMessage(problem));
    } finally {
      setTesting(undefined);
    }
  }
  if (loading) return <PageSkeleton />;

  const records = providers.filter((provider) =>
    provider.display_name.toLowerCase().includes(search.trim().toLowerCase()),
  );
  return (
    <section className="grid gap-4 px-2" aria-label={t("providers.title")}>
      <CardHeaderSection
        title={t("providers.title")}
        searchValue={search}
        searchPlaceholder={t("common.search")}
        onSearchChange={(event) => setSearch(event.target.value)}
      />
      <p className="text-sm text-muted-foreground">
        {t("providers.instructions")}
      </p>
      {error && (
        <p role="alert" className="text-destructive">
          {error}
        </p>
      )}
      <DataTableWithPagination
        data={records}
        getRowKey={(record) => record.id}
        currentPage={1}
        totalPages={1}
        onPageChange={() => undefined}
        viewable={false}
        showPagination={false}
        emptyMessage={t("common.empty")}
        columns={[
          {
            key: "provider",
            label: t("providers.provider"),
            render: (provider) => <strong>{provider.display_name}</strong>,
          },
          {
            key: "status",
            label: t("common.status"),
            render: (provider) => (
              <AppBadge variant={provider.enabled ? "default" : "secondary"}>
                {t(provider.enabled ? "common.enabled" : "common.disabled")}
              </AppBadge>
            ),
          },
          {
            key: "health",
            label: t("providers.health"),
            render: (provider) => (
              <AppBadge
                variant={
                  provider.health_status === "DOWN" ? "destructive" : "outline"
                }
              >
                {t("providers.states." + provider.health_status)}
              </AppBadge>
            ),
          },
          {
            key: "connection",
            label: t("providers.connection"),
            render: (provider) =>
              t("providers.states." + provider.connection_status),
          },
          {
            key: "priority",
            label: t("providers.priority"),
            render: (provider) => formatNumber(provider.priority),
          },
          {
            key: "checked",
            label: t("providers.lastCheck"),
            render: (provider) =>
              provider.last_checked_at
                ? formatDate(provider.last_checked_at, {
                    dateStyle: "short",
                    timeStyle: "short",
                  })
                : t("providers.never"),
          },
          {
            key: "actions",
            label: t("common.actions"),
            render: (provider) => (
              <div className={rowActions}>
                <AppButton
                  size="sm"
                  variant="outline"
                  onClick={() => setEditing(provider)}
                >
                  {t(admin ? "common.edit" : "common.details")}
                </AppButton>
                {admin && (
                  <AppButton
                    size="sm"
                    variant="ghost"
                    loading={testing === provider.id}
                    onClick={() => test(provider)}
                  >
                    {t("providers.test")}
                  </AppButton>
                )}
              </div>
            ),
          },
        ]}
      />
      {editing && (
        <ProviderEditor
          provider={editing}
          canEdit={admin}
          close={() => setEditing(undefined)}
          saved={async () => {
            setEditing(undefined);
            await load();
          }}
        />
      )}
    </section>
  );
}

function ProviderEditor({
  provider,
  canEdit,
  close,
  saved,
}: {
  provider: Provider;
  canEdit: boolean;
  close: () => void;
  saved: () => Promise<void>;
}) {
  const { t } = useI18n();
  const [dirty, setDirty] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  return (
    <EntityFormModal
      isOpen
      onClose={close}
      isCreate={false}
      entityName={t("providers.provider")}
      title={provider.display_name}
      isDirty={dirty && canEdit}
      isSubmitting={busy}
      error={error}
      onSubmit={async (event) => {
        event?.preventDefault();
        if (!canEdit || !event) return;
        const fields = new FormData(event.currentTarget);
        const priority = Number(fields.get("priority"));
        if (!Number.isInteger(priority) || priority < 1 || priority > 1000) {
          setError(t("validation.correctFields"));
          return;
        }
        const settings = {
          display_name: String(fields.get("name") ?? ""),
          enabled: fields.has("enabled"),
          priority,
          manual_upload_enabled: fields.has("manual"),
          allowed_origins:
            provider.provider_code === "PEERTUBE"
              ? String(fields.get("origins") ?? "")
                  .split("\n")
                  .map((line) => line.trim())
                  .filter(Boolean)
              : undefined,
        };
        setBusy(true);
        setError("");
        try {
          await apiPut<Provider, typeof settings>(
            "/api/v1/admin/providers/" + provider.id,
            settings,
          );
          showToast.success(t("notifications.saved"));
          await saved();
        } catch (problem) {
          setError(getErrorMessage(problem));
        } finally {
          setBusy(false);
        }
      }}
    >
      <fieldset
        className="grid gap-4"
        disabled={!canEdit || busy}
        onChange={() => setDirty(true)}
      >
        <Label className={field}>
          {t("common.name")}
          <AppInput
            name="name"
            maxLength={80}
            defaultValue={provider.display_name}
            required
          />
        </Label>
        <Label className={field}>
          {t("providers.priority")}
          <AppInput
            name="priority"
            type="number"
            min={1}
            max={1000}
            defaultValue={provider.priority}
          />
        </Label>
        <AppCheckboxField
          name="enabled"
          label={t("common.enabled")}
          defaultChecked={provider.enabled}
          disabled={!canEdit || busy}
          onChange={() => setDirty(true)}
          onLabel={t("common.enabled")}
          offLabel={t("common.disabled")}
        />
        <AppCheckboxField
          name="manual"
          label={t("providers.manualUpload")}
          defaultChecked={provider.manual_upload_enabled}
          disabled={!canEdit || busy}
          onChange={() => setDirty(true)}
          onLabel={t("common.enabled")}
          offLabel={t("common.disabled")}
        />
        {provider.provider_code === "PEERTUBE" && (
          <Label className={field}>
            {t("providers.instances")}
            <AppTextarea
              name="origins"
              rows={4}
              defaultValue={provider.allowed_origins?.join("\n")}
            />
          </Label>
        )}
        <p className="text-sm text-muted-foreground">
          {t(
            provider.account_configured
              ? "providers.account"
              : "providers.noAccount",
          )}{" "}
          · {t("providers.apiUpload")}{" "}
          {t(
            provider.auto_upload_available
              ? "providers.available"
              : "providers.unavailable",
          )}
        </p>
      </fieldset>
    </EntityFormModal>
  );
}

export function SourceManager({
  movie,
  close,
}: {
  movie: Movie;
  close: () => void;
}) {
  const { t, locale, formatNumber } = useI18n();
  const { currentUser } = useAuthState();
  const canManageSources = canAccessAdmin(currentUser);
  const [sources, setSources] = useState<Source[]>([]);
  const [providers, setProviders] = useState<Provider[]>([]);
  const [provider, setProvider] = useState<ProviderCode>("DAILYMOTION");
  const [url, setUrl] = useState("");
  const [name, setName] = useState("");
  const [uploading, setUploading] = useState(false);
  const [priority, setPriority] = useState("");
  const [preview, setPreview] = useState<string>();
  const [deleting, setDeleting] = useState<Source>();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const base = "/api/v1/admin/movies/" + movie.id + "/sources";
  const load = useCallback(
    async (signal?: AbortSignal) => {
      const list = await apiGet<Source[]>(base, signal);
      if (!signal?.aborted) setSources(list);
    },
    [base],
  );
  useEffect(() => {
    const controller = new AbortController();
    const init = { signal: controller.signal };
    Promise.resolve()
      .then(() =>
        Promise.all([
          load(controller.signal),
          canManageSources
            ? apiGet<Provider[]>("/api/v1/admin/providers", init.signal).then(
                (available) => {
                  if (!controller.signal.aborted) setProviders(available);
                },
              )
            : null,
        ]),
      )
      .catch((problem) => {
        if (!controller.signal.aborted) setError(getErrorMessage(problem));
      });
    return () => controller.abort();
  }, [load, canManageSources]);

  async function run(action: () => Promise<void>) {
    setBusy(true);
    setError("");
    try {
      await action();
      await load();
    } catch (problem) {
      setError(getErrorMessage(problem));
    } finally {
      setBusy(false);
    }
  }
  const validate = () =>
    run(async () => {
      const result = await apiPost<
        Validation,
        { provider: ProviderCode; url: string; check: boolean }
      >("/api/v1/admin/sources/validate", { provider, url, check: true });
      setPreview(result.embed_url);
      if (result.verified === false) showToast.error(t("player.unavailable"));
    });
  const add = () =>
    run(async () => {
      const input = {
        provider,
        url,
        display_name: name || undefined,
        priority: priority ? Number(priority) : undefined,
      };
      await apiPost<Source, typeof input>(base, input);
      setUrl("");
      setName("");
      setPriority("");
      setPreview(undefined);
      showToast.success(t("player.sourceAdded"));
    });
  const patch = (
    source: Source,
    body: Partial<Pick<Source, "priority" | "enabled" | "display_name">>,
  ) =>
    run(async () => {
      await apiPut<Source, typeof body>(base + "/" + source.id, body);
      showToast.success(t("notifications.saved"));
    });
  const verify = (source: Source) =>
    run(async () => {
      const result = await apiPost<{ verified: boolean | null }>(
        base + "/" + source.id + "/verify",
      );
      if (result.verified === false) showToast.error(t("player.unavailable"));
      else showToast.success(t("providers.verified"));
    });
  const selectedProvider = providers.find(
    (item) => item.provider_code === provider,
  );
  const uploadPage =
    provider === "DAILYMOTION"
      ? "https://www.dailymotion.com/partner"
      : provider === "RUMBLE"
        ? "https://rumble.com/upload"
        : selectedProvider?.allowed_origins?.[0]
          ? selectedProvider.allowed_origins[0] + "/videos/upload"
          : undefined;

  return (
    <section className="grid gap-4" aria-label={t("player.sources")}>
      <CardHeaderSection
        title={t("player.sources") + " · " + movieText(movie, locale).title}
        customAddNewButton={
          <AppButton variant="outline" onClick={close}>
            {t("common.close")}
          </AppButton>
        }
      />
      <p className="text-sm text-muted-foreground">
        {t("player.instructions")}
      </p>
      {error && (
        <p role="alert" className="text-destructive">
          {error}
        </p>
      )}
      <DataTableWithPagination
        data={sources}
        currentPage={1}
        totalPages={1}
        showPagination={false}
        onPageChange={() => undefined}
        viewable={false}
        emptyMessage={t("player.empty")}
        getRowKey={(source) => source.id}
        columns={[
          {
            key: "source",
            label: t("providers.provider"),
            render: (source) => (
              <div>
                <strong>{source.display_name}</strong>
                <div className="text-xs text-muted-foreground">
                  {source.provider}
                </div>
              </div>
            ),
          },
          {
            key: "status",
            label: t("common.status"),
            render: (source) => (
              <AppBadge variant={source.enabled ? "outline" : "secondary"}>
                {t("providers.states." + source.status)}
              </AppBadge>
            ),
          },
          {
            key: "priority",
            label: t("providers.priority"),
            render: (source) =>
              canManageSources ? (
                <AppInput
                  className="max-w-24"
                  type="number"
                  min={1}
                  max={1000}
                  defaultValue={source.priority}
                  disabled={busy}
                  aria-label={t("providers.priority")}
                  onBlur={(event) => {
                    const value = Number(event.target.value);
                    if (
                      value !== source.priority &&
                      value >= 1 &&
                      value <= 1000
                    )
                      void patch(source, { priority: value });
                  }}
                />
              ) : (
                formatNumber(source.priority)
              ),
          },
          {
            key: "actions",
            label: t("common.actions"),
            render: (source) => (
              <div className={rowActions}>
                {canManageSources && (
                  <>
                    <AppButton
                      size="sm"
                      variant="outline"
                      disabled={busy}
                      onClick={() =>
                        patch(source, { enabled: !source.enabled })
                      }
                    >
                      {t(source.enabled ? "common.disable" : "common.enable")}
                    </AppButton>
                    <AppButton
                      size="sm"
                      variant="outline"
                      disabled={busy}
                      onClick={() => verify(source)}
                    >
                      {t("player.verify")}
                    </AppButton>
                  </>
                )}
                <AppButton
                  size="sm"
                  variant="ghost"
                  onClick={() =>
                    setPreview(
                      preview === source.embed_url
                        ? undefined
                        : source.embed_url,
                    )
                  }
                >
                  {t(
                    preview === source.embed_url
                      ? "player.hidePreview"
                      : "player.preview",
                  )}
                </AppButton>
                {canManageSources && (
                  <AppButton
                    size="sm"
                    variant="destructive"
                    disabled={busy}
                    onClick={() => setDeleting(source)}
                  >
                    {t("common.remove")}
                  </AppButton>
                )}
              </div>
            ),
          },
        ]}
      />
      {deleting && (
        <DeleteConfirmationModal
          isOpen
          onClose={() => setDeleting(undefined)}
          title={t("player.confirmRemove")}
          description={t("dialogs.deleteRecord")}
          itemName={deleting.display_name}
          isSubmitting={busy}
          onDelete={() =>
            run(async () => {
              await apiDelete<Source>(base + "/" + deleting.id);
              setDeleting(undefined);
              showToast.success(t("player.sourceRemoved"));
            })
          }
        />
      )}
      {preview && (
        <iframe
          className="aspect-video w-full max-w-2xl rounded-xl border-0"
          title={t("player.preview")}
          src={preview + (preview.includes("/videos/embed/") ? "?api=0" : "")}
          sandbox={PREVIEW_SANDBOX}
          allow="fullscreen; picture-in-picture; encrypted-media"
          allowFullScreen
          referrerPolicy="strict-origin-when-cross-origin"
        />
      )}
      {canManageSources &&
        uploadPage &&
        selectedProvider?.enabled &&
        selectedProvider.manual_upload_enabled && (
          <AppButton variant="outline" asChild className="w-fit">
            <a href={uploadPage} target="_blank" rel="noopener noreferrer">
              {t("providers.manualUpload")} · {selectedProvider.display_name}
            </a>
          </AppButton>
        )}
      {canManageSources &&
        selectedProvider?.enabled &&
        selectedProvider.auto_upload_available && (
          <AppButton
            variant="outline"
            className="w-fit"
            onClick={() => {
              setError("");
              setUploading(true);
            }}
          >
            {t("providers.apiUpload")}
          </AppButton>
        )}
      {uploading && (
        <EntityFormModal
          isOpen
          onClose={() => {
            if (!busy) setUploading(false);
          }}
          isCreate
          entityName={t("player.video")}
          title={t("providers.apiUpload")}
          submitLabel={t("providers.send")}
          badge={null}
          isDirty
          isSubmitting={busy}
          error={error}
          onSubmit={async (event) => {
            event?.preventDefault();
            if (!event || busy) return;
            const fields = new FormData(event.currentTarget);
            const file = fields.get("file");
            if (
              !(file instanceof File) ||
              !file.size ||
              !String(fields.get("title")).trim()
            ) {
              setError(t("validation.correctFields"));
              return;
            }
            fields.set("provider", provider);
            fields.set("publicAccess", String(fields.has("publicAccess")));
            fields.set("forKids", String(fields.has("forKids")));
            setError("");
            setBusy(true);
            try {
              const response = await axiosClientWithAuth.post<
                ApiResponse<{ url: string }>
              >(base + "/upload", fields, { timeout: 9 * 60 * 1000 });
              setUrl(response.data.data.url);
              setUploading(false);
              showToast.success(t("providers.uploadAccepted"));
            } catch (problem) {
              setError(getErrorMessage(problem));
            } finally {
              setBusy(false);
            }
          }}
        >
          <div className="grid gap-4">
            <Label className={field}>
              {t("movies.fieldTitle")}
              <AppInput
                name="title"
                defaultValue={movieText(movie, locale).title}
                maxLength={120}
                required
              />
            </Label>
            <Label className={field}>
              {t("player.video")}
              <AppInput
                name="file"
                type="file"
                accept="video/mp4,video/webm,video/quicktime,video/x-matroska"
                required
              />
            </Label>
            <AppCheckboxField
              name="publicAccess"
              label={t("providers.publicAccess")}
              onLabel={t("common.enabled")}
              offLabel={t("common.disabled")}
            />
            {provider === "DAILYMOTION" && (
              <AppCheckboxField
                name="forKids"
                label={t("providers.forKids")}
                onLabel={t("common.enabled")}
                offLabel={t("common.disabled")}
              />
            )}
          </div>
        </EntityFormModal>
      )}
      {canManageSources && (
        <form
          className="grid gap-4 rounded-xl border bg-card p-4 sm:grid-cols-2"
          onSubmit={(event) => {
            event.preventDefault();
            void add();
          }}
        >
          <Label className={field}>
            {t("providers.provider")}
            <AppSelect
              value={provider}
              onValueChange={(value) => setProvider(value as ProviderCode)}
              options={providers.map((item) => ({
                value: item.provider_code,
                label: item.display_name,
                disabled: !item.enabled,
              }))}
            />
          </Label>
          <Label className={field}>
            {t("player.url")}
            <AppInput
              value={url}
              onChange={(event) => setUrl(event.target.value)}
              required
            />
          </Label>
          <Label className={field}>
            {t("common.name")}
            <AppInput
              maxLength={80}
              value={name}
              onChange={(event) => setName(event.target.value)}
            />
          </Label>
          <Label className={field}>
            {t("providers.priority")}
            <AppInput
              type="number"
              min={1}
              max={1000}
              value={priority}
              onChange={(event) => setPriority(event.target.value)}
            />
          </Label>
          <div className={rowActions}>
            <AppButton
              type="button"
              variant="outline"
              disabled={busy || !url.trim()}
              onClick={validate}
            >
              {t("player.validate")}
            </AppButton>
            <AppButton
              type="submit"
              disabled={busy || !url.trim()}
              leftIcon={<Plus />}
            >
              {t("player.add")}
            </AppButton>
          </div>
        </form>
      )}
    </section>
  );
}
