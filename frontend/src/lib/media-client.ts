import { axiosClientWithAuth } from "@/utils/axios";
import type { ApiResponse } from "@/lib/api-contract";

export async function upload(
  file: File,
  progress: (value: number) => void,
  variants: "SMALL" | "BOTH" = "BOTH",
): Promise<string> {
  const form = new FormData();
  form.set("file", file);
  form.set("variants", variants);
  const response = await axiosClientWithAuth.post<
    ApiResponse<{ path: string }>
  >("/api/v1/media/upload", form, {
    timeout: 60000,
    onUploadProgress: (event) => {
      if (event.total) progress(Math.round((event.loaded / event.total) * 100));
    },
  });
  return response.data.data.path;
}
