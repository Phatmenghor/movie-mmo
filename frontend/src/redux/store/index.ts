import { configureStore } from "@reduxjs/toolkit";
import { TypedUseSelectorHook, useDispatch, useSelector } from "react-redux";
import { reducers } from "./reducers";
import { listCacheActions } from "./list-cache-slice";
import { onDataChanged } from "@/lib/data-change";

/**
 * Redux Store Configuration
 * Centralized store setup with all reducers and middleware
 */
const store = configureStore({
  reducer: reducers,
  middleware: (getDefaultMiddleware) =>
    getDefaultMiddleware({
      serializableCheck: {
        // Ignore these action types if needed
        ignoredActions: ["users/fetchAll/pending"],
        // Ignore these field paths in all actions
        ignoredActionPaths: ["meta.arg", "payload.timestamp"],
        // Ignore these paths in the state
        ignoredPaths: ["users.data"],
      },
    }),
  devTools: false,
});

// any successful data write drops the cached table pages, so lists never show stale rows
onDataChanged(() => store.dispatch(listCacheActions.invalidateAll()));

// Export store as default (for your ClientProviders)
export default store;

// Export types
export type RootState = ReturnType<typeof store.getState>;
export type AppDispatch = typeof store.dispatch;

export const useAppDispatch = () => useDispatch<AppDispatch>();
export const useAppSelector: TypedUseSelectorHook<RootState> = useSelector;

// Also export as named export if needed elsewhere
export { store };
