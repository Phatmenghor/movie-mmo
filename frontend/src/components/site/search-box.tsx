"use client";

import { FormEvent, useState } from "react";
import { useRouter } from "@/hooks/use-router";
import { Search } from "lucide-react";
import { AppButton, AppInput } from "@/components/custom";
import { ROUTES } from "@/constants/app-routes/routes";
import { useI18n } from "@/context/i18n-provider";

export function SearchBox({ placeholder, size = "md", initial = "" }: { placeholder: string; size?: "md" | "lg"; initial?: string }) {
  const router = useRouter();
  const { t } = useI18n();
  const [q, setQ] = useState(initial);
  const submit = (e: FormEvent) => {
    e.preventDefault();
    const v = q.trim();
    router.push(v ? `${"/movies"}?q=${encodeURIComponent(v)}` : "/movies");
  };

  if (size === "lg") {
    return (
      <form onSubmit={submit} role="search" className="relative flex w-full items-center">
        <Search className="pointer-events-none absolute left-4 h-4 w-4 text-[var(--text-muted)]" strokeWidth={1.85} aria-hidden="true" />
        <AppInput
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder={placeholder}
          aria-label={placeholder}
          maxLength={100}
          className="h-12 rounded-full border-0 bg-card pl-11 pr-28 text-base shadow-sm ring-1 ring-border/60 focus-visible:ring-2 focus-visible:ring-primary"
        />
        <AppButton
          type="submit"
          className="absolute right-1.5 h-9 rounded-full px-5 text-sm"
        >
          {t("common.search")}
        </AppButton>
      </form>
    );
  }

  return (
    <form onSubmit={submit} role="search" className="relative flex w-full items-center">
      <Search className="pointer-events-none absolute left-3 h-4 w-4 text-[var(--text-muted)]" strokeWidth={1.85} aria-hidden="true" />
      <AppInput
        value={q}
        onChange={(e) => setQ(e.target.value)}
        placeholder={placeholder}
        aria-label={placeholder}
        maxLength={100}
        className="h-10 rounded-full border-0 bg-muted/70 pl-9 text-sm shadow-none focus-visible:bg-muted"
      />
    </form>
  );
}
