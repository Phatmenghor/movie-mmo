/**
 * CRUD slice factory.
 *
 * E_MENU repeats ~300 lines of identical slice / selector / state-hook code for every
 * master-data entity (province, district, commune, village ...). The structure is kept
 * (models / thunks / slice / selectors / state per feature) but the three shared pieces are
 * generated here once, so every MovieHub entity behaves identically and bugs are fixed once.
 */
import {
  createSlice,
  PayloadAction,
  createSelector,
  AsyncThunk,
} from "@reduxjs/toolkit";
import { Pagination } from "@/utils/common/pagination";
import { useDispatch, useSelector } from "react-redux";
// Type-only imports are erased at build time. A runtime import of "@/redux/store" here would create a cycle
// (store -> reducers -> slices -> this file -> store).
import type { AppDispatch, RootState } from "@/redux/store";

/** Every list filter model carries these three; pageSize defaults to 15 and is sent to the API. */
export interface BaseFilters {
  search: string;
  pageNo: number;
  pageSize?: number;
}

export interface PagedData<T> extends Pagination {
  content: T[];
}

export interface CrudOperationStates {
  isCreating: boolean;
  isUpdating: boolean;
  isDeleting: boolean;
  isFetchingDetail: boolean;
}

export interface CrudState<T, F extends BaseFilters> {
  data: PagedData<T> | null;
  selected: T | null;
  isLoading: boolean;
  error: string | null;
  filters: F;
  operations: CrudOperationStates;
}

// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Thunk<Arg = any, Ret = any> = AsyncThunk<Ret, Arg, any>;

export interface CrudThunks<T> {
  fetchAll: Thunk;
  fetchById?: Thunk<string, T>;
  create?: Thunk<any, T>;
  update?: Thunk<any, T>;
  remove?: Thunk<string, T>;
}

export function createCrudSlice<
  T extends { id: string },
  F extends BaseFilters,
>(options: { name: string; initialFilters: F; thunks: CrudThunks<T> }) {
  const { name, initialFilters, thunks } = options;

  const initialState: CrudState<T, F> = {
    data: null,
    selected: null,
    isLoading: true,
    error: null,
    filters: initialFilters,
    operations: {
      isCreating: false,
      isUpdating: false,
      isDeleting: false,
      isFetchingDetail: false,
    },
  };

  const slice = createSlice({
    name,
    initialState,
    reducers: {
      setSearchFilter: (state, action: PayloadAction<string>) => {
        // typing never moves the page: the list hook returns to page 1 only when the *applied* (debounced, trimmed) search changes
        state.filters.search = action.payload;
      },
      setPageNo: (state, action: PayloadAction<number>) => {
        state.filters.pageNo = action.payload;
      },
      /** Rows per page; always returns to page 1. */
      setPageSize: (state, action: PayloadAction<number>) => {
        state.filters.pageSize = action.payload;
        state.filters.pageNo = 1;
      },
      /** Replace ALL filters (initial values + the given overrides). Used to restore the view stored in the encrypted URL. */
      hydrateFilters: (state, action: PayloadAction<Partial<F>>) => {
        state.filters = { ...initialFilters, ...action.payload } as never;
      },
      /** Merge extra filter fields (status, categoryId ...) and go back to page 1. */
      setFilters: (state, action: PayloadAction<Partial<F>>) => {
        state.filters = { ...state.filters, ...action.payload, pageNo: 1 };
      },
      clearError: (state) => {
        state.error = null;
      },
      clearSelected: (state) => {
        state.selected = null;
      },
      resetFilters: (state) => {
        state.filters = initialFilters as never;
      },
      resetState: () => initialState as never,
    },
    extraReducers: (builder) => {
      builder
        .addCase(thunks.fetchAll.pending, (state) => {
          state.isLoading = true;
          state.error = null;
        })
        .addCase(thunks.fetchAll.fulfilled, (state, action) => {
          state.isLoading = false;
          state.data = action.payload;
        })
        .addCase(thunks.fetchAll.rejected, (state, action) => {
          state.isLoading = false;
          state.error = action.payload as string;
        });

      if (thunks.fetchById) {
        builder
          .addCase(thunks.fetchById.pending, (state) => {
            state.operations.isFetchingDetail = true;
            state.error = null;
            state.selected = null;
          })
          .addCase(thunks.fetchById.fulfilled, (state, action) => {
            state.operations.isFetchingDetail = false;
            state.selected = action.payload as never;
          })
          .addCase(thunks.fetchById.rejected, (state, action) => {
            state.operations.isFetchingDetail = false;
            state.error = action.payload as string;
          });
      }

      if (thunks.create) {
        builder
          .addCase(thunks.create.pending, (state) => {
            state.operations.isCreating = true;
            state.error = null;
          })
          .addCase(thunks.create.fulfilled, (state, action) => {
            state.operations.isCreating = false;
            if (state.data) {
              state.data.content = [
                action.payload as never,
                ...state.data.content,
              ];
              state.data.totalElements += 1;
              state.data.totalPages = Math.ceil(
                state.data.totalElements / state.data.pageSize,
              );
            }
          })
          .addCase(thunks.create.rejected, (state, action) => {
            state.operations.isCreating = false;
            state.error = action.payload as string;
          });
      }

      if (thunks.update) {
        builder
          .addCase(thunks.update.pending, (state) => {
            state.operations.isUpdating = true;
            state.error = null;
          })
          .addCase(thunks.update.fulfilled, (state, action) => {
            state.operations.isUpdating = false;
            state.selected = action.payload as never;
            if (state.data) {
              state.data.content = state.data.content.map((item) =>
                item.id === (action.payload as T).id
                  ? ({ ...item, ...(action.payload as object) } as never)
                  : item,
              );
            }
          })
          .addCase(thunks.update.rejected, (state, action) => {
            state.operations.isUpdating = false;
            state.error = action.payload as string;
          });
      }

      if (thunks.remove) {
        builder
          .addCase(thunks.remove.pending, (state) => {
            state.operations.isDeleting = true;
            state.error = null;
          })
          .addCase(thunks.remove.fulfilled, (state, action) => {
            state.operations.isDeleting = false;
            if (state.data) {
              state.data.content = state.data.content.filter(
                (item) => item.id !== (action.payload as T).id,
              );
              state.data.totalElements = Math.max(
                0,
                state.data.totalElements - 1,
              );
              state.data.totalPages = Math.max(
                1,
                Math.ceil(state.data.totalElements / state.data.pageSize),
              );
              state.data.last = state.data.pageNo >= state.data.totalPages;
              state.data.hasNext = !state.data.last;
              state.data.hasPrevious = state.data.pageNo > 1;
            }
          })
          .addCase(thunks.remove.rejected, (state, action) => {
            state.operations.isDeleting = false;
            state.error = action.payload as string;
          });
      }
    },
  });

  return slice;
}

