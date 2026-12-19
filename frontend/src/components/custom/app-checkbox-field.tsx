"use client";

import { Checkbox } from "@/components/ui/checkbox";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";

export interface AppCheckboxFieldProps {
  id?: string;
  label: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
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
  label,
  checked,
  onChange,
  disabled = false,
  required = false,
  hint,
  onLabel = "Enabled",
  offLabel = "Disabled",
  className,
}: AppCheckboxFieldProps) {
  return (
    <div className={cn("space-y-2", className)}>
      <Label htmlFor={id} className="block text-xs font-medium text-foreground/80">
        {label}
        {required && <span className="text-destructive"> *</span>}
      </Label>
      <div
        onClick={() => {
          if (!disabled) onChange(!checked);
        }}
        className={cn(
          "flex h-10 w-full items-center gap-2.5 rounded-xl border border-[var(--border-subtle-hex)] bg-[var(--bg-surface)] px-3.5 text-sm transition-colors",
          disabled
            ? "cursor-not-allowed opacity-50"
            : "cursor-pointer hover:border-border hover:bg-[var(--bg-surface-hover)]",
        )}
      >
        <Checkbox
          id={id}
          checked={checked}
          onCheckedChange={(c) => onChange(c === true)}
          disabled={disabled}
          onClick={(e) => e.stopPropagation()}
        />
        <span className={cn("min-w-0 truncate text-sm font-medium", checked ? "text-foreground" : "text-muted-foreground")}>
          {checked ? onLabel : offLabel}
        </span>
      </div>
      {hint && <p className="text-xs text-muted-foreground">{hint}</p>}
    </div>
  );
}
