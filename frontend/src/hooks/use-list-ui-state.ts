/* The non-filter part of a list page's route state: filter-drawer toggle, sort, and the open modal (create / edit / view / resetPassword / tab).
 * Shared by useCrudListPage (Redux lists) and useServerList (local lists) so every list persists the same keys in ?q=. */
"use client";

import { useCallback, useMemo, useState } from "react";

export type UiAction = "create" | "edit" | "view" | "resetPassword" | "tab";
const ACTIONS: readonly string[] = [
  "create",
  "edit",
  "view",
  "resetPassword",
  "tab",
];

export interface RouteUiState {
  filtersOpen?: boolean;
  sortKey?: string;
  sortOrder?: "asc" | "desc";
  uiAction?: UiAction;
  uiActionId?: string;
}

export const ROUTE_UI_DEFAULTS: RouteUiState = { filtersOpen: false };

export function useListUiState(start: RouteUiState, hasActiveFilters: boolean) {
  const [filtersOpen, setFiltersOpen] = useState<boolean>(
    start.filtersOpen ?? hasActiveFilters,
  );
  const [sortKey, setSortKey] = useState<string | undefined>(start.sortKey);
  const [sortOrder, setSortOrder] = useState<"asc" | "desc">(
    start.sortOrder === "desc" ? "desc" : "asc",
  );
  const [ui, setUiState] = useState<{ action?: UiAction; id?: string }>({
    action: ACTIONS.includes(start.uiAction ?? "") ? start.uiAction : undefined,
    id: start.uiActionId,
  });

  const setUi = useCallback(
    (action: UiAction, id?: string) => setUiState({ action, id }),
    [],
  );
  const closeUi = useCallback(() => setUiState({}), []);

  const onSortChange = useCallback(
    (key: string) => {
      if (sortKey === key) {
        if (sortOrder === "asc") setSortOrder("desc");
        else setSortKey(undefined); // third click removes the sort
      } else {
        setSortKey(key);
        setSortOrder("asc");
      }
    },
    [sortKey, sortOrder],
  );

  /** Re-applies state coming from the URL (Back / Forward / pasted link). */
  const apply = useCallback((next: RouteUiState) => {
    setFiltersOpen(next.filtersOpen ?? false);
    setSortKey(next.sortKey);
    setSortOrder(next.sortOrder === "desc" ? "desc" : "asc");
    setUiState(
      ACTIONS.includes(next.uiAction ?? "")
        ? { action: next.uiAction, id: next.uiActionId }
        : {},
    );
  }, []);

  /** The keys written to ?q= (empty / default ones are dropped by the encoder). */
  const routeState: RouteUiState = useMemo(
    () => ({
      filtersOpen,
      sortKey,
      sortOrder: sortKey ? sortOrder : undefined,
      uiAction: ui.action,
      uiActionId: ui.action === "create" ? undefined : ui.id,
    }),
    [filtersOpen, sortKey, sortOrder, ui],
  );

  const sort = sortKey
    ? {
        sortBy: sortKey,
        sortDirection: sortOrder.toUpperCase() as "ASC" | "DESC",
      }
    : undefined;

  return {
    filtersOpen,
    setFiltersOpen,
    sortKey,
    sortOrder,
    onSortChange,
    ui,
    setUi,
    closeUi,
    apply,
    routeState,
    sort,
  };
}

/** Counts filters that differ from their defaults (search, pageNo and pageSize are not "filters"). */
export function countActiveFilters(filters: object, defaults: object): number {
  const skip = new Set(["search", "pageNo", "pageSize"]);
  const d = defaults as Record<string, unknown>;
  return Object.entries(filters as Record<string, unknown>).filter(
    ([k, v]) => !skip.has(k) && JSON.stringify(v) !== JSON.stringify(d[k]),
  ).length;
}
