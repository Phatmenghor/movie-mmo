/* useServerList: ONE hook for every admin list that is not kept in Redux. Search, filters, paging and sort are sent to the API
 * (nothing is filtered in the browser). Everything the user does lives in the encrypted ?q= token: search, filters, page,
 * page size, sort, the filter drawer and the open modal (create / edit / view). Search is debounced unless submitted. */
"use client";

import {
  useCallback,
  useEffect,
  useLayoutEffect,
  useMemo,
  useRef,
  useState,
} from "react";

// runs before paint in the browser, so a cached page replaces the loading state without a flash
const useBeforePaint =
  typeof window !== "undefined" ? useLayoutEffect : useEffect;
import { apiPost } from "@/utils/axios/api";
import { getErrorMessage } from "@/lib/errors";
import type { PaginationResponse } from "@/lib/api-contract";
import { SEARCH_DEBOUNCE_MS, useDebounce } from "@/utils/debounce/debounce";
import { filterParam } from "@/constants/filters";
import { useEncryptedRouteState } from "@/hooks/use-encrypted-route-state";
import {
  countActiveFilters,
  ROUTE_UI_DEFAULTS,
  useListUiState,
  type RouteUiState,
  type UiAction,
} from "@/hooks/use-list-ui-state";
import { useStore } from "react-redux";
import { useAppDispatch, useAppSelector, type RootState } from "@/redux/store";
import { isFresh, listCacheActions } from "@/redux/store/list-cache-slice";

export type PagedData<T> = PaginationResponse<T>;

interface Options<F extends Record<string, string>> {
  /** POST endpoint taking { search, pageNo, pageSize, ...filters } and returning a paged response. */
  endpoint: string;
  pageSize?: number;
  locale?: "en" | "km";
  /** Initial filter values; "ALL" means "no filter". */
  filters?: F;
  /** Field used to identify a row in ?q= (default "id"). */
  idKey?: string;
}

type Base = { search: string; pageNo: number; pageSize: number };

export function useServerList<
  T,
  F extends Record<string, string> = Record<string, string>,
