/* Custom unified status / error / maintenance / not-found page component for public, admin, and account areas. */
"use client";

import type { ReactNode } from "react";
import Link from "next/link";
import {
  AlertCircle,
  ArrowLeft,
  Clock,
  CloudOff,
  Compass,
  FolderTree,
  Gauge,
  History,
  Home,
  KeyRound,
  LayoutDashboard,
  Lock,
  LockKeyhole,
  LogIn,
  RefreshCw,
  RotateCcw,
  SearchX,
  ServerCrash,
  Settings,
  ShieldAlert,
  Star,
  Timer,
  User,
  Users,
  WifiOff,
  Wrench,
} from "lucide-react";
import { AppButton } from "@/components/custom/app-button";
import { useOptionalI18n } from "@/context/i18n-provider";
import { useRouter } from "@/hooks/use-router";
import { ROUTES } from "@/constants/app-routes/routes";
import { cn } from "@/lib/utils";

export type StatusPageVariant =
  | "notFound"
  | "error"
  | "maintenance"
  | "forbidden"
  | "unauthorized"
  | "offline"
  | "rateLimited";

export type StatusPageArea = "public" | "admin" | "account";

export interface AppStatusPageProps {
  variant?: StatusPageVariant;
  area?: StatusPageArea;
  /** Overrides the status badge code (404, 500, 503, ...). */
  code?: string;
  /** Overrides the friendly default title of the variant. */
  title?: string;
  /** Overrides the friendly default description of the variant. */
  description?: string;
  /** Next.js error digest shown as a subtle reference ID. */
  digest?: string;
  /** Custom main emblem icon. */
  icon?: ReactNode;
  onRetry?: () => void;
  homeHref?: string;
  /** Extra action buttons rendered in the primary action bar. */
  actions?: ReactNode;
  showQuickLinks?: boolean;
  /** Tighter vertical height when rendered inside an existing layout shell. */
  compact?: boolean;
  className?: string;
}

type VariantConfig = {
  code: string;
  icon: typeof SearchX;
  badgeIcon: typeof Compass;
  toneBg: string;
  toneText: string;
};

const VARIANT_CONFIG: Record<StatusPageVariant, VariantConfig> = {
  notFound: {
    code: "404",
    icon: SearchX,
    badgeIcon: Compass,
    toneBg:
      "from-primary/15 via-primary/10 to-primary/5 ring-primary/25 text-primary",
    toneText: "text-primary",
  },
  error: {
    code: "500",
    icon: ServerCrash,
    badgeIcon: AlertCircle,
    toneBg:
      "from-destructive/15 via-destructive/10 to-destructive/5 ring-destructive/25 text-destructive",
    toneText: "text-destructive",
  },
  maintenance: {
    code: "503",
    icon: Wrench,
    badgeIcon: Clock,
    toneBg:
      "from-amber-500/20 via-amber-500/10 to-amber-500/5 ring-amber-500/30 text-amber-700 dark:text-amber-400",
    toneText: "text-amber-700 dark:text-amber-400",
  },
  forbidden: {
    code: "403",
    icon: ShieldAlert,
    badgeIcon: Lock,
    toneBg:
      "from-amber-500/20 via-amber-500/10 to-amber-500/5 ring-amber-500/30 text-amber-700 dark:text-amber-400",
    toneText: "text-amber-700 dark:text-amber-400",
  },
  unauthorized: {
    code: "401",
    icon: LockKeyhole,
    badgeIcon: KeyRound,
    toneBg:
      "from-blue-500/15 via-blue-500/10 to-blue-500/5 ring-blue-500/25 text-blue-700 dark:text-blue-400",
    toneText: "text-blue-700 dark:text-blue-400",
  },
  offline: {
    code: "OFFLINE",
    icon: WifiOff,
    badgeIcon: CloudOff,
    toneBg:
      "from-muted via-muted/80 to-muted/40 ring-border text-muted-foreground",
    toneText: "text-muted-foreground",
  },
  rateLimited: {
    code: "429",
    icon: Timer,
    badgeIcon: Gauge,
    toneBg:
      "from-violet-500/15 via-violet-500/10 to-violet-500/5 ring-violet-500/25 text-violet-700 dark:text-violet-400",
    toneText: "text-violet-700 dark:text-violet-400",
  },
};

