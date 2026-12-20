import { NextResponse, type NextRequest } from "next/server";
import {
  isStaffPath,
  LOCALE_OVERRIDE_HEADER,
  STAFF_LOCALE_HEADER,
} from "@/i18n/locale-scope";

export function proxy(request: NextRequest) {
  const headers = new Headers(request.headers);
  headers.delete(LOCALE_OVERRIDE_HEADER);
  headers.delete(STAFF_LOCALE_HEADER);
  if (isStaffPath(request.nextUrl.pathname)) {
    headers.set(STAFF_LOCALE_HEADER, "en");
  } else {
    const locale = request.nextUrl.searchParams.get("lang");
    if (locale === "en" || locale === "km")
      headers.set(LOCALE_OVERRIDE_HEADER, locale);
  }
  return NextResponse.next({ request: { headers } });
}

export const config = {
  matcher: ["/((?!api/|media/|uploads/|_next/|favicon.ico|fonts/).*)"],
};
