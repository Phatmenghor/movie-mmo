/* Application-level Skeleton components with animated layouts for public and admin pages. */
import { Skeleton } from "@/components/ui/skeleton";
import { cn } from "@/lib/utils";

/* Application-level Skeleton wrapping shadcn Skeleton with smooth shimmer sweep. */
export function AppSkeleton({
  className,
  ...props
}: React.HTMLAttributes<HTMLDivElement>) {
  return (
    <Skeleton
      className={cn("skeleton-shimmer rounded-lg bg-muted/75", className)}
      {...props}
    />
  );
}

/* Reusable card-shaped loading skeleton for dashboard & account pages. */
export function AppCardSkeleton({ className }: { className?: string }) {
  return <AppSkeleton className={cn("h-28 w-full rounded-xl", className)} />;
}

/* Reusable grid of loading skeletons. */
export function AppGridSkeleton({
  count = 4,
  itemClassName = "h-28",
  className = "grid gap-4 sm:grid-cols-2 lg:grid-cols-4",
}: {
  count?: number;
  itemClassName?: string;
  className?: string;
}) {
  return (
    <div className={className} aria-busy="true" aria-label="Loading">
      {Array.from({ length: count }).map((_, i) => (
        <AppSkeleton
          key={i}
          className={cn("w-full rounded-xl", itemClassName)}
        />
      ))}
    </div>
  );
}

/* Full animated skeleton matching a ToolCard (icon, title, description, badge). */
export function ToolCardSkeleton() {
  return (
    <div className="flex h-full flex-col justify-between gap-3 rounded-xl border border-border/70 bg-card p-3.5 shadow-sm sm:p-4">
      <div className="flex items-start gap-2.5">
        <AppSkeleton className="h-9 w-9 shrink-0 rounded-lg" />
        <div className="min-w-0 flex-1 space-y-2">
          <AppSkeleton className="h-4 w-3/4 rounded-md" />
          <AppSkeleton className="h-3 w-full rounded-md" />
          <AppSkeleton className="h-3 w-2/3 rounded-md" />
        </div>
      </div>
      <div className="flex items-center justify-between pt-1">
        <AppSkeleton className="h-5 w-14 rounded-full" />
        <AppSkeleton className="h-6 w-6 rounded-full" />
      </div>
    </div>
  );
}

/* Full animated grid of ToolCardSkeleton items. */
export function ToolGridSkeleton({ count = 12 }: { count?: number }) {
  return (
    <div
      className="grid gap-3.5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4"
      aria-busy="true"
      aria-label="Loading tools"
    >
      {Array.from({ length: count }).map((_, i) => (
        <ToolCardSkeleton key={i} />
      ))}
    </div>
  );
}

/* Full animated grid of CategoryCard skeletons. */
export function CategoryGridSkeleton({ count = 8 }: { count?: number }) {
  return (
    <div
      className="grid gap-3.5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4"
      aria-busy="true"
      aria-label="Loading categories"
    >
      {Array.from({ length: count }).map((_, i) => (
        <div
          key={i}
          className="flex items-center gap-2.5 rounded-xl border border-border/70 bg-card p-3 shadow-sm sm:p-3.5"
        >
          <AppSkeleton className="h-9 w-9 shrink-0 rounded-lg" />
          <div className="min-w-0 flex-1 space-y-1.5">
            <AppSkeleton className="h-4 w-2/3 rounded-md" />
            <AppSkeleton className="h-3 w-1/2 rounded-md" />
          </div>
        </div>
      ))}
    </div>
  );
}

/* Full animated hero banner skeleton for the home page. */
export function HeroSkeleton() {
  return (
    <section
      className="overflow-hidden rounded-[20px] border border-border/70 bg-card/60 px-5 py-7 shadow-sm sm:px-8 sm:py-9 lg:px-10 lg:py-10"
      aria-busy="true"
      aria-label="Loading hero"
    >
      <div className="grid items-center gap-6 lg:grid-cols-12 lg:gap-8">
        <div className="space-y-5 lg:col-span-7">
          <AppSkeleton className="h-10 w-4/5 rounded-xl sm:h-12" />
          <AppSkeleton className="h-5 w-full max-w-xl rounded-lg" />
          <AppSkeleton className="h-5 w-3/4 max-w-lg rounded-lg" />
          <AppSkeleton className="h-12 w-full max-w-xl rounded-full" />
          <div className="flex flex-wrap gap-4 pt-1">
            <AppSkeleton className="h-4 w-24 rounded-md" />
            <AppSkeleton className="h-4 w-24 rounded-md" />
            <AppSkeleton className="h-4 w-28 rounded-md" />
          </div>
        </div>
        <div className="lg:col-span-5">
          <AppSkeleton className="mx-auto aspect-[4/3] w-full max-w-sm rounded-2xl lg:max-w-md" />
        </div>
      </div>
    </section>
  );
}

