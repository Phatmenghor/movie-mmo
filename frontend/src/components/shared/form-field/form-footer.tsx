// components/shared/form/FormFooter.tsx
"use client";

import React from "react";
import { cn } from "@/lib/utils";

interface FormFooterProps {
  isSubmitting: boolean;
  isDirty: boolean;
  isCreate: boolean;
  createMessage?: string;
  updateMessage?: string;
  noChangesMessage?: string;
  children: React.ReactNode;
  className?: string;
}

export function FormFooter({
  isSubmitting,
  isDirty,
  isCreate,
  createMessage = "Creating...",
  updateMessage = "Updating...",
  noChangesMessage = "No changes made",
  children,
  className,
}: FormFooterProps) {
  const getStatusMessage = () => {
    if (isSubmitting) {
      return isCreate ? createMessage : updateMessage;
    }
    if (isDirty) {
      return "You have unsaved changes";
    }
    return noChangesMessage;
  };

  return (
    <div
      className={cn(
        "flex justify-between items-center px-6 py-4 border-t border-border/70 bg-muted/25 flex-shrink-0",
        className,
      )}
    >
      <div className="text-xs sm:text-sm text-muted-foreground flex items-center gap-2">
        {isSubmitting && (
          <div className="h-2 w-2 rounded-full bg-primary animate-pulse" />
        )}
        {isDirty && !isSubmitting && (
          <div className="h-2 w-2 rounded-full bg-amber-500" />
        )}
        <span>{getStatusMessage()}</span>
      </div>
      <div className="flex gap-2.5">{children}</div>
    </div>
  );
}
