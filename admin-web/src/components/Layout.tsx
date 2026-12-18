"use client";

import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { Menu, Search } from "lucide-react";
import { Sidebar } from "@/components/Sidebar";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { NotificationBell } from "@/components/NotificationBell";
import { ThemeToggle } from "@/components/ThemeToggle";

const QUICK_ROUTES = [
  { label: "System Overview", href: "/dashboard", hint: "Metrics & warnings" },
  { label: "Vendor Management", href: "/vendors", hint: "Approve & verify" },
  { label: "Order Monitoring", href: "/orders", hint: "Live orders feed" },
  { label: "Payments", href: "/payments", hint: "Chapa & cash logs" },
  { label: "User Management", href: "/users", hint: "Customers & vendors" },
  { label: "Platform Analytics", href: "/analytics", hint: "Revenue & hours" },
  { label: "Support & Feedback", href: "/support", hint: "Tickets & reviews" },
  { label: "System Broadcasts", href: "/broadcasts", hint: "Push banners" },
  { label: "Control Center", href: "/controls", hint: "Config & audit logs" },
];

interface LayoutProps {
  title: string;
  subtitle?: string;
  actions?: React.ReactNode;
  children: React.ReactNode;
}

export function Layout({ title, subtitle, actions, children }: LayoutProps) {
  const router = useRouter();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(false);
  const [paletteOpen, setPaletteOpen] = useState(false);
  const [jumpQuery, setJumpQuery] = useState("");

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        setPaletteOpen((v) => !v);
        setJumpQuery("");
      } else if (e.key === "Escape") {
        setPaletteOpen(false);
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, []);

  const filteredRoutes = useMemo(() => {
    const q = jumpQuery.trim().toLowerCase();
    if (!q) return QUICK_ROUTES;
    return QUICK_ROUTES.filter(
      (r) =>
        r.label.toLowerCase().includes(q) || r.hint.toLowerCase().includes(q)
    );
  }, [jumpQuery]);

  return (
    <ProtectedRoute>
      <div className="min-h-screen bg-[#F8FAFC] dark:bg-[#090A0D] text-zinc-900 dark:text-[#F3F4F6] flex">
        <Sidebar
          open={sidebarOpen}
          collapsed={collapsed}
          onToggleCollapse={() => setCollapsed((v) => !v)}
          onClose={() => setSidebarOpen(false)}
        />

        <div className="flex-1 flex flex-col min-w-0">
          <header className="h-14 border-b border-zinc-200 dark:border-[#1E222B] bg-white dark:bg-[#0B0D11] px-4 sm:px-6 flex items-center justify-between gap-4 sticky top-0 z-30">
            <div className="flex items-center gap-3 min-w-0">
              <button
                onClick={() => setSidebarOpen(true)}
                className="lg:hidden p-1.5 rounded-md border border-zinc-200 dark:border-[#232732] text-zinc-600 dark:text-[#9CA3AF] hover:text-zinc-900 dark:hover:text-white"
                aria-label="Open navigation"
              >
                <Menu className="h-4 w-4" />
              </button>
              <div className="min-w-0">
                <h1 className="text-sm sm:text-base font-semibold text-zinc-900 dark:text-white truncate">
                  {title}
                </h1>
                {subtitle && (
                  <p className="text-xs text-zinc-500 dark:text-[#6B7280] truncate hidden sm:block">
                    {subtitle}
                  </p>
                )}
              </div>
            </div>
            <div className="flex items-center gap-2 shrink-0">
              <button
                type="button"
                onClick={() => {
                  setJumpQuery("");
                  setPaletteOpen(true);
                }}
                className="hidden md:inline-flex items-center gap-2 px-2.5 py-1.5 rounded-lg border border-zinc-200 bg-zinc-50 hover:bg-zinc-100 text-zinc-500 dark:border-[#232732] dark:bg-[#111318] dark:hover:bg-[#181B22] dark:text-[#9CA3AF] text-xs cursor-pointer"
              >
                <Search className="h-3.5 w-3.5" />
                <span>Jump to...</span>
                <kbd className="px-1.5 py-0.5 text-[10px] font-mono rounded bg-white dark:bg-[#090A0D] border border-zinc-200 dark:border-[#232732]">
                  Ctrl K
                </kbd>
              </button>
              {actions}
              <ThemeToggle />
              <NotificationBell />
            </div>
          </header>

          <main className="flex-1 p-4 sm:p-6 w-full">{children}</main>
        </div>
      </div>

      {paletteOpen && (
        <div
          className="fixed inset-0 z-[60] bg-black/50 flex items-start justify-center pt-20 p-4"
          onClick={() => setPaletteOpen(false)}
        >
          <div
            className="w-full max-w-md bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#232732] rounded-xl shadow-2xl overflow-hidden"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center gap-2.5 px-4 py-3 border-b border-zinc-200 dark:border-[#1E222B]">
              <Search className="h-4 w-4 text-zinc-400" />
              <input
                autoFocus
                type="text"
                value={jumpQuery}
                onChange={(e) => setJumpQuery(e.target.value)}
                placeholder="Jump to page..."
                className="flex-1 bg-transparent text-sm text-zinc-900 dark:text-white placeholder:text-zinc-400 focus:outline-none"
              />
            </div>
            <div className="max-h-72 overflow-y-auto p-1.5">
              {filteredRoutes.length === 0 ? (
                <p className="p-4 text-xs text-center text-zinc-500">
                  No matching pages.
                </p>
              ) : (
                filteredRoutes.map((r) => (
                  <button
                    key={r.href}
                    type="button"
                    onClick={() => {
                      setPaletteOpen(false);
                      router.push(r.href);
                    }}
                    className="w-full flex items-center justify-between px-3 py-2 rounded-lg text-left hover:bg-zinc-100 dark:hover:bg-[#181B22] cursor-pointer"
                  >
                    <span className="text-sm font-medium text-zinc-900 dark:text-white">
                      {r.label}
                    </span>
                    <span className="text-xs text-zinc-500 dark:text-[#6B7280]">
                      {r.hint}
                    </span>
                  </button>
                ))
              )}
            </div>
          </div>
        </div>
      )}
    </ProtectedRoute>
  );
}