/** Selectors for a slice mounted at `state[key]`. */
export function createCrudSelectors<T, F extends BaseFilters>(key: string) {
  const selectState = (state: RootState) =>
    (state as unknown as Record<string, CrudState<T, F>>)[key];
  const selectData = (state: RootState) => selectState(state).data;
  return {
    selectState,
    selectData,
    selectContent: (state: RootState) => selectState(state).data?.content ?? [],
    selectSelected: (state: RootState) => selectState(state).selected,
    selectIsLoading: (state: RootState) => selectState(state).isLoading,
    selectIsFetchingDetail: (state: RootState) =>
      selectState(state).operations.isFetchingDetail,
    selectError: (state: RootState) => selectState(state).error,
    selectFilters: (state: RootState) => selectState(state).filters,
    selectOperations: (state: RootState) => selectState(state).operations,
    selectPagination: createSelector([selectData], (data) => ({
      currentPage: data?.pageNo || 1,
      totalPages: data?.totalPages || 1,
      totalElements: data?.totalElements || 0,
      pageSize: data?.pageSize || 15,
      last: data?.last || false,
      first: data?.first ?? true,
      hasNext: data?.hasNext || false,
      hasPrevious: data?.hasPrevious || false,
    })),
  };
}

/** `useXState()` hook factory, same return shape as E_MENU's `useProvinceState`. */
export function createCrudStateHook<T, F extends BaseFilters>(
  selectors: ReturnType<typeof createCrudSelectors<T, F>>,
) {
  return function useCrudState() {
    const dispatch = useDispatch<AppDispatch>();
    return {
      state: useSelector(selectors.selectState),
      data: useSelector(selectors.selectData),
      content: useSelector(selectors.selectContent),
      selected: useSelector(selectors.selectSelected),
      isLoading: useSelector(selectors.selectIsLoading),
      error: useSelector(selectors.selectError),
      filters: useSelector(selectors.selectFilters),
      operations: useSelector(selectors.selectOperations),
      pagination: useSelector(selectors.selectPagination),
      dispatch,
    };
  };
}
