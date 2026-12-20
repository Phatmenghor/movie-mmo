import { axiosClientWithAuth } from "@/utils/axios";
import { getErrorMessage } from "@/lib/errors";

export type ImageCategory = 'posters' | 'thumbnails' | 'banners' | 'advertisements' | 'genres' | 'general';

export async function upload(file: File, category: ImageCategory, progress: (value: number) => void): Promise<string> {
  const form = new FormData();
  form.set('category', category);
  form.set('file', file);
  try {
    const response = await axiosClientWithAuth.post<{ path: string }>('/uploads', form, {
      timeout: 60000,
      onUploadProgress: event => { if (event.total) progress(Math.round(event.loaded / event.total * 100)); },
    });
    return response.data.path;
  } catch (error) {
    throw new Error(getErrorMessage(error));
  }
}
