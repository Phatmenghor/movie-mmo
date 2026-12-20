import "server-only";
import { cookies, headers } from "next/headers";
import {
  DEFAULT_LOCALE,
  LOCALE_COOKIE,
  isLocale,
  translator,
  type Locale,
} from "./index";

import { LOCALE_OVERRIDE_HEADER, STAFF_LOCALE_HEADER } from "./locale-scope";

async function getPublicLocale(request: Headers): Promise<Locale> {
  const store = await cookies();
  const override = request.get(LOCALE_OVERRIDE_HEADER);
  if (isLocale(override)) return override;
  const saved = store.get(LOCALE_COOKIE)?.value;
  if (isLocale(saved)) return saved;
  const match = request
    .get("accept-language")
    ?.split(",")
    .map((part) => {
      const [tag, weight] = part.trim().split(";q=");
      return {
        locale: tag.toLowerCase().split("-")[0],
        rank: weight === undefined ? 1 : Number(weight),
      };
    })
    .filter((choice) => isLocale(choice.locale) && choice.rank > 0)
    .sort((a, b) => b.rank - a.rank)[0]?.locale;
  return isLocale(match) ? match : DEFAULT_LOCALE;
}

export async function getLocale(): Promise<Locale> {
  const request = await headers();
  return request.has(STAFF_LOCALE_HEADER)
    ? DEFAULT_LOCALE
    : getPublicLocale(request);
}

export async function getLocaleContext() {
  const request = await headers();
  const publicLocale = await getPublicLocale(request);
  const locale = request.has(STAFF_LOCALE_HEADER)
    ? DEFAULT_LOCALE
    : publicLocale;
  return { locale, publicLocale, t: translator(locale) };
}

export async function getT() {
  const locale = await getLocale();
  return { locale, t: translator(locale) };
}
