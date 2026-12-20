"use client";

import { Loader2 } from "lucide-react";
import { Skeleton } from "@/components/ui/skeleton";
import { useOptionalI18n } from "@/context/i18n-provider";
import { cn } from "@/lib/utils";

type Layout = "admin-shell" | "admin-content" | "public";

export function PageSkeleton({
  layout = "admin-content",
}: {
  layout?: Layout;
}) {
  const { t } = useOptionalI18n();
  const shell = layout === "admin-shell";
  const publicPage = layout === "public";

  return (
    <div
      role="status"
      aria-busy="true"
      data-testid={layout + "-skeleton"}
      className={cn(
        "flex w-full bg-background",
        shell ? "min-h-screen" : "min-h-[calc(100dvh-6rem)]",
      )}
    >
      <span className="sr-only">{t("common.loading")}</span>
      {shell && (
        <div
          aria-hidden="true"
          className="hidden w-60 shrink-0 border-r border-border/60 p-4 md:block"
        >
          <Skeleton className="mb-8 h-8 w-36 motion-reduce:animate-none" />
          {Array.from({ length: 8 }, (_, index) => (
            <Skeleton
              key={index}
              className="my-3 h-8 w-full motion-reduce:animate-none"
            />
          ))}
        </div>
      )}
      <div
        aria-hidden="true"
        className={cn(
          "min-w-0 flex-1",
          publicPage && "mx-auto max-w-7xl px-4 py-6",
        )}
      >
        {shell && (
          <div className="flex h-14 items-center justify-between border-b border-border/60 px-6">
            <Skeleton className="h-4 w-28 motion-reduce:animate-none" />
            <Skeleton className="h-8 w-8 rounded-full motion-reduce:animate-none" />
          </div>
        )}
        <div className={cn("space-y-4", shell && "p-4 sm:p-6")}>
          <div className="flex items-center justify-between gap-4 rounded-2xl border border-border/60 bg-card p-5">
            <Skeleton className="h-5 w-36 max-w-full motion-reduce:animate-none" />
            <Loader2
              data-testid="page-loading-spinner"
              className="h-6 w-6 shrink-0 animate-spin text-primary motion-reduce:animate-none"
            />
          </div>
          <div className="grid gap-4 sm:grid-cols-3">
            {Array.from({ length: 3 }, (_, index) => (
              <Skeleton
                key={index}
                className="h-20 rounded-xl motion-reduce:animate-none"
              />
            ))}
          </div>
          <div className="space-y-3 rounded-2xl border border-border/60 bg-card p-5">
            {Array.from({ length: 7 }, (_, index) => (
              <Skeleton
                key={index}
                className="h-8 w-full motion-reduce:animate-none"
              />
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
