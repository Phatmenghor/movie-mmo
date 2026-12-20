import type { Metadata } from "next";
import { getT } from "./server";

export async function localizedMetadata(
  path: string,
  titleKey: string,
  content?: { title: string; description?: string },
): Promise<Metadata> {
  const { t, locale } = await getT();
  const title = content?.title ?? t(titleKey);
  const description = content?.description ?? t("home.description");
  return {
    title,
    description,
    alternates: {
      canonical: path + "?lang=" + locale,
      languages: {
        en: path + "?lang=en",
        km: path + "?lang=km",
        "x-default": path,
      },
    },
    openGraph: {
      title,
      description,
      locale: locale === "km" ? "km_KH" : "en_US",
      alternateLocale: [locale === "km" ? "en_US" : "km_KH"],
      url: path + "?lang=" + locale,
    },
  };
}
