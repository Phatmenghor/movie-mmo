/** Scrolls the page back to the top after a page change, so the new rows are read from the start. */
export function scrollPageToTop(): void {
  if (typeof window === "undefined") return;
  const reduce = window.matchMedia?.(
    "(prefers-reduced-motion: reduce)",
  ).matches;
  window.scrollTo({ top: 0, behavior: reduce ? "auto" : "smooth" });
}
