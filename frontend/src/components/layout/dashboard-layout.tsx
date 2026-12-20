/* Admin dashboard shell with collapsible sidebar, top navbar, and scroll-to-top action. */
"use client";

import type React from "react";
import { useEffect, useRef, useState } from "react";
import { usePathname } from "next/navigation";
import { ChevronUp } from "lucide-react";
import { cn } from "@/lib/utils";
import { AppButton } from "@/components/custom";
import { DashboardSidebar } from "@/components/layout/dashboard-sidebar";
import { AdminNavbar } from "./admin-navbar";
import { useIsMobile } from "@/redux/store/use-mobile";

export default function DashboardLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  const [collapsed, setCollapsed] = useState(false);
  const [showScrollTop, setShowScrollTop] = useState(false);
  const contentRef = useRef<HTMLDivElement>(null);
  const isMobile = useIsMobile();
  const pathname = usePathname();

  useEffect(() => {
    setIsSidebarOpen(!isMobile);
  }, [pathname, isMobile]);

  useEffect(() => {
    const handleScroll = () => {
      setShowScrollTop(window.scrollY > 280);
    };
    window.addEventListener("scroll", handleScroll, { passive: true });
    return () => window.removeEventListener("scroll", handleScroll);
  }, []);

  return (
    <div className="flex min-h-screen w-full overflow-x-hidden bg-background text-foreground">
      <DashboardSidebar
        isOpen={isSidebarOpen}
        collapsed={collapsed}
        onToggleCollapse={() => setCollapsed((c) => !c)}
        onToggle={() => setIsSidebarOpen(!isSidebarOpen)}
      />
      <div
        ref={contentRef}
        className={cn(
          "dashboard-content flex min-w-0 flex-1 flex-col transition-all duration-300",
          isMobile ? "w-full" : collapsed ? "ml-16" : "ml-60",
        )}
      >
        <AdminNavbar onMenuClick={() => setIsSidebarOpen(!isSidebarOpen)} />
        <main className="dashboard-main w-full min-w-0 max-w-full flex-1 overflow-x-hidden p-4 sm:p-6">
          {children}
        </main>
      </div>

      {showScrollTop && (
        <AppButton
          type="button"
          size="icon"
          variant="secondary"
          onClick={() => window.scrollTo({ top: 0, behavior: "smooth" })}
          className="fixed bottom-6 right-6 z-30 h-10 w-10 rounded-full border border-border/70 shadow-lg"
          aria-label="Scroll to top"
        >
          <ChevronUp className="h-4 w-4" />
        </AppButton>
      )}
    </div>
  );
}
