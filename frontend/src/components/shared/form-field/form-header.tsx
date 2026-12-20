"use client";

import React from "react";
import {
  DialogHeader,
  DialogTitle,
  DialogDescription,
} from "@/components/ui/dialog";
import { CustomAvatar } from "@/components/shared/avator/custom-avator";
import { Plus, Edit } from "lucide-react";
import { cn } from "@/lib/utils";

interface FormHeaderProps {
  title: string;
  description?: string;
  avatarName?: string;
  avatarImageUrl?: string;
  showAvatar?: boolean;
  isCreate?: boolean;
  className?: string;
}

export function FormHeader({
  title,
  description,
  avatarName,
  avatarImageUrl,
  showAvatar = true,
  isCreate = true,
  className,
}: FormHeaderProps) {
  // Determine icon based on mode
  const Icon = isCreate ? Plus : Edit;

  return (
    <DialogHeader
      className={cn(
        "px-6 pt-5 pb-4 border-b border-border/70 bg-muted/25 flex-shrink-0",
        className,
      )}
    >
      <div className="flex items-start gap-4">
        {/* Avatar or Icon - Left side */}
        {showAvatar ? (
          <CustomAvatar size="xl" name={avatarName} imageUrl={avatarImageUrl} />
        ) : (
          <div className="flex h-11 w-11 items-center justify-center rounded-xl border border-primary/20 bg-primary/10 text-primary shrink-0">
            <Icon className="h-5 w-5" />
          </div>
        )}

        {/* Header Content */}
        <div className="flex flex-col gap-1 flex-1 min-w-0">
          <DialogTitle className="text-lg font-semibold tracking-tight text-foreground">
            {title}
          </DialogTitle>
          {description && (
            <DialogDescription className="text-xs sm:text-sm text-muted-foreground">
              {description}
            </DialogDescription>
          )}
        </div>
      </div>
    </DialogHeader>
  );
}
