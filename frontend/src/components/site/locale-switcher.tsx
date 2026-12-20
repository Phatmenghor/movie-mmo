"use client";

import { Check, ChevronDown, Globe } from "lucide-react";
import { AppButton } from "@/components/custom";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { useOptionalI18n } from "@/context/i18n-provider";
import { LOCALES, type Locale } from "@/i18n";
import { cn } from "@/lib/utils";

const LABEL: Record<Locale, string> = {
  en: "English",
  km: "ខ្មែរ",
};

export interface LocaleSwitcherProps {
  current?: Locale;
  value?: Locale;
  onChange?: (locale: Locale) => void;
  variant?: "ghost" | "outline";
  showLabel?: boolean;
  ariaLabel?: string;
  className?: string;
}

export function LocaleSwitcher({
  current: _current,
  value,
  onChange,
  variant = "ghost",
  showLabel = false,
  ariaLabel,
  className,
}: LocaleSwitcherProps) {
  const { locale, setLocale, t } = useOptionalI18n();
  const active = value ?? locale;
  const handleSelect = onChange ?? setLocale;

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <AppButton
          type="button"
          variant={variant}
          size="sm"
          aria-label={ariaLabel ?? t("language.label")}
          className={cn(
            variant === "outline"
              ? "h-10 gap-2 px-3 text-sm font-medium"
              : "gap-1.5 rounded-full px-2.5 text-muted-foreground hover:text-foreground",
            className,
          )}
        >
          <Globe className="h-4 w-4 shrink-0" aria-hidden="true" />
          <span
            className={
              showLabel
                ? "text-sm font-medium"
                : "hidden text-xs font-medium xl:inline"
            }
          >
            {LABEL[active]}
          </span>
          {variant === "outline" && (
            <ChevronDown
              className="h-3.5 w-3.5 opacity-60"
              aria-hidden="true"
            />
          )}
        </AppButton>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-36">
        {LOCALES.map((l) => (
          <DropdownMenuItem
            key={l}
            onClick={() => handleSelect(l)}
            className="flex items-center justify-between"
          >
            <span>{LABEL[l]}</span>
            {active === l && <Check className="h-3.5 w-3.5 text-primary" />}
          </DropdownMenuItem>
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
