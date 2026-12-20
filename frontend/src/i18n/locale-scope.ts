export const LOCALE_OVERRIDE_HEADER = "x-shadowmovies-locale";
export const STAFF_LOCALE_HEADER = "x-shadowmovies-staff-locale";

export function isStaffPath(pathname: string): boolean {
  return pathname === "/admin" || pathname.startsWith("/admin/");
}
