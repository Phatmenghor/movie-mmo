import * as React from "react";
import { Button, type ButtonProps } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export interface AppButtonProps extends ButtonProps {
  leftIcon?: React.ReactNode;
  rightIcon?: React.ReactNode;
}

/* Application-level Button wrapping shadcn Button with loading state, icon slots, and Khmer-safe padding. */
export const AppButton = React.forwardRef<HTMLButtonElement, AppButtonProps>(
  (
    { className, leftIcon, rightIcon, children, loading, asChild, ...props },
    ref,
  ) => {
    if (asChild) {
      return (
        <Button
          ref={ref}
          asChild
          className={cn("leading-normal", className)}
          {...props}
        >
          {children}
        </Button>
      );
    }

    return (
      <Button
        ref={ref}
        loading={loading}
        className={cn("leading-normal", className)}
        {...props}
      >
        {!loading && leftIcon}
        {children}
        {!loading && rightIcon}
      </Button>
    );
  },
);
AppButton.displayName = "AppButton";
