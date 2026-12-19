import Link from 'next/link';
export default function NotFound() { return <section className="panel"><h1>Page not found</h1><Link href="/movies" className="btn primary">Browse movies</Link></section>; }
