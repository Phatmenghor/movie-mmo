// src/components/shared/form-field/number-field.tsx
"use client";

import { useOptionalI18n } from "@/context/i18n-provider";
import React from "react";
import {
  Controller,
  Control,
  FieldError,
  FieldValues,
  Path,
} from "react-hook-form";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

interface NumberFieldProps<T extends FieldValues> {
  name: Path<T>;
  label: string;
  control: Control<T>;
  error?: FieldError;
  disabled?: boolean;
  required?: boolean;
  placeholder?: string;
  className?: string;
  min?: number;
  max?: number;
  step?: number;
}

export function NumberField<T extends FieldValues>({
  name,
  label,
  control,
  error,
  disabled = false,
  required = false,
  placeholder,
  className = "",
  min,
  max,
  step,
}: NumberFieldProps<T>) {
  const { t } = useOptionalI18n();
  const resolvedPlaceholder = placeholder ?? (label || undefined);
  return (
    <div className={`space-y-2 ${className}`}>
      <Label
        htmlFor={name}
        className="text-xs font-medium text-muted-foreground"
      >
        {label} {required && <span className="text-red-500 ml-1">*</span>}
      </Label>
      <Controller
        control={control}
        name={name}
        render={({ field }) => (
          <Input
            {...field}
            id={name}
            type="number"
            placeholder={resolvedPlaceholder}
            disabled={disabled}
            min={min}
            max={max}
            step={step}
            onChange={(e) =>
              field.onChange(
                e.target.value === "" ? undefined : parseFloat(e.target.value),
              )
            }
            value={field.value ?? ""}
            autoComplete="off"
            className={`transition-colors ${disabled ? "bg-muted/50" : ""} ${
              error ? "border-red-500 focus:border-red-500" : ""
            }`}
          />
        )}
      />
      {error && (
        <p className="text-xs text-red-500">
          {error.message ? t(error.message) : t("validation.correctFields")}
        </p>
      )}
    </div>
  );
}
