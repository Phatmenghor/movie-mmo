/**
 * Remembers what every table last loaded, so leaving a table (open a detail / preview page) and coming back shows the
 * same page at once with no new request. Cleared by any data write (see lib/data-change) and after CACHE_TTL_MS.
 *  - `pages`: whole responses for tables that keep rows outside a feature slice (useServerList), by request key.
 *  - `lastKeys`: the last request each Redux-backed table sent (useCrudListPage); its rows already live in its slice.
 *  - `views`: the last page / search / filters of each table (kept across invalidation: it is UI state, not data).
 */
import { createSlice, type PayloadAction } from "@reduxjs/toolkit";

export const CACHE_TTL_MS = 5 * 60 * 1000;

interface CachedPage {
  data: unknown;
  at: number;
}

export interface ListCacheState {
  pages: Record<string, CachedPage>;
  lastKeys: Record<string, { key: string; at: number }>;
  /** The last view (page, search, filters, sort) of each table, restored when it is opened again without ?q=. */
  views: Record<string, Record<string, unknown>>;
}

const initialState: ListCacheState = { pages: {}, lastKeys: {}, views: {} };
const MAX_PAGES = 40;

const listCacheSlice = createSlice({
  name: "listCache",
  initialState,
  reducers: {
    storePage(state, action: PayloadAction<{ key: string; data: unknown }>) {
      state.pages[action.payload.key] = {
        data: action.payload.data,
        at: Date.now(),
      };
      const keys = Object.keys(state.pages);
      if (keys.length > MAX_PAGES) {
        keys
          .sort((a, b) => state.pages[a].at - state.pages[b].at)
          .slice(0, keys.length - MAX_PAGES)
          .forEach((k) => delete state.pages[k]);
      }
    },
    storeLastKey(state, action: PayloadAction<{ list: string; key: string }>) {
      state.lastKeys[action.payload.list] = {
        key: action.payload.key,
        at: Date.now(),
      };
    },
    storeView(
      state,
      action: PayloadAction<{ list: string; view: Record<string, unknown> }>,
    ) {
      state.views[action.payload.list] = action.payload.view;
    },
    invalidateAll(state) {
      state.pages = {};
      state.lastKeys = {};
    },
  },
});

export const listCacheActions = listCacheSlice.actions;
export default listCacheSlice.reducer;

/** A cached entry is used only while it is younger than CACHE_TTL_MS. */
export const isFresh = (at: number | undefined) =>
  at !== undefined && Date.now() - at < CACHE_TTL_MS;
