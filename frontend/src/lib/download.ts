/** One shared way to hand a file to the browser. Every download in the app (single image, ZIP item, PDF, report) goes through here. */

const MIME_BY_EXT: Record<string, string> = {
  png: "image/png",
  jpg: "image/jpeg",
  jpeg: "image/jpeg",
  gif: "image/gif",
  webp: "image/webp",
  svg: "image/svg+xml",
  tif: "image/tiff",
  tiff: "image/tiff",
  jp2: "image/jp2",
  jpx: "image/jpx",
  bmp: "image/bmp",
  pdf: "application/pdf",
  zip: "application/zip",
  json: "application/json",
  txt: "text/plain",
  csv: "text/csv",
  md: "text/markdown",
  html: "text/html",
  xml: "application/xml",
  docx: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  xlsx: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
  pptx: "application/vnd.openxmlformats-officedocument.presentationml.presentation",
};

/** Long enough for Safari / mobile browsers to finish handing the file to the download manager before the blob URL dies. */
export const BLOB_URL_LIFETIME_MS = 60_000;

export const mimeForFilename = (filename: string): string =>
  MIME_BY_EXT[filename.split(".").pop()?.toLowerCase() ?? ""] ??
  "application/octet-stream";

export const baseName = (path: string): string => path.split("/").pop() || path;

/** Saves `blob` as `filename` (a real download, never an inline tab). Throws for an empty blob so callers can show a message. */
export function saveBlobAs(blob: Blob, filename: string): void {
  if (!blob || blob.size === 0)
    throw new Error("There is nothing to download.");
  const name = baseName(filename) || "download";
  const type =
    blob.type && blob.type !== "application/octet-stream"
      ? blob.type
      : mimeForFilename(name);
  const typed = blob.type === type ? blob : new Blob([blob], { type });
  const url = URL.createObjectURL(typed);
  const a = document.createElement("a");
  a.href = url;
  a.download = name;
  a.rel = "noopener";
  a.style.display = "none";
  document.body.appendChild(a);
  try {
    a.click();
  } finally {
    a.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), BLOB_URL_LIFETIME_MS);
  }
}
