/**
 * Single file for every access / state condition used by the UI.
 * Roles are dynamic (created in the admin dashboard); each role only says whether it can use the admin console.
 * Never compare against role names ("ADMIN", ...) anywhere else - call a helper from here.
 */

export type AccessUser = { role?: string | null; roleName?: string | null; adminAccess?: boolean | null } | null | undefined;

/** Customers (public site) have this role; every other role is a staff role (admin console). */
export const CUSTOMER_ROLE = "EDITOR";

/* ── access ── */
export const canAccessAdmin = (user: AccessUser): boolean => !!user?.adminAccess;
export const isStaffRole = (code?: string | null): boolean => !!code && code.toUpperCase() !== CUSTOMER_ROLE;

/* ── status conditions (text colours only, no borders / backgrounds) ── */
export const isActiveStatus = (status?: string | null) => ["ACTIVE", "PUBLISHED"].includes(status?.toUpperCase() ?? "");
export const isWarningStatus = (status?: string | null) => status?.toUpperCase() === "DRAFT";

export const statusTextClass = (status?: string | null): string => {
  if (isActiveStatus(status)) return "text-success";
  if (isWarningStatus(status)) return "text-warning";
  if (status?.toUpperCase() === "FAILED") return "text-destructive";
  return "text-muted-foreground";
};

/** Text colour for a role name: admin-console roles are blue, public roles green. */
export const roleTextClass = (adminAccess?: boolean | null): string => (adminAccess ? "text-primary" : "text-success");

/* ── display helpers ── */
export const getInitials = (name?: string | null): string =>
  (name ?? "")
    .split(" ")
    .filter(Boolean)
    .map((part) => part[0])
    .join("")
    .toUpperCase()
    .slice(0, 2) || "?";
