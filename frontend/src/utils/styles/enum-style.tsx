/* Text-only colour helpers for tables (no borders / backgrounds). Conditions live in @/lib/access. */
import { roleTextClass, statusTextClass } from "@/lib/access";

export const getStatusColor = (status: string) =>
  `${statusTextClass(status)} font-medium`;
export const getRoleColor = (adminAccess?: boolean | null) =>
  `${roleTextClass(adminAccess)} font-medium`;
