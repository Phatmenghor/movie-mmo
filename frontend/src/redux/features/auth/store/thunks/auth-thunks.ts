/**
 * Auth Feature - Async Thunks
 */
import { axiosClient, axiosClientWithAuth } from "@/utils/axios";
import type { ApiResponse } from "@/lib/api-contract";
import { apiGet, apiPost, apiPut } from "@/utils/axios/api";
import { createApiThunk } from "@/utils/axios/apiWrapper";
import {
  ChangePasswordRequest,
  LoginCredentialsRequest,
  UpdateProfileRequest,
} from "../models/request/auth-request";
import {
  UserAuthResponseModel,
  UserResponseModel,
} from "../models/response/auth-response";

export const loginService = createApiThunk<
  UserAuthResponseModel,
  LoginCredentialsRequest
>(
  "auth/login",
  async (credentials) => {
    const response = await axiosClient.post<ApiResponse<UserAuthResponseModel>>(
      "/api/v1/auth/login",
      credentials,
      { headers: { "X-Requested-With": "ShadowMovies" } },
    );
    return response.data.data;
  },
  { logError: false }, // wrong password / wrong portal are normal user errors, shown as a toast
);

export const logoutService = createApiThunk<void, void>(
  "auth/logout",
  async () => {
    await axiosClientWithAuth.post<ApiResponse<null>>(
      "/api/v1/auth/logout",
      null,
      { headers: { "X-Requested-With": "ShadowMovies" } },
    );
  },
);

export const getProfileService = createApiThunk<UserResponseModel, void>(
  "auth/getProfile",
  async () => apiGet<UserResponseModel>("/api/v1/users/profile"),
  { logError: false },
);

export const updateProfileService = createApiThunk<
  UserResponseModel,
  UpdateProfileRequest
>("auth/updateProfile", async (data) =>
  apiPut<UserResponseModel, UpdateProfileRequest>(
    "/api/v1/users/profile",
    data,
  ),
);

export const changePasswordService = createApiThunk<
  UserResponseModel,
  ChangePasswordRequest
>("auth/changePassword", async (data) =>
  apiPost<UserResponseModel, ChangePasswordRequest>(
    "/api/v1/users/change-password",
    data,
  ),
);
