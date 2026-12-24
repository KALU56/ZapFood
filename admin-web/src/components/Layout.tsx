"use client";

import React, { useState } from "react";
import { Menu } from "lucide-react";
import { Sidebar } from "@/components/Sidebar";
import { ProtectedRoute } from "@/components/ProtectedRoute";
import { ThemeToggle } from "@/components/ThemeToggle";
import { NotificationBell } from "@/components/NotificationBell";

interface LayoutProps {
  title: string;
  subtitle?: string;
  actions?: React.ReactNode;
  children: React.ReactNode;
}

export function Layout({ title, subtitle, actions, children }: LayoutProps) {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  return (
    <ProtectedRoute>
      <div className="min-h-screen bg-zf-background dark:bg-zf-background text-zf-text dark:text-zf-text flex">
        <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />

        <div className="flex-1 flex flex-col min-w-0">
          <header className="h-14 border-b border-zf-border dark:border-zf-border bg-zf-card dark:bg-zf-background-secondary px-4 sm:px-6 flex items-center justify-between gap-4 sticky top-0 z-30">
            <div className="flex items-center gap-3 min-w-0">
              <button
                onClick={() => setSidebarOpen(true)}
                className="lg:hidden p-1.5 rounded-md border border-zf-border dark:border-zf-border text-zf-secondary-text dark:text-zf-secondary-text hover:text-zf-text dark:hover:text-white"
                aria-label="Open navigation"
              >
                <Menu className="h-4 w-4" />
              </button>
              <div className="min-w-0">
                <h1 className="text-sm sm:text-base font-semibold text-zf-text dark:text-zf-text truncate">
                  {title}
                </h1>
                {subtitle && (
                  <p className="text-xs text-zf-muted dark:text-zf-muted truncate hidden sm:block">
                    {subtitle}
                  </p>
                )}
              </div>
            </div>
            <div className="flex items-center gap-2 shrink-0">
              {actions}
              <ThemeToggle />
              <NotificationBell />
            </div>
          </header>

          <main className="flex-1 p-4 sm:p-6 w-full">{children}</main>
        </div>
      </div>
    </ProtectedRoute>
  );
}
