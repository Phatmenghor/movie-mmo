/**
 * User Management - Redux Slice (built with the shared CRUD factory)
 */
import { createCrudSlice } from "@/redux/store/crud-factory";
import { AdminUserResponseModel } from "../models/response/users-response";
import { UserFilters } from "../models/type/users-type";
import {
  createUserService,
  deleteUserService,
  fetchAllUsersService,
  fetchUserByIdService,
  updateUserService,
} from "../thunks/users-thunks";

export const USER_DEFAULT_FILTERS: UserFilters = {
  search: "",
  pageNo: 1,
  pageSize: 15,
  role: "ALL",
  status: "ALL",
  authProvider: "ALL",
};

const usersSlice = createCrudSlice<AdminUserResponseModel, UserFilters>({
  name: "users",
  initialFilters: USER_DEFAULT_FILTERS,
  thunks: {
    fetchAll: fetchAllUsersService,
    fetchById: fetchUserByIdService,
    create: createUserService,
    update: updateUserService,
    remove: deleteUserService,
  },
});

export const {
  setSearchFilter,
  setPageNo,
  setFilters,
  clearError,
  clearSelected,
  setPageSize,
  hydrateFilters,
  resetFilters,
  resetState,
} = usersSlice.actions;
export default usersSlice.reducer;
