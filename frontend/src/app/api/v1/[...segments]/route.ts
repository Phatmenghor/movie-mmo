import type { NextRequest } from "next/server";
import { backend } from "@/catalog";
import { proxy } from "@/lib/upstream-proxy";

function route(request: NextRequest) {
  return proxy(request, backend());
}
export {
  route as GET,
  route as HEAD,
  route as POST,
  route as PUT,
  route as DELETE,
};
