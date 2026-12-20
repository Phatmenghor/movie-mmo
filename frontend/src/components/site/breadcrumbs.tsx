import { ChevronRight } from "lucide-react";
import { AppLink } from "@/components/custom/app-link";
import { AppIcon } from "@/components/custom/app-icon";

export function Breadcrumbs({
  items,
}: {
  items: { name: string; href?: string }[];
}) {
  return (
    <nav aria-label="Breadcrumb" className="text-sm text-muted-foreground">
      <ol className="flex flex-wrap items-center gap-1">
        {items.map((it, i) => (
          <li key={it.name} className="flex items-center gap-1">
            {it.href && i < items.length - 1 ? (
              <AppLink href={it.href} variant="muted">
                {it.name}
              </AppLink>
            ) : (
              <span
                aria-current={i === items.length - 1 ? "page" : undefined}
                className={
                  i === items.length - 1 ? "font-medium text-foreground" : ""
                }
              >
                {it.name}
              </span>
            )}
            {i < items.length - 1 && <AppIcon icon={ChevronRight} size="xs" />}
          </li>
        ))}
      </ol>
    </nav>
  );
}
