"use client";

import React, { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { Bell, AlertTriangle, CheckCheck } from "lucide-react";
import {
  markNotificationRead,
  observeAdminNotifications,
  observeDashboardData,
  type AdminNotificationItem,
} from "@/services/adminService";
import { useAuth } from "@/hooks/useAuth";
import { formatTimeAgo } from "@/lib/format";

export function NotificationBell() {
  const { user } = useAuth();
  const [open, setOpen] = useState(false);
  const [warnings, setWarnings] = useState({
    total: 0,
    pendingVendors: 0,
    suspendedVendors: 0,
    failedOrders: 0,
  });
  const [notifications, setNotifications] = useState<AdminNotificationItem[]>(
    []
  );
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const unsubDash = observeDashboardData(
      (data) => {
        setWarnings({
          total: data.systemWarnings,
          pendingVendors: data.pendingVendors,
          suspendedVendors: data.suspendedVendors,
          failedOrders: data.failedOrders,
        });
      },
      () => {}
    );
    return () => unsubDash();
  }, []);

  useEffect(() => {
    if (!user?.userId) return;
    const unsub = observeAdminNotifications(user.userId, setNotifications);
    return () => unsub();
  }, [user?.userId]);

  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (
        containerRef.current &&
        !containerRef.current.contains(e.target as Node)
      ) {
        setOpen(false);
      }
    };
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  const unreadNotifs = notifications.filter((n) => !n.isRead).length;
  const badgeCount = warnings.total + unreadNotifs;

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        aria-label="Notifications"
        className="relative p-2 rounded-lg border border-zinc-200 bg-white hover:bg-zinc-100 text-zinc-600 hover:text-zinc-900 dark:border-[#1E222B] dark:bg-[#111318] dark:hover:bg-[#181B22] dark:text-[#9CA3AF] dark:hover:text-white transition-colors cursor-pointer"
      >
        <Bell className="h-4 w-4" />
        {badgeCount > 0 && (
          <span className="absolute -top-1 -right-1 min-w-[18px] h-[18px] px-1 rounded-full bg-red-600 text-white text-[10px] font-mono font-semibold flex items-center justify-center">
            {badgeCount > 99 ? "99+" : badgeCount}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 mt-2 w-80 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#232732] rounded-xl shadow-xl z-50 overflow-hidden">
          <div className="px-4 py-3 border-b border-zinc-200 dark:border-[#1E222B] flex items-center justify-between">
            <span className="text-xs font-semibold text-zinc-900 dark:text-white">
              Alerts & Notifications
            </span>
            <span className="text-[11px] font-mono text-zinc-500 dark:text-[#6B7280]">
              {badgeCount} active
            </span>
          </div>

          <div className="max-h-96 overflow-y-auto divide-y divide-zinc-200 dark:divide-[#1E222B]">
            <div className="p-3 space-y-2 bg-zinc-50 dark:bg-[#0D0F14]">
              <p className="text-[10px] font-mono uppercase tracking-wider text-zinc-500 dark:text-[#6B7280]">
                System Warnings ({warnings.total})
              </p>
              <Link
                href="/vendors"
                onClick={() => setOpen(false)}
                className="flex items-center justify-between text-xs py-1 text-zinc-700 dark:text-[#E5E7EB] hover:text-[#F59A08]"
              >
                <span className="flex items-center gap-2">
                  <AlertTriangle className="h-3.5 w-3.5 text-amber-500" />
                  Pending vendor approvals
                </span>
                <span className="font-mono font-semibold">
                  {warnings.pendingVendors}
                </span>
              </Link>
              <Link
                href="/vendors"
                onClick={() => setOpen(false)}
                className="flex items-center justify-between text-xs py-1 text-zinc-700 dark:text-[#E5E7EB] hover:text-[#F59A08]"
              >
                <span className="flex items-center gap-2">
                  <AlertTriangle className="h-3.5 w-3.5 text-red-500" />
                  Suspended vendors
                </span>
                <span className="font-mono font-semibold">
                  {warnings.suspendedVendors}
                </span>
              </Link>
              <Link
                href="/orders"
                onClick={() => setOpen(false)}
                className="flex items-center justify-between text-xs py-1 text-zinc-700 dark:text-[#E5E7EB] hover:text-[#F59A08]"
              >
                <span className="flex items-center gap-2">
                  <AlertTriangle className="h-3.5 w-3.5 text-red-500" />
                  Cancelled orders
                </span>
                <span className="font-mono font-semibold">
                  {warnings.failedOrders}
                </span>
              </Link>
            </div>

            {notifications.length === 0 ? (
              <div className="p-4 text-center text-xs text-zinc-500 dark:text-[#6B7280]">
                No direct notifications for this account.
              </div>
            ) : (
              notifications.map((n) => (
                <div
                  key={n.id}
                  onClick={() => !n.isRead && markNotificationRead(n.id)}
                  className={`p-3 cursor-pointer hover:bg-zinc-50 dark:hover:bg-[#161920] transition-colors ${
                    n.isRead ? "opacity-60" : ""
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <p className="text-xs font-medium text-zinc-900 dark:text-white">
                      {n.title}
                    </p>
                    {n.isRead ? (
                      <CheckCheck className="h-3.5 w-3.5 text-zinc-400 dark:text-[#6B7280] shrink-0" />
                    ) : (
                      <span className="h-2 w-2 rounded-full bg-[#F59A08] shrink-0 mt-1" />
                    )}
                  </div>
                  {n.message && (
                    <p className="text-xs text-zinc-600 dark:text-[#9CA3AF] mt-0.5 line-clamp-2">
                      {n.message}
                    </p>
                  )}
                  <p className="text-[10px] font-mono text-zinc-400 dark:text-[#6B7280] mt-1">
                    {formatTimeAgo(n.createdAt)}
                  </p>
                </div>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  );
}
