import * as React from "react";
import { Input } from "@/components/ui/input";
import { cn } from "@/lib/utils";

export interface AppInputProps
  extends React.InputHTMLAttributes<HTMLInputElement> {
  leftIcon?: React.ReactNode;
  rightElement?: React.ReactNode;
}

/* Application-level Input wrapping shadcn Input with optional left icon and right action/addon. */
export const AppInput = React.forwardRef<HTMLInputElement, AppInputProps>(
  ({ className, leftIcon, rightElement, hidden, ...props }, ref) => {
    if (!leftIcon && !rightElement) {
      return (
        <Input
          ref={ref}
          hidden={hidden}
          className={cn(
            "border-[var(--border-subtle-hex)] bg-[var(--bg-surface)]",
            hidden && "hidden",
            className,
          )}
          {...props}
        />
      );
    }

    return (
      <div
        className={cn("relative flex w-full items-center", hidden && "hidden")}
      >
        {leftIcon && (
          <span className="pointer-events-none absolute left-3 flex items-center text-[var(--text-muted)]">
            {leftIcon}
          </span>
        )}
        <Input
          ref={ref}
          hidden={hidden}
          className={cn(
            "border-[var(--border-subtle-hex)] bg-[var(--bg-surface)]",
            leftIcon && "pl-9",
            rightElement && "pr-10",
            className,
          )}
          {...props}
        />
        {rightElement && (
          <span className="absolute right-2 flex items-center">
            {rightElement}
          </span>
        )}
      </div>
    );
  },
);
AppInput.displayName = "AppInput";
