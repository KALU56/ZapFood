"use client";

import React, { useEffect, useState } from "react";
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
  PanelLeftClose,
  PanelLeftOpen,
} from "lucide-react";
import { useAuth } from "@/hooks/useAuth";
import { observeDashboardData } from "@/services/adminService";
import { observeAllTickets } from "@/services/supportService";

interface NavItem {
  href: string;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
  badgeKey?: "pendingVendors" | "liveOrders" | "openTickets";
}

const NAV_GROUPS: { title: string; items: NavItem[] }[] = [
  {
    title: "Operations",
    items: [
      { href: "/dashboard", label: "Overview", icon: LayoutDashboard },
      {
        href: "/vendors",
        label: "Vendors",
        icon: Store,
        badgeKey: "pendingVendors",
      },
      {
        href: "/orders",
        label: "Orders",
        icon: ShoppingBag,
        badgeKey: "liveOrders",
      },
      { href: "/payments", label: "Payments", icon: CreditCard },
    ],
  },
  {
    title: "Platform",
    items: [
      { href: "/users", label: "Users", icon: Users },
      { href: "/analytics", label: "Analytics", icon: BarChart3 },
      {
        href: "/support",
        label: "Support",
        icon: LifeBuoy,
        badgeKey: "openTickets",
      },
    ],
  },
  {
    title: "System",
    items: [
      { href: "/broadcasts", label: "Broadcasts", icon: Megaphone },
      { href: "/controls", label: "Control Center", icon: Sliders },
    ],
  },
];

interface SidebarProps {
  open: boolean;
  collapsed: boolean;
  onToggleCollapse: () => void;
  onClose: () => void;
}

