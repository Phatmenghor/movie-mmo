// src/app/layout.tsx
import type { Metadata, Viewport } from "next";
import "../styles/globals.css";
import { ReactNode, Suspense } from "react";
import { TopLoader } from "@/components/shared/common/top-loader";
import { ClientProviders } from "@/context/client-provider";
import { ScrollToTopOnRouteChange } from "@/components/shared/common/scroll-to-top-on-route-change";
import { SITE_NAME, SITE_URL } from "@/lib/site";
import { getLocaleContext, getT } from "@/i18n/server";
import { toHtmlLang } from "@/i18n";
import { notoSansKhmer, plusJakartaSans } from "@/i18n/fonts";

export async function generateMetadata(): Promise<Metadata> {
  const { t } = await getT();
  return {
    metadataBase: new URL(SITE_URL),
    title: { template: `%s | ${SITE_NAME}`, default: `${SITE_NAME}` },
    description: t("home.description"),
    applicationName: SITE_NAME,
    openGraph: { type: "website", siteName: SITE_NAME, url: SITE_URL },
    twitter: { card: "summary_large_image" },
  };
}

// Zooming is never disabled: pinch-zoom is an accessibility requirement.
export const viewport: Viewport = { width: "device-width", initialScale: 1 };

export default async function RootLayout({
  children,
}: {
  children: ReactNode;
}) {
  const { locale, publicLocale, t } = await getLocaleContext();
  return (
    <html
      lang={toHtmlLang(locale)}
      className={`${plusJakartaSans.variable} ${notoSansKhmer.variable}`}
      suppressHydrationWarning
    >
      <head>
        <script
          dangerouslySetInnerHTML={{
            __html: `(function(){try{var t=localStorage.getItem("shadowmovies-theme")||"system";var d=t==="dark"||(t==="system"&&window.matchMedia("(prefers-color-scheme:dark)").matches);document.documentElement.classList.toggle("dark",d);document.documentElement.style.colorScheme=d?"dark":"light";}catch(e){}})();`,
          }}
        />
      </head>
      <body
        id="main"
        className="min-h-screen bg-background font-sans antialiased text-foreground selection:bg-primary/20 overflow-x-hidden transition-colors duration-200"
      >
        <a
          href="#main"
          className="sr-only focus:not-sr-only focus:fixed focus:left-2 focus:top-2 focus:z-50 focus:rounded focus:bg-primary focus:px-3 focus:py-2 focus:text-primary-foreground"
        >
          {t("navigation.skip")}
        </a>
        <Suspense fallback={null}>
          <TopLoader />
        </Suspense>
        <ScrollToTopOnRouteChange />
        <ClientProviders initialPublicLocale={publicLocale}>
          {children}
        </ClientProviders>
      </body>
    </html>
  );
}
