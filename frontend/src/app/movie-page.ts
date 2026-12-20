import { cache } from "react";
import type { ApiResponse } from "@/lib/api-contract";
import { notFound } from "next/navigation";
import { backend, type Movie } from "./catalog";

export const publishedMovie = cache(async (id: string): Promise<Movie> => {
  if (!/^\d{1,18}$/.test(id)) notFound();
  const response = await fetch(backend() + "/api/v1/movies/" + id, {
    cache: "no-store",
    signal: AbortSignal.timeout(5000),
  });
  if (response.status === 404) notFound();
  if (!response.ok) throw new Error("Movie could not be loaded");
  return ((await response.json()) as ApiResponse<Movie>).data;
});
