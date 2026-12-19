"use client";

import { useEffect } from "react";
import { usePathname, useSearchParams } from "next/navigation";
import NextTopLoader from "nextjs-toploader";
import { finishProgress, startProgress } from "@/lib/progress";

export function TopLoader() {
  const pathname = usePathname();
  const query = useSearchParams().toString();

  useEffect(() => {
    finishProgress();
  }, [pathname, query]);

  useEffect(() => {
    const handleHistory = () => {
      if (window.location.pathname !== pathname) startProgress();
    };

    const handleSubmit = (event: SubmitEvent) => {
      const form = event.target;
      if (
        !event.defaultPrevented &&
        form instanceof HTMLFormElement &&
        form.hasAttribute("data-route-progress") &&
        new URL(form.action).origin === window.location.origin
      ) {
        startProgress();
      }
    };

    window.addEventListener("popstate", handleHistory);
    document.addEventListener("submit", handleSubmit);
    return () => {
      window.removeEventListener("popstate", handleHistory);
      document.removeEventListener("submit", handleSubmit);
    };
  }, [pathname]);

  return (
    <NextTopLoader
      color="hsl(var(--primary))"
      height={3}
      showSpinner={false}
      showForHashAnchor={false}
      shadow={false}
      initialPosition={0.1}
      crawlSpeed={200}
      speed={350}
      template='<div class="bar" role="bar" aria-hidden="true"><div class="peg"></div></div>'
    />
  );
}
