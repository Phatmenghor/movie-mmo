"use client";

import { CONTROL_HEIGHT } from "@/components/ui/control-size";
import * as React from "react";

import { cn } from "@/lib/utils";

const Input = React.forwardRef<HTMLInputElement, React.ComponentProps<"input">>(
  ({ className, type, onWheel, ...props }, ref) => {
    return (
      <input
        type={type}
        // number fields: the mouse wheel scrolls the page instead of changing the value
        onWheel={(e) => {
          if (type === "number" && document.activeElement === e.currentTarget)
            e.currentTarget.blur();
          onWheel?.(e);
        }}
        className={cn(
          CONTROL_HEIGHT,
          "flex w-full rounded-xl border border-[var(--border-subtle-hex)] bg-[var(--bg-surface)] px-3.5 py-2 text-sm shadow-2xs transition-colors hover:border-border file:border-0 file:bg-transparent file:text-sm file:font-medium file:text-foreground placeholder:text-muted-foreground/75 focus-visible:outline-none focus-visible:border-primary/70 focus-visible:ring-2 focus-visible:ring-primary/20 disabled:cursor-not-allowed disabled:opacity-50",
          // number fields: no up / down spinner arrows
          type === "number" &&
            "[appearance:textfield] [&::-webkit-inner-spin-button]:appearance-none [&::-webkit-outer-spin-button]:appearance-none",
          className,
        )}
        ref={ref}
        {...props}
      />
    );
  },
);
Input.displayName = "Input";

export { Input };
