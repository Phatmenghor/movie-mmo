/* RowDetail: the eye action. Opens a dialog listing every field of a record, formatted for reading. */
"use client";

import { translator, type Locale } from "@/i18n";
import { useI18n, useOptionalI18n } from "@/context/i18n-provider";
import { useState, type ReactNode } from "react";
import { Eye } from "lucide-react";
import { ActionButton } from "@/components/button/action-button";
import { AppImage } from "@/components/custom/app-image";
import {
  AuditSection,
  DetailItem,
  DetailModal,
  DetailSection,
  DetailStatusPill,
} from "@/components/shared/modal/detail-modal";
import type { AppModalSize } from "@/components/custom/app-modal";
import { dateTimeFormat } from "@/utils/date/date-time-format";

const HIDDEN_KEYS = new Set([
  "password",
  "version",
  "isDeleted",
  "deletedAt",
  "deletedBy",
  "passwordHash",
  "tokenHash",
  "authority",
]);
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const AUDIT_KEYS = ["createdAt", "createdBy", "updatedAt", "updatedBy"];
const ISO_DATE = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/;
const URL_RE = /^https?:\/\/\S+$/i;
const IMAGE_FIELD = /^(poster|image|thumbnail|cover|backdrop|banner|avatar|photo|icon)(?:_?url)?$/i;
const IMAGE_PATH = /\.(avif|gif|jpe?g|png|svg|webp|bmp|ico)(?:[?#]|$)/i;
const STORED_IMAGE_PATH = /^(?:\/media\/files\/|\/api\/v1\/public\/files\/)/;
/** Fields that are long-form content: always full width. */
const WIDE_KEYS = new Set([
  "description",
  "shortDescription",
  "seoDescription",
  "introContent",
  "details",
  "value",
  "definition",
  "presetOptions",
  "message",
  "adminNote",
]);
const CONDITION_KEYS = new Set(["status", "action", "entityType"]);
const LABELS: Record<string, string> = {
  lastLoginAt: "Last sign-in",
  actorEmail: "Actor",
  engineCode: "Engine",
  categoryName: "Category",
  implementedTools: "Live tools",
  plannedTools: "Planned tools",
};

const humanize = (key: string) =>
  LABELS[key] ??
  key
    .replace(/([a-z0-9])([A-Z])/g, "$1 $2")
    .replace(/[_-]+/g, " ")
    .replace(/^./, (c) => c.toUpperCase());

const TEXT_TONE: Record<string, string> = {
  ACTIVE: "text-emerald-700 dark:text-emerald-400",
  READY: "text-emerald-700 dark:text-emerald-400",
  IMPLEMENTED: "text-emerald-700 dark:text-emerald-400",
  TESTED: "text-emerald-700 dark:text-emerald-400",
  CREATE: "text-emerald-700 dark:text-emerald-400",
  LOGIN: "text-blue-700 dark:text-blue-400",
  UPDATE: "text-amber-700 dark:text-amber-400",
  PLANNED: "text-amber-700 dark:text-amber-400",
  DRAFT: "text-amber-700 dark:text-amber-400",
  DELETE: "text-destructive",
  FAILED: "text-destructive",
  BLOCKED: "text-destructive",
  PENDING: "text-amber-700 dark:text-amber-400",
  APPROVED: "text-blue-700 dark:text-blue-400",
  REJECTED: "text-destructive",
  DONE: "text-emerald-700 dark:text-emerald-400",
  INACTIVE: "text-muted-foreground",
  DISABLED: "text-muted-foreground",
};

function ConditionText({
  children,
  tone,
}: {
  children: ReactNode;
  tone?: string;
}) {
  return (
    <span className={`font-semibold ${tone ?? "text-foreground"}`}>
      {children}
    </span>
  );
}

function CodeBlock({ text }: { text: string }) {
  return (
    <pre
      data-testid="code-block"
      className="max-h-72 overflow-auto whitespace-pre-wrap break-words font-mono text-xs leading-relaxed text-foreground"
    >
      {text}
    </pre>
  );
}

function tryJson(v: string): unknown | undefined {
  const t = v.trim();
  if (!(t.startsWith("{") || t.startsWith("["))) return undefined;
  try {
    return JSON.parse(t);
  } catch {
    return undefined;
  }
}

/** Formats one field. `wide` = give it the full modal width. */
export function formatValue(
  key: string,
  value: unknown,
  locale: Locale = "en",
): { node: ReactNode; wide: boolean } {
  const t = translator(locale);
  if (value === null || value === undefined || value === "")
    return { node: null, wide: false };
  if (typeof value === "boolean") {
    return {
      node: (
        <ConditionText
          tone={
            value
              ? "text-emerald-700 dark:text-emerald-400"
              : "text-muted-foreground"
          }
        >
          {t(value ? "common.yes" : "common.no")}
        </ConditionText>
      ),
      wide: false,
    };
  }
  if (typeof value === "number")
    return { node: value.toLocaleString(locale), wide: false };
  if (typeof value === "string") {
    if (key === "status")
      return { node: <DetailStatusPill status={value} />, wide: false };
    if (CONDITION_KEYS.has(key))
      return {
        node: (
          <ConditionText tone={TEXT_TONE[value.toUpperCase()]}>
            {value}
          </ConditionText>
        ),
        wide: false,
      };
    if (ISO_DATE.test(value))
      return { node: dateTimeFormat(value), wide: false };
    if (
      IMAGE_FIELD.test(key) || STORED_IMAGE_PATH.test(value)
    ) {
      return {
        node: (
          <AppImage
            src={value}
            alt={humanize(key)}
            size="medium"
            frameClassName="h-28 w-48"
          />
        ),
        wide: false,
      };
    }
    if (URL_RE.test(value))
      return {
        node: (
          <a
            href={value}
            target="_blank"
            rel="noopener noreferrer"
            className="break-all text-primary hover:underline"
          >
            {value}
          </a>
        ),
        wide: value.length > 60,
      };
    const json = tryJson(value);
    if (json !== undefined)
      return {
        node: <CodeBlock text={JSON.stringify(json, null, 2)} />,
        wide: true,
      };
    if (WIDE_KEYS.has(key) || value.length > 80 || value.includes("\n")) {
      return {
        node: (
          <p className="whitespace-pre-wrap break-words text-sm leading-relaxed text-foreground">
            {value}
          </p>
        ),
        wide: true,
      };
    }
    return { node: <span className="break-words">{value}</span>, wide: false };
  }
  if (
    Array.isArray(value) &&
    value.every((v) => typeof v !== "object" || v === null)
  ) {
    return value.length
      ? { node: value.join(", "), wide: value.join(", ").length > 80 }
      : {
          node: (
            <span className="text-muted-foreground">{t("common.none")}</span>
          ),
          wide: false,
        };
  }
  return {
    node: <CodeBlock text={JSON.stringify(value, null, 2)} />,
    wide: true,
  };
}

/** Picks the modal width from the content: nested data / long text / many fields get more room. */
export function detailSizeFor(entries: [string, unknown][]): AppModalSize {
  const nested =
    entries.some(([, v]) => typeof v === "object" && v !== null) ||
    entries.some(([, v]) => typeof v === "string" && tryJson(v) !== undefined);
  const long = entries.some(([, v]) => typeof v === "string" && v.length > 160);
  if (nested) return "full";
  if (long || entries.length > 10) return "3xl";
  return "2xl";
}

/** Controlled record detail dialog (Information + Audit sections). Used by RowDetail and by pages that load the record first. */
/** Per-page tweaks to the Information section: custom value rendering, labels, and fields moved to the end. */
export type DetailFields = {
  render?: Record<string, (value: unknown) => ReactNode>;
  labels?: Record<string, string>;
  last?: string[];
};

export function RecordDetailModal({
  data,
  title,
  onClose,
  onEdit,
  hide = [],
  auditKeys = AUDIT_KEYS,
  extra,
  fields,
}: {
  data: unknown;
  title: string;
  onClose: () => void;
  onEdit?: () => void;
  hide?: string[];
  auditKeys?: string[];
  /** Page-specific section shown after Information (e.g. a history table). */ extra?: ReactNode;
  fields?: DetailFields;
}) {
  const { t, locale } = useI18n();
  if (!data || typeof data !== "object") return null;
  const record = data as Record<string, unknown>;
  // database ids are never shown: hide id fields (id, userId, ...) and any UUID value
  const entries = Object.entries(record).filter(
    ([k, v]) =>
      !HIDDEN_KEYS.has(k) &&
      !hide.includes(k) &&
      k !== "id" &&
      !/Id$/.test(k) &&
      !(typeof v === "string" && UUID.test(v)),
  );
  const audit = [
    ...auditKeys,
    ...("lastLoginAt" in record && !auditKeys.includes("lastLoginAt")
      ? ["lastLoginAt"]
      : []),
  ];
  const last = fields?.last ?? [];
  const information = entries.filter(([k]) => !audit.includes(k));
  const preview = information.find(
    (entry): entry is [string, string] => {
      const [key, value] = entry;
      if (typeof value !== "string" || !(URL_RE.test(value) || /^\/(?!\/)/.test(value))) {
        return false;
      }
      return (
        IMAGE_FIELD.test(key) ||
        STORED_IMAGE_PATH.test(value) ||
        (/^(?:media_?url|url|path|src)$/i.test(key) &&
          (IMAGE_PATH.test(value) ||
            [record.mimeType, record.contentType].some(
              (type) => typeof type === "string" && type.startsWith("image/"),
            )))
      );
    },
  );
  const info = information
    .filter(([key]) => key !== preview?.[0] || fields?.render?.[key])
    .sort(
      ([a], [b]) => (last.includes(a) ? 1 : 0) - (last.includes(b) ? 1 : 0),
    );
  const status = typeof record.status === "string" ? record.status : undefined;
  const size = detailSizeFor(information);
  return (
    <DetailModal
      isOpen
      onClose={onClose}
      title={title}
      size={extra && size === "2xl" ? "3xl" : size}
      onEdit={onEdit}
      badge={status ? <DetailStatusPill status={status} /> : undefined}
    >
      <div className="space-y-4">
        {preview && (
          <AppImage
            src={preview[1]}
            alt={fields?.labels?.[preview[0]] ?? humanize(preview[0])}
            frameClassName="h-44 w-full border border-border/60 sm:h-56"
            objectFit="contain"
            responsive
            sizes="(max-width: 640px) 100vw, 900px"
          />
        )}
        <DetailSection title={t("common.information")} columns={2}>
          {info.map(([key, value]) => {
            const custom = fields?.render?.[key];
            const f = custom
              ? { node: custom(value), wide: last.includes(key) }
              : formatValue(key, value, locale);
            return (
              <DetailItem
                key={key}
                label={fields?.labels?.[key] ?? humanize(key)}
                value={f.node}
                wide={f.wide || last.includes(key)}
              />
            );
          })}
        </DetailSection>
        {extra}
        <AuditSection
          items={audit.map((k) => {
            const v = record[k];
            return {
              label: k === "createdAt" ? t("common.created") : humanize(k),
              value:
                typeof v === "string" && ISO_DATE.test(v)
                  ? dateTimeFormat(v)
                  : ((v as ReactNode) ?? undefined),
            };
          })}
        />
      </div>
    </DetailModal>
  );
}

export function RowDetail({
  data,
  title,
  tooltip,
  onEdit,
  hide,
  auditKeys,
}: {
  data: unknown;
  title?: string;
  tooltip?: string;
  onEdit?: () => void;
  hide?: string[];
  auditKeys?: string[];
}) {
  const { t } = useOptionalI18n();
  const [open, setOpen] = useState(false);
  if (!data || typeof data !== "object") return null;
  return (
    <>
      <ActionButton
        icon={<Eye className="h-4 w-4" />}
        tooltip={tooltip ?? t("common.viewDetails")}
        onClick={() => setOpen(true)}
      />
      {open && (
        <RecordDetailModal
          data={data}
          hide={hide}
          auditKeys={auditKeys}
          title={title ?? t("common.details")}
          onClose={() => setOpen(false)}
          onEdit={
            onEdit
              ? () => {
                  setOpen(false);
                  onEdit();
                }
              : undefined
          }
        />
      )}
    </>
  );
}
