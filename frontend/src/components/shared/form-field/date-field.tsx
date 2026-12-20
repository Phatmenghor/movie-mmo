"use client";

import { useOptionalI18n } from "@/context/i18n-provider";
import {
  Control,
  Controller,
  FieldError,
  FieldValues,
  Path,
} from "react-hook-form";
import { AppDatePicker } from "@/components/custom/app-date-picker";
import { Label } from "@/components/ui/label";

interface DateFieldProps<T extends FieldValues = FieldValues> {
  name: Path<T>;
  label: string;
  control: Control<T>;
  error?: FieldError;
  disabled?: boolean;
  required?: boolean;
  placeholder?: string;
  min?: string;
  max?: string;
  className?: string;
}

/** react-hook-form date field backed by the custom AppDatePicker. */
export function DateField<T extends FieldValues = FieldValues>({
  name,
  label,
  control,
  error,
  disabled,
  required,
  placeholder,
  min,
  max,
  className = "",
}: DateFieldProps<T>) {
  const { t } = useOptionalI18n();
  return (
    <div className={`space-y-2 ${className}`}>
      <Label
        htmlFor={name}
        className="text-xs font-medium text-muted-foreground"
      >
        {label} {required && <span className="ml-1 text-destructive">*</span>}
      </Label>
      <Controller
        control={control}
        name={name}
        render={({ field }) => (
          <AppDatePicker
            id={name}
            value={field.value || ""}
            onChange={(v) => field.onChange(v)}
            placeholder={placeholder ?? t("profile.enterBirthday")}
            min={min}
            max={max}
            disabled={disabled}
            invalid={!!error}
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
