"use client";

import { useOptionalI18n } from "@/context/i18n-provider";

import React from "react";
import { Pencil, Plus } from "lucide-react";
import { AppButton } from "@/components/custom/app-button";
import {
  AppModal,
  AppModalBody,
  AppModalFooter,
  AppModalHeader,
  AppModalIcon,
  type AppModalSize,
} from "@/components/custom/app-modal";
import { AppSkeleton } from "@/components/custom/app-skeleton";

interface EntityFormModalProps {
  isOpen: boolean;
  onClose: () => void;
  isCreate: boolean;
  /** Singular noun shown in titles, e.g. "category". */
  entityName: string;
  isSubmitting: boolean;
  isDirty: boolean;
  isFetchingDetail?: boolean;
  error?: string | null;
  onSubmit: (e?: React.BaseSyntheticEvent) => void | Promise<void>;
  size?: AppModalSize;
  /** Replaces the default round icon badge. */
  icon?: React.ReactNode;
  title?: string;
  description?: string;
  /** Mode badge next to the title (defaults to "New" / "Editing"). */
  badge?: React.ReactNode;
  submitLabel?: string;
  cancelLabel?: string;
  className?: string;
  children: React.ReactNode;
}

/**
 * Create / edit dialog built on AppModal: Header (icon, title, description) + <form> wrapping scrollable Body and sticky Footer
 * (Cancel + Submit with spinner). Looks 1:1 like the detail and confirm modals.
 */
export function EntityFormModal({
  isOpen,
  onClose,
  isCreate,
  entityName,
  isSubmitting,
  isDirty,
  isFetchingDetail = false,
  error,
  onSubmit,
  size = "lg",
  icon,
  title,
  description,
  badge,
  submitLabel,
  cancelLabel,
  className,
  children,
}: EntityFormModalProps) {
  const { t } = useOptionalI18n();
  const canSubmit = !isSubmitting && (isCreate || isDirty);
  const hint = isSubmitting
    ? t(isCreate ? "dialogs.creating" : "dialogs.updating")
    : isDirty
      ? t("dialogs.unsaved")
      : isCreate
        ? undefined
        : t("dialogs.unchanged");
  return (
    <AppModal open={isOpen} onClose={onClose} size={size} className={className}>
      <AppModalHeader
        title={
          title ??
          (isCreate
            ? t("dialogs.createTitle", { entity: entityName })
            : t("dialogs.update", { entity: entityName }))
        }
        description={
          description ??
          (isCreate
            ? t("dialogs.createHelp", { entity: entityName })
            : t("dialogs.updateHelp", { entity: entityName }))
        }
        leading={
          icon ?? (
            <AppModalIcon tone={isCreate ? "primary" : "edit"}>
              {isCreate ? <Plus /> : <Pencil />}
            </AppModalIcon>
          )
        }
        badge={
          badge ?? (
            <span
              className={`shrink-0 text-xs font-semibold uppercase tracking-wide ${isCreate ? "text-primary" : "text-amber-700 dark:text-amber-400"}`}
            >
              {t(isCreate ? "common.new" : "dialogs.editing")}
            </span>
          )
        }
      />
      {!isCreate && isFetchingDetail ? (
        <AppModalBody>
          <div data-testid="form-loading" className="space-y-4">
            <AppSkeleton className="h-10 w-full" />
            <AppSkeleton className="h-10 w-full" />
            <AppSkeleton className="h-24 w-full" />
          </div>
        </AppModalBody>
      ) : (
        <form
          onSubmit={onSubmit}
          className="flex min-h-0 flex-1 flex-col"
          noValidate
        >
          <AppModalBody error={error}>{children}</AppModalBody>
          <AppModalFooter hint={hint}>
            <AppButton
              type="button"
              variant="outline"
              onClick={onClose}
              disabled={isSubmitting}
            >
              {cancelLabel ?? t("common.cancel")}
            </AppButton>
            <AppButton
              type="submit"
              loading={isSubmitting}
              loadingText={t(
                isCreate ? "dialogs.creating" : "dialogs.updating",
              )}
              disabled={!canSubmit}
            >
              {submitLabel ??
                (isCreate
                  ? t("dialogs.create", { entity: entityName })
                  : t("dialogs.update", { entity: entityName }))}
            </AppButton>
          </AppModalFooter>
        </form>
      )}
    </AppModal>
  );
}
