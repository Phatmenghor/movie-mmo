export const tokenKey = 'movie-admin-token';

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  const token = sessionStorage.getItem(tokenKey);
  if (token) headers.set('Authorization', 'Bearer ' + token);
  if (typeof init.body === 'string') headers.set('Content-Type', 'application/json');
  const response = await fetch(path, { ...init, headers, cache: 'no-store' });
  if (!response.ok) {
    const data = await response.json().catch(() => ({}));
    if (response.status === 401 && path !== '/api/auth/login') {
      sessionStorage.removeItem(tokenKey);
      window.location.assign('/admin/login');
    }
    throw new Error(data.message || 'Request failed (' + response.status + ')');
  }
  return response.status === 204 ? undefined as T : response.json();
}

export type ImageCategory = 'posters' | 'thumbnails' | 'banners' | 'advertisements' | 'genres' | 'general';

/** Uploads one image as multipart form data. The storage service validates it and returns a stable /media/images/... URL. */
export function upload(file: File, category: ImageCategory, progress: (value: number) => void): Promise<string> {
  return new Promise((resolve, reject) => {
    if (file.size > 16 * 1024 ** 2) { reject(new Error('Images must be 16 MB or smaller')); return; }
    const form = new FormData();
    form.set('category', category);
    form.set('file', file);
    const xhr = new XMLHttpRequest();
    xhr.open('POST', '/uploads');
    const token = sessionStorage.getItem(tokenKey);
    if (token) xhr.setRequestHeader('Authorization', 'Bearer ' + token);
    xhr.upload.onprogress = event => { if (event.lengthComputable) progress(Math.round(event.loaded / event.total * 100)); };
    xhr.onerror = () => reject(new Error('Upload failed. Check your connection and try again.'));
    xhr.onload = () => {
      let data: { path?: string; message?: string } = {};
      try { data = JSON.parse(xhr.responseText); } catch { /* non-JSON error body */ }
      if (xhr.status === 401) { sessionStorage.removeItem(tokenKey); window.location.assign('/admin/login'); }
      if (xhr.status === 201 && data.path) resolve(data.path);
      else reject(new Error(data.message || 'Upload failed (' + xhr.status + ')'));
    };
    xhr.send(form);
  });
}
