import { isStaffPath } from "@/i18n/locale-scope";
import type { ApiResponse } from "@/lib/api-contract";
import axios, { type AxiosError, type InternalAxiosRequestConfig } from "axios";
import { clearToken, getToken, storeToken } from "../local-storage/token";
import type { UserAuthResponseModel } from "@/redux/features/auth/store/models/response/auth-response";
import { isDataWrite, notifyDataChanged } from "@/lib/data-change";

declare module "axios" {
  interface InternalAxiosRequestConfig {
    _retry?: boolean;
  }
}

export const AUTH_REFRESHED_EVENT = "sm:auth-refreshed";
export const AUTH_ENDED_EVENT = "sm:auth-ended";

const SKIP_REFRESH_PATHS = [
  "/api/v1/auth/login",
  "/api/v1/auth/refresh",
  "/api/v1/auth/logout",
];
const timeout = 15000;
const localized = (config: InternalAxiosRequestConfig) => {
  if (typeof window !== "undefined") {
    const language = isStaffPath(window.location.pathname)
      ? "en"
      : document.documentElement.lang || "en";
    config.headers.set("Accept-Language", language);
  }
  return config;
};
export const axiosClient = axios.create({ timeout });
export const axiosClientWithAuth = axios.create({ timeout });
axiosClient.interceptors.request.use(localized);
let activeRefreshPromise: Promise<UserAuthResponseModel | null> | null = null;

export function refreshAuthSession(): Promise<UserAuthResponseModel | null> {
  if (activeRefreshPromise) return activeRefreshPromise;
  const refresh = async () => {
    try {
      const response = await axiosClient.post<
        ApiResponse<UserAuthResponseModel>
      >("/api/v1/auth/refresh", null, {
        headers: { "X-Requested-With": "ShadowMovies" },
      });
      const session = response.data.data;
      storeToken(session.accessToken);
      window.dispatchEvent(
        new CustomEvent(AUTH_REFRESHED_EVENT, { detail: session }),
      );
      return session;
    } catch {
      clearToken();
      window.dispatchEvent(new Event(AUTH_ENDED_EVENT));
      return null;
    }
  };

  // A rotating cookie is shared by tabs. Serialize cookie exchanges across tabs where Web Locks is available.
  activeRefreshPromise = (async () =>
    navigator.locks
      ? await navigator.locks.request("shadowmovies-refresh", refresh)
      : await refresh())().finally(() => {
    activeRefreshPromise = null;
  });

  return activeRefreshPromise;
}

axiosClientWithAuth.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    localized(config);
    const token = getToken();
    if (token) config.headers.set("Authorization", "Bearer " + token);
    return config;
  },
);

axiosClientWithAuth.interceptors.response.use(
  (response) => {
    if (isDataWrite(response.config.method ?? "", response.config.url ?? ""))
      notifyDataChanged();
    return response;
  },
  async (error: AxiosError) => {
    const request = error.config;
    if (
      error.response?.status !== 401 ||
      !request ||
      request._retry ||
      request.signal?.aborted ||
      SKIP_REFRESH_PATHS.includes(request.url ?? "")
    )
      throw error;

    request._retry = true;
    const token = getToken();
    const alreadyRefreshed =
      token && request.headers.get("Authorization") !== "Bearer " + token;
    if (!alreadyRefreshed && !(await refreshAuthSession())) throw error;
    return axiosClientWithAuth(request);
  },
);
