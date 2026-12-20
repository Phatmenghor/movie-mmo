import type { ApiResponse } from "@/lib/api-contract";

export type ProviderCode = "DAILYMOTION" | "RUMBLE" | "PEERTUBE";
export type Genre = {
  id: number;
  name: string;
  name_km?: string | null;
  image?: string | null;
};
export type Movie = {
  id: number;
  title: string;
  synopsis: string;
  release_year: number;
  rating: number;
  genre_id: number | null;
  genre?: string;
  featured: boolean;
  trending: boolean;
  published: boolean;
  poster: string | null;
  backdrop: string | null;
  thumbnail: string | null;
  title_km?: string | null;
  synopsis_km?: string | null;
  summary_en?: string | null;
  summary_km?: string | null;
  genre_km?: string | null;
  needs_video_migration: boolean;
  source_count: number;
};
export type PlaybackSource = {
  id: number;
  provider: ProviderCode;
  display_name: string;
  embed_url: string;
  external_video_id: string;
  priority: number;
  duration_seconds: number | null;
  health: "UNKNOWN" | "UP" | "DEGRADED" | "DOWN";
};
export type PlaybackConfig = { readinessTimeoutMs: number; maxRetries: number };
export type Ad = {
  id: number;
  title: string;
  title_km?: string | null;
  slot_id: string;
  placement: "header" | "sidebar" | "inline";
  banner: string | null;
  script_url: string | null;
  target_url: string | null;
  enabled: boolean;
  impressions: number;
  clicks: number;
};
export const mediaMiddleware = () =>
  process.env.MEDIA_MIDDLEWARE_URL || "http://127.0.0.1:8390";
export const backend = () =>
  process.env.BACKEND_API_URL || "http://127.0.0.1:8081";

export async function get<T>(path: string): Promise<T> {
  const res = await fetch(backend() + "/api/v1" + path, {
    cache: "no-store",
    signal: AbortSignal.timeout(5000),
  });
  if (!res.ok) throw new Error("Catalog request failed (" + res.status + ")");
  return ((await res.json()) as ApiResponse<T>).data;
}
