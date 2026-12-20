import { createCrudSelectors } from "@/redux/store/crud-factory";
import { AdminUserResponseModel } from "../models/response/users-response";
import { UserFilters } from "../models/type/users-type";

export const usersSelectors = createCrudSelectors<
  AdminUserResponseModel,
  UserFilters
>("users");
export const {
  selectError,
  selectFilters,
  selectIsLoading,
  selectIsFetchingDetail,
  selectOperations,
  selectPagination,
} = usersSelectors;
