import type { ReactNode } from "react";
import { Breadcrumbs } from "@/components/site/breadcrumbs";
import { cn } from "@/lib/utils";

export interface PageHeaderProps {
  title: string;
  description?: string;
  icon?: ReactNode;
  breadcrumbs?: { name: string; href?: string }[];
  action?: ReactNode;
  className?: string;
}

/* Reusable page header combining Breadcrumbs, H1, optional icon, description, and action slot. */
export function PageHeader({
  title,
  description,
  icon,
  breadcrumbs,
  action,
  className,
}: PageHeaderProps) {
  return (
    <div className={cn("space-y-4", className)}>
      {breadcrumbs && breadcrumbs.length > 0 && (
        <Breadcrumbs items={breadcrumbs} />
      )}
      <header className="space-y-2">
        <h1 className="flex items-center gap-2.5 text-2xl font-bold tracking-tight text-[var(--text-primary)] sm:text-3xl">
          {icon}
          <span>{title}</span>
        </h1>
        {description && (
          <p className="max-w-3xl text-sm leading-relaxed text-[var(--text-secondary)]">
            {description}
          </p>
        )}
        {action && <div className="pt-1">{action}</div>}
      </header>
    </div>
  );
}
