/* AppCombobox: fully custom searchable select. Works with a fixed list OR with the server:
 * pass `onSearchChange` and the list is whatever the API returned for the typed text (nothing is filtered in the browser). */
"use client";

import { AppInput } from "@/components/custom/app-input";
import { AppButton } from "@/components/custom/app-button";
import { useEffect, useMemo, useState, type ReactNode } from "react";
import { Check, ChevronDown, Loader2, Search, X } from "lucide-react";
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@/components/ui/popover";
import { cn } from "@/lib/utils";

export interface ComboboxOption {
  value: string;
  label: string;
  description?: string;
  searchText?: string;
  icon?: ReactNode;
  hint?: string;
  disabled?: boolean;
}

export interface AppComboboxProps {
  id?: string;
  options: ComboboxOption[];
  value?: string;
  onValueChange: (value: string) => void;
  placeholder?: string;
  searchPlaceholder?: string;
  emptyText?: string;
  disabled?: boolean;
  className?: string;
  /** Visual variant: "pill" (default rounded search bar) or "field" (matches form SelectTrigger/Input). */
  variant?: "pill" | "field";
  /** Whether a non-empty value shows an inline Clear (X) icon instead of ChevronDown. Defaults to true. */
  clearable?: boolean;
  /** Optional content shown above the listbox when search query is empty (e.g. quick local action). */
  headerSlot?: ReactNode;
  /** Controlled open state (optional). */
  open?: boolean;
  onOpenChange?: (open: boolean) => void;
  triggerTestId?: string;
  searchInputTestId?: string;
  /** Server-side search: called (debounced) with the typed text; the parent loads new options from the API. */
  onSearchChange?: (query: string) => void;
  loading?: boolean;
  /** Shows a "clear" option that sets the value to "" (e.g. "All categories"). */
  clearLabel?: string;
  leadingIcon?: ReactNode;
  "aria-label"?: string;
  "aria-invalid"?: boolean;
  "aria-describedby"?: string;
}

