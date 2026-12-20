import type { ReactNode } from "react";
import {
  AlertTriangle,
  Inbox,
  RotateCcw,
  SearchX,
  WifiOff,
} from "lucide-react";
import { AppButton } from "@/components/custom/app-button";
import { cn } from "@/lib/utils";

export type EmptyStateVariant = "default" | "search" | "error" | "offline";

export interface EmptyStateProps {
  variant?: EmptyStateVariant;
  icon?: ReactNode;
  title: string;
  description?: string;
  action?: ReactNode;
  onRetry?: () => void;
  retryLabel?: string;
  className?: string;
}

const VARIANT_STYLES: Record<
  EmptyStateVariant,
  { icon: typeof Inbox; wrap: string }
> = {
  default: { icon: Inbox, wrap: "bg-muted text-muted-foreground" },
  search: { icon: SearchX, wrap: "bg-primary/10 text-primary" },
  error: { icon: AlertTriangle, wrap: "bg-destructive/10 text-destructive" },
  offline: {
    icon: WifiOff,
    wrap: "bg-amber-500/15 text-amber-700 dark:text-amber-400",
  },
};

/** Reusable empty / fallback card for lists, search results, errors, offline states, history, and favorites. */
export function EmptyState({
  variant = "default",
  icon,
  title,
  description,
  action,
  onRetry,
  retryLabel = "Retry",
  className,
}: EmptyStateProps) {
  const cfg = VARIANT_STYLES[variant];
  const DefaultIcon = cfg.icon;
  return (
    <div
      data-testid="empty-state"
      data-variant={variant}
      className={cn(
        "flex flex-col items-center justify-center gap-3.5 rounded-2xl border border-dashed border-border/80 bg-card px-6 py-12 text-center",
        className,
      )}
    >
      <span
        className={cn(
          "flex h-12 w-12 items-center justify-center rounded-2xl",
          cfg.wrap,
        )}
      >
        {icon ?? (
          <DefaultIcon
            className="h-5 w-5"
            strokeWidth={1.85}
            aria-hidden="true"
          />
        )}
      </span>
      <div className="space-y-1">
        <p className="text-sm font-semibold text-foreground">{title}</p>
        {description && (
          <p className="max-w-md text-xs leading-relaxed text-muted-foreground sm:text-sm">
            {description}
          </p>
        )}
      </div>
      {(action || onRetry) && (
        <div className="flex flex-wrap items-center justify-center gap-2 pt-1">
          {onRetry && (
            <AppButton
              type="button"
              variant="outline"
              size="sm"
              onClick={onRetry}
              leftIcon={<RotateCcw />}
            >
              {retryLabel}
            </AppButton>
          )}
          {action}
        </div>
      )}
    </div>
  );
}
