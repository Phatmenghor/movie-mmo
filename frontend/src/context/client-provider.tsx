"use client";

import store from "@/redux/store";
import { ReactNode } from "react";
import { Provider } from "react-redux";
import { TooltipProvider } from "@/components/ui/tooltip";
import { Toaster } from "sonner";
import { ToastContainer } from "react-toastify";
import "react-toastify/dist/ReactToastify.css";
import { AuthBootstrap } from "@/components/shared/common/auth-bootstrap";
import { OfflineBanner } from "@/components/site/offline-banner";
import { ThemeProvider, useTheme } from "@/context/theme-provider";
import { I18nProvider } from "@/context/i18n-provider";
import { DEFAULT_LOCALE, type Locale } from "@/i18n";

interface ClientProvidersProps {
  children: ReactNode;
  initialPublicLocale?: Locale;
}

function ThemedToasters() {
  const { resolvedTheme } = useTheme();
  return (
    <>
      <Toaster theme={resolvedTheme} richColors closeButton />
      <ToastContainer
        position="top-right"
        autoClose={4000}
        hideProgressBar={false}
        newestOnTop={false}
        closeOnClick
        rtl={false}
        pauseOnFocusLoss
        draggable
        pauseOnHover
        theme={resolvedTheme}
      />
    </>
  );
}

export function ClientProviders({
  children,
  initialPublicLocale = DEFAULT_LOCALE,
}: ClientProvidersProps) {
  return (
    <Provider store={store}>
      <ThemeProvider>
        <I18nProvider initialPublicLocale={initialPublicLocale}>
          <AuthBootstrap />
          <OfflineBanner />
          <TooltipProvider>{children}</TooltipProvider>
          <ThemedToasters />
        </I18nProvider>
      </ThemeProvider>
    </Provider>
  );
}
