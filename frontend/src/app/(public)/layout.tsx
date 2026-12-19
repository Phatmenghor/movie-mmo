import "../movie.css";
import { getT } from "@/i18n/server";
import { LocaleSwitcher } from "@/components/site/locale-switcher";
import Link from 'next/link';
import { Clapperboard, Search } from 'lucide-react';
import { ThemeToggle } from "@/components/site/theme-toggle";


export default async function PublicLayout({ children }: { children: React.ReactNode }) {
  const { t } = await getT();
  return <div className="movie-site">
    <header className="site-header"><div className="wrap navbar">
      <Link href="/" className="wordmark"><span><Clapperboard size={20} /></span> ShadowMovies</Link>
      <nav aria-label={t("navigation.main")}><Link href="/">{t("navigation.home")}</Link><Link href="/movies">{t("navigation.browse")}</Link></nav>
      <div className="nav-right"><Link className="icon-button" href="/movies#search" aria-label={t("common.search")}><Search size={18} /></Link><LocaleSwitcher /><ThemeToggle /></div>
    </div></header>
    <main className="wrap main">{children}</main>
    <footer><div className="wrap footer-row"><Link href="/" className="wordmark">ShadowMovies</Link><Link href="/movies">{t("home.browse")}</Link><Link href="/admin">{t("footer.admin")}</Link></div></footer>
  </div>;
}
