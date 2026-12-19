'use client';
export default function ErrorPage({ reset }: { reset: () => void }) {
  return <section className="panel"><h1>Couldn’t load this page</h1><button className="btn primary" onClick={reset}>Try again</button></section>;
}
