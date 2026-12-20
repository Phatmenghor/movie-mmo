/* AppModal: the ONE modal shell of the app (Radix Dialog). Header / scrollable body / sticky footer, shared by form, detail and
 * confirm modals so they all have the same radius, spacing, backdrop, Escape handling and mobile behaviour. */
"use client";

import * as React from "react";
import { AlertTriangle } from "lucide-react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogTitle,
} from "@/components/ui/dialog";
import { cn } from "@/lib/utils";

export const APP_MODAL_SIZES = {
  sm: "sm:max-w-md",
  md: "sm:max-w-lg",
  lg: "sm:max-w-2xl",
  xl: "sm:max-w-3xl",
  "2xl": "sm:max-w-4xl",
  "3xl": "sm:max-w-5xl",
  full: "sm:max-w-[min(92vw,72rem)]",
} as const;
export type AppModalSize = keyof typeof APP_MODAL_SIZES;

export interface AppModalProps {
  open: boolean;
  onClose: () => void;
  size?: AppModalSize;
  className?: string;
  children: React.ReactNode;
}

export function AppModal({
  open,
  onClose,
  size = "lg",
  className,
  children,
}: AppModalProps) {
  return (
    <Dialog open={open} onOpenChange={(v) => !v && onClose()}>
      <DialogContent
        data-testid="app-modal"
        data-size={size}
        className={cn(
          "flex max-h-[92vh] w-[calc(100vw-1.5rem)] flex-col gap-0 overflow-hidden rounded-2xl border border-border bg-card p-0 text-card-foreground shadow-2xl",
          APP_MODAL_SIZES[size],
          className,
        )}
      >
        {children}
      </DialogContent>
    </Dialog>
  );
}

export type AppModalTone =
  | "primary"
  | "edit"
  | "detail"
  | "danger"
  | "warning"
  | "info";
const TONES: Record<AppModalTone, string> = {
  primary: "bg-primary/10 text-primary",
  edit: "bg-amber-500/10 text-amber-600 dark:text-amber-400",
  detail: "bg-muted text-foreground",
  danger: "bg-destructive/10 text-destructive",
  warning: "bg-amber-500/10 text-amber-600 dark:text-amber-400",
  info: "bg-blue-500/10 text-blue-600 dark:text-blue-400",
};

/** Round icon badge used as the header `leading` element. */
export function AppModalIcon({
  tone = "primary",
  children,
  className,
}: {
  tone?: AppModalTone;
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <span
      className={cn(
        "flex h-10 w-10 shrink-0 items-center justify-center rounded-full [&_svg]:h-5 [&_svg]:w-5",
        TONES[tone],
        className,
      )}
    >
      {children}
    </span>
  );
}

export interface AppModalHeaderProps {
  title: string;
  description?: string;
  /** Icon / avatar shown before the title. */
  leading?: React.ReactNode;
  /** Status / mode badge shown next to the title. */
  badge?: React.ReactNode;
  className?: string;
}

export function AppModalHeader({
  title,
  description,
  leading,
  badge,
  className,
}: AppModalHeaderProps) {
  return (
    <header
      data-testid="app-modal-header"
      className={cn(
        "flex shrink-0 items-start gap-3 border-b border-border/80 px-6 py-4 pr-14",
        className,
      )}
    >
      {leading}
      <div className="min-w-0 flex-1">
        <div className="flex min-w-0 items-center gap-2">
          <DialogTitle className="truncate text-lg font-semibold leading-snug tracking-tight">
            {title}
          </DialogTitle>
          {badge}
        </div>
        {description ? (
          <DialogDescription className="mt-0.5 text-sm text-muted-foreground">
            {description}
          </DialogDescription>
        ) : (
          <DialogDescription className="sr-only">{title}</DialogDescription>
        )}
      </div>
    </header>
  );
}

export interface AppModalBodyProps {
  /** Remove padding (hero banners that bleed to the edges). */
  flush?: boolean;
  /** Inline error banner shown at the top of the body. */
  error?: string | null;
  className?: string;
  children: React.ReactNode;
}

export function AppModalBody({
  flush = false,
  error,
  className,
  children,
}: AppModalBodyProps) {
  return (
    <div
      data-testid="app-modal-body"
      className={cn(
        "min-h-0 flex-1 overflow-y-auto overscroll-contain [scrollbar-width:thin]",
        !flush && "px-6 py-5 pb-6",
        className,
      )}
    >
      {error && (
        <div
          role="alert"
          className={cn(
            "mb-4 flex items-start gap-2 rounded-xl border border-destructive/40 bg-destructive/10 p-3 text-sm font-medium text-destructive",
            flush && "mx-6 mt-4",
          )}
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}
      {children}
    </div>
  );
}

export interface AppModalFooterProps {
  /** Left-hand status / hint (unsaved changes, "Creating...", a helper action). */
  hint?: React.ReactNode;
  className?: string;
  children?: React.ReactNode;
}

export function AppModalFooter({
  hint,
  className,
  children,
}: AppModalFooterProps) {
  return (
    <footer
      data-testid="app-modal-footer"
      className={cn(
        "flex shrink-0 flex-col-reverse gap-2 border-t border-border/80 bg-muted/30 px-6 py-3.5 sm:flex-row sm:items-center sm:justify-between",
        className,
      )}
    >
      <div className="min-w-0 text-xs text-muted-foreground" aria-live="polite">
        {hint}
      </div>
      <div className="flex flex-col-reverse flex-wrap items-stretch justify-end gap-2.5 sm:flex-row sm:items-center [&>button]:h-10 [&>button]:w-full sm:[&>button]:w-auto">
        {children}
      </div>
    </footer>
  );
}
