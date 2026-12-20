"use client";

import { useOptionalI18n } from "@/context/i18n-provider";
import React from "react";
import { Controller, FieldValues } from "react-hook-form";
import { Label } from "@/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { SelectFieldProps } from ".";

export function SelectField<T extends FieldValues = FieldValues>({
  name,
  label,
  control,
  error,
  disabled = false,
  required = false,
  options,
  placeholder,
  onValueChange,
  className = "",
}: SelectFieldProps<T>) {
  const { t } = useOptionalI18n();
  return (
    <div className={`space-y-2 ${className}`}>
      <Label
        htmlFor={name}
        className="text-xs font-medium text-muted-foreground"
      >
        {label} {required && <span className="text-red-500">*</span>}
      </Label>
      <Controller
        control={control}
        name={name}
        render={({ field }) => {
          // Handle array values (for roles field)
          const currentValue = Array.isArray(field.value)
            ? field.value[0] || ""
            : field.value || "";

          return (
            <Select
              value={currentValue}
              onValueChange={(value) => {
                if (onValueChange) {
                  onValueChange(value);
                } else {
                  field.onChange(value);
                }
              }}
              disabled={disabled}
            >
              <SelectTrigger
                id={name}
                aria-invalid={!!error}
                className={`transition-colors ${
                  error ? "border-red-500 focus:border-red-500" : ""
                }`}
              >
                <SelectValue placeholder={placeholder ?? t("common.choose")} />
              </SelectTrigger>
              <SelectContent>
                {options.map((option) => (
                  <SelectItem key={option.value} value={option.value}>
                    {option.label}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          );
        }}
      />
      {error && (
        <p className="text-sm text-red-600">
          {error.message ? t(error.message) : t("validation.correctFields")}
        </p>
      )}
    </div>
  );
}
