/**
 * User Management - Async Thunks (admin)
 */
import { apiDelete, apiGet, apiPost, apiPut } from "@/utils/axios/api";
import { createApiThunk } from "@/utils/axios/apiWrapper";
import {
  AllUsersRequest,
  CreateUserRequest,
  UpdateUserParams,
  UpdateUserRequest,
} from "../models/request/users-request";
import {
  AdminUserResponseModel,
  AllUsersResponseModel,
} from "../models/response/users-response";

const BASE = "/api/v1/admin/users";

export const fetchAllUsersService = createApiThunk<
  AllUsersResponseModel,
  AllUsersRequest
>("users/fetchAll", async (params) =>
  apiPost<AllUsersResponseModel, AllUsersRequest>(`${BASE}/all`, params),
);

export const fetchUserByIdService = createApiThunk<
  AdminUserResponseModel,
  string
>("users/fetchById", async (id) =>
  apiGet<AdminUserResponseModel>(`${BASE}/${id}`),
);

export const createUserService = createApiThunk<
  AdminUserResponseModel,
  CreateUserRequest
>("users/create", async (data) =>
  apiPost<AdminUserResponseModel, CreateUserRequest>(BASE, data),
);

export const updateUserService = createApiThunk<
  AdminUserResponseModel,
  UpdateUserParams
>("users/update", async ({ userId, userData }) =>
  apiPut<AdminUserResponseModel, UpdateUserRequest>(
    `${BASE}/${userId}`,
    userData,
  ),
);

export const deleteUserService = createApiThunk<AdminUserResponseModel, string>(
  "users/delete",
  async (id) => apiDelete<AdminUserResponseModel>(`${BASE}/${id}`),
);

/** Resets a user's password to the default password; resolves with that default so the admin can tell the user. */
export const resetUserPasswordService = createApiThunk<string, string>(
  "users/resetPassword",
  async (id) =>
    (await apiPost<{ defaultPassword: string }>(`${BASE}/${id}/reset-password`))
      .defaultPassword,
);
