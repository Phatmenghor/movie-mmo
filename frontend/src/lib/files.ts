/* Image helpers: upload (single / multiple) and responsive URLs. Images live in the database; one GET endpoint serves any size. */
import { clampPercent } from "@/lib/progress";
import { axiosClientWithAuth } from "@/utils/axios";

export type ImageSize = "thumb" | "medium" | "large";

export interface UploadedImage {
  id: string;
  filename: string;
  contentType: string;
  width: number;
  height: number;
  /** Relative path, e.g. /api/v1/public/files/{id}. Store this on the entity. */
  url: string;
  thumbUrl: string;
  mediumUrl: string;
  largeUrl: string;
}

const API_BASE = (process.env.NEXT_PUBLIC_API_BASE_URL ?? "").replace(/\/$/, "");
export const MAX_IMAGE_MB = 5;

/** Absolute URL for a stored image (or any http URL) in the requested size. */
export function resolveImageUrl(url?: string | null, size: ImageSize = "large"): string | undefined {
  if (!url) return undefined;
  if (url.startsWith("/api/")) return `${API_BASE}${url.split("?")[0]}?size=${size}`;
  return url;
}

/** srcset so the browser picks 160w / 640w / 1600w by screen size. */
export function imageSrcSet(url?: string | null): string | undefined {
  if (!url?.startsWith("/api/")) return undefined;
  return (["thumb", "medium", "large"] as const)
    .map((s, i) => `${resolveImageUrl(url, s)} ${[160, 640, 1600][i]}w`)
    .join(", ");
}

export function validateImage(file: File): string | null {
  if (!file.type.startsWith("image/")) return "Please choose an image file";
  if (file.size > MAX_IMAGE_MB * 1024 * 1024) return `Image must be ${MAX_IMAGE_MB} MB or smaller`;
  return null;
}

export async function uploadImage(file: File, onProgress?: (pct: number) => void): Promise<UploadedImage> {
  const body = new FormData();
  body.append("file", file);
  onProgress?.(1);
  const res = await axiosClientWithAuth.post("/api/v1/files/upload", body, {
    onUploadProgress: (e) => {
      if (e.total && e.total > 0) {
        onProgress?.(clampPercent(Math.round((e.loaded / e.total) * 100), 1, 99));
      }
    },
  });
  onProgress?.(100);
  return res.data.data;
}

export async function uploadImages(files: File[]): Promise<UploadedImage[]> {
  const body = new FormData();
  files.forEach((f) => body.append("files", f));
  return (await axiosClientWithAuth.post("/api/v1/files/upload-multiple", body)).data.data;
}
