"use client";

import { useEffect } from "react";
import { ErrorState } from "@/components/site/error-state";

export default function AdminError({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  useEffect(() => {
    console.warn("Admin route error:", error?.digest || error?.message);
  }, [error]);

  const offline =
    typeof navigator !== "undefined" && navigator.onLine === false;
  return (
    <ErrorState
      variant={offline ? "offline" : "error"}
      area="admin"
      compact
      digest={error?.digest}
      onRetry={reset}
    />
  );
}
