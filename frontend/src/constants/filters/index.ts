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
/* ── users ── */
export const STATUS_OPTIONS: FilterOption[] = [
  { value: Status.ACTIVE, label: "Active" },
  { value: Status.INACTIVE, label: "Inactive" },
];
export const STATUS_FILTER: FilterOption[] = withAll(
  "All status",
  STATUS_OPTIONS,
);

/** Drops the "ALL" placeholder so a filter is only sent to the API when it is really selected. */
export const filterParam = (value?: string | null): string | undefined =>
  !value || value === ALL ? undefined : value;
