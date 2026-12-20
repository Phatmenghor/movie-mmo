import { CrudState } from "@/redux/store/crud-factory";
import { AdminUserResponseModel } from "../response/users-response";

export interface UserFilters {
  search: string;
  pageNo: number;
  pageSize: number;
  role: string;
  status: string;
  authProvider: string;
}

export type UserManagementState = CrudState<
  AdminUserResponseModel,
  UserFilters
>;
