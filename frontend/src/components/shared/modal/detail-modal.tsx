/* DetailModal: the ONE read-only detail dialog, built on AppModal (header / scrollable body / footer).
 * Compose the body with DetailSection + DetailItem; add footer buttons through `actions`, `onEdit` or `primary`.
 * Long values (`wide`, or auto-detected: text over 80 chars / multi-line) span the full modal width, stacked label-over-value. */
"use client";

import { useOptionalI18n } from "@/context/i18n-provider";

import type { ReactNode } from "react";
import { Pencil } from "lucide-react";
import { AppButton } from "@/components/custom/app-button";
import {
  AppModal,
  AppModalBody,
  AppModalFooter,
  AppModalHeader,
  type AppModalSize,
} from "@/components/custom/app-modal";
import { cn } from "@/lib/utils";

export interface DetailModalProps {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  description?: string;
  /** Avatar / icon shown before the title in the header. */
  leading?: ReactNode;
  /** Badge shown next to the title (status, mode ...). */
  badge?: ReactNode;
  size?: AppModalSize;
  children: ReactNode;
  /** Extra footer buttons (rendered before Close). */
  actions?: ReactNode;
  /** Primary action rendered last (right-most), after Close. */
  primary?: ReactNode;
  /** Adds an Edit button to the footer. */
  onEdit?: () => void;
  editLabel?: string;
  closeLabel?: string;
  /** Remove body padding (for hero images that bleed to the edges). */
  flush?: boolean;
}

export function DetailModal({
  isOpen,
  onClose,
  title,
  description,
  leading,
  badge,
  size = "lg",
  children,
  actions,
  primary,
  onEdit,
  editLabel,
  closeLabel,
  flush = false,
}: DetailModalProps) {
  const { t } = useOptionalI18n();
  return (
    <AppModal open={isOpen} onClose={onClose} size={size}>
      <AppModalHeader
        title={title}
        description={description}
        leading={leading}
        badge={badge}
      />
      <AppModalBody flush={flush}>{children}</AppModalBody>
      <AppModalFooter>
        {actions}
        <AppButton type="button" variant="secondary" onClick={onClose}>
          {closeLabel ?? t("common.close")}
        </AppButton>
        {onEdit && (
          <AppButton type="button" onClick={onEdit} leftIcon={<Pencil />}>
            {editLabel ?? t("common.edit")}
          </AppButton>
        )}
        {primary}
      </AppModalFooter>
    </AppModal>
  );
}

/** A titled group of items. columns={2} (default): short fields in a responsive 2-column grid, `wide` fields span both. */
export function DetailSection({
  title,
  children,
  className,
  columns = 2,
}: {
  title: string;
  children: ReactNode;
  className?: string;
  columns?: 1 | 2;
}) {
  return (
    <section
      className={cn(
        "rounded-2xl border border-border/60 bg-card/60 p-4 shadow-2xs sm:p-5",
        className,
      )}
    >
      <h3 className="mb-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
        {title}
      </h3>
      <dl
        className={cn(
          columns === 2
            ? "grid grid-cols-1 divide-y divide-border/60 md:grid-cols-2 md:gap-x-6 md:[&>div:first-child:not([data-wide])+div:not([data-wide])]:border-t-0"
            : "divide-y divide-border/60",
        )}
      >
        {children}
      </dl>
    </section>
  );
}

const isLongText = (v: unknown) =>
  typeof v === "string" && (v.length > 80 || v.includes("\n"));

/** One label / value row. Empty values render a muted "Not set". `wide` (or a long string) = full width, stacked. */
export function DetailItem({
  label,
  value,
  className,
  wide,
}: {
  label: string;
  value?: ReactNode;
  className?: string;
  wide?: boolean;
}) {
  const { t } = useOptionalI18n();
  const empty = value === null || value === undefined || value === "";
  const full = wide ?? isLongText(value);
  return (
    <div
      data-wide={full || undefined}
      className={cn(
        "min-w-0 py-2.5 text-sm leading-relaxed",
        full
          ? "flex flex-col gap-1 md:col-span-full"
          : "grid content-start gap-1",
        className,
      )}
    >
      <dt className="text-xs font-medium text-muted-foreground">{label}</dt>
      <dd
        className={cn(
          "min-w-0 break-words tabular-nums",
          empty ? "italic text-muted-foreground" : full ? "" : "font-medium",
        )}
      >
        {empty ? t("common.notSet") : value}
      </dd>
    </div>
  );
}

export function DetailStatusPill({
  status,
  label = status,
}: {
  status: string;
  label?: string;
}) {
  let tone = "border-border/60 bg-muted text-muted-foreground";
  switch (status.toUpperCase()) {
    case "ACTIVE":
    case "PUBLISHED":
    case "READY":
    case "VERIFIED":
      tone = "border-emerald-500/25 bg-emerald-500/10 text-emerald-700 dark:text-emerald-400";
      break;
    case "DRAFT":
    case "PENDING":
      tone = "border-amber-500/25 bg-amber-500/10 text-amber-700 dark:text-amber-400";
      break;
    case "INACTIVE":
    case "FAILED":
    case "ERROR":
      tone = "border-destructive/25 bg-destructive/10 text-destructive";
      break;
  }
  return (
    <span
      className={cn(
        "inline-flex shrink-0 items-center whitespace-nowrap rounded-full border px-2.5 py-0.5 text-xs font-semibold uppercase tracking-wide",
        tone,
      )}
    >
      {label}
    </span>
  );
}

/** The one Audit block every detail modal uses: Created at/by, Updated at/by (+ Last sign-in when given), same lines as the other sections. */
export function AuditSection({
  items,
  className,
}: {
  items: { label: string; value?: ReactNode }[];
  className?: string;
}) {
  const { t } = useOptionalI18n();
  return (
    <DetailSection title={t("common.audit")} columns={2} className={className}>
      {items.map((i) => (
        <DetailItem
          key={i.label}
          label={i.label}
          value={i.value}
          wide={false}
        />
      ))}
    </DetailSection>
  );
}