>({
  endpoint,
  pageSize: defaultPageSize = 15,
  filters: initialFilters,
  idKey = "id",
  locale,
}: Options<F>) {
  const defaults = useMemo(
    () =>
      ({
        search: "",
        pageNo: 1,
        pageSize: defaultPageSize,
        ...(initialFilters ?? {}),
        ...ROUTE_UI_DEFAULTS,
      }) as Base & F & RouteUiState,
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [],
  );
  const committed = useRef<string>("");
  const uiRef = useRef<ReturnType<typeof useListUiState> | null>(null);

  const split = (st: Base & F & RouteUiState) => {
    const {
      search,
      pageNo,
      pageSize,
      filtersOpen,
      sortKey,
      sortOrder,
      uiAction,
      uiActionId,
      ...rest
    } = st;
    return {
      base: { search, pageNo, pageSize },
      filters: { ...(initialFilters ?? {}), ...rest } as unknown as F,
      ui: {
        filtersOpen,
        sortKey,
        sortOrder,
        uiAction,
        uiActionId,
      } as RouteUiState,
    };
  };

  const { initial, write } = useEncryptedRouteState(defaults, (st) => {
    const s = split(st);
    committed.current = s.base.search;
    setSearchState(s.base.search);
    setPageState({ page: s.base.pageNo, forSearch: s.base.search.trim() });
    setPageSizeState(s.base.pageSize);
    setFilters(s.filters);
    uiRef.current?.apply(s.ui);
  });
  const dispatch = useAppDispatch();
  const reduxStore = useStore<RootState>();
  // without ?q= (e.g. back from a detail page through a menu link) the table opens on its last view, kept in Redux
  const savedView = useAppSelector((s) => s.listCache.views[endpoint]) as
    | (Base & F & RouteUiState)
    | undefined;
  const start = split(
    (initial ??
      (savedView ? { ...defaults, ...savedView } : defaults)) as Base &
      F &
      RouteUiState,
  );
  if (committed.current === "" && start.base.search)
    committed.current = start.base.search;

  const [search, setSearchState] = useState(start.base.search);
  const [filters, setFilters] = useState<F>(start.filters);
  const [pageState, setPageState] = useState({
    page: start.base.pageNo,
    forSearch: start.base.search.trim(),
  });
  const [pageSize, setPageSizeState] = useState(start.base.pageSize);
  const [data, setData] = useState<PagedData<T> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string>();
  const typed = useDebounce(search, SEARCH_DEBOUNCE_MS);
  const debounced = search === committed.current ? search : typed;
  const trimmed = debounced.trim();
  // the page returns to 1 only when the applied (debounced, trimmed) search changed: typing and reverting is a no-op
  const page = pageState.forSearch === trimmed ? pageState.page : 1;
  const setPage = (n: number) => setPageState({ page: n, forSearch: trimmed });
  const requestId = useRef(0);

  const activeFilterCount = countActiveFilters(filters, initialFilters ?? {});
  const uiState = useListUiState(start.ui, activeFilterCount > 0);
  uiRef.current = uiState;

  useEffect(() => {
    const view = {
      search: trimmed,
      pageNo: page,
      pageSize,
      ...filters,
      ...uiState.routeState,
    } as Base & F & RouteUiState;
    write(view);
    dispatch(
      listCacheActions.storeView({
        list: endpoint,
        view: view as unknown as Record<string, unknown>,
      }),
    );
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [trimmed, page, pageSize, filters, uiState.routeState]);

  const sortStateKey = JSON.stringify(uiState.sort ?? null);
  const params = useMemo(() => {
    const p: Record<string, string | number | undefined> = {
      search: trimmed,
      pageNo: page,
      pageSize,
      locale,
    };
    for (const [k, v] of Object.entries(filters)) p[k] = filterParam(v);
    if (uiState.sort) Object.assign(p, uiState.sort);
    return p;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [trimmed, page, pageSize, filters, sortStateKey, locale]);

  const load = useCallback(async () => {
    const id = ++requestId.current;
    setLoading(true);
    try {
      const result = await apiPost<PagedData<T>, typeof params>(
        endpoint,
        params,
      );
      if (id === requestId.current) {
        setData(result);
        setError(undefined);
        dispatch(
          listCacheActions.storePage({
            key: JSON.stringify([endpoint, params]),
            data: result,
          }),
        );
      }
    } catch (problem) {
      if (id === requestId.current) {
        setData(null);
        setError(getErrorMessage(problem));
      }
    } finally {
      if (id === requestId.current) setLoading(false);
    }
  }, [endpoint, params]);

  // strict dedupe: fetch only when the normalized request key differs from the last one sent; reload() always fetches
  const paramsKey = JSON.stringify([endpoint, params]);
  const lastFetchedKeyRef = useRef<string | null>(null);
  useBeforePaint(() => {
    if (lastFetchedKeyRef.current === paramsKey) return;
    lastFetchedKeyRef.current = paramsKey;
    // same request as one already loaded (and no data write since): show it from Redux, no new request
    const cached = reduxStore.getState().listCache.pages[paramsKey];
    if (isFresh(cached?.at)) {
      requestId.current++;
      setData(cached.data as PagedData<T>);
      setLoading(false);
      return;
    }
    load();
  }, [paramsKey, load]);

  const items = useMemo(() => data?.content ?? [], [data]);
  const rowId = useCallback(
    (row: T) => String((row as Record<string, unknown>)[idKey] ?? ""),
    [idKey],
  );

  // a ?q= action pointing at a row that is not in the loaded list is dropped cleanly
  const loadedOnce = useRef(false);
  useEffect(() => {
    if (loading) return;
    if (!loadedOnce.current) {
      loadedOnce.current = true;
    }
    const { action, id } = uiState.ui;
    if (
      (action === "edit" || action === "view") &&
      (!id || !items.some((r) => rowId(r) === id))
    )
      uiState.closeUi();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [loading, items, uiState.ui]);

  const setSearch = (v: string) => setSearchState(v);
  const commitSearch = (v: string) => {
    committed.current = v;
    setSearchState(v);
  };
  const setPageSize = (n: number) => {
    setPageSizeState(n);
    setPage(1);
  };
  const setFilter = (key: keyof F, value: string) => {
    setFilters((f) => ({ ...f, [key]: value }));
    setPage(1);
  };
  const clearFilters = () => {
    setFilters({ ...(initialFilters ?? {}) } as F);
    setPage(1);
  };

  return {
    items,
    data,
    loading,
    error,
    page,
    setPage,
    pageSize,
    setPageSize,
    totalPages: data?.totalPages ?? 1,
    totalElements: data?.totalElements ?? 0,
    search,
    setSearch,
    commitSearch,
    filters,
    setFilter,
    clearFilters,
    reload: load,
    ui: uiState.ui,
    openAction: (a: UiAction, id?: string) => uiState.setUi(a, id),
    closeAction: uiState.closeUi,
    rowId,
    /** Spread onto <CardHeaderSection />: search submit, filter count / clear and the persisted filter drawer. */
    headerProps: {
      onSearchSubmit: commitSearch,
      activeFilterCount,
      onClearFilters: clearFilters,
      filtersOpen: uiState.filtersOpen,
      onFiltersOpenChange: uiState.setFiltersOpen,
    },
    /** Spread onto <DataTableWithPagination />: persisted sort. */
    sortProps: {
      sortKey: uiState.sortKey,
      sortOrder: uiState.sortOrder,
      onSortChange: uiState.onSortChange,
    },
  };
}