/* Full animated workspace skeleton for individual PDF tool pages. */
export function ToolWorkspaceSkeleton() {
  return (
    <div
      className="space-y-8"
      aria-busy="true"
      aria-label="Loading tool workspace"
    >
      <div className="space-y-3">
        <AppSkeleton className="h-4 w-48 rounded-md" />
        <AppSkeleton className="h-9 w-72 rounded-xl" />
        <AppSkeleton className="h-5 w-full max-w-2xl rounded-lg" />
      </div>
      <div className="grid gap-6 lg:grid-cols-3">
        <AppSkeleton className="h-64 w-full rounded-2xl lg:col-span-2" />
        <AppSkeleton className="h-64 w-full rounded-2xl" />
      </div>
    </div>
  );
}

/* Animated loading skeleton for tool execution results (editor, 2-per-row summary cards, or file batch rows). */
export function ToolResultSkeleton({
  variant = "editor",
  rows = 1,
  className,
}: {
  variant?: "editor" | "summary" | "files";
  rows?: number;
  className?: string;
}) {
  const fileCount = Math.min(Math.max(1, rows), 4);
  return (
    <div
      role="status"
      aria-busy="true"
      aria-label="Generating result"
      data-testid="workspace-result-skeleton"
      className={cn(
        "animate-in fade-in-0 duration-150 overflow-hidden rounded-2xl border border-border/70 bg-muted/20",
        className,
      )}
    >
      <div className="flex items-center justify-between gap-2 border-b border-border/60 bg-muted/35 px-3.5 py-2.5">
        <div className="flex items-center gap-2">
          <AppSkeleton className="h-4 w-4 rounded-md" />
          <AppSkeleton className="h-4 w-16 rounded-md" />
          <AppSkeleton className="h-5 w-28 rounded-md" />
        </div>
        <AppSkeleton className="h-8 w-20 rounded-xl" />
      </div>

      <div className="p-3">
        {variant === "summary" ? (
          <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
            {Array.from({ length: 6 }).map((_, i) => (
              <div
                key={i}
                className="flex items-center justify-between gap-3 rounded-xl border border-border/60 bg-background/80 px-4 py-3"
              >
                <AppSkeleton className="h-3.5 w-24 rounded-md" />
                <AppSkeleton className="h-4 w-32 rounded-md" />
              </div>
            ))}
            <div className="space-y-2 rounded-xl border border-border/60 bg-background/80 px-4 py-3 md:col-span-2">
              <AppSkeleton className="h-3.5 w-28 rounded-md" />
              <AppSkeleton className="h-4 w-4/5 rounded-md" />
            </div>
          </div>
        ) : variant === "files" ? (
          <div
            className={cn(
              "grid grid-cols-1 gap-2.5",
              fileCount > 1 && "md:grid-cols-2",
            )}
          >
            {Array.from({ length: fileCount }).map((_, i) => (
              <div
                key={i}
                className="flex items-center justify-between gap-3 rounded-xl border border-border/60 bg-background/80 p-3.5"
              >
                <div className="min-w-0 flex-1 space-y-2">
                  <AppSkeleton className="h-4 w-44 max-w-full rounded-md" />
                  <AppSkeleton className="h-3 w-28 rounded-md" />
                </div>
                <AppSkeleton className="h-8 w-24 shrink-0 rounded-xl" />
              </div>
            ))}
          </div>
        ) : (
          <div className="overflow-hidden rounded-xl border border-border/70 bg-background/80">
            <div className="flex items-center justify-between border-b border-border/60 bg-muted/35 px-3 py-2">
              <AppSkeleton className="h-4 w-14 rounded-md" />
              <div className="flex gap-1.5">
                <AppSkeleton className="h-6 w-14 rounded-md" />
                <AppSkeleton className="h-6 w-20 rounded-md" />
              </div>
            </div>
            <div className="space-y-2.5 p-3.5">
              {[
                "w-11/12",
                "w-5/6",
                "w-4/5",
                "w-3/4",
                "w-11/12",
                "w-2/3",
                "w-5/6",
                "w-1/2",
              ].map((w, i) => (
                <div key={i} className="flex items-center gap-3">
                  <AppSkeleton className="h-3 w-5 shrink-0 rounded" />
                  <AppSkeleton className={cn("h-3.5 rounded-md", w)} />
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

/* Full animated skeleton for account pages while session restores. */
export function AccountPageSkeleton() {
  return (
    <div className="space-y-6" aria-busy="true" aria-label="Loading account">
      <div className="space-y-2">
        <AppSkeleton className="h-7 w-44 rounded-lg" />
        <AppSkeleton className="h-4 w-72 rounded-md" />
      </div>
      <AppGridSkeleton
        count={3}
        className="grid gap-4 sm:grid-cols-3"
        itemClassName="h-24"
      />
      <AppSkeleton className="h-48 w-full rounded-2xl" />
    </div>
  );
}
