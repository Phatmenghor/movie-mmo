import { AppButton } from "@/components/custom";
import { getT } from "@/i18n/server";
import Link from "next/link";
export default async function NotFound() {
  const { t } = await getT();
  return (
    <section className="panel">
      <h1>{t("errors.pageNotFound")}</h1>
      <AppButton asChild>
        <Link href="/movies">{t("home.browse")}</Link>
      </AppButton>
    </section>
  );
}
