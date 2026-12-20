import "../movie.css";
import { getT } from "@/i18n/server";
import { PublicNavigation } from "@/components/public-navigation";
import Link from "next/link";

export default async function PublicLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const { t } = await getT();
  return (
    <div className="movie-site">
      <header className="site-header">
        <div className="wrap navbar">
          <PublicNavigation />
        </div>
      </header>
      <main className="wrap main">{children}</main>
      <footer>
        <div className="wrap footer-row">
          <Link href="/" className="wordmark">
            ShadowMovies
          </Link>
          <Link href="/movies">{t("home.browse")}</Link>
          <Link href="/admin">{t("footer.admin")}</Link>
        </div>
      </footer>
    </div>
  );
}
