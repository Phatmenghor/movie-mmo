"use client";

import { useEffect } from "react";
import { useAppDispatch } from "@/redux/store";
import { hasAuthSession } from "@/utils/local-storage/token";
import { AUTH_ENDED_EVENT, AUTH_REFRESHED_EVENT, refreshAuthSession } from "@/utils/axios";
import type { UserAuthResponseModel } from "@/redux/features/auth/store/models/response/auth-response";
import { showToast } from "@/components/shared/common/show-toast";
import { isLocale, translator } from "@/i18n";
import { logout, setUser } from "@/redux/features/auth/store/slice/auth-slice";

export function AuthBootstrap() {
  const dispatch = useAppDispatch();

  useEffect(() => {
    const onRefreshed = (event: Event) => {
      dispatch(setUser((event as CustomEvent<UserAuthResponseModel>).detail));
    };
    const onEnded = () => {
      dispatch(logout());
      if (window.location.pathname.startsWith("/admin") && window.location.pathname !== "/admin/login") {
        const locale = document.documentElement.lang;
        showToast.error(translator(isLocale(locale) ? locale : "en")("errors.sessionExpired"));
      }
    };
    const onStorage = (event: StorageEvent) => {
      if (event.key === "shadowmovies-session" && !event.newValue) onEnded();
    };
    window.addEventListener(AUTH_REFRESHED_EVENT, onRefreshed);
    window.addEventListener(AUTH_ENDED_EVENT, onEnded);
    window.addEventListener("storage", onStorage);
    if (hasAuthSession()) void refreshAuthSession();

    return () => {
      window.removeEventListener(AUTH_REFRESHED_EVENT, onRefreshed);
      window.removeEventListener(AUTH_ENDED_EVENT, onEnded);
      window.removeEventListener("storage", onStorage);
    };
  }, [dispatch]);

  return null;
}
