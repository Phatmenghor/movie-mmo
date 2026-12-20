/* ConfirmModal: reusable confirmation dialog on AppModal. Variants danger / warning / info / default,
 * a highlighted target card, optional typed confirmation, inline error alert and a loading confirm button. */
"use client";

import { useOptionalI18n } from "@/context/i18n-provider";

import { useEffect, useState, type ReactNode } from "react";
import { AlertTriangle, Info, ShieldQuestion, Trash2 } from "lucide-react";
import { AppButton } from "@/components/custom/app-button";
import { AppInput } from "@/components/custom/app-input";
import {
  AppModal,
  AppModalBody,
  AppModalFooter,
  AppModalHeader,
  AppModalIcon,
  type AppModalSize,
  type AppModalTone,
} from "@/components/custom/app-modal";
import { Label } from "@/components/ui/label";

export type ConfirmVariant = "danger" | "warning" | "info" | "default";

const TONE: Record<ConfirmVariant, AppModalTone> = {
  danger: "danger",
  warning: "warning",
  info: "info",
  default: "primary",
};
const ICON: Record<ConfirmVariant, ReactNode> = {
  danger: <Trash2 />,
  warning: <AlertTriangle />,
  info: <Info />,
  default: <ShieldQuestion />,
};

export interface ConfirmModalProps {
  isOpen: boolean;
  onClose: () => void;
  /** Runs on confirm. A thrown Error is shown inline; the modal stays open. */
  onConfirm: () => void | Promise<void>;
  title: string;
  description?: ReactNode;
  /** The thing being acted on, shown in a highlighted card. */
  itemName?: string;
  variant?: ConfirmVariant;
  confirmLabel?: string;
  cancelLabel?: string;
  loadingText?: string;
  /** Force the destructive (red) confirm button; default: only for variant "danger". */
  destructive?: boolean;
  confirmIcon?: ReactNode;
  isSubmitting?: boolean;
  requireConfirmation?: boolean;
  confirmationText?: string;
  errorMessage?: string;
  size?: AppModalSize;
  children?: ReactNode;
}

export function ConfirmModal({
  isOpen,
  onClose,
  onConfirm,
  title,
  description,
  itemName,
  variant = "default",
  confirmLabel,
  cancelLabel,
  loadingText,
  destructive,
  confirmIcon,
  isSubmitting = false,
  requireConfirmation = false,
  confirmationText = "DELETE",
  errorMessage,
  size = "sm",
  children,
}: ConfirmModalProps) {
  const { t } = useOptionalI18n();
  const [typed, setTyped] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (isOpen) {
      setTyped("");
      setError(null);
    }
  }, [isOpen]);

  const run = async () => {
    setError(null);
    setBusy(true);
    try {
      await onConfirm();
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : typeof err === "string"
            ? err
            : t("errors.requestFailed"),
      );
    } finally {
      setBusy(false);
    }
  };

  const loading = busy || isSubmitting;
  const blocked =
    loading || (requireConfirmation && typed !== confirmationText);
  const red = destructive ?? variant === "danger";

  return (
    <AppModal open={isOpen} onClose={() => !loading && onClose()} size={size}>
      <AppModalHeader
        title={title}
        leading={
          <AppModalIcon tone={TONE[variant]}>{ICON[variant]}</AppModalIcon>
        }
        description={typeof description === "string" ? description : undefined}
      />
      <AppModalBody error={error || errorMessage}>
        <div className="space-y-4">
          {description && typeof description !== "string" && (
            <div className="text-sm leading-relaxed text-muted-foreground">
              {description}
            </div>
          )}
          {itemName && (
            <div
              data-testid="confirm-item"
              className="rounded-xl border border-border/70 bg-muted/40 px-3.5 py-2.5 text-sm font-medium text-foreground"
            >
              {itemName}
            </div>
          )}
          {requireConfirmation && (
            <div className="space-y-2">
              <Label htmlFor="confirm-typed" className="text-sm font-medium">
                Type{" "}
                <code className="rounded bg-muted px-1 py-0.5 font-mono text-xs text-destructive">
                  {confirmationText}
                </code>{" "}
                to confirm:
              </Label>
              <AppInput
                id="confirm-typed"
                value={typed}
                onChange={(e) => setTyped(e.target.value)}
                className="font-mono"
                autoComplete="off"
                disabled={loading}
                placeholder="Type to confirm"
              />
            </div>
          )}
          {children}
        </div>
      </AppModalBody>
      <AppModalFooter>
        <AppButton
          type="button"
          variant="outline"
          onClick={onClose}
          disabled={loading}
        >
          {cancelLabel ?? t("common.cancel")}
        </AppButton>
        <AppButton
          type="button"
          variant={red ? "destructive" : "default"}
          onClick={run}
          disabled={blocked}
          loading={loading}
          loadingText={loadingText}
          leftIcon={confirmIcon}
        >
          {confirmLabel ?? t("dialogs.confirm")}
        </AppButton>
      </AppModalFooter>
    </AppModal>
  );
}
