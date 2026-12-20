"use client";

import { AppInput } from "@/components/custom/app-input";
import { useMemo, useState } from "react";
import { Check, ChevronDown, Search } from "lucide-react";
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@/components/ui/popover";
import { cn } from "@/lib/utils";
import { AppButton } from "./app-button";

export interface AppMultiSelectOption {
  value: string;
  label: string;
  description?: string;
  disabled?: boolean;
}

export interface AppMultiSelectProps {
  id?: string;
  options: AppMultiSelectOption[];
  /** Values that are ticked. */
  value: string[];
  onChange: (next: string[]) => void;
  placeholder?: string;
  searchPlaceholder?: string;
  emptyText?: string;
  allLabel?: string;
  noneLabel?: string;
  /** Word after the count when many are chosen ("3 selected"). */
  selectedLabel?: string;
  /** Search box in the list (default: when there are more than 8 options). */
  searchable?: boolean;
  disabled?: boolean;
  /** Each option gets the id `${optionIdPrefix}${value}` while the list is open. */
  optionIdPrefix?: string;
  className?: string;
  "aria-label"?: string;
  "data-testid"?: string;
}

/** Up to this many choices are named in the box; more are summed up as "N selected". */
const SHOWN_NAMES = 2;

/* Dropdown for picking several things: a field-style trigger that sums up the choice, and a list of ticks with All / None. */
export function AppMultiSelect({
  id,
  options,
  value,
  onChange,
  placeholder = "Choose…",
  searchPlaceholder = "Search…",
  emptyText = "Nothing found",
  allLabel = "All",
  noneLabel = "None",
  selectedLabel = "selected",
  searchable,
  disabled = false,
  optionIdPrefix,
  className,
  ...aria
}: AppMultiSelectProps) {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const on = new Set(value);
  const showSearch = searchable ?? options.length > 8;
  const visible = useMemo(() => {
    const q = query.trim().toLowerCase();
    return q
      ? options.filter((o) =>
          `${o.label} ${o.description ?? ""}`.toLowerCase().includes(q),
        )
      : options;
  }, [options, query]);

  const toggle = (v: string) =>
    onChange(
      options
        .map((o) => o.value)
        .filter((x) => (x === v ? !on.has(x) : on.has(x))),
    );
  const chosen = options.filter((o) => on.has(o.value));
  const summary =
    chosen.length === 0
      ? null
      : chosen.length <= SHOWN_NAMES
        ? chosen.map((o) => o.label).join(", ")
        : `${chosen.length} ${selectedLabel}`;

  return (
    <Popover
      open={open}
      onOpenChange={(o) => {
        setOpen(o);
        if (!o) setQuery("");
      }}
    >
      <PopoverTrigger asChild>
        <AppButton
          variant="plain"
          id={id}
          type="button"
          role="combobox"
          aria-expanded={open}
          aria-haspopup="listbox"
          aria-label={aria["aria-label"]}
          data-testid={aria["data-testid"]}
          disabled={disabled}
          className={cn(
            "group flex h-10 w-full cursor-pointer select-none items-center justify-between gap-2 rounded-xl border border-[var(--border-subtle-hex)] bg-[var(--bg-surface)] px-3.5 py-2 text-left text-sm text-foreground shadow-2xs transition-colors",
            "hover:border-border hover:bg-[var(--bg-surface-hover)] focus:border-primary/70 focus:outline-none focus:ring-2 focus:ring-primary/20 disabled:cursor-not-allowed disabled:opacity-50",
            className,
          )}
        >
          <span
            className={cn(
              "min-w-0 flex-1 truncate",
              summary ? "font-medium" : "text-muted-foreground",
            )}
          >
            {summary ?? placeholder}
          </span>
          <span className="flex shrink-0 items-center">
            <ChevronDown
              className={cn(
                "size-4 text-muted-foreground/70 transition-transform duration-200",
                open && "rotate-180",
              )}
              aria-hidden
            />
          </span>
        </AppButton>
      </PopoverTrigger>
      <PopoverContent
        align="start"
        sideOffset={6}
        className="w-[var(--radix-popover-trigger-width)] min-w-64 rounded-2xl p-2 shadow-xl"
      >
        <div className="flex items-center justify-between gap-2 px-1.5 pb-1.5 text-xs">
          <span />
          <span className="flex items-center gap-3">
            <AppButton
              type="button"
              variant="link"
              size="sm"
              className="h-auto p-0 text-xs"
              onClick={() =>
                onChange(
                  options
                    .filter((o) => !o.disabled || on.has(o.value))
                    .map((o) => o.value),
                )
              }
            >
              {allLabel}
            </AppButton>
            <AppButton
              type="button"
              variant="link"
              size="sm"
              className="h-auto p-0 text-xs text-muted-foreground"
              onClick={() =>
                onChange(
                  options
                    .filter((o) => o.disabled && on.has(o.value))
                    .map((o) => o.value),
                )
              }
            >
              {noneLabel}
            </AppButton>
          </span>
        </div>
        {showSearch && (
          <div className="relative mb-1.5">
            <Search
              className="pointer-events-none absolute left-3 top-1/2 size-3.5 -translate-y-1/2 text-muted-foreground"
              aria-hidden
            />
            <AppInput
              autoFocus
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder={searchPlaceholder}
              className="w-full rounded-xl bg-muted/60 pl-8 pr-3 text-xs outline-none placeholder:text-muted-foreground focus:bg-muted"
            />
          </div>
        )}
        <div
          role="listbox"
          aria-multiselectable="true"
          className="max-h-64 space-y-0.5 overflow-y-auto pr-0.5"
        >
          {visible.length === 0 ? (
            <p className="py-5 text-center text-xs text-muted-foreground">
              {emptyText}
            </p>
          ) : (
            visible.map((o) => {
              const active = on.has(o.value);
              return (
                <AppButton
                  variant="plain"
                  key={o.value}
                  id={
                    optionIdPrefix ? `${optionIdPrefix}${o.value}` : undefined
                  }
                  type="button"
                  role="option"
                  aria-selected={active}
                  disabled={o.disabled}
                  onClick={() => toggle(o.value)}
                  className="flex w-full items-center gap-2.5 rounded-xl px-2.5 py-2 text-left text-sm transition-colors hover:bg-accent disabled:cursor-not-allowed disabled:opacity-50"
                >
                  <span
                    className={cn(
                      "flex size-4 shrink-0 items-center justify-center rounded border",
                      active
                        ? "border-primary bg-primary text-primary-foreground"
                        : "border-border bg-transparent",
                    )}
                  >
                    {active && <Check className="size-3" aria-hidden />}
                  </span>
                  <span className="min-w-0 flex-1">
                    <span
                      className={cn(
                        "block truncate",
                        active
                          ? "font-medium text-foreground"
                          : "text-foreground/85",
                      )}
                    >
                      {o.label}
                    </span>
                    {o.description && (
                      <span className="block truncate text-[11px] text-muted-foreground">
                        {o.description}
                      </span>
                    )}
                  </span>
                </AppButton>
              );
            })
          )}
        </div>
      </PopoverContent>
    </Popover>
  );
}
