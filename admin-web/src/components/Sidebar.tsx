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
          className="fixed inset-0 z-40 bg-black/60 lg:hidden"
          onClick={onClose}
        />
      )}

      <aside
        className={`fixed inset-y-0 left-0 z-50 w-60 bg-[#0D0F14] border-r border-[#1E222B] flex flex-col transition-transform duration-200 lg:translate-x-0 lg:static lg:inset-auto ${
          open ? "translate-x-0" : "-translate-x-full"
        }`}
      >
        <div className="h-14 px-5 flex items-center justify-between border-b border-[#1E222B]">
          <Link
            href="/dashboard"
            className="flex items-center gap-2.5 text-[#F3F4F6] font-semibold tracking-tight"
          >
            <span className="h-2.5 w-2.5 rounded-sm bg-[#F25C05]" />
            <span>ZapFood</span>
            <span className="text-[11px] font-mono uppercase tracking-wider text-[#9CA3AF] bg-[#181B22] border border-[#232732] px-1.5 py-0.5 rounded">
              Admin
            </span>
          </Link>
          <button
            onClick={onClose}
            className="lg:hidden text-[#9CA3AF] hover:text-white p-1"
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
                    ? "bg-[#181B22] text-white border border-[#262B36]"
                    : "text-[#9CA3AF] hover:text-[#F3F4F6] hover:bg-[#13161C]"
                }`}
              >
                <Icon
                  className={`h-4 w-4 shrink-0 ${
                    active ? "text-[#F25C05]" : "text-[#6B7280]"
                  }`}
                />
                <span>{item.label}</span>
              </Link>
            );
          })}
        </nav>

        <div className="p-3 border-t border-[#1E222B] space-y-2">
          <div className="px-3 py-2 rounded-lg bg-[#111318] border border-[#1E222B]">
            <p className="text-xs font-medium text-[#F3F4F6] truncate">
              {user?.displayName || "Super Admin"}
            </p>
            <p className="text-[11px] text-[#6B7280] truncate">{user?.email}</p>
          </div>
          <button
            onClick={() => signOut()}
            className="w-full flex items-center gap-2.5 px-3 py-2 rounded-lg text-[13px] font-medium text-[#9CA3AF] hover:text-[#EF4444] hover:bg-[#EF4444]/10 transition-colors cursor-pointer"
          >
            <LogOut className="h-4 w-4" />
            <span>Sign out</span>
          </button>
        </div>
      </aside>
    </>
  );
}
