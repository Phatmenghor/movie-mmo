"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import { ActionCreatorWithPayload } from "@reduxjs/toolkit";
import { ModalMode } from "@/constants/app-resource/status/status";
import { SEARCH_DEBOUNCE_MS, useDebounce } from "@/utils/debounce/debounce";
import { showToast } from "@/components/shared/common/show-toast";
import { useEncryptedRouteState } from "@/hooks/use-encrypted-route-state";
import {
  countActiveFilters,
  ROUTE_UI_DEFAULTS,
  useListUiState,
  type RouteUiState,
  type UiAction,
} from "@/hooks/use-list-ui-state";
import { AppDispatch, useAppSelector } from "@/redux/store";
import { isFresh, listCacheActions } from "@/redux/store/list-cache-slice";
import type { BaseFilters } from "@/redux/store/crud-factory";

export interface ListSort {
  sortBy: string;
  sortDirection: "ASC" | "DESC";
}

interface Options<T extends { id: string }, F extends BaseFilters> {
  /** Kept for call-site readability; the URL is `?q=<encrypted state>` on the current path. */
  baseRoute?: string;
  filters: F;
  /** The slice's initial filters: used to restore the default view and to leave defaults out of the URL. */
  defaults: F;
  pagination: { currentPage: number };
  contentLength: number;
  /** Loaded rows + loading flag: lets the hook drop a ?q= action whose row no longer exists (edit / view / resetPassword). */
  items?: T[];
  loading?: boolean;
  dispatch: AppDispatch;
  setPageNo: ActionCreatorWithPayload<number>;
  /** Replaces all filters (the slice's `hydrateFilters`): used to restore the view stored in the URL. */
  hydrateFilters: ActionCreatorWithPayload<Partial<F>>;
  /** Dispatches the list thunk for the given (debounced) filters. */
  fetchList: (filters: F, debouncedSearch: string, sort?: ListSort) => unknown;
  /** @deprecated every filter now re-triggers the fetch automatically. */
  deps?: unknown[];
  remove?: (id: string) => Promise<unknown>;
  itemLabel: (item: T) => string;
  entityName: string;
}

type RouteShape<F> = F & RouteUiState;

/**
 * The list-page plumbing every master-data page repeats. ALL user actions live in the encrypted URL (?q=):
 * search, filters, page, page size, sort, filter-drawer, and the open modal (create / edit / view / resetPassword).
 * Delete confirmations stay transient on purpose. A refresh, shared link or Back/Forward restores the exact view.
 */
export function useCrudListPage<
  T extends { id: string },
  F extends BaseFilters,
