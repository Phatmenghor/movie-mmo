import './reference.css';
import './movie.css';
import Link from 'next/link';
import { Clapperboard, Search } from 'lucide-react';
import Theme from './components/theme';

export const metadata = { title: { default: 'ShadowMovies', template: '%s · ShadowMovies' }, description: 'Discover, browse, and watch movies.' };

export default function Layout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="en" className="dark" suppressHydrationWarning><body>
    <script dangerouslySetInnerHTML={{ __html: "try{document.documentElement.classList.toggle('dark',localStorage.getItem('movie-theme')!=='light')}catch{}" }} />
    <header className="site-header"><div className="wrap navbar">
      <Link href="/" className="wordmark"><span><Clapperboard size={20} /></span> ShadowMovies</Link>
      <nav aria-label="Main navigation"><Link href="/">Home</Link><Link href="/movies">Browse</Link></nav>
      <div className="nav-right"><Link className="icon-button" href="/movies#search" aria-label="Search movies"><Search size={18} /></Link><Theme /></div>
    </div></header>
    <main className="wrap main">{children}</main>
    <footer><div className="wrap footer-row"><Link href="/" className="wordmark">ShadowMovies</Link><Link href="/movies">Browse movies</Link><Link href="/admin">Admin</Link></div></footer>
  </body></html>;
}
