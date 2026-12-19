import type { LucideIcon, LucideProps } from "lucide-react";
import { cn } from "@/lib/utils";

const SIZE_MAP = {
  xs: "h-3.5 w-3.5",
  sm: "h-4 w-4",
  md: "h-5 w-5",
  lg: "h-6 w-6",
} as const;

export interface AppIconProps extends Omit<LucideProps, "size"> {
  icon: LucideIcon;
  size?: keyof typeof SIZE_MAP;
}

/* Standardized icon wrapper enforcing consistent Lucide strokeWidth (1.85) and sizing. */
export function AppIcon({
  icon: Icon,
  size = "sm",
  strokeWidth = 1.85,
  className,
  ...props
}: AppIconProps) {
  return (
    <Icon
      strokeWidth={strokeWidth}
      aria-hidden="true"
      className={cn(SIZE_MAP[size], className)}
      {...props}
    />
  );
}
