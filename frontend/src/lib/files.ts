/* Responsive URL helpers for the shared image and profile components. */
export type ImageSize = "thumb" | "medium" | "large";

const API_BASE = (process.env.NEXT_PUBLIC_API_BASE_URL ?? "").replace(
  /\/$/,
  "",
);

/** Absolute URL for a stored image (or any http URL) in the requested size. */
export function resolveImageUrl(
  url?: string | null,
  size: ImageSize = "large",
): string | undefined {
  if (!url) return undefined;
  if (url.startsWith("/media/files/"))
    return (
      url.split("?")[0] + "?size=" + (size === "large" ? "large" : "small")
    );
  if (url.startsWith("/api/"))
    return `${API_BASE}${url.split("?")[0]}?size=${size}`;
  return url;
}

/** srcset so the browser picks 160w / 640w / 1600w by screen size. */
export function imageSrcSet(url?: string | null): string | undefined {
  if (!url?.startsWith("/api/")) return undefined;
  return (["thumb", "medium", "large"] as const)
    .map((s, i) => `${resolveImageUrl(url, s)} ${[160, 640, 1600][i]}w`)
    .join(", ");
}
