export const STAFF_ROLES = { ADMIN: "ADMIN", EDITOR: "EDITOR" } as const;
export const DEFAULT_USER_ROLE = STAFF_ROLES.EDITOR;

export type AccessUser =
  | { role?: string | null; enabled?: boolean }
  | null
  | undefined;

export const isAdministrator = (user: AccessUser): boolean =>
  user?.enabled !== false && user?.role === STAFF_ROLES.ADMIN;
export const canAccessAdmin = (user: AccessUser): boolean =>
  isAdministrator(user) ||
  (user?.enabled !== false && user?.role === STAFF_ROLES.EDITOR);

/* ── status conditions (text colours only, no borders / backgrounds) ── */
export const isActiveStatus = (status?: string | null) =>
  ["ACTIVE", "PUBLISHED"].includes(status?.toUpperCase() ?? "");
export const isWarningStatus = (status?: string | null) =>
  status?.toUpperCase() === "DRAFT";

export const statusTextClass = (status?: string | null): string => {
  if (isActiveStatus(status)) return "text-success";
  if (isWarningStatus(status)) return "text-warning";
  if (status?.toUpperCase() === "FAILED") return "text-destructive";
  return "text-muted-foreground";
};

/** Text colour for a role name: admin-console roles are blue, public roles green. */
export const roleTextClass = (adminAccess?: boolean | null): string =>
  adminAccess ? "text-primary" : "text-success";

/* ── display helpers ── */
export const getInitials = (name?: string | null): string =>
  (name ?? "")
    .split(" ")
    .filter(Boolean)
    .map((part) => part[0])
    .join("")
    .toUpperCase()
    .slice(0, 2) || "?";
