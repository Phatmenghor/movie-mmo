"use client";

import { useOptionalI18n } from "@/context/i18n-provider";
import React from "react";
import {
  Control,
  Controller,
  FieldError,
  FieldValues,
  Path,
} from "react-hook-form";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

interface TextFieldProps<T extends FieldValues = FieldValues> {
  name: Path<T>;
  label: string;
  control: Control<T>;
  error?: FieldError;
  disabled?: boolean;
  required?: boolean;
  type?:
    | "text"
    | "email"
    | "tel"
    | "password"
    | "number"
    | "datetime-local"
    | "date"
    | "url";
  placeholder?: string;
  autoComplete?: string;
  className?: string;
}

export function TextField<T extends FieldValues = FieldValues>({
  name,
  label,
  control,
  error,
  disabled = false,
  required = false,
  type = "text",
  placeholder,
  autoComplete = "off",
  className = "",
}: TextFieldProps<T>) {
  const { t } = useOptionalI18n();
  const resolvedPlaceholder = placeholder ?? (label || undefined);
  return (
    <div className={`space-y-2 ${className}`}>
      <Label
        htmlFor={name}
        className="text-xs font-medium text-muted-foreground"
      >
        {label} {required && <span className="text-destructive ml-1">*</span>}
      </Label>
      <Controller
        control={control}
        name={name}
        render={({ field }) => (
          <Input
            {...field}
            value={field.value || ""}
            id={name}
            type={type}
            placeholder={resolvedPlaceholder}
            disabled={disabled}
            autoComplete={autoComplete}
            className={`transition-colors ${disabled ? "bg-muted/50" : ""} ${
              error ? "border-destructive focus:border-destructive" : ""
            }`}
          />
        )}
      />
      {error && (
        <p className="text-xs text-destructive">
          {error.message ? t(error.message) : t("validation.correctFields")}
        </p>
      )}
    </div>
  );
}