export function AppCombobox({
  id,
  options,
  value,
  onValueChange,
  placeholder = "Select…",
  searchPlaceholder = "Search…",
  emptyText = "Nothing found",
  disabled = false,
  className,
  variant = "pill",
  clearable = true,
  headerSlot,
  open: controlledOpen,
  onOpenChange: controlledOnOpenChange,
  triggerTestId,
  searchInputTestId,
  onSearchChange,
  loading = false,
  clearLabel,
  leadingIcon,
  "aria-label": ariaLabel,
  "aria-invalid": ariaInvalid,
  "aria-describedby": ariaDescribedBy,
}: AppComboboxProps) {
  const [uncontrolledOpen, setUncontrolledOpen] = useState(false);
  const [query, setQuery] = useState("");

  const isOpen = controlledOpen ?? uncontrolledOpen;
  const setOpen = (next: boolean) => {
    if (controlledOpen === undefined) setUncontrolledOpen(next);
    controlledOnOpenChange?.(next);
    if (!next) setQuery("");
  };

  // remote mode: tell the parent what was typed (debounced) so it can call the API
  useEffect(() => {
    if (!onSearchChange) return;
    const t = setTimeout(() => onSearchChange(query.trim()), 250);
    return () => clearTimeout(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [query]);

  const normValue = (value ?? "").trim().toLowerCase();
  const selected = options.find((o) => o.value.toLowerCase() === normValue);
  const visible = useMemo(() => {
    if (onSearchChange) return options; // the API already searched
    const q = query.trim().toLowerCase();
    if (!q) return options;
    const terms = q.split(/\s+/).filter(Boolean);
    return options.filter((o) => {
      const haystack = (
        o.searchText ??
        `${o.label} ${o.value} ${o.description ?? ""} ${o.hint ?? ""}`
      ).toLowerCase();
      return terms.every((t) => haystack.includes(t));
    });
  }, [options, query, onSearchChange]);

  const pick = (v: string) => {
    onValueChange(v);
    setOpen(false);
  };

  const isField = variant === "field";

  return (
    <Popover open={isOpen} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <AppButton
          variant="plain"
          id={id}
          type="button"
          role="combobox"
          aria-expanded={isOpen}
          aria-label={ariaLabel}
          aria-invalid={ariaInvalid}
          aria-describedby={ariaDescribedBy}
          disabled={disabled}
          data-testid={triggerTestId}
          className={cn(
            isField
              ? cn(
                  "group flex h-10 w-full cursor-pointer select-none items-center justify-between gap-2 whitespace-nowrap rounded-xl border border-[var(--border-subtle-hex)] bg-[var(--bg-surface)] px-3.5 py-2 text-left text-sm text-foreground shadow-2xs ring-offset-background transition-colors",
                  "hover:border-border hover:bg-[var(--bg-surface-hover)] focus:outline-none focus:border-primary/70 focus:ring-2 focus:ring-primary/20 disabled:cursor-not-allowed disabled:opacity-50",
                  ariaInvalid && "border-destructive focus:ring-destructive/30",
                )
              : cn(
                  "flex w-full items-center gap-2.5 rounded-full bg-card px-4 text-left text-sm ring-1 ring-border/70 transition",
                  "hover:ring-primary/50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary disabled:opacity-50",
                  isOpen && "ring-2 ring-primary",
                ),
            className,
          )}
        >
          <span className="flex min-w-0 flex-1 items-center gap-2">
            {leadingIcon && (
              <span className="shrink-0 text-muted-foreground/80">
                {leadingIcon}
              </span>
            )}
            {selected ? (
              <span className="flex min-w-0 flex-1 items-baseline gap-2">
                <span className="truncate font-medium">{selected.label}</span>
                {isField && selected.description && (
                  <span className="hidden truncate text-xs text-muted-foreground sm:inline">
                    {selected.description}
                  </span>
                )}
              </span>
            ) : value ? (
              <span className="truncate font-medium">{value}</span>
            ) : (
              <span className="truncate text-muted-foreground">
                {placeholder}
              </span>
            )}
          </span>
          {clearable && value ? (
            <span
              role="button"
              aria-label="Clear"
              onClick={(e) => {
                e.stopPropagation();
                pick("");
              }}
              className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-muted text-muted-foreground hover:bg-accent"
            >
              <X className="h-3 w-3" />
            </span>
          ) : (
            <ChevronDown
              className={cn(
                "h-4 w-4 shrink-0 transition-transform",
                isField
                  ? "text-muted-foreground/70 duration-200"
                  : "text-muted-foreground",
                isOpen && "rotate-180",
              )}
              aria-hidden="true"
            />
          )}
        </AppButton>
      </PopoverTrigger>

      <PopoverContent
        align="start"
        sideOffset={isField ? 6 : 8}
        className={cn(
          "w-[var(--radix-popover-trigger-width)] shadow-xl",
          isField ? "min-w-72 rounded-2xl p-2" : "min-w-64 rounded-3xl p-2",
        )}
      >
        <div className="relative">
          <Search
            className={cn(
              "pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-muted-foreground",
              isField ? "h-3.5 w-3.5" : "h-4 w-4",
            )}
            aria-hidden="true"
          />
          <AppInput
            autoFocus
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            data-testid={searchInputTestId}
            placeholder={searchPlaceholder}
            className={cn(
              "w-full outline-none placeholder:text-muted-foreground",
              isField
                ? "rounded-xl bg-muted/60 pl-8 pr-8 text-xs focus:bg-muted"
                : "h-10 rounded-full bg-muted/70 pl-9 pr-9 text-sm focus:bg-muted",
            )}
          />
          {loading && (
            <Loader2 className="absolute right-3 top-1/2 h-4 w-4 -translate-y-1/2 animate-spin text-muted-foreground" />
          )}
        </div>

        {headerSlot && !query.trim() && (
          <div className="mt-1.5">{headerSlot}</div>
        )}

        <div
          role="listbox"
          className={cn(
            "max-h-64 space-y-0.5 overflow-y-auto",
            isField ? "mt-1.5 pr-0.5" : "mt-2",
          )}
        >
          {clearLabel && !query && (
            <AppButton
              variant="plain"
              type="button"
              onClick={() => pick("")}
              className={cn(
                "flex w-full items-center gap-3 text-left transition-colors hover:bg-accent",
                isField
                  ? "rounded-xl px-2.5 py-2 text-xs"
                  : "rounded-2xl px-3 py-2.5 text-sm",
                !value && "bg-primary/10 font-semibold text-primary",
              )}
            >
              <span className="flex-1 truncate">{clearLabel}</span>
              {!value && <Check className="h-4 w-4 shrink-0" />}
            </AppButton>
          )}
          {visible.length === 0 && !loading ? (
            <p
              className={cn(
                "py-6 text-center text-muted-foreground",
                isField ? "text-xs" : "text-sm",
              )}
            >
              {emptyText}
            </p>
          ) : (
            visible.map((o) => {
              const active = o.value.toLowerCase() === normValue;
              return (
                <AppButton
                  variant="plain"
                  key={o.value}
                  type="button"
                  role="option"
                  aria-selected={active}
                  disabled={o.disabled}
                  onClick={() => pick(o.value)}
                  className={cn(
                    "flex w-full items-center justify-between gap-2 text-left transition-colors hover:bg-accent disabled:cursor-not-allowed disabled:opacity-50",
                    isField
                      ? "rounded-xl px-2.5 py-2 text-xs"
                      : "rounded-2xl px-3 py-2.5 text-sm",
                    active && "bg-primary/10 font-semibold text-primary",
                  )}
                >
                  <div className="flex min-w-0 flex-1 items-center gap-2.5">
                    {o.icon}
                    <div className="min-w-0 flex-1">
                      <div className="truncate font-medium text-foreground">
                        {o.label}
                      </div>
                      {o.description && (
                        <div className="truncate text-[11px] font-normal text-muted-foreground">
                          {o.description}
                        </div>
                      )}
                    </div>
                  </div>
                  <div className="flex shrink-0 items-center gap-2">
                    {o.hint && (
                      <span className="font-mono text-xs tabular-nums text-muted-foreground">
                        {o.hint}
                      </span>
                    )}
                    {active && (
                      <Check
                        className={cn(
                          "shrink-0 text-primary",
                          isField ? "h-3.5 w-3.5" : "h-4 w-4",
                        )}
                        aria-hidden="true"
                      />
                    )}
                  </div>
                </AppButton>
              );
            })
          )}
        </div>
      </PopoverContent>
    </Popover>
  );
}
