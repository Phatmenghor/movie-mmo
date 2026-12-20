/* AppImage: the ONE image component for the whole app.
 * - accepts stored images (/api/v1/public/files/{id}), http(s) URLs and local /images paths
 * - picks the right stored size (thumb / medium / large) and a responsive srcSet
 * - falls back to /images/no-image.svg when there is no src or it fails to load
 * - fades in once loaded and shows a soft skeleton while loading */
"use client";

import { useEffect, useState, type ImgHTMLAttributes } from "react";
import { imageSrcSet, resolveImageUrl, type ImageSize } from "@/lib/files";
import { cn } from "@/lib/utils";

export const NO_IMAGE_SRC = "/images/no-image.svg";

export interface AppImageProps
  extends Omit<ImgHTMLAttributes<HTMLImageElement>, "src" | "srcSet"> {
  src?: string | null;
  alt: string;
  /** Which stored size to load (stored images only). */
  size?: ImageSize;
  /** Add a responsive srcSet (160w / 640w / 1600w) for stored images. */
  responsive?: boolean;
  fallbackSrc?: string;
  /** Wrapper classes; when set the image is rendered inside a rounded frame. */
  frameClassName?: string;
  /** Load eagerly with high priority (above-the-fold images). */
  priority?: boolean;
  objectFit?: "cover" | "contain";
}

export function AppImage({
  src,
  alt,
  size = "large",
  responsive = false,
  fallbackSrc = NO_IMAGE_SRC,
  frameClassName,
  priority = false,
  objectFit = "cover",
  className,
  onLoad,
  onError,
  ...rest
}: AppImageProps) {
  const [failed, setFailed] = useState(false);
  const [loaded, setLoaded] = useState(false);

  useEffect(() => {
    setFailed(false);
    setLoaded(false);
  }, [src]);

  const useFallback = !src || failed;
  const resolved = useFallback ? fallbackSrc : resolveImageUrl(src, size);
  const srcSet = !useFallback && responsive ? imageSrcSet(src) : undefined;

  const img = (
    // eslint-disable-next-line @next/next/no-img-element
    <img
      {...rest}
      src={resolved}
      srcSet={srcSet}
      alt={alt}
      loading={priority ? "eager" : "lazy"}
      decoding="async"
      fetchPriority={priority ? "high" : undefined}
      onLoad={(e) => {
        setLoaded(true);
        onLoad?.(e);
      }}
      onError={(e) => {
        if (!failed) setFailed(true);
        onError?.(e);
      }}
      className={cn(
        "transition-opacity duration-300",
        objectFit === "cover" ? "object-cover" : "object-contain",
        loaded || useFallback ? "opacity-100" : "opacity-0",
        frameClassName ? "h-full w-full" : "",
        className,
      )}
    />
  );

  if (!frameClassName) return img;
  return (
    <div
      className={cn(
        "relative overflow-hidden rounded-2xl bg-muted",
        !loaded && !useFallback && "animate-pulse",
        frameClassName,
      )}
    >
      {img}
    </div>
  );
}
