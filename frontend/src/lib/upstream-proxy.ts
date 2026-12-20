import type { NextRequest } from "next/server";
import type { ApiFailure } from "./api-contract";

const requestHeaders = [
  "authorization",
  "content-type",
  "range",
  "if-none-match",
  "origin",
  "x-requested-with",
  "accept-language",
];
const responseHeaders = [
  "content-type",
  "content-length",
  "allow",
  "retry-after",
  "content-range",
  "accept-ranges",
  "cache-control",
  "etag",
  "content-disposition",
  "content-security-policy",
  "cross-origin-resource-policy",
];

export async function proxy(
  request: NextRequest,
  target: string,
): Promise<Response> {
  const { method, nextUrl } = request;
  const headers = new Headers();
  for (const name of requestHeaders) {
    const value = request.headers.get(name);
    if (value) headers.set(name, value);
  }
  const auth = nextUrl.pathname.startsWith("/api/v1/auth/");
  if (auth) {
    const forwardedProto = request.headers.get("x-forwarded-proto");
    if (forwardedProto) headers.set("x-forwarded-proto", forwardedProto);
    const cookie = request.cookies.get("sm-refresh");
    if (cookie) headers.set("cookie", cookie.name + "=" + cookie.value);
  }
  try {
    const options: RequestInit & { duplex?: "half" } = {
      method,
      headers,
      cache: "no-store",
      redirect: "manual",
      signal: request.signal,
    };
    if (method !== "GET" && method !== "HEAD" && request.body) {
      options.body = request.body;
      options.duplex = "half";
    }
    const upstream = await fetch(
      target + nextUrl.pathname + nextUrl.search,
      options,
    );
    const returned = new Headers();
    for (const name of responseHeaders) {
      const value = upstream.headers.get(name);
      if (value) returned.set(name, value);
    }
    if (auth)
      for (const cookie of upstream.headers.getSetCookie())
        returned.append("set-cookie", cookie);
    return new Response(upstream.body, {
      status: upstream.status,
      headers: returned,
    });
  } catch {
    const error: ApiFailure = {
      success: false,
      message: "Service unavailable",
      data: { errorCode: "SERVICE_UNAVAILABLE" },
      timestamp: new Date().toISOString(),
    };
    return Response.json(error, {
      status: 503,
      headers: { "Cache-Control": "no-store" },
    });
  }
}
