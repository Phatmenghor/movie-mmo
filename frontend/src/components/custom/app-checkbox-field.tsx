"use client";

import { CONTROL_HEIGHT } from "@/components/ui/control-size";
import { useId, useState } from "react";
import { Checkbox } from "@/components/ui/checkbox";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";

export interface AppCheckboxFieldProps {
  id?: string;
  label: string;
  name?: string;
  checked?: boolean;
  defaultChecked?: boolean;
  onChange?: (checked: boolean) => void;
  disabled?: boolean;
  required?: boolean;
  hint?: string;
  onLabel?: string;
  offLabel?: string;
  className?: string;
}

/** Titled checkbox field matching the top-label + h-10 box geometry of inputs and selects. */
export function AppCheckboxField({
  id,
  name,
  label,
  checked: controlled,
  defaultChecked = false,
  onChange,
  disabled = false,
  required = false,
  hint,
  onLabel = "Enabled",
  offLabel = "Disabled",
  className,
}: AppCheckboxFieldProps) {
  const fieldId = useId();
  const [internal, setInternal] = useState(defaultChecked);
  const checked = controlled ?? internal;
  const update = (value: boolean) => {
    if (controlled === undefined) setInternal(value);
    onChange?.(value);
  };
  return (
    <div className={cn("space-y-2", className)}>
      <Label
        htmlFor={id ?? fieldId}
        className="block text-xs font-medium text-foreground/80"
      >
        {label}
        {required && <span className="text-destructive"> *</span>}
      </Label>
      <div
        onClick={() => {
          if (!disabled) update(!checked);
        }}
        className={cn(
          CONTROL_HEIGHT,
          "flex w-full items-center gap-2.5 rounded-xl border border-[var(--border-subtle-hex)] bg-[var(--bg-surface)] px-3.5 text-sm transition-colors",
          disabled
            ? "cursor-not-allowed opacity-50"
            : "cursor-pointer hover:border-border hover:bg-[var(--bg-surface-hover)]",
        )}
      >
        <Checkbox
          id={id ?? fieldId}
          name={name}
          required={required}
          checked={checked}
          onCheckedChange={(c) => update(c === true)}
          disabled={disabled}
          onClick={(e) => e.stopPropagation()}
        />
        <span
          className={cn(
            "min-w-0 truncate text-sm font-medium",
            checked ? "text-foreground" : "text-muted-foreground",
          )}
        >
          {checked ? onLabel : offLabel}
        </span>
      </div>
      {hint && <p className="text-xs text-muted-foreground">{hint}</p>}
    </div>
  );
}
