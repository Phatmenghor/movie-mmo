import { useState } from "react";

/** Keep existing content during filter or pagination requests after the first load. */
export function useInitialLoading(pending: boolean) {
  const [loaded, setLoaded] = useState(false);
  if (!pending && !loaded) setLoaded(true);
  return pending && !loaded;
}
