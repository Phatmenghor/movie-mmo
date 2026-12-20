"use client";

import { ReactNode, useEffect } from "react";
import { useRouter } from "@/hooks/use-router";
import { PageSkeleton } from "@/components/shared/common/page-skeleton";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { usePathname } from "next/navigation";
import { useI18n } from "@/context/i18n-provider";
import { ROUTES, SIDEBAR_MENU } from "@/constants/app-routes/routes";
import { canAccessAdmin, isAdministrator } from "@/lib/access";
import { hasAuthSession } from "@/utils/local-storage/token";

/** Client-side gate for the dashboard. The API enforces roles; this keeps non-staff from seeing an empty shell. */
export function StaffGuard({ children }: { children: ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const { t } = useI18n();
  const { isAuthenticated, currentUser } = useAuthState();
  const allowed = canAccessAdmin(currentUser);

  useEffect(() => {
    if (!hasAuthSession())
      router.replace(
        `${ROUTES.AUTH.LOGIN}?next=${encodeURIComponent(window.location.pathname + window.location.search)}`,
      );
    else if (
      isAuthenticated &&
      currentUser &&
      !allowed
    )
      router.replace(ROUTES.PUBLIC.HOME);
  }, [isAuthenticated, currentUser, allowed, router]);

  if (!isAuthenticated || !currentUser || !allowed)
    return <PageSkeleton layout="admin-shell" />;
  const adminOnly = SIDEBAR_MENU.flatMap(
    (route) => route.items ?? [route],
  ).find((route) => route.href === pathname)?.adminOnly;
  if (adminOnly && !isAdministrator(currentUser)) {
    return (
      <main className="p-6">
        <p role="alert">{t("errors.accessDenied")}</p>
      </main>
    );
  }
  return <>{children}</>;
}
