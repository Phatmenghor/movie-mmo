/* Collapsible grouped admin sidebar navigation. */
"use client";

import { useState } from "react";
import { usePathname } from "next/navigation";
import { ChevronDown, ChevronLeft, Clapperboard } from "lucide-react";
import { AppButton, AppLink } from "@/components/custom";
import { ScrollArea } from "@/components/ui/scroll-area";
import { useI18n } from "@/context/i18n-provider";
import { cn } from "@/lib/utils";
import { isAdministrator } from "@/lib/access";
import { ROUTES, SIDEBAR_MENU } from "@/constants/app-routes/routes";
import { useIsMobile } from "@/redux/store/use-mobile";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";

interface DashboardSidebarProps {
  isOpen: boolean;
  collapsed: boolean;
  onToggleCollapse: () => void;
  onToggle: () => void;
}

export function DashboardSidebar({
  isOpen,
  collapsed,
  onToggleCollapse,
  onToggle,
}: DashboardSidebarProps) {
  const { t } = useI18n();
  const pathname = usePathname();
  const isMobile = useIsMobile();
  const isCollapsed = !isMobile && collapsed;
  const { currentUser } = useAuthState();
  const [openSections, setOpenSections] = useState<Record<string, boolean>>({
    "Users & Roles": true,
    Catalog: true,
    Content: true,
    System: true,
  });

  const toggleSection = (section: string) => {
    setOpenSections((prev) => ({
      ...prev,
      [section]: !prev[section],
    }));
  };

  const isActive = (href?: string) =>
    !!href &&
    (pathname === href ||
      (href !== ROUTES.DASHBOARD.INDEX &&
        href !== ROUTES.PUBLIC.HOME &&
        pathname.startsWith(href)));

  const administrator = isAdministrator(currentUser);
  const visibleMenu = SIDEBAR_MENU.filter(
    (route) => !route.adminOnly || administrator,
  )
    .map((route) => ({
      ...route,
      items: route.items?.filter((item) => !item.adminOnly || administrator),
    }))
    .filter((route) => route.href || route.items?.length);

  return (
    <>
      {isMobile && isOpen && (
        <div
          className="fixed inset-0 z-40 bg-black/30 backdrop-blur-sm"
          onClick={onToggle}
        />
      )}

      <aside
        aria-label="Admin sidebar"
        className={cn(
          "fixed inset-y-0 left-0 z-50 flex flex-col border-r border-[hsl(var(--sidebar-border))] bg-[hsl(var(--sidebar-background))] text-[hsl(var(--sidebar-foreground))] transition-all duration-300 ease-out",
          isCollapsed ? "w-16" : "w-60",
          isMobile && !isOpen && "hidden",
        )}
      >
        <div className="flex h-14 items-center justify-between border-b border-border/60 px-3.5">
          {!isCollapsed && (
            <AppLink
              href={ROUTES.DASHBOARD.INDEX}
              className="flex items-center gap-2.5 transition hover:opacity-90"
            >
              <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-gradient-to-br from-primary to-blue-600 text-primary-foreground shadow-sm">
                <Clapperboard className="h-4 w-4 fill-current" />
              </div>
              <div className="flex flex-col">
                <span className="text-sm font-bold leading-tight tracking-tight text-foreground">
                  ShadowMovies
                </span>
                <span className="text-[11px] font-medium text-muted-foreground">
                  {t("navigation.adminConsole")}
                </span>
              </div>
            </AppLink>
          )}
          {!isMobile && (
            <AppButton
              variant="ghost"
              size="icon"
              onClick={onToggleCollapse}
              className={cn(
                "rounded-full hover:bg-accent",
                isCollapsed && "mx-auto",
              )}
              aria-label={t("navigation.toggleSidebar")}
            >
              <ChevronLeft
                className={cn(
                  "h-4 w-4 transition-transform duration-200",
                  isCollapsed && "rotate-180",
                )}
              />
            </AppButton>
          )}
        </div>

        <ScrollArea className="flex-1 py-3">
          <nav className="flex flex-col gap-1 px-2.5">
            {visibleMenu.map((route) => {
              const subItems = route.items;
              const hasSubItems = !!subItems && subItems.length > 0;

              if (hasSubItems) {
                const sectionOpen = !!openSections[route.title];
                const groupActive = subItems.some((item) =>
                  isActive(item.href),
                );

                if (isCollapsed) {
                  return (
                    <div
                      key={route.title}
                      className="space-y-1 py-1 border-t border-border/40 first:border-t-0"
                    >
                      {subItems.map((sub) => (
                        <AppButton
                          key={sub.title}
                          variant="ghost"
                          asChild
                          className={cn(
                            "mx-auto flex w-10 items-center justify-center rounded-xl p-0 transition-colors hover:bg-[hsl(var(--sidebar-accent))]/60 hover:text-[hsl(var(--sidebar-accent-foreground))]",
                            isActive(sub.href) &&
                              "bg-[hsl(var(--sidebar-accent))] font-semibold text-[hsl(var(--sidebar-accent-foreground))]",
                          )}
                        >
                          <AppLink
                            href={sub.href || "#"}
                            title={t(sub.label ?? sub.title)}
                            className="flex items-center justify-center"
                          >
                            {sub.icon && (
                              <sub.icon className="h-4 w-4 shrink-0" />
                            )}
                          </AppLink>
                        </AppButton>
                      ))}
                    </div>
                  );
                }

                return (
                  <div key={route.title} className="w-full pt-1">
                    <AppButton
                      type="button"
                      variant="ghost"
                      aria-expanded={sectionOpen}
                      onClick={() => toggleSection(route.title)}
                      className={cn(
                        "w-full justify-between rounded-xl px-3 py-2 text-xs font-semibold uppercase tracking-wider text-muted-foreground hover:bg-accent/70 hover:text-foreground transition-colors",
                        groupActive && "text-primary",
                      )}
                    >
                      <span className="flex items-center gap-2.5">
                        {route.icon && (
                          <route.icon className="pointer-events-none h-3.5 w-3.5 shrink-0" />
                        )}
                        <span>{t(route.label ?? route.title)}</span>
                      </span>
                      <ChevronDown
                        className={cn(
                          "pointer-events-none h-3.5 w-3.5 shrink-0 transition-transform duration-300 ease-out",
                          sectionOpen ? "rotate-0" : "-rotate-90",
                        )}
                      />
                    </AppButton>

                    <div
                      inert={!sectionOpen}
                      className={cn(
                        "grid transition-[grid-template-rows,opacity] duration-300 ease-out motion-reduce:transition-none",
                        sectionOpen
                          ? "grid-rows-[1fr] opacity-100"
                          : "grid-rows-[0fr] opacity-0",
                      )}
                    >
                      <div className="min-h-0 overflow-hidden">
                        <div className="mt-1 ml-3 flex flex-col gap-0.5 border-l border-border/60 pl-2.5">
                          {subItems.map((sub) => (
                            <AppButton
                              key={sub.title}
                              variant="ghost"
                              asChild
                              className={cn(
                                "w-full justify-start rounded-xl px-2.5 text-sm font-medium text-muted-foreground transition-colors hover:bg-[hsl(var(--sidebar-accent))]/60 hover:text-[hsl(var(--sidebar-accent-foreground))]",
                                isActive(sub.href) &&
                                  "bg-[hsl(var(--sidebar-accent))] font-semibold text-[hsl(var(--sidebar-accent-foreground))] hover:bg-[hsl(var(--sidebar-accent))]",
                              )}
                            >
                              <AppLink
                                href={sub.href || "#"}
                                onClick={() => isMobile && onToggle()}
                                className="flex items-center gap-2.5"
                              >
                                {sub.icon && (
                                  <sub.icon className="h-4 w-4 shrink-0" />
                                )}
                                <span className="truncate">
                                  {t(sub.label ?? sub.title)}
                                </span>
                              </AppLink>
                            </AppButton>
                          ))}
                        </div>
                      </div>
                    </div>
                  </div>
                );
              }

              return (
                <AppButton
                  key={route.title}
                  variant="ghost"
                  asChild
                  className={cn(
                    "w-full rounded-xl transition-colors hover:bg-[hsl(var(--sidebar-accent))]/60 hover:text-[hsl(var(--sidebar-accent-foreground))]",
                    isCollapsed
                      ? "mx-auto w-9 justify-center p-0"
                      : "justify-start px-3",
                    isActive(route.href) &&
                      "bg-[hsl(var(--sidebar-accent))] font-semibold text-[hsl(var(--sidebar-accent-foreground))] hover:bg-[hsl(var(--sidebar-accent))]",
                  )}
                >
                  <AppLink
                    href={route.href || "#"}
                    onClick={() => isMobile && onToggle()}
                    className={cn(
                      "flex w-full items-center gap-2.5",
                      isCollapsed && "justify-center",
                    )}
                    title={
                      isCollapsed ? t(route.label ?? route.title) : undefined
                    }
                  >
                    <span className="relative shrink-0">
                      {route.icon && <route.icon className="h-4 w-4" />}
                    </span>
                    {!isCollapsed && (
                      <span className="truncate text-sm">
                        {t(route.label ?? route.title)}
                      </span>
                    )}
                  </AppLink>
                </AppButton>
              );
            })}
          </nav>
        </ScrollArea>
      </aside>
    </>
  );
}
