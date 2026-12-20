import { axiosClientWithAuth } from "@/utils/axios";
import type { ApiResponse } from "@/lib/api-contract";
import { getErrorMessage } from "@/lib/errors";

export type ImageCategory = string;

export async function upload(file: File, category: ImageCategory, progress: (value: number) => void, variants: "SMALL" | "BOTH" = "BOTH"): Promise<string> {
  const form = new FormData();
  form.set('category', category);
  form.set('file', file);
  form.set('variants', variants);
  try {
    const response = await axiosClientWithAuth.post<ApiResponse<{ path: string }>>('/api/v1/media/upload', form, {
      timeout: 60000,
      onUploadProgress: event => { if (event.total) progress(Math.round(event.loaded / event.total * 100)); },
    });
    return response.data.data.path;
  } catch (error) {
    throw new Error(getErrorMessage(error));
  }
}
