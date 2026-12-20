/* AdminNavbar: admin dashboard top navbar with breadcrumbs, theme toggle, and profile dropdown (English-only). */
"use client";

import { ChevronRight, Menu } from "lucide-react";
import { usePathname } from "next/navigation";
import { useRouter } from "@/hooks/use-router";
import { AppButton } from "@/components/custom";
import { useI18n } from "@/context/i18n-provider";
import { ThemeToggle } from "@/components/site/theme-toggle";
import { AdminProfile } from "@/components/profile/admin-profile";
import { getAdminBreadcrumbs } from "@/constants/app-routes/routes";

interface AdminNavbarProps {
  onMenuClick?: () => void;
}

export function AdminNavbar({ onMenuClick }: AdminNavbarProps) {
  const { t } = useI18n();
  const pathname = usePathname();
  const router = useRouter();
  const breadcrumbs = getAdminBreadcrumbs(pathname);

  return (
    <header className="sticky top-0 z-20 flex h-14 items-center gap-2.5 border-b border-border bg-card/95 px-3 backdrop-blur-xl supports-[backdrop-filter]:bg-card/85 sm:gap-3 sm:px-6">
      <div className="flex min-w-0 flex-1 items-center gap-2 sm:gap-2.5">
        <AppButton
          variant="ghost"
          size="icon"
          onClick={onMenuClick}
          className="shrink-0 rounded-lg hover:bg-primary/10 hover:text-primary md:hidden"
          aria-label={t("navigation.toggleMenu")}
        >
          <Menu className="h-4 w-4" />
        </AppButton>

        {breadcrumbs.length > 0 && (
          <span className="truncate text-sm font-semibold text-foreground sm:hidden">
            {t(breadcrumbs[breadcrumbs.length - 1].label)}
          </span>
        )}

        <nav
          aria-label={t("navigation.breadcrumb")}
          className="hidden min-w-0 items-center gap-1.5 text-sm sm:flex"
        >
          {breadcrumbs.map((crumb, index) => {
            const isLast = index === breadcrumbs.length - 1;
            return (
              <div
                key={`${t(crumb.label)}-${index}`}
                className="flex min-w-0 items-center gap-1.5"
              >
                {index > 0 && (
                  <ChevronRight className="h-3.5 w-3.5 shrink-0 text-muted-foreground/50" />
                )}
                {crumb.href && !isLast ? (
                  <AppButton
                    variant="plain"
                    type="button"
                    onClick={() => router.push(crumb.href!)}
                    className="truncate text-muted-foreground transition-colors hover:text-foreground"
                  >
                    {t(crumb.label)}
                  </AppButton>
                ) : (
                  <span className="truncate font-semibold text-foreground">
                    {t(crumb.label)}
                  </span>
                )}
              </div>
            );
          })}
        </nav>
      </div>

      <div className="flex items-center gap-2">
        <ThemeToggle />
        <AdminProfile />
      </div>
    </header>
  );
}
