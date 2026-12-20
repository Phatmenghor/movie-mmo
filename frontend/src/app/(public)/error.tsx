"use client";
import { AppButton } from "@/components/custom";
import { useI18n } from "@/context/i18n-provider";
export default function ErrorPage({ reset }: { reset: () => void }) {
  const { t } = useI18n();
  return (
    <section className="panel">
      <h1>{t("errors.pageFailed")}</h1>
      <AppButton type="button" onClick={reset}>
        {t("errors.retry")}
      </AppButton>
    </section>
  );
}
