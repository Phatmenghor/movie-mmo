import { NextResponse, type NextRequest } from "next/server";

export function proxy(request: NextRequest) {
  const headers = new Headers(request.headers);
  headers.delete("x-shadowmovies-locale");
  const locale = request.nextUrl.searchParams.get("lang");
  if (locale === "en" || locale === "km") headers.set("x-shadowmovies-locale", locale);
  return NextResponse.next({ request: { headers } });
}

export const config = {
  matcher: ["/((?!api/|media/|uploads/|_next/|favicon.ico|fonts/).*)"],
};
