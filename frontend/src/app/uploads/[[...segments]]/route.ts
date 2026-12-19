import type { NextRequest } from 'next/server';
import { media } from '@/catalog';
import { proxy } from '@/lib/upstream-proxy';

function route(request: NextRequest) { return proxy(request, media()); }
export { route as GET, route as POST, route as PUT, route as DELETE };
