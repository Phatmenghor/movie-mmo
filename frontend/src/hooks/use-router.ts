/* Programmatic push and replace share the same global progress bar as links. */
"use client";

import { useMemo } from "react";
import { useRouter as useNextRouter } from "next/navigation";
import { isRouteChange, startProgress } from "@/lib/progress";

export function useRouter() {
  const router = useNextRouter();
  return useMemo(
    () => ({
      ...router,
      push: (href: string, options?: Parameters<typeof router.push>[1]) => {
        if (isRouteChange(href)) startProgress();
        router.push(href, options);
      },
      replace: (
        href: string,
        options?: Parameters<typeof router.replace>[1],
      ) => {
        if (isRouteChange(href)) startProgress();
        router.replace(href, options);
      },
    }),
    [router],
  );
}
