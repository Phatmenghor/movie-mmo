import { Clapperboard, Film, FolderOpen, HardDrive, History, LayoutDashboard, Megaphone, Settings, Shield, Tags, Users, Video, type LucideIcon } from "lucide-react";

export const ROUTES = {
  PUBLIC: { HOME: "/" },
  AUTH: { LOGIN: "/admin/login" },
  DASHBOARD: { INDEX: "/admin", PROFILE: "/admin/profile", USERS: "/admin/users", SETTINGS: "/admin/settings" },
} as const;

type MenuItem = { title: string; label?: string; href?: string; icon: LucideIcon; permission?: string; items?: MenuItem[] };
export const SIDEBAR_MENU: MenuItem[] = [
  { title: "Dashboard", label: "navigation.dashboard", href: "/admin", icon: LayoutDashboard },
  { title: "Users & Roles", label: "navigation.usersRoles", icon: Shield, items: [
    { title: "Roles", label: "roles.title", href: "/admin/roles", icon: Shield, permission: "ROLE_MANAGE" },
    { title: "Users", label: "users.title", href: "/admin/users", icon: Users, permission: "USER_MANAGE" },
  ] },
  { title: "Catalog", label: "navigation.catalog", icon: Clapperboard, items: [
    { title: "Movies", label: "movies.title", href: "/admin/movies", icon: Film, permission: "MOVIE_VIEW" },
    { title: "Genres", label: "genres.title", href: "/admin/genres", icon: Tags, permission: "GENRE_VIEW" },
    { title: "Video providers", label: "providers.title", href: "/admin/providers", icon: Video, permission: "VIDEO_PROVIDER_VIEW" },
    { title: "Media assets", label: "media.title", href: "/admin/media", icon: HardDrive, permission: "MEDIA_VIEW" },
  ] },
  { title: "Content", label: "navigation.content", icon: FolderOpen, items: [
    { title: "Advertisements", label: "advertisements.title", href: "/admin/advertisements", icon: Megaphone, permission: "ADVERTISEMENT_VIEW" },
  ] },
  { title: "System", label: "navigation.system", icon: Settings, items: [
    { title: "Settings", label: "settings.title", href: "/admin/settings", icon: Settings, permission: "SETTINGS_MANAGE" },
    { title: "Audit logs", label: "auditLogs.title", href: "/admin/audit-logs", icon: History, permission: "AUDIT_LOG_VIEW" },
  ] },
];

type AdminBreadcrumb = { label: string; href?: string };

export function getAdminBreadcrumbs(pathname: string): AdminBreadcrumb[] {
  const crumbs: AdminBreadcrumb[] = [{ label: "navigation.dashboard", href: ROUTES.DASHBOARD.INDEX }];
  if (!pathname || pathname === ROUTES.DASHBOARD.INDEX) return crumbs;
  const entry = SIDEBAR_MENU.flatMap(route => route.items ?? [route]).find(route => route.href === pathname);
  const label = pathname === ROUTES.DASHBOARD.PROFILE ? "profile.title" : entry?.label;
  if (label) crumbs.push({ label });
  return crumbs;
}
