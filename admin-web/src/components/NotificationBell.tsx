"use client";

import React, { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { Bell, AlertTriangle, CheckCheck } from "lucide-react";
import {
  markNotificationRead,
  observeAdminNotifications,
  observeSystemWarnings,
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
    const unsubWarnings = observeSystemWarnings((data) => {
      setWarnings(data);
    });
    return () => unsubWarnings();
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
        className="relative p-2 rounded-lg border border-zf-border bg-zf-card hover:bg-zf-elevated text-zf-secondary-text hover:text-zf-text transition-colors cursor-pointer"
      >
        <Bell className="h-4 w-4" />
        {badgeCount > 0 && (
          <span className="absolute -top-1 -right-1 min-w-[18px] h-[18px] px-1 rounded-full bg-red-600 text-white text-[10px] font-mono font-semibold flex items-center justify-center">
            {badgeCount > 99 ? "99+" : badgeCount}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 mt-2 w-80 bg-zf-card border border-zf-border rounded-xl shadow-xl z-50 overflow-hidden">
          <div className="px-4 py-3 border-b border-zf-border flex items-center justify-between">
            <span className="text-xs font-semibold text-zf-text">
              Alerts & Notifications
            </span>
            <span className="text-[11px] font-mono text-zf-muted">
              {badgeCount} active
            </span>
          </div>

          <div className="max-h-96 overflow-y-auto divide-y divide-zf-border">
            <div className="p-3 space-y-2 bg-zf-background-secondary">
              <p className="text-[10px] font-mono uppercase tracking-wider text-zf-muted">
                System Warnings ({warnings.total})
              </p>
              <Link
                href="/vendors"
                onClick={() => setOpen(false)}
                className="flex items-center justify-between text-xs py-1 text-zf-secondary-text hover:text-zf-primary"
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
                className="flex items-center justify-between text-xs py-1 text-zf-secondary-text hover:text-zf-primary"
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
                className="flex items-center justify-between text-xs py-1 text-zf-secondary-text hover:text-zf-primary"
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
              <div className="p-4 text-center text-xs text-zf-muted">
                No direct notifications for this account.
              </div>
            ) : (
              notifications.map((n) => (
                <div
                  key={n.id}
                  onClick={() => !n.isRead && markNotificationRead(n.id)}
                  className={`p-3 cursor-pointer hover:bg-zf-elevated transition-colors ${
                    n.isRead ? "opacity-60" : ""
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <p className="text-xs font-medium text-zf-text">
                      {n.title}
                    </p>
                    {n.isRead ? (
                      <CheckCheck className="h-3.5 w-3.5 text-zf-muted shrink-0" />
                    ) : (
                      <span className="h-2 w-2 rounded-full bg-zf-primary shrink-0 mt-1" />
                    )}
                  </div>
                  {n.message && (
                    <p className="text-xs text-zf-secondary-text mt-0.5 line-clamp-2">
                      {n.message}
                    </p>
                  )}
                  <p className="text-[10px] font-mono text-zf-muted mt-1">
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
