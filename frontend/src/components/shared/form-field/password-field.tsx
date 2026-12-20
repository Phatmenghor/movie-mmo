"use client";

import { AppButton } from "@/components/custom/app-button";
import { useOptionalI18n } from "@/context/i18n-provider";
import React from "react";
import { Controller, FieldValues } from "react-hook-form";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Eye, EyeOff } from "lucide-react";
import { PasswordFieldProps } from ".";

export function PasswordField<T extends FieldValues = FieldValues>({
  name,
  label,
  control,
  error,
  disabled = false,
  required = false,
  placeholder,
  onTogglePassword,
  showPassword = false,
  autoComplete = "new-password",
  className = "",
}: PasswordFieldProps<T>) {
  const { t } = useOptionalI18n();
  const resolvedPlaceholder =
    placeholder ?? (label || t("authentication.enterPassword"));
  return (
    <div className={`space-y-2 ${className}`}>
      <Label
        htmlFor={name}
        className="text-xs font-medium text-muted-foreground"
      >
        {label} {required && <span className="text-red-500">*</span>}
      </Label>
      <div className="relative">
        <Controller
          control={control}
          name={name}
          render={({ field }) => (
            <Input
              {...field}
              value={field.value || ""}
              id={name}
              type={showPassword ? "text" : "password"}
              placeholder={resolvedPlaceholder}
              disabled={disabled}
              autoComplete={autoComplete}
              className={`pr-12 transition-colors ${
                error ? "border-destructive focus:border-destructive" : ""
              }`}
            />
          )}
        />
        {onTogglePassword && (
          <AppButton
            variant="plain"
            type="button"
            onClick={onTogglePassword}
            aria-label={
              showPassword
                ? t("authentication.hidePassword")
                : t("authentication.showPassword")
            }
            className="absolute inset-y-0 right-0 flex items-center pr-3 text-muted-foreground hover:text-foreground transition-colors"
          >
            {showPassword ? (
              <EyeOff className="h-4 w-4" />
            ) : (
              <Eye className="h-4 w-4" />
            )}
          </AppButton>
        )}
      </div>
      {error && (
        <p className="text-sm text-destructive">
          {error.message ? t(error.message) : t("validation.correctFields")}
        </p>
      )}
    </div>
  );
}
