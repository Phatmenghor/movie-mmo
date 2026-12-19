/**
 * A tiny signal for "the server data changed": the axios client fires it after every successful write
 * (create / update / delete / save), and the Redux store listens to it to drop cached table pages.
 * It lives on its own so axios and the store never import each other.
 */
type Listener = () => void;
const listeners = new Set<Listener>();

export function onDataChanged(fn: Listener): () => void {
  listeners.add(fn);
  return () => listeners.delete(fn);
}

export function notifyDataChanged(): void {
  listeners.forEach((fn) => {
    try { fn(); } catch { /* a listener must never break a request */ }
  });
}

/** True for a request that changes data: any write that is not a list / search query or a sign-in call. */
export function isDataWrite(method: string | undefined, url: string | undefined): boolean {
  const m = (method ?? "get").toLowerCase();
  if (m === "get" || m === "head" || m === "options") return false;
  const path = (url ?? "").split("?")[0];
  if (/\/(all|search|list)$/.test(path)) return false;                    // paged list queries are POSTs
  if (/\/auth\/(login|refresh|google|register|logout)/.test(path)) return false;
  if (/\/public\/jobs/.test(path)) return false;                          // running a tool changes no admin list
  return true;
}
