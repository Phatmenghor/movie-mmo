import { Badge, type BadgeProps } from "@/components/ui/badge";
import { cn } from "@/lib/utils";

/** Application-level Badge with Khmer-safe vertical padding and line-height. */
export function AppBadge({ className, ...props }: BadgeProps) {
  return (
    <Badge
      className={cn(
        "rounded-full px-2.5 py-0.5 text-xs font-medium leading-normal",
        className,
      )}
      {...props}
    />
  );
}
