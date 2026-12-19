import type { NextRequest } from 'next/server';

const requestHeaders = ['authorization', 'content-type', 'range', 'if-none-match'];
const responseHeaders = ['content-type', 'content-length', 'content-range', 'accept-ranges', 'cache-control', 'etag', 'content-disposition', 'content-security-policy', 'cross-origin-resource-policy'];

export async function proxy(request: NextRequest, target: string): Promise<Response> {
  const { method, nextUrl } = request;
  const headers = new Headers();
  for (const name of requestHeaders) {
    const value = request.headers.get(name);
    if (value) headers.set(name, value);
  }
  try {
    const options: RequestInit & { duplex?: 'half' } = { method, headers, cache: 'no-store', redirect: 'manual', signal: request.signal };
    if (method !== 'GET' && method !== 'HEAD' && request.body) {
      options.body = request.body;
      options.duplex = 'half';
    }
    const upstream = await fetch(target + nextUrl.pathname + nextUrl.search, options);
    const returned = new Headers();
    for (const name of responseHeaders) {
      const value = upstream.headers.get(name);
      if (value) returned.set(name, value);
    }
    return new Response(upstream.body, { status: upstream.status, headers: returned });
  } catch {
    return Response.json({ message: 'Service unavailable' }, { status: 503 });
  }
}
