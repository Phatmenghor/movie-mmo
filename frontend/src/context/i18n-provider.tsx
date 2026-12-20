"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { usePathname, useRouter } from "next/navigation";
import { isStaffPath } from "@/i18n/locale-scope";
import {
  DEFAULT_LOCALE,
  LOCALE_COOKIE,
  LOCALE_STORAGE_KEY,
  formatLocalizedDate,
  formatLocalizedNumber,
  isLocale,
  toHtmlLang,
  translator,
  type Locale,
} from "@/i18n";

interface I18nContextValue {
  locale: Locale;
  setLocale: (next: Locale) => void;
  t: (key: string, vars?: Record<string, string | number>) => string;
  formatDate: (
    date: string | number | Date,
    options?: Intl.DateTimeFormatOptions,
  ) => string;
  formatNumber: (value: number, options?: Intl.NumberFormatOptions) => string;
}

const I18nContext = createContext<I18nContextValue | undefined>(undefined);

function applyLocaleToDocument(locale: Locale) {
  if (typeof document !== "undefined") {
    document.documentElement.lang = toHtmlLang(locale);
  }
}

function persistPublicLocale(locale: Locale) {
  window.localStorage.setItem(LOCALE_STORAGE_KEY, locale);
  document.cookie = `${LOCALE_COOKIE}=${locale}; path=/; max-age=31536000; samesite=lax`;
}

export function I18nProvider({
  initialPublicLocale = DEFAULT_LOCALE,
  children,
}: {
  initialPublicLocale?: Locale;
  children: ReactNode;
}) {
  const router = useRouter();
  const pathname = usePathname();
  const staff = isStaffPath(pathname);
  const [publicLocale, setPublicLocale] = useState<Locale>(initialPublicLocale);
  const locale = staff ? DEFAULT_LOCALE : publicLocale;

  useEffect(() => {
    if (staff) return;
    const explicit = new URLSearchParams(window.location.search).get("lang");
    if (isLocale(explicit)) {
      persistPublicLocale(explicit);
      setPublicLocale(explicit);
      return;
    }

    const saved = window.localStorage.getItem(LOCALE_STORAGE_KEY);
    if (!isLocale(saved)) return;
    setPublicLocale(saved);
    const localeCookie = document.cookie
      .split("; ")
      .find((cookie) => cookie.startsWith(`${LOCALE_COOKIE}=`));
    if (localeCookie !== `${LOCALE_COOKIE}=${saved}`) {
      persistPublicLocale(saved);
      router.refresh();
    }
  }, [pathname, router, staff]);

  useEffect(() => {
    applyLocaleToDocument(locale);
  }, [locale]);

  const setLocale = useCallback(
    (next: Locale) => {
      if (staff) return;
      persistPublicLocale(next);
      setPublicLocale(next);
      applyLocaleToDocument(next);
      const url = new URL(window.location.href);
      if (url.searchParams.has("lang")) {
        url.searchParams.delete("lang");
        window.history.replaceState(window.history.state, "", url);
      }
      router.refresh();
    },
    [router, staff],
  );

  const t = useMemo(() => translator(locale), [locale]);
  const formatDate = useCallback(
    (date: string | number | Date, options?: Intl.DateTimeFormatOptions) =>
      formatLocalizedDate(date, locale, options),
    [locale],
  );
  const formatNumber = useCallback(
    (value: number, options?: Intl.NumberFormatOptions) =>
      formatLocalizedNumber(value, locale, options),
    [locale],
  );

  const value = useMemo(
    () => ({ locale, setLocale, t, formatDate, formatNumber }),
    [locale, setLocale, t, formatDate, formatNumber],
  );

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export function useI18n(): I18nContextValue {
  const ctx = useContext(I18nContext);
  if (!ctx) throw new Error("useI18n must be used within I18nProvider");
  return ctx;
}

const FALLBACK_T = translator(DEFAULT_LOCALE);

export function useOptionalI18n(): {
  locale: Locale;
  setLocale: (next: Locale) => void;
  t: (key: string, vars?: Record<string, string | number>) => string;
} {
  const ctx = useContext(I18nContext);
  return ctx
    ? { locale: ctx.locale, setLocale: ctx.setLocale, t: ctx.t }
    : { locale: DEFAULT_LOCALE, setLocale: () => undefined, t: FALLBACK_T };
}

/** Renders children in a fixed language WITHOUT touching cookies, storage or the document (admin EN / KH preview). */
export function I18nPreviewScope({
  locale,
  children,
}: {
  locale: Locale;
  children: ReactNode;
}) {
  const parent = useContext(I18nContext);
  const value = useMemo<I18nContextValue>(
    () => ({
      locale,
      setLocale: parent?.setLocale ?? (() => undefined),
      t: translator(locale),
      formatDate: (d, o) => formatLocalizedDate(d, locale, o),
      formatNumber: (n, o) => formatLocalizedNumber(n, locale, o),
    }),
    [locale, parent],
  );
  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}
