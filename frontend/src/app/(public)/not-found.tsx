import { getT } from "@/i18n/server";
import Link from 'next/link';
export default async function NotFound() { const { t } = await getT(); return <section className="panel"><h1>{t("errors.pageNotFound")}</h1><Link href="/movies" className="btn primary">{t("home.browse")}</Link></section>; }
