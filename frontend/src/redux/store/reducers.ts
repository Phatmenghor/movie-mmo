/**
 * Store Reducers Configuration. Add new feature reducers here.
 */
import authReducer from "../features/auth/store/slice/auth-slice";
import usersReducer from "../features/users/store/slice/users-slice";
import { resourceDetailsApi } from "../features/resource-details-api";
import listCacheReducer from "./list-cache-slice";

export const reducers = {
  auth: authReducer,
  users: usersReducer,
  listCache: listCacheReducer,
  [resourceDetailsApi.reducerPath]: resourceDetailsApi.reducer,
};