export function AppStatusPage({
  variant = "error",
  area = "public",
  code,
  title,
  description,
  digest,
  icon,
  onRetry,
  homeHref,
  actions,
  showQuickLinks,
  compact = false,
  className,
}: AppStatusPageProps) {
  const { t } = useOptionalI18n();
  const router = useRouter();
  const cfg = VARIANT_CONFIG[variant];
  const MainIcon = cfg.icon;
  const BadgeIcon = cfg.badgeIcon;

  const resolvedCode = code ?? cfg.code;
  const resolvedHomeHref =
    homeHref ??
    (area === "admin"
      ? ROUTES.DASHBOARD.INDEX
      : area === "account"
        ? ROUTES.DASHBOARD.PROFILE
        : ROUTES.PUBLIC.HOME);

  const homeLabel =
    area === "admin" ? t("errors.backToDashboard") : t("nav.home");
  const HomeIcon =
    area === "admin" ? LayoutDashboard : area === "account" ? User : Home;

  const copyMap: Record<
    StatusPageVariant,
    { codeLabel: string; title: string; description: string }
  > = {
    notFound: {
      codeLabel: t("errors.codeLabels.notFound"),
      title: t("errors.notFoundTitle"),
      description: t("errors.notFound"),
    },
    error: {
      codeLabel: t("errors.codeLabels.error"),
      title: t("errors.unexpectedTitle"),
      description: t("errors.unexpected"),
    },
    maintenance: {
      codeLabel: t("errors.codeLabels.maintenance"),
      title: t("errors.maintenanceTitle"),
      description: t("errors.maintenance"),
    },
    forbidden: {
      codeLabel: t("errors.codeLabels.forbidden"),
      title: t("errors.forbiddenTitle"),
      description: t("errors.forbidden"),
    },
    unauthorized: {
      codeLabel: t("errors.codeLabels.unauthorized"),
      title: t("errors.unauthorizedTitle"),
      description: t("errors.unauthorized"),
    },
    offline: {
      codeLabel: t("errors.codeLabels.offline"),
      title: t("errors.offlineTitle"),
      description: t("errors.offline"),
    },
    rateLimited: {
      codeLabel: t("errors.codeLabels.rateLimited"),
      title: t("errors.rateLimitedTitle"),
      description: t("errors.rateLimited"),
    },
  };

  const copy = copyMap[variant];
  const displayQuickLinks =
    showQuickLinks ??
    (variant === "notFound" || variant === "error" || variant === "forbidden");

  const quickLinks =
    area === "admin"
      ? [
          {
            href: ROUTES.DASHBOARD.INDEX,
            label: "Dashboard",
            icon: LayoutDashboard,
          },
          { href: ROUTES.DASHBOARD.USERS, label: "Users", icon: Users },
          { href: "/admin/movies", label: t("movies.title"), icon: Wrench },
          {
            href: ROUTES.DASHBOARD.SETTINGS,
            label: "Settings",
            icon: Settings,
          },
        ]
      : area === "account"
        ? [
            { href: ROUTES.DASHBOARD.PROFILE, label: "Profile", icon: User },
            {
              href: ROUTES.DASHBOARD.INDEX,
              label: t("nav.history"),
              icon: History,
            },
            { href: ROUTES.PUBLIC.HOME, label: t("home.browse"), icon: Star },
          ]
        : [
            { href: ROUTES.PUBLIC.HOME, label: t("nav.home"), icon: Home },
            { href: "/movies", label: t("home.browse"), icon: Compass },
            {
              href: "/movies#search",
              label: t("nav.categories"),
              icon: FolderTree,
            },
          ];

  const handleCheckAgain = () => {
    if (onRetry) {
      onRetry();
    } else if (typeof window !== "undefined") {
      window.location.reload();
    }
  };

  return (
    <div
      data-testid="app-status-page"
      data-variant={variant}
      data-area={area}
      className={cn(
        "flex w-full items-center justify-center px-4 py-10",
        compact ? "min-h-[60vh]" : "min-h-[75vh]",
        className,
      )}
    >
      <div className="w-full max-w-xl rounded-3xl border border-border/80 bg-card p-6 text-center shadow-sm sm:p-10">
        {/* Layered custom icon emblem */}
        <div className="relative mx-auto mb-6 flex h-24 w-24 items-center justify-center">
          <div
            className={cn(
              "flex h-20 w-20 items-center justify-center rounded-2xl bg-gradient-to-br ring-1 ring-inset",
              cfg.toneBg,
            )}
          >
            {icon ?? (
              <MainIcon
                className="h-9 w-9"
                strokeWidth={1.7}
                aria-hidden="true"
              />
            )}
          </div>
          <span
            aria-hidden="true"
            className="absolute bottom-1 right-1 flex h-8 w-8 items-center justify-center rounded-xl border border-border bg-card shadow-sm"
          >
            <BadgeIcon
              className={cn("h-4 w-4", cfg.toneText)}
              strokeWidth={2}
            />
          </span>
        </div>

        {/* Status eyebrow (text-only condition color) */}
        <p
          data-testid="status-code"
          className={cn(
            "text-xs font-bold uppercase tracking-widest",
            cfg.toneText,
          )}
        >
          {resolvedCode} · {copy.codeLabel}
        </p>

        {/* Title & balanced description */}
        <h1 className="mt-2.5 text-2xl font-bold tracking-tight text-foreground sm:text-3xl">
          {title ?? copy.title}
        </h1>
        <p className="mx-auto mt-2.5 max-w-md text-balance text-sm leading-relaxed text-muted-foreground sm:text-base">
          {description ?? copy.description}
        </p>

        {/* Maintenance detail strip */}
        {variant === "maintenance" && (
          <dl className="mx-auto mt-6 grid max-w-md grid-cols-1 gap-3 rounded-2xl bg-muted/40 p-4 text-left ring-1 ring-border/50 sm:grid-cols-2">
            <div>
              <dt className="text-xs font-medium text-muted-foreground">
                {t("errors.maintenanceStatus")}
              </dt>
              <dd className="mt-0.5 text-sm font-semibold text-amber-700 dark:text-amber-400">
                {t("errors.maintenanceStatusValue")}
              </dd>
            </div>
            <div>
              <dt className="text-xs font-medium text-muted-foreground">
                {t("errors.maintenanceEta")}
              </dt>
              <dd className="mt-0.5 text-sm font-semibold text-foreground">
                {t("errors.maintenanceEtaValue")}
              </dd>
            </div>
          </dl>
        )}

        {/* Next.js error digest reference */}
        {digest && (
          <p
            data-testid="error-digest"
            className="mt-4 font-mono text-xs text-muted-foreground"
          >
            {t("errors.referenceId")}: {digest}
          </p>
        )}

        {/* Action buttons */}
        <div className="mt-8 flex flex-col-reverse items-stretch justify-center gap-2.5 sm:flex-row sm:flex-wrap sm:items-center">
          {actions}

          {variant === "maintenance" ? (
            <>
              <AppButton
                type="button"
                variant="ghost"
                size="lg"
                onClick={() => router.back()}
                leftIcon={<ArrowLeft />}
              >
                {t("errors.goBack")}
              </AppButton>
              <AppButton
                type="button"
                size="lg"
                onClick={handleCheckAgain}
                leftIcon={<RefreshCw />}
              >
                {t("errors.checkAgain")}
              </AppButton>
            </>
          ) : variant === "unauthorized" ? (
            <>
              <AppButton asChild size="lg" variant="secondary">
                <Link href={resolvedHomeHref}>
                  <HomeIcon />
                  {homeLabel}
                </Link>
              </AppButton>
              <AppButton asChild size="lg">
                <Link href={ROUTES.AUTH.LOGIN}>
                  <LogIn />
                  {t("nav.signIn")}
                </Link>
              </AppButton>
            </>
          ) : (
            <>
              <AppButton
                type="button"
                size="lg"
                variant="ghost"
                onClick={() => router.back()}
                leftIcon={<ArrowLeft />}
              >
                {t("errors.goBack")}
              </AppButton>
              {variant === "notFound" && area === "public" && (
                <AppButton asChild size="lg" variant="secondary">
                  <Link href={"/movies"}>
                    <Compass />
                    {t("home.browse")}
                  </Link>
                </AppButton>
              )}
              {(onRetry ||
                variant === "offline" ||
                variant === "rateLimited") && (
                <AppButton asChild size="lg" variant="secondary">
                  <Link href={resolvedHomeHref}>
                    <HomeIcon />
                    {homeLabel}
                  </Link>
                </AppButton>
              )}
              {onRetry ? (
                <AppButton
                  type="button"
                  size="lg"
                  onClick={onRetry}
                  leftIcon={<RotateCcw />}
                >
                  {t("common.retry")}
                </AppButton>
              ) : variant === "offline" || variant === "rateLimited" ? (
                <AppButton
                  type="button"
                  size="lg"
                  onClick={handleCheckAgain}
                  leftIcon={<RotateCcw />}
                >
                  {t("common.retry")}
                </AppButton>
              ) : (
                <AppButton asChild size="lg">
                  <Link href={resolvedHomeHref}>
                    <HomeIcon />
                    {homeLabel}
                  </Link>
                </AppButton>
              )}
            </>
          )}
        </div>

        {/* Recovery hint on unexpected errors */}
        {variant === "error" && (
          <p className="mt-5 text-xs text-muted-foreground">
            {t("errors.stillStuck")}
          </p>
        )}

        {/* Quick navigation footer */}
        {displayQuickLinks && (
          <nav
            aria-label={t("errors.quickLinks")}
            className="mt-7 flex flex-wrap items-center justify-center gap-x-5 gap-y-2 border-t border-border/60 pt-5 text-xs font-medium text-muted-foreground"
          >
            {quickLinks.map(({ href, label, icon: LinkIcon }) => (
              <Link
                key={href}
                href={href}
                className="inline-flex items-center gap-1.5 transition-colors hover:text-foreground"
              >
                <LinkIcon className="h-3.5 w-3.5" aria-hidden="true" />
                <span>{label}</span>
              </Link>
            ))}
          </nav>
        )}
      </div>
    </div>
  );
}
