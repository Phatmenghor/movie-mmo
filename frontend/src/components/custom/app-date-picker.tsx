/* AppDatePicker: custom date picker (no native <input type="date">).
 * Value is a plain "YYYY-MM-DD" string (no timezone shifts). Day, month and year views, Today and Clear actions. */
"use client";

import { AppButton } from "@/components/custom/app-button";
import { useEffect, useMemo, useState } from "react";
import { CalendarDays, ChevronLeft, ChevronRight, X } from "lucide-react";
import { CONTROL_HEIGHT } from "@/components/ui/control-size";
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@/components/ui/popover";
import { cn } from "@/lib/utils";

const MONTHS = [
  "January",
  "February",
  "March",
  "April",
  "May",
  "June",
  "July",
  "August",
  "September",
  "October",
  "November",
  "December",
];
const WEEKDAYS = ["Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"];

const pad = (n: number) => String(n).padStart(2, "0");
const toKey = (y: number, m: number, d: number) =>
  `${y}-${pad(m + 1)}-${pad(d)}`;
function parse(v?: string | null): { y: number; m: number; d: number } | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(v ?? "");
  return match ? { y: +match[1], m: +match[2] - 1, d: +match[3] } : null;
}
const daysIn = (y: number, m: number) => new Date(y, m + 1, 0).getDate();

export interface AppDatePickerProps {
  value?: string | null;
  onChange: (value: string) => void;
  placeholder?: string;
  /** Inclusive bounds as YYYY-MM-DD. */
  min?: string;
  max?: string;
  disabled?: boolean;
  clearable?: boolean;
  invalid?: boolean;
  id?: string;
  className?: string;
}

type View = "days" | "months" | "years";

