"use client";

import { FormEvent, useState } from "react";
import { useRouter } from "@/hooks/use-router";
import { Search } from "lucide-react";
import { AppButton, AppInput } from "@/components/custom";
import { useI18n } from "@/context/i18n-provider";

export function SearchBox({
  placeholder,
  size = "md",
  initial = "",
}: {
  placeholder: string;
  size?: "md" | "lg";
  initial?: string;
}) {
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
      <form
        onSubmit={submit}
        role="search"
        className="flex w-full items-center gap-2"
      >
        <AppInput
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder={placeholder}
          aria-label={placeholder}
          maxLength={100}
          leftIcon={<Search className="h-4 w-4" aria-hidden="true" />}
          className="rounded-full border-0 bg-card shadow-sm ring-1 ring-border/60 focus-visible:ring-2 focus-visible:ring-primary"
        />
        <AppButton type="submit" className="rounded-full px-5">
          {t("common.search")}
        </AppButton>
      </form>
    );
  }

  return (
    <form
      onSubmit={submit}
      role="search"
      className="relative flex w-full items-center"
    >
      <Search
        className="pointer-events-none absolute left-3 h-4 w-4 text-[var(--text-muted)]"
        strokeWidth={1.85}
        aria-hidden="true"
      />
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
