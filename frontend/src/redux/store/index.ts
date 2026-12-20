import { configureStore } from "@reduxjs/toolkit";
import { TypedUseSelectorHook, useDispatch, useSelector } from "react-redux";
import { reducers } from "./reducers";
import { listCacheActions } from "./list-cache-slice";
import { resourceDetailsApi } from "../features/resource-details-api";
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
    }).concat(resourceDetailsApi.middleware),
  devTools: false,
});

onDataChanged(() => {
  store.dispatch(listCacheActions.invalidateAll());
  store.dispatch(resourceDetailsApi.util.invalidateTags(["ResourceDetail"]));
});

let { isAuthenticated, profile } = store.getState().auth;
store.subscribe(() => {
  const auth = store.getState().auth;
  if (
    auth.isAuthenticated === isAuthenticated &&
    auth.profile?.id === profile?.id &&
    auth.profile?.role === profile?.role
  ) {
    return;
  }

  isAuthenticated = auth.isAuthenticated;
  profile = auth.profile;
  store.dispatch(resourceDetailsApi.util.resetApiState());
});

// Export store as default (for your ClientProviders)
export default store;

// Export types
export type RootState = ReturnType<typeof store.getState>;
export type AppDispatch = typeof store.dispatch;

export const useAppDispatch = () => useDispatch<AppDispatch>();
export const useAppSelector: TypedUseSelectorHook<RootState> = useSelector;

// Also export as named export if needed elsewhere
export { store };
