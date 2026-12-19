'use client';
import { useI18n } from '@/context/i18n-provider';
export default function ErrorPage({ reset }: { reset: () => void }) {
  const { t } = useI18n();
  return <section className="panel"><h1>{t("errors.pageFailed")}</h1><button className="btn primary" onClick={reset}>{t("errors.retry")}</button></section>;
}
