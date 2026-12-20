/* One place that turns any failure (API error, network problem, unknown throw) into a short, friendly sentence. */

import type { ApiFailure } from "./api-contract";

interface ErrorLike {
  message?: string;
  code?: string;
  response?: { status?: number; data?: Partial<ApiFailure> };
}

/** Plain-language message per HTTP status, used when the server gave nothing readable. */
const BY_STATUS: Record<number, string> = {
  400: "Something in that request doesn't look right. Please check it and try again.",
  401: "Please sign in to continue.",
  403: "You don't have permission to do that.",
  404: "We couldn't find what you were looking for.",
  408: "That took too long. Please try again.",
  409: "That conflicts with something that already exists.",
  413: "That file is too big. Please choose a smaller one.",
  422: "We couldn't do that with the information provided.",
  429: "You're going a little fast. Please wait a moment and try again.",
  500: "Something went wrong on our side. Please try again in a moment.",
  502: "Our service is restarting. Please try again in a moment.",
  503: "Our service is temporarily unavailable. Please try again in a moment.",
  504: "That took too long. Please try again.",
};

export const NETWORK_MESSAGE =
  "We can't reach the server right now. Please check your connection and try again.";
export const GENERIC_MESSAGE = "Something went wrong. Please try again.";

/** Technical wording that should never reach a person. */
const TECHNICAL =
  /(exception|stack|null pointer|sql|hibernate|jdbc|undefined|nullpointer|status code \d+|axioserror|unexpected token|cannot read)/i;

export function getErrorCode(error: unknown): string | undefined {
  const code = (error as ErrorLike | null)?.response?.data?.data?.errorCode;
  return typeof code === "string" ? code : undefined;
}

export function getErrorMessage(error: unknown, fallback?: string): string {
  const e = (error ?? {}) as ErrorLike;
  if (typeof error === "string" && error && !TECHNICAL.test(error))
    return error;

  const status = e.response?.status;
  const serverMessage = e.response?.data?.message;

  // the API already sends friendly messages: trust them (except for server crashes / technical text)
  if (
    serverMessage &&
    !TECHNICAL.test(serverMessage) &&
    (!status || status < 500)
  )
    return serverMessage;

  if (
    !e.response &&
    (e.code === "ERR_NETWORK" ||
      /network error|failed to fetch/i.test(e.message ?? ""))
  )
    return NETWORK_MESSAGE;
  if (e.code === "ECONNABORTED") return BY_STATUS[408];
  if (status && BY_STATUS[status]) return BY_STATUS[status];
  if (serverMessage && !TECHNICAL.test(serverMessage)) return serverMessage;
  return fallback ?? GENERIC_MESSAGE;
}
