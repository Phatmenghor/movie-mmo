"use client";

import { AppButton } from "@/components/custom/app-button";
import { useEffect, useState } from "react";
import { RotateCcw, WifiOff } from "lucide-react";
import { useOptionalI18n } from "@/context/i18n-provider";

/** Sticky top bar shown whenever the browser drops offline; hides automatically once back online. */
export function OfflineBanner() {
  const { t } = useOptionalI18n();
  const [offline, setOffline] = useState(false);

  useEffect(() => {
    const sync = () =>
      setOffline(
        typeof navigator !== "undefined" && navigator.onLine === false,
      );
    sync();
    window.addEventListener("offline", sync);
    window.addEventListener("online", sync);
    return () => {
      window.removeEventListener("offline", sync);
      window.removeEventListener("online", sync);
    };
  }, []);

  if (!offline) return null;

  return (
    <div
      role="status"
      data-testid="offline-banner"
      className="sticky top-0 z-50 flex flex-wrap items-center justify-center gap-3 border-b border-amber-500/30 bg-amber-500/15 px-4 py-2 text-xs font-medium text-amber-800 backdrop-blur-md dark:text-amber-200 sm:text-sm"
    >
      <span className="inline-flex items-center gap-2">
        <WifiOff className="h-4 w-4 shrink-0" aria-hidden="true" />
        <span>{t("errors.offlineBanner")}</span>
      </span>
      <AppButton
        variant="plain"
        type="button"
        onClick={() => window.location.reload()}
        className="inline-flex cursor-pointer items-center gap-1 rounded-lg border border-current/25 px-2.5 py-0.5 text-xs font-semibold transition-opacity hover:opacity-80"
      >
        <RotateCcw className="h-3 w-3" aria-hidden="true" />
        <span>{t("common.retry")}</span>
      </AppButton>
    </div>
  );
}