export function Sidebar({
  open,
  collapsed,
  onToggleCollapse,
  onClose,
}: SidebarProps) {
  const pathname = usePathname();
  const { user, signOut } = useAuth();
  const [badges, setBadges] = useState({
    pendingVendors: 0,
    liveOrders: 0,
    openTickets: 0,
  });

  useEffect(() => {
    const unsubDash = observeDashboardData(
      (data) => {
        setBadges((prev) => ({
          ...prev,
          pendingVendors: data.pendingVendors,
          liveOrders: data.liveOrders,
        }));
      },
      () => {}
    );
    const unsubTickets = observeAllTickets(
      (tickets) => {
        const openCount = tickets.filter(
          (t) => t.status === "OPEN" || t.status === "IN_PROGRESS"
        ).length;
        setBadges((prev) => ({ ...prev, openTickets: openCount }));
      },
      () => {}
    );
    return () => {
      unsubDash();
      unsubTickets();
    };
  }, []);

  return (
    <>
      {open && (
        <div
          className="fixed inset-0 z-40 bg-black/40 lg:hidden"
          onClick={onClose}
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-50 bg-white dark:bg-[#0D0F14] border-r border-zinc-200 dark:border-[#1E222B] flex flex-col transition-all duration-200 lg:translate-x-0 lg:static lg:inset-auto ${
          collapsed ? "lg:w-[68px]" : "lg:w-60"
        } w-60 ${open ? "translate-x-0" : "-translate-x-full"}`}
      >
        <div className="h-14 px-4 flex items-center justify-between border-b border-zinc-200 dark:border-[#1E222B]">
          <Link
            href="/dashboard"
            className="flex items-center gap-2.5 text-zinc-900 dark:text-[#F3F4F6] font-semibold tracking-tight overflow-hidden"
          >
            <span className="h-6 w-6 rounded-md bg-[#161515] flex items-center justify-center text-xs font-extrabold text-[#F59A08] shrink-0">
              Z
            </span>
            {!collapsed && (
              <>
                <span>ZapFood</span>
                <span className="text-[10px] font-mono uppercase tracking-wider text-zinc-600 dark:text-[#9CA3AF] bg-zinc-100 dark:bg-[#181B22] border border-zinc-200 dark:border-[#232732] px-1.5 py-0.5 rounded">
                  Admin
                </span>
              </>
            )}
          </Link>
          <button
            onClick={onClose}
            className="lg:hidden text-zinc-500 hover:text-zinc-900 dark:text-[#9CA3AF] dark:hover:text-white p-1"
            aria-label="Close navigation"
          >
            <X className="h-4 w-4" />
          </button>
          <button
            onClick={onToggleCollapse}
            className="hidden lg:inline-flex text-zinc-400 hover:text-zinc-800 dark:text-[#6B7280] dark:hover:text-white p-1 cursor-pointer"
            title={collapsed ? "Expand sidebar" : "Collapse sidebar"}
            aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
          >
            {collapsed ? (
              <PanelLeftOpen className="h-4 w-4" />
            ) : (
              <PanelLeftClose className="h-4 w-4" />
            )}
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-2.5 py-4 space-y-5">
          {NAV_GROUPS.map((group) => (
            <div key={group.title} className="space-y-0.5">
              {!collapsed && (
                <p className="px-2.5 pb-1 text-[10px] font-mono uppercase tracking-wider text-zinc-400 dark:text-[#6B7280]">
                  {group.title}
                </p>
              )}
              {group.items.map((item) => {
                const Icon = item.icon;
                const active =
                  pathname === item.href ||
                  (item.href !== "/dashboard" &&
                    pathname.startsWith(item.href));
                const badgeCount = item.badgeKey ? badges[item.badgeKey] : 0;

                return (
                  <Link
                    key={item.href}
                    href={item.href}
                    onClick={onClose}
                    title={collapsed ? item.label : undefined}
                    className={`flex items-center justify-between gap-2.5 px-2.5 py-2 rounded-lg text-[13px] font-medium transition-colors ${
                      active
                        ? "bg-amber-50 text-zinc-900 border border-amber-200/80 dark:bg-[#181B22] dark:text-white dark:border-[#262B36]"
                        : "text-zinc-600 hover:text-zinc-900 hover:bg-zinc-100 dark:text-[#9CA3AF] dark:hover:text-[#F3F4F6] dark:hover:bg-[#13161C]"
                    }`}
                  >
                    <span className="flex items-center gap-3 min-w-0">
                      <Icon
                        className={`h-4 w-4 shrink-0 ${
                          active
                            ? "text-[#F59A08]"
                            : "text-zinc-400 dark:text-[#6B7280]"
                        }`}
                      />
                      {!collapsed && (
                        <span className="truncate">{item.label}</span>
                      )}
                    </span>
                    {!collapsed && badgeCount > 0 && (
                      <span className="px-1.5 py-0.5 rounded-full text-[10px] font-mono font-semibold bg-zinc-100 text-zinc-700 dark:bg-[#1F232C] dark:text-[#D1D5DB] tabular-nums">
                        {badgeCount}
                      </span>
                    )}
                  </Link>
                );
              })}
            </div>
          ))}
        </nav>

        <div className="p-2.5 border-t border-zinc-200 dark:border-[#1E222B] space-y-2">
          {!collapsed && (
            <div className="px-3 py-2 rounded-lg bg-zinc-50 dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B]">
              <p className="text-xs font-medium text-zinc-900 dark:text-[#F3F4F6] truncate">
                {user?.displayName || "Super Admin"}
              </p>
              <p className="text-[11px] text-zinc-500 dark:text-[#6B7280] truncate">
                {user?.email}
              </p>
            </div>
          )}
          <button
            onClick={() => signOut()}
            title={collapsed ? "Sign out" : undefined}
            className="w-full flex items-center gap-2.5 px-3 py-2 rounded-lg text-[13px] font-medium text-zinc-600 hover:text-red-600 hover:bg-red-50 dark:text-[#9CA3AF] dark:hover:text-[#EF4444] dark:hover:bg-[#EF4444]/10 transition-colors cursor-pointer"
          >
            <LogOut className="h-4 w-4 shrink-0" />
            {!collapsed && <span>Sign out</span>}
          </button>
        </div>
      </aside>
    </>
  );
}
