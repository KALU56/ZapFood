"use client";

import React from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  LayoutDashboard,
  Users,
  Store,
  ShoppingBag,
  Bike,
  Receipt,
  CreditCard,
  BarChart3,
  LifeBuoy,
  Megaphone,
  SlidersHorizontal,
  LogOut,
  X,
} from "lucide-react";
import { useAuth } from "@/hooks/useAuth";

const NAV_ITEMS = [
  { href: "/dashboard", label: "Overview", icon: LayoutDashboard },
  { href: "/vendors", label: "Vendors", icon: Store },
  { href: "/vendor-totals", label: "Vendor Totals", icon: ShoppingBag },
  { href: "/deliverers", label: "Deliverers", icon: Bike },
  { href: "/orders", label: "Orders", icon: Receipt },
  { href: "/payments", label: "Payments", icon: CreditCard },
  { href: "/users", label: "Users", icon: Users },
  { href: "/analytics", label: "Analytics", icon: BarChart3 },
  { href: "/support", label: "Support", icon: LifeBuoy },
  { href: "/broadcasts", label: "Broadcasts", icon: Megaphone },
  { href: "/controls", label: "Control Center", icon: SlidersHorizontal },
];

interface SidebarProps {
  open: boolean;
  onClose: () => void;
}

export function Sidebar({ open, onClose }: SidebarProps) {
  const pathname = usePathname();
  const { user, signOut } = useAuth();

  return (
    <>
      {open && (
        <div
          className="fixed inset-0 z-40 bg-zf-background/60 lg:hidden"
          onClick={onClose}
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-50 w-60 bg-zf-card dark:bg-zf-background-secondary border-r border-zf-border dark:border-zf-border flex flex-col transition-transform duration-200 lg:translate-x-0 lg:static lg:inset-auto ${
          open ? "translate-x-0" : "-translate-x-full"
        }`}
      >
        <div className="h-14 px-5 flex items-center justify-between border-b border-zf-border dark:border-zf-border">
          <Link
            href="/dashboard"
            className="flex items-center gap-2.5 text-zf-text dark:text-zf-text font-semibold tracking-tight"
          >
            <span className="h-6 w-6 rounded-md bg-zf-elevated flex items-center justify-center text-xs font-extrabold text-zf-primary">
              Z
            </span>
            <span>ZapFood</span>
            <span className="text-[10px] font-mono uppercase tracking-wider text-zf-secondary-text dark:text-zf-secondary-text bg-zf-elevated dark:bg-zf-elevated border border-zf-border dark:border-zf-border px-1.5 py-0.5 rounded">
              Admin
            </span>
          </Link>
          <button
            onClick={onClose}
            className="lg:hidden text-zf-muted hover:text-zf-text dark:text-zf-secondary-text dark:hover:text-white p-1"
            aria-label="Close navigation"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-0.5">
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const active =
              pathname === item.href ||
              (item.href !== "/dashboard" && pathname.startsWith(item.href));
            return (
              <Link
                key={item.href}
                href={item.href}
                onClick={onClose}
                className={`flex items-center gap-3 px-3 py-2 rounded-lg text-[13px] font-medium transition-colors ${
                  active
                    ? "bg-zf-primary/10 text-zf-primary border border-zf-primary/30 dark:bg-zf-primary/10 dark:text-zf-primary dark:border-zf-primary/30"
                    : "text-zf-secondary-text hover:text-zf-text hover:bg-zf-elevated dark:text-zf-secondary-text dark:hover:text-zf-text dark:hover:bg-zf-elevated"
                }`}
              >
                <Icon
                  className={`h-4 w-4 shrink-0 ${
                    active
                      ? "text-zf-primary"
                      : "text-zf-muted dark:text-zf-muted"
                  }`}
                />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>

        <div className="p-3 border-t border-zf-border dark:border-zf-border space-y-2">
          <div className="px-3 py-2 rounded-lg bg-zf-background-secondary dark:bg-zf-card border border-zf-border dark:border-zf-border">
            <p className="text-xs font-medium text-zf-text dark:text-zf-text truncate">
              {user?.displayName || "Super Admin"}
            </p>
            <p className="text-[11px] text-zf-muted dark:text-zf-muted truncate">
              {user?.email}
            </p>
          </div>
          <button
            onClick={() => signOut()}
            className="w-full flex items-center gap-2.5 px-3 py-2 rounded-lg text-[13px] font-medium text-zf-secondary-text hover:text-zf-error hover:bg-zf-error/10 dark:text-zf-secondary-text dark:hover:text-zf-error dark:hover:bg-zf-error/10 transition-colors cursor-pointer"
          >
            <LogOut className="h-4 w-4" />
            <span>Sign out</span>
          </button>
        </div>
      </aside>
    </>
  );
}
