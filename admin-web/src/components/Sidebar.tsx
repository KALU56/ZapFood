"use client";

import React from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  LayoutDashboard,
  Users,
  Store,
  ShoppingBag,
  CreditCard,
  BarChart3,
  LifeBuoy,
  Megaphone,
  Sliders,
  LogOut,
  X,
} from "lucide-react";
import { useAuth } from "@/hooks/useAuth";

const NAV_ITEMS = [
  { href: "/dashboard", label: "Overview", icon: LayoutDashboard },
  { href: "/vendors", label: "Vendors", icon: Store },
  { href: "/orders", label: "Orders", icon: ShoppingBag },
  { href: "/payments", label: "Payments", icon: CreditCard },
  { href: "/users", label: "Users", icon: Users },
  { href: "/analytics", label: "Analytics", icon: BarChart3 },
  { href: "/support", label: "Support", icon: LifeBuoy },
  { href: "/broadcasts", label: "Broadcasts", icon: Megaphone },
  { href: "/controls", label: "Control Center", icon: Sliders },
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
          className="fixed inset-0 z-40 bg-black/40 lg:hidden"
          onClick={onClose}
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-50 w-60 bg-white dark:bg-[#0D0F14] border-r border-zinc-200 dark:border-[#1E222B] flex flex-col transition-transform duration-200 lg:translate-x-0 lg:static lg:inset-auto ${
          open ? "translate-x-0" : "-translate-x-full"
        }`}
      >
        <div className="h-14 px-5 flex items-center justify-between border-b border-zinc-200 dark:border-[#1E222B]">
          <Link
            href="/dashboard"
            className="flex items-center gap-2.5 text-zinc-900 dark:text-[#F3F4F6] font-semibold tracking-tight"
          >
            <span className="h-6 w-6 rounded-md bg-[#161515] flex items-center justify-center text-xs font-extrabold text-[#F59A08]">
              Z
            </span>
            <span>ZapFood</span>
            <span className="text-[10px] font-mono uppercase tracking-wider text-zinc-600 dark:text-[#9CA3AF] bg-zinc-100 dark:bg-[#181B22] border border-zinc-200 dark:border-[#232732] px-1.5 py-0.5 rounded">
              Admin
            </span>
          </Link>
          <button
            onClick={onClose}
            className="lg:hidden text-zinc-500 hover:text-zinc-900 dark:text-[#9CA3AF] dark:hover:text-white p-1"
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
                    ? "bg-amber-50 text-zinc-900 border border-amber-200/80 dark:bg-[#181B22] dark:text-white dark:border-[#262B36]"
                    : "text-zinc-600 hover:text-zinc-900 hover:bg-zinc-100 dark:text-[#9CA3AF] dark:hover:text-[#F3F4F6] dark:hover:bg-[#13161C]"
                }`}
              >
                <Icon
                  className={`h-4 w-4 shrink-0 ${
                    active
                      ? "text-[#F59A08]"
                      : "text-zinc-400 dark:text-[#6B7280]"
                  }`}
                />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>

        <div className="p-3 border-t border-zinc-200 dark:border-[#1E222B] space-y-2">
          <div className="px-3 py-2 rounded-lg bg-zinc-50 dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B]">
            <p className="text-xs font-medium text-zinc-900 dark:text-[#F3F4F6] truncate">
              {user?.displayName || "Super Admin"}
            </p>
            <p className="text-[11px] text-zinc-500 dark:text-[#6B7280] truncate">
              {user?.email}
            </p>
          </div>
          <button
            onClick={() => signOut()}
            className="w-full flex items-center gap-2.5 px-3 py-2 rounded-lg text-[13px] font-medium text-zinc-600 hover:text-red-600 hover:bg-red-50 dark:text-[#9CA3AF] dark:hover:text-[#EF4444] dark:hover:bg-[#EF4444]/10 transition-colors cursor-pointer"
          >
            <LogOut className="h-4 w-4" />
            <span>Sign out</span>
          </button>
        </div>
      </aside>
    </>
  );
}
