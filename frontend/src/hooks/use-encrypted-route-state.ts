/* Reads the encrypted ?q= state synchronously on the first render and writes every later change back with router.replace
 * (no scroll jump, no history spam). External URL changes (Back/Forward, shared link) are reported through onExternalChange. */
"use client";

import { useCallback, useEffect, useMemo, useRef } from "react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import {
  decodeRouteState,
  encodeRouteState,
  ROUTE_STATE_PARAM,
  stateKey,
  type RouteState,
} from "@/lib/route-state";

/** `legacyParams`: plain query params the page used before encrypted state (e.g. ?category=); they are removed on the first write. */
export function useEncryptedRouteState<S extends RouteState>(
  defaults: S,
  onExternalChange?: (state: S) => void,
  options: { legacyParams?: string[] } = {},
) {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const token = searchParams.get(ROUTE_STATE_PARAM);

  const defaultsRef = useRef(defaults);
  const cbRef = useRef(onExternalChange);
  cbRef.current = onExternalChange;

  /** State found in the URL when the page first rendered (null = default view). Stable for the life of the page. */
  const initial = useMemo(() => {
    const d = decodeRouteState<S>(token);
    return d ? ({ ...defaultsRef.current, ...d } as S) : null;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const lastKey = useRef<string>(stateKey(initial ?? defaults, defaults));

  const write = useCallback(
    (state: S) => {
      const key = stateKey(state, defaultsRef.current);
      if (key === lastKey.current) return;
      lastKey.current = key;
      const t = encodeRouteState(state, defaultsRef.current);
      const params = new URLSearchParams(window.location.search);
      if (t) params.set(ROUTE_STATE_PARAM, t);
      else params.delete(ROUTE_STATE_PARAM);
      for (const k of options.legacyParams ?? []) params.delete(k);
      const qs = params.toString();
      router.replace(qs ? `${pathname}?${qs}` : pathname, { scroll: false });
    },
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [router, pathname],
  );

  // Back / Forward / a pasted link changed ?q= without us writing it
  useEffect(() => {
    const decoded = decodeRouteState<S>(token);
    const next = { ...defaultsRef.current, ...(decoded ?? {}) } as S;
    const key = stateKey(next, defaultsRef.current);
    if (key !== lastKey.current) {
      lastKey.current = key;
      cbRef.current?.(next);
    }
  }, [token]);

  return { initial, write };
}
