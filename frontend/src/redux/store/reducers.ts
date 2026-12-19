/**
 * Store Reducers Configuration. Add new feature reducers here.
 */
import authReducer from "../features/auth/store/slice/auth-slice";
import usersReducer from "../features/users/store/slice/users-slice";
import auditReducer from "../features/audit/store/slice/audit-slice";
import listCacheReducer from "./list-cache-slice";

export const reducers = {
  auth: authReducer,
  users: usersReducer,
  audit: auditReducer,
  listCache: listCacheReducer,
};
