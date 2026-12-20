import type { ApiResponse } from "@/lib/api-contract";

export type ProviderCode = "DAILYMOTION" | "RUMBLE" | "PEERTUBE";
export type Classification = {
  id: number;
  name: string;
  name_km: string | null;
  public_id: string;
  description: string | null;
  sort_order: number;
  status: "ACTIVE" | "INACTIVE";
  created_at: string;
  updated_at: string;
};
export type Category = Classification & { image_url: string | null };
export type MovieType = Classification;
export type Group = Classification;

export const classificationFields = {
  category: { endpoint: "categories", labels: "categories", id: "category_id", adminFilter: "categoryId" },
  movieType: { endpoint: "movie-types", labels: "movieTypes", id: "movie_type_id", adminFilter: "movieTypeId" },
  group: { endpoint: "groups", labels: "groups", id: "group_id", adminFilter: "groupId" },
} as const;
export type ClassificationKey = keyof typeof classificationFields;
export const classificationKeys = Object.keys(classificationFields) as ClassificationKey[];
export type ClassificationOptions = Record<ClassificationKey, Classification[]>;
export type Movie = {
  id: number;
  title: string;
  rating: number;
  public_id: string;
  category_id: number | null;
  category: string | null;
  category_km: string | null;
  movie_type_id: number | null;
  movie_type: string | null;
  movie_type_km: string | null;
  group_id: number | null;
  group: string | null;
  group_km: string | null;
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
