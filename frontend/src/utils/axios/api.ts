import type { ApiResponse } from "@/lib/api-contract";
import { axiosClientWithAuth } from "@/utils/axios";

export async function apiGet<T>(url: string, signal?: AbortSignal): Promise<T> {
  const { data } = await axiosClientWithAuth.get<ApiResponse<T>>(url, {
    signal,
  });
  return data.data;
}

export async function apiPost<T, Body = undefined>(
  url: string,
  body?: Body,
  signal?: AbortSignal,
): Promise<T> {
  const { data } = await axiosClientWithAuth.post<ApiResponse<T>>(url, body, {
    signal,
  });
  return data.data;
}

export async function apiPut<T, Body>(url: string, body: Body): Promise<T> {
  const { data } = await axiosClientWithAuth.put<ApiResponse<T>>(url, body);
  return data.data;
}

export async function apiDelete<T = null>(url: string): Promise<T> {
  const { data } = await axiosClientWithAuth.delete<ApiResponse<T>>(url);
  return data.data;
}
