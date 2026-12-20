export const ROUTE_STATE_PARAM = "q";

export type RouteState = object;

const isEmpty = (v: unknown) =>
  v === undefined ||
  v === null ||
  v === "" ||
  (Array.isArray(v) && v.length === 0);

/** Drops empty values and values equal to their default, so default views serialise to {}. */
export function stripDefaults<S extends RouteState>(
  state: S,
  defaults: Partial<S> = {},
): Partial<S> {
  const out: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(state)) {
    if (isEmpty(v)) continue;
    const d = (defaults as Record<string, unknown>)[k];
    if (d !== undefined && JSON.stringify(d) === JSON.stringify(v)) continue;
    out[k] = v;
  }
  return out as Partial<S>;
}

/** Stable string of the non-default state (sorted keys). Used to tell "same view" from "different view". */
export function stateKey<S extends RouteState>(
  state: S,
  defaults: Partial<S> = {},
): string {
  const s = stripDefaults(state, defaults) as Record<string, unknown>;
  return JSON.stringify(
    Object.keys(s)
      .sort()
      .map((k) => [k, s[k]]),
  );
}

/** Keep search text and record IDs in the current tab, with an opaque history key in the URL. */
export function encodeRouteState<S extends RouteState>(
  state: S,
  defaults: Partial<S> = {},
): string {
  const changed = stripDefaults(state, defaults);
  if (!Object.keys(changed).length) return "";
  try {
    const key = crypto.randomUUID();
    sessionStorage.setItem("sm:route:" + key, JSON.stringify(changed));
    return key;
  } catch {
    return "";
  }
}

export function decodeRouteState<S extends RouteState = RouteState>(
  token: string | null | undefined,
): Partial<S> | null {
  if (!token || !/^[a-f0-9-]{36}$/.test(token)) return null;
  try {
    const value = JSON.parse(
      sessionStorage.getItem("sm:route:" + token) ?? "null",
    );
    return value && typeof value === "object" && !Array.isArray(value)
      ? value
      : null;
  } catch {
    return null;
  }
}
