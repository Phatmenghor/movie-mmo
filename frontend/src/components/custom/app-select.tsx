"use client";

import * as React from "react";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { cn } from "@/lib/utils";

export interface AppSelectOption { value: string; label: string; disabled?: boolean }

export interface AppSelectProps {
  id?: string;
  value: string;
  onValueChange: (value: string) => void;
  options: AppSelectOption[];
  placeholder?: string;
  disabled?: boolean;
  /** "sm" is a compact toolbar size (h-8). */
  size?: "sm" | "md";
  className?: string;
  "aria-label"?: string;
  "aria-invalid"?: boolean;
  "aria-describedby"?: string;
  "data-testid"?: string;
}

/* Application-level Select: the themed dropdown (not the browser's native list), without a label wrapper, for toolbars and forms. */
export function AppSelect({ id, value, onValueChange, options, placeholder, disabled, size = "md", className, ...aria }: AppSelectProps) {
  const h = size === "sm" ? "h-8 rounded-lg px-2.5 text-xs" : "h-10";
  return (
    <Select value={value} onValueChange={onValueChange} disabled={disabled}>
      <SelectTrigger
        id={id}
        className={cn("w-auto min-w-28 max-w-56", h, className)}
        aria-label={aria["aria-label"]}
        aria-invalid={aria["aria-invalid"]}
        aria-describedby={aria["aria-describedby"]}
        data-testid={aria["data-testid"]}
      >
        <SelectValue placeholder={placeholder} />
      </SelectTrigger>
      <SelectContent>
        {options.map((o) => (
          <SelectItem key={o.value} value={o.value} disabled={o.disabled} className={size === "sm" ? "text-xs" : undefined}>
            {o.label}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  );
}
