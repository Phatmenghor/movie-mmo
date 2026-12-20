import {
  Clapperboard,
  Film,
  FolderOpen,
  HardDrive,
  History,
  LayoutDashboard,
  Megaphone,
  Settings,
  Shield,
  Tags,
  Users,
  Video,
  type LucideIcon,
} from "lucide-react";

export const ROUTES = {
  PUBLIC: { HOME: "/" },
  AUTH: { LOGIN: "/admin/login" },
  DASHBOARD: {
    INDEX: "/admin",
    PROFILE: "/admin/profile",
    USERS: "/admin/users",
    SETTINGS: "/admin/settings",
  },
} as const;

type MenuItem = {
  title: string;
  label?: string;
  href?: string;
  icon: LucideIcon;
  adminOnly?: boolean;
  items?: MenuItem[];
};
export const SIDEBAR_MENU: MenuItem[] = [
  {
    title: "Dashboard",
    label: "navigation.dashboard",
    href: "/admin",
    icon: LayoutDashboard,
  },
  {
    title: "Users & Roles",
    label: "navigation.usersRoles",
    icon: Shield,
    items: [
      {
        title: "Roles",
        label: "roles.title",
        href: "/admin/roles",
        icon: Shield,
        adminOnly: true,
      },
      {
        title: "Users",
        label: "users.title",
        href: "/admin/users",
        icon: Users,
        adminOnly: true,
      },
    ],
  },
  {
    title: "Catalog",
    label: "navigation.catalog",
    icon: Clapperboard,
    items: [
      {
        title: "Movies",
        label: "movies.title",
        href: "/admin/movies",
        icon: Film,
      },
      {
        title: "Genres",
        label: "genres.title",
        href: "/admin/genres",
        icon: Tags,
      },
      {
        title: "Video providers",
        label: "providers.title",
        href: "/admin/providers",
        icon: Video,
      },
      {
        title: "Media assets",
        label: "media.title",
        href: "/admin/media",
        icon: HardDrive,
      },
    ],
  },
  {
    title: "Content",
    label: "navigation.content",
    icon: FolderOpen,
    items: [
      {
        title: "Advertisements",
        label: "advertisements.title",
        href: "/admin/advertisements",
        icon: Megaphone,
      },
    ],
  },
  {
    title: "System",
    label: "navigation.system",
    icon: Settings,
    items: [
      {
        title: "Settings",
        label: "settings.title",
        href: "/admin/settings",
        icon: Settings,
        adminOnly: true,
      },
      {
        title: "Audit logs",
        label: "auditLogs.title",
        href: "/admin/audit-logs",
        icon: History,
        adminOnly: true,
      },
    ],
  },
];

type AdminBreadcrumb = { label: string; href?: string };

export function getAdminBreadcrumbs(pathname: string): AdminBreadcrumb[] {
  const crumbs: AdminBreadcrumb[] = [
    { label: "navigation.dashboard", href: ROUTES.DASHBOARD.INDEX },
  ];
  if (!pathname || pathname === ROUTES.DASHBOARD.INDEX) return crumbs;
  const entry = SIDEBAR_MENU.flatMap((route) => route.items ?? [route]).find(
    (route) => route.href === pathname,
  );
  const label =
    pathname === ROUTES.DASHBOARD.PROFILE ? "profile.title" : entry?.label;
  if (label) crumbs.push({ label });
  return crumbs;
}
