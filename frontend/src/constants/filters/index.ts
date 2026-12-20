/* ONE place for every list filter / select option used by the admin tables and modals.
 * Import from "@/constants" (or "@/constants/filters"). Never define option lists inside a page. */
import { Status } from "../app-resource/status/status";

export interface FilterOption {
  value: string;
  label: string;
}

export const ALL = "ALL";
const withAll = (label: string, options: FilterOption[]): FilterOption[] => [
  { value: ALL, label },
  ...options,
];
const opts = (values: readonly string[]): FilterOption[] =>
  values.map((v) => ({
    value: v,
    label: v.charAt(0) + v.slice(1).toLowerCase().replace(/_/g, " "),
  }));

/* ── users ── */
export const STATUS_OPTIONS: FilterOption[] = [
  { value: Status.ACTIVE, label: "Active" },
  { value: Status.INACTIVE, label: "Inactive" },
];
export const STATUS_FILTER: FilterOption[] = withAll(
  "All status",
  STATUS_OPTIONS,
);

export const AUDIT_ACTION_FILTER = withAll(
  "All actions",
  opts([
    "CREATE",
    "UPDATE",
    "DELETE",
    "LOGIN",
    "LOGOUT",
    "LOGIN_FAILED",
    "REFRESH_REUSE",
    "ROLE_ASSIGN",
    "PASSWORD_RESET",
    "CHANGE_PASSWORD",
    "REVOKE_SESSIONS",
    "ENABLE",
    "DISABLE",
    "VERIFY",
  ]),
);
export const AUDIT_ENTITY_FILTER = withAll(
  "All entities",
  opts([
    "AUTH",
    "USER",
    "ROLE",
    "PERMISSION",
    "PROFILE",
    "MOVIE",
    "GENRE",
    "VIDEO_PROVIDER",
    "VIDEO_SOURCE",
    "ADVERTISEMENT",
    "SETTINGS",
  ]),
);

/** Drops the "ALL" placeholder so a filter is only sent to the API when it is really selected. */
export const filterParam = (value?: string | null): string | undefined =>
  !value || value === ALL ? undefined : value;
