"use client";

/* Every move to another page starts at the top (scroll 0). Back / forward is left alone so the browser can return
 * you to where you were (e.g. the same spot in a table), and changes on the same page (filters, ?q=) do not jump. */
import { useLayoutEffect, useEffect, useRef } from "react";
import { usePathname } from "next/navigation";

const useBeforePaint =
  typeof window === "undefined" ? useEffect : useLayoutEffect;

export function ScrollToTopOnRouteChange() {
  const pathname = usePathname();
  const first = useRef(true);
  const viaHistory = useRef(false);

  useEffect(() => {
    const onPop = () => {
      viaHistory.current = true;
    };
    window.addEventListener("popstate", onPop);
    return () => window.removeEventListener("popstate", onPop);
  }, []);

  useBeforePaint(() => {
    if (first.current) {
      first.current = false;
      return;
    } // first load: the browser decides (anchors, reload)
    if (viaHistory.current) {
      viaHistory.current = false;
      return;
    }
    if (window.location.hash) return; // a link to a section on the new page
    window.scrollTo({ top: 0, left: 0, behavior: "instant" as ScrollBehavior });
  }, [pathname]);

  return null;
}
