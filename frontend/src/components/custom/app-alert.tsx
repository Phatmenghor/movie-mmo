import * as React from "react";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { cn } from "@/lib/utils";

/* Application-level Alert wrapping shadcn Alert with consistent radius and spacing. */
export const AppAlert = React.forwardRef<
  HTMLDivElement,
  React.ComponentPropsWithoutRef<typeof Alert>
>(({ className, ...props }, ref) => (
  <Alert ref={ref} className={cn("rounded-xl", className)} {...props} />
));
AppAlert.displayName = "AppAlert";

export { AlertTitle as AppAlertTitle, AlertDescription as AppAlertDescription };
