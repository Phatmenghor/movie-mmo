/**
 * Auth Feature - Async Thunks
 */
import { axiosClient, axiosClientWithAuth } from "@/utils/axios";
import { createApiThunk } from "@/utils/axios/apiWrapper";
import {
  ChangePasswordRequest,
  LoginCredentialsRequest,
  UpdateProfileRequest,
} from "../models/request/auth-request";
import { UserAuthResponseModel, UserResponseModel } from "../models/response/auth-response";

export const loginService = createApiThunk<UserAuthResponseModel, LoginCredentialsRequest>(
  "auth/login",
  async (credentials) => {
    const response = await axiosClient.post("/api/v1/auth/login", credentials, { headers: { "X-Requested-With": "ShadowMovies" } });
    return response.data.data;
  },
  { logError: false } // wrong password / wrong portal are normal user errors, shown as a toast
);

export const logoutService = createApiThunk<void, void>("auth/logout", async () => {
  await axiosClientWithAuth.post("/api/v1/auth/logout", null, { headers: { "X-Requested-With": "ShadowMovies" } });
});

export const getProfileService = createApiThunk<UserResponseModel, void>(
  "auth/getProfile",
  async () => {
    const response = await axiosClientWithAuth.get("/api/v1/users/profile");
    return response.data.data;
  },
  { logError: false }
);

export const updateProfileService = createApiThunk<UserResponseModel, UpdateProfileRequest>(
  "auth/updateProfile",
  async (data) => {
    const response = await axiosClientWithAuth.put("/api/v1/users/profile", data);
    return response.data.data;
  }
);

export const changePasswordService = createApiThunk<void, ChangePasswordRequest>(
  "auth/changePassword",
  async (data) => {
    await axiosClientWithAuth.post("/api/v1/users/change-password", data);
  }
);
