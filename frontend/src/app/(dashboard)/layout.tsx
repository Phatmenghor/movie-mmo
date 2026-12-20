// src/app/(dashboard)/layout.tsx
import DashboardLayout from "@/components/layout/dashboard-layout";
import { StaffGuard } from "@/components/shared/common/staff-guard";
import type { ReactNode } from "react";

export const metadata = {
  title: {
    template: "%s | Dashboard",
    default: "Dashboard",
  },
  description: "ShadowMovies dashboard",
  robots: { index: false, follow: false },
};

export default function DashboardGroupLayout({
  children,
}: {
  children: ReactNode;
}) {
  return (
    <StaffGuard>
      <DashboardLayout>
        <div className="flex-1 space-y-4">{children}</div>
      </DashboardLayout>
    </StaffGuard>
  );
}
