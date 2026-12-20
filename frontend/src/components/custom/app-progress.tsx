import * as React from "react";
import { Progress } from "@/components/ui/progress";
import { cn } from "@/lib/utils";

/* Application-level Progress bar wrapping shadcn Progress. */
export const AppProgress = React.forwardRef<
  React.ElementRef<typeof Progress>,
  React.ComponentPropsWithoutRef<typeof Progress>
>(({ className, ...props }, ref) => (
  <Progress
    ref={ref}
    className={cn("h-2 rounded-full", className)}
    {...props}
  />
));
AppProgress.displayName = "AppProgress";
