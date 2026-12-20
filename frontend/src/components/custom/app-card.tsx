import * as React from "react";
import {
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { cn } from "@/lib/utils";

/* Application-level Card wrapping shadcn Card with centralized surface & border tokens. */
export const AppCard = React.forwardRef<
  HTMLDivElement,
  React.HTMLAttributes<HTMLDivElement>
>(({ className, ...props }, ref) => (
  <Card
    ref={ref}
    className={cn(
      "border-[var(--border-subtle-hex)] bg-[var(--bg-surface)] text-[var(--text-primary)] shadow-sm",
      className,
    )}
    {...props}
  />
));
AppCard.displayName = "AppCard";

export {
  CardContent as AppCardContent,
  CardDescription as AppCardDescription,
  CardFooter as AppCardFooter,
  CardHeader as AppCardHeader,
  CardTitle as AppCardTitle,
};