>(o: Options<T, F>) {
  const debouncedSearch = useDebounce(o.filters.search, SEARCH_DEBOUNCE_MS);
  const [del, setDel] = useState<{ isOpen: boolean; item: T | null }>({
    isOpen: false,
    item: null,
  });
  const [isDeleting, setIsDeleting] = useState(false);
  const [reloadTick, setReloadTick] = useState(0);
  const [commitTick, setCommitTick] = useState(0);

  const defaults = useMemo(
    () => ({ ...o.defaults, ...ROUTE_UI_DEFAULTS }) as RouteShape<F>,
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [],
  );
  const committedSearch = useRef<string | null>(null);
  const uiRef = useRef<ReturnType<typeof useListUiState> | null>(null);
  const { initial, write } = useEncryptedRouteState<RouteShape<F>>(
    defaults,
    (next) => {
      committedSearch.current = next.search ?? "";
      o.dispatch(o.hydrateFilters(next as Partial<F>));
      uiRef.current?.apply(next);
    },
  );

  // without ?q= (back from a detail / preview page through a link) the table opens on its last view, kept in Redux
  const listId = o.baseRoute ?? o.entityName;
  const savedView = useAppSelector((s) => s.listCache.views[listId]) as
    | RouteShape<F>
    | undefined;
  const restored =
    initial ??
    (savedView ? ({ ...defaults, ...savedView } as RouteShape<F>) : null);
  const start = (restored ?? defaults) as RouteShape<F>;
  const uiState = useListUiState(
    start,
    countActiveFilters(start, o.defaults) > 0,
  );
  uiRef.current = uiState;

  // restore the view (from ?q=, else the last view kept in Redux) before the first fetch
  const [ready, setReady] = useState(false);
  useEffect(() => {
    committedSearch.current = start.search ?? "";
    o.dispatch(o.hydrateFilters((restored ?? {}) as Partial<F>));
    setReady(true);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // a restored / submitted search is used at once; typing goes through the 600 ms debounce
  const effectiveSearch =
    o.filters.search === committedSearch.current
      ? o.filters.search
      : debouncedSearch;
  const filterKey = JSON.stringify({ ...o.filters, search: undefined });
  const sortKeyStr = JSON.stringify(uiState.sort ?? null);

  // strict dedupe: a request is sent only when its normalized key differs from the last one that was sent (or reload() forces it)
  // the last request is kept in Redux (listCache), so a table that is left and opened again does not ask the server again
  const cachedKey = useAppSelector((s) => s.listCache.lastKeys[listId]);
  const lastFetchedKeyRef = useRef<string | null>(
    isFresh(cachedKey?.at) ? cachedKey!.key : null,
  );
  const lastSearchRef = useRef<string | null>(
    isFresh(cachedKey?.at) ? (o.filters.search ?? "").trim() : null,
  );
  const forceRef = useRef(false);
  const trimmedSearch = effectiveSearch.trim();
  useEffect(() => {
    if (!ready) return;
    let f = o.filters;
    if (
      lastSearchRef.current !== null &&
      lastSearchRef.current !== trimmedSearch &&
      f.pageNo !== 1
    ) {
      f = { ...f, pageNo: 1 };
      o.dispatch(o.setPageNo(1));
    }
    lastSearchRef.current = trimmedSearch;
    const key = JSON.stringify([
      { ...f, search: undefined },
      trimmedSearch,
      uiState.sort ?? null,
    ]);
    if (!forceRef.current && key === lastFetchedKeyRef.current) return;
    forceRef.current = false;
    lastFetchedKeyRef.current = key;
    o.dispatch(listCacheActions.storeLastKey({ list: listId, key }));
    o.fetchList(f, trimmedSearch, uiState.sort);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [
    ready,
    o.dispatch,
    trimmedSearch,
    o.filters.pageNo,
    filterKey,
    sortKeyStr,
    reloadTick,
  ]);

  useEffect(() => {
    if (!ready) return;
    const view = {
      ...o.filters,
      search: trimmedSearch,
      ...uiState.routeState,
    } as RouteShape<F>;
    write(view);
    o.dispatch(
      listCacheActions.storeView({
        list: listId,
        view: view as unknown as Record<string, unknown>,
      }),
    );
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [ready, trimmedSearch, filterKey, uiState.routeState]);

  // a ?q= action pointing at a row that is not in the loaded list (deleted / other page) is dropped cleanly
  const sawLoading = useRef(false);
  useEffect(() => {
    if (!ready || o.items === undefined) return;
    if (o.loading) {
      sawLoading.current = true;
      return;
    }
    if (!sawLoading.current) return;
    const { action, id } = uiState.ui;
    if (
      (action === "edit" || action === "view" || action === "resetPassword") &&
      (!id || !o.items.some((i) => i.id === id))
    )
      uiState.closeUi();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [ready, o.loading, o.items, uiState.ui]);

  const { action, id } = uiState.ui;
  const modal = {
    isOpen: action === "create" || action === "edit",
    mode: action === "edit" ? ModalMode.UPDATE_MODE : ModalMode.CREATE_MODE,
    id: action === "edit" ? (id ?? "") : "",
  };
  const detail = {
    isOpen: action === "view",
    id: action === "view" ? (id ?? "") : "",
  };

  const handlers = useMemo(
    () => ({
      openCreate: () => uiState.setUi("create"),
      openEdit: (item: T) => uiState.setUi("edit", item.id),
      openDetail: (item: T) => uiState.setUi("view", item.id),
      openAction: (a: UiAction, itemId?: string) => uiState.setUi(a, itemId),
      openDelete: (item: T) => setDel({ isOpen: true, item }),
      closeModal: () => uiState.closeUi(),
      closeDetail: () => uiState.closeUi(),
      closeAction: () => uiState.closeUi(),
      closeDelete: () => setDel({ isOpen: false, item: null }),
    }),
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [uiState.setUi, uiState.closeUi],
  );

  const handlePageChange = (page: number) => {
    if (page >= 1) o.dispatch(o.setPageNo(page));
  };

  const activeFilterCount = countActiveFilters(o.filters, o.defaults);
  const headerProps = {
    onSearchSubmit: (value: string) => {
      // Enter / Clear with an unchanged trimmed search is a strict no-op (the dedupe key would skip the fetch anyway)
      committedSearch.current = value;
      if (value.trim() !== trimmedSearch) setCommitTick((n) => n + 1);
    },
    activeFilterCount,
    onClearFilters: () =>
      o.dispatch(
        o.hydrateFilters({
          search: o.filters.search,
          pageSize: o.filters.pageSize,
        } as Partial<F>),
      ),
    filtersOpen: uiState.filtersOpen,
    onFiltersOpenChange: uiState.setFiltersOpen,
  };
  const sortProps = {
    sortKey: uiState.sortKey,
    sortOrder: uiState.sortOrder,
    onSortChange: uiState.onSortChange,
  };

  const confirmDelete = async () => {
    if (!del.item || !o.remove) return;
    setIsDeleting(true);
    try {
      await o.remove(del.item.id);
      showToast.success(
        `${o.entityName} "${o.itemLabel(del.item)}" deleted successfully`,
      );
      handlers.closeDelete();
      if (o.contentLength === 1 && o.pagination.currentPage > 1)
        o.dispatch(o.setPageNo(o.pagination.currentPage - 1));
    } catch (error) {
      showToast.error(
        (error as string) || `Failed to delete ${o.entityName.toLowerCase()}`,
      );
    } finally {
      setIsDeleting(false);
    }
  };

  return {
    modal,
    detail,
    del,
    isDeleting,
    handlers,
    confirmDelete,
    handlePageChange,
    ui: uiState.ui,
    headerProps,
    sortProps,
    sort: uiState.sort,
    reload: () => {
      forceRef.current = true;
      setReloadTick((n) => n + 1);
    },
  };
}