export function AppDatePicker({
  value,
  onChange,
  placeholder = "Select date",
  min,
  max,
  disabled,
  clearable = true,
  invalid,
  id,
  className,
}: AppDatePickerProps) {
  const selected = parse(value);
  const today = new Date();
  const [open, setOpen] = useState(false);
  const [view, setView] = useState<View>("days");
  const [cursor, setCursor] = useState({
    y: selected?.y ?? today.getFullYear(),
    m: selected?.m ?? today.getMonth(),
  });
  const [yearPage, setYearPage] = useState(
    Math.floor((selected?.y ?? today.getFullYear()) / 12) * 12,
  );

  useEffect(() => {
    if (open) {
      const s = parse(value);
      setCursor({
        y: s?.y ?? today.getFullYear(),
        m: s?.m ?? today.getMonth(),
      });
      setYearPage(Math.floor((s?.y ?? today.getFullYear()) / 12) * 12);
      setView("days");
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open]);

  const isDisabledDay = (key: string) =>
    (!!min && key < min) || (!!max && key > max);

  const cells = useMemo(() => {
    const first = new Date(cursor.y, cursor.m, 1).getDay();
    const total = daysIn(cursor.y, cursor.m);
    const out: (number | null)[] = Array(first).fill(null);
    for (let d = 1; d <= total; d++) out.push(d);
    while (out.length % 7) out.push(null);
    return out;
  }, [cursor]);

  const label = selected
    ? new Date(selected.y, selected.m, selected.d).toLocaleDateString(
        undefined,
        { day: "numeric", month: "long", year: "numeric" },
      )
    : null;
  const todayKey = toKey(
    today.getFullYear(),
    today.getMonth(),
    today.getDate(),
  );

  const shiftMonth = (delta: number) => {
    const d = new Date(cursor.y, cursor.m + delta, 1);
    setCursor({ y: d.getFullYear(), m: d.getMonth() });
  };

  const pick = (key: string) => {
    onChange(key);
    setOpen(false);
  };

  const navBtn =
    "flex w-10 items-center justify-center rounded-full text-muted-foreground transition hover:bg-muted hover:text-foreground";

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <button
          type="button"
          id={id}
          disabled={disabled}
          aria-invalid={invalid}
          aria-label={label ? `Date: ${label}` : placeholder}
          className={cn(
            CONTROL_HEIGHT,
            "flex w-full items-center gap-3 rounded-xl border border-[var(--border-subtle-hex)] bg-[var(--bg-surface)] px-3.5 py-2 text-left text-sm shadow-2xs transition-colors",
            "hover:border-border focus-visible:outline-none focus-visible:border-primary/70 focus-visible:ring-2 focus-visible:ring-primary/20 disabled:cursor-not-allowed disabled:opacity-50",
            invalid && "border-destructive",
            className,
          )}
        >
          <span
            className={cn("flex-1 truncate", !label && "text-muted-foreground/75")}
          >
            {label ?? placeholder}
          </span>
          <CalendarDays
            className="h-4 w-4 shrink-0 text-muted-foreground"
            aria-hidden="true"
          />
        </button>
      </PopoverTrigger>

      <PopoverContent
        align="start"
        className="w-[19.5rem] rounded-3xl p-3 shadow-xl"
      >
        {/* header */}
        <div className="mb-2 flex items-center justify-between">
          <AppButton
            variant="plain"
            type="button"
            aria-label="Previous"
            className={navBtn}
            onClick={() =>
              view === "days"
                ? shiftMonth(-1)
                : view === "years"
                  ? setYearPage((p) => p - 12)
                  : setCursor((c) => ({ ...c, y: c.y - 1 }))
            }
          >
            <ChevronLeft className="h-4 w-4" />
          </AppButton>
          <AppButton
            variant="plain"
            type="button"
            className="rounded-full px-3 py-1 text-sm font-semibold hover:bg-muted"
            onClick={() =>
              setView(
                view === "days"
                  ? "months"
                  : view === "months"
                    ? "years"
                    : "days",
              )
            }
          >
            {view === "days" && `${MONTHS[cursor.m]} ${cursor.y}`}
            {view === "months" && cursor.y}
            {view === "years" && `${yearPage} – ${yearPage + 11}`}
          </AppButton>
          <AppButton
            variant="plain"
            type="button"
            aria-label="Next"
            className={navBtn}
            onClick={() =>
              view === "days"
                ? shiftMonth(1)
                : view === "years"
                  ? setYearPage((p) => p + 12)
                  : setCursor((c) => ({ ...c, y: c.y + 1 }))
            }
          >
            <ChevronRight className="h-4 w-4" />
          </AppButton>
        </div>

        {view === "days" && (
          <>
            <div className="grid grid-cols-7 text-center text-[11px] font-medium text-muted-foreground">
              {WEEKDAYS.map((d) => (
                <span key={d} className="py-1">
                  {d}
                </span>
              ))}
            </div>
            <div className="grid grid-cols-7 gap-y-0.5">
              {cells.map((d, i) => {
                if (d === null) return <span key={i} />;
                const key = toKey(cursor.y, cursor.m, d);
                const isSel = value === key;
                const off = isDisabledDay(key);
                return (
                  <AppButton
                    variant="plain"
                    key={i}
                    type="button"
                    disabled={off}
                    onClick={() => pick(key)}
                    aria-pressed={isSel}
                    className={cn(
                      "mx-auto flex w-full items-center justify-center rounded-full text-sm transition",
                      isSel
                        ? "bg-primary font-semibold text-primary-foreground shadow"
                        : "hover:bg-muted",
                      !isSel &&
                        key === todayKey &&
                        "font-semibold text-primary ring-1 ring-primary/40",
                      off &&
                        "cursor-not-allowed opacity-30 hover:bg-transparent",
                    )}
                  >
                    {d}
                  </AppButton>
                );
              })}
            </div>
          </>
        )}

        {view === "months" && (
          <div className="grid grid-cols-3 gap-2 py-1">
            {MONTHS.map((m, i) => (
              <AppButton
                variant="plain"
                key={m}
                type="button"
                onClick={() => {
                  setCursor((c) => ({ ...c, m: i }));
                  setView("days");
                }}
                className={cn(
                  "rounded-xl py-2.5 text-sm transition hover:bg-muted",
                  cursor.m === i && "bg-primary/10 font-semibold text-primary",
                )}
              >
                {m.slice(0, 3)}
              </AppButton>
            ))}
          </div>
        )}

        {view === "years" && (
          <div className="grid grid-cols-3 gap-2 py-1">
            {Array.from({ length: 12 }, (_, i) => yearPage + i).map((y) => (
              <AppButton
                variant="plain"
                key={y}
                type="button"
                onClick={() => {
                  setCursor((c) => ({ ...c, y }));
                  setView("months");
                }}
                className={cn(
                  "rounded-xl py-2.5 text-sm transition hover:bg-muted",
                  cursor.y === y && "bg-primary/10 font-semibold text-primary",
                )}
              >
                {y}
              </AppButton>
            ))}
          </div>
        )}

        {/* footer */}
        <div className="mt-2 flex items-center justify-between border-t border-border pt-2">
          <AppButton
            variant="plain"
            type="button"
            className="rounded-full px-3 py-1.5 text-sm font-semibold text-primary hover:bg-primary/10"
            onClick={() => !isDisabledDay(todayKey) && pick(todayKey)}
          >
            Today
          </AppButton>
          {clearable && value ? (
            <AppButton
              variant="plain"
              type="button"
              className="flex items-center gap-1 rounded-full px-3 py-1.5 text-sm text-muted-foreground hover:bg-muted"
              onClick={() => {
                onChange("");
                setOpen(false);
              }}
            >
              <X className="h-3.5 w-3.5" /> Clear
            </AppButton>
          ) : null}
        </div>
      </PopoverContent>
    </Popover>
  );
}
