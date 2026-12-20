import type { NextRequest } from "next/server";
import { mediaMiddleware } from "@/catalog";
import { proxy } from "@/lib/upstream-proxy";

function route(request: NextRequest) {
  return proxy(request, mediaMiddleware());
}
export { route as GET, route as HEAD };
