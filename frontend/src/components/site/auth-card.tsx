"use client";

import type { ReactNode } from "react";
import Link from "next/link";
import { Clapperboard } from "lucide-react";
import {
  AppCard,
  AppCardContent,
  AppCardHeader,
} from "@/components/custom/app-card";
import { FadeIn } from "@/components/site/motion-primitives";

export interface AuthCardProps {
  title: string;
  description?: string;
  children: ReactNode;
  footer?: ReactNode;
}

/** Shared authentication card shell with brand icon, title, subtitle, and footer links. */
export function AuthCard({
  title,
  description,
  children,
  footer,
}: AuthCardProps) {
  return (
    <FadeIn className="w-full max-w-md">
      <AppCard className="w-full rounded-2xl border-border bg-card shadow-xl">
        <AppCardHeader className="space-y-2.5 text-center">
          <Link
            href="/"
            aria-label="Home"
            className="mx-auto flex h-11 w-11 items-center justify-center rounded-xl bg-primary text-primary-foreground shadow-sm transition hover:bg-primary/90"
          >
            <Clapperboard className="h-5 w-5" strokeWidth={1.85} />
          </Link>
          <h1 className="text-xl font-bold tracking-tight text-foreground sm:text-2xl">
            {title}
          </h1>
          {description && (
            <p className="text-sm text-muted-foreground">{description}</p>
          )}
        </AppCardHeader>
        <AppCardContent className="space-y-4">
          {children}
          {footer && (
            <div className="space-y-2 pt-1 text-center text-sm">{footer}</div>
          )}
        </AppCardContent>
      </AppCard>
    </FadeIn>
  );
}
