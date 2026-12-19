/* Unified error / status page component backed by AppStatusPage. */
"use client";

import {
  AppStatusPage,
  type AppStatusPageProps,
  type StatusPageArea,
  type StatusPageVariant,
} from "@/components/custom/app-status-page";

export type ErrorVariant = StatusPageVariant;
export type ErrorArea = StatusPageArea;
export type ErrorStateProps = AppStatusPageProps;

/** Friendly full-page status screen for 404, 500, maintenance, 403, 401, offline, and rate limit states. */
export function ErrorState(props: ErrorStateProps) {
  return <AppStatusPage {...props} />;
}
