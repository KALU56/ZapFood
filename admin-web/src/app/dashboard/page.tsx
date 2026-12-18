"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import {
  ArrowRight,
  Store,
  ShoppingBag,
  Users,
  Megaphone,
  CheckCircle2,
  AlertTriangle,
  Wallet,
} from "lucide-react";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import { DataTable } from "@/components/DataTable";
import { OrderDetailDrawer } from "@/components/OrderDetailDrawer";
import { Toast } from "@/components/Toast";
import {
  observeDashboardData,
  sendBroadcast,
  logAdminActivity,
} from "@/services/adminService";
import { useAuth } from "@/hooks/useAuth";
import { formatDateTime, formatETB } from "@/lib/format";
import type { AdminDashboardData, Order } from "@/types/admin";

export default function DashboardPage() {
  const { user } = useAuth();
  const [data, setData] = useState<AdminDashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedOrder, setSelectedOrder] = useState<Order | null>(null);

  const [broadcastOpen, setBroadcastOpen] = useState(false);
  const [broadcastMessage, setBroadcastMessage] = useState("");
  const [sending, setSending] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  useEffect(() => {
    const unsub = observeDashboardData(
      (next) => {
        setData(next);
        setLoading(false);
        setError(null);
      },
      (msg) => {
        setError(msg);
        setLoading(false);
      }
    );
    return () => unsub();
  }, []);

  const handleSendBroadcast = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!broadcastMessage.trim()) return;
    setSending(true);
    try {
      await sendBroadcast(broadcastMessage, user?.userId || "admin");
      await logAdminActivity(
        user?.userId || "admin",
        "Broadcast Sent",
        `Broadcast message: '${broadcastMessage.trim()}'`
      );
      setBroadcastMessage("");
      setBroadcastOpen(false);
      setToast("Broadcast sent to all active apps.");
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to send broadcast."
      );
    } finally {
      setSending(false);
    }
  };

  return (
    <Layout
      title="System Overview"
      subtitle="Live platform metrics synced from Cloud Firestore"
      actions={
        <button
          onClick={() => setBroadcastOpen(true)}
          className="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg bg-[#161515] hover:bg-black text-[#F59A08] dark:bg-[#F59A08] dark:hover:bg-[#E08A00] dark:text-black text-xs font-semibold transition-colors cursor-pointer"
        >
          <Megaphone className="h-3.5 w-3.5" />
          <span>Send Broadcast</span>
        </button>
      }
    >
      {error && (
        <div className="mb-4 px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {[1, 2, 3, 4].map((i) => (
            <div
              key={i}
              className="h-28 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse"
            />
          ))}
        </div>
      ) : data ? (
        <div className="space-y-6">
          {/* Status Bar */}
          <div className="flex flex-wrap items-center justify-between gap-3 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl px-4 py-3 shadow-xs dark:shadow-none">
            <div className="flex items-center gap-2.5 text-xs">
              {data.systemWarnings > 0 ? (
                <>
                  <AlertTriangle className="h-4 w-4 text-amber-500" />
                  <span className="text-zinc-900 dark:text-[#F3F4F6] font-medium">
                    {data.systemWarnings} attention item
                    {data.systemWarnings === 1 ? "" : "s"}
                  </span>
                  <span className="text-zinc-500 dark:text-[#6B7280]">
                    ({data.pendingVendors} pending vendors,{" "}
                    {data.suspendedVendors} suspended, {data.failedOrders}{" "}
                    cancelled orders)
                  </span>
                </>
              ) : (
                <>
                  <CheckCircle2 className="h-4 w-4 text-emerald-600 dark:text-[#22C55E]" />
                  <span className="text-zinc-900 dark:text-[#F3F4F6] font-medium">
                    All systems operational
                  </span>
                </>
              )}
            </div>
            <div className="flex items-center gap-2">
              <Link
                href="/vendors"
                className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-zinc-50 hover:bg-zinc-100 border border-zinc-200 text-zinc-700 dark:bg-[#181B22] dark:hover:bg-[#1F232C] dark:border-[#232732] dark:text-[#E5E7EB] text-xs"
              >
                <Store className="h-3.5 w-3.5 text-[#F59A08]" />
                Approvals ({data.pendingVendors})
              </Link>
              <Link
                href="/users"
                className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-zinc-50 hover:bg-zinc-100 border border-zinc-200 text-zinc-700 dark:bg-[#181B22] dark:hover:bg-[#1F232C] dark:border-[#232732] dark:text-[#E5E7EB] text-xs"
              >
                <Users className="h-3.5 w-3.5 text-blue-500" />
                Users ({data.activeUsers})
              </Link>
            </div>
          </div>

          {/* 4-Card KPI Strip */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <Link
              href="/analytics"
              className="group bg-white hover:border-zinc-300 dark:bg-[#111318] dark:hover:border-[#2E3442] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 transition-colors shadow-xs dark:shadow-none"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-zinc-500 dark:text-[#6B7280]">
                  Delivered Revenue
                </span>
                <Wallet className="h-4 w-4 text-emerald-600 dark:text-[#4ADE80]" />
              </div>
              <p className="text-2xl font-semibold text-zinc-900 dark:text-white tabular-nums mt-2">
                {formatETB(data.totalRevenue)}
              </p>
              <p className="text-[11px] text-zinc-500 dark:text-[#9CA3AF] mt-1 tabular-nums">
                Commission {formatETB(data.commission)} · Owed{" "}
                {formatETB(data.pendingPayout)}
              </p>
            </Link>

            <Link
              href="/orders"
              className="group bg-white hover:border-zinc-300 dark:bg-[#111318] dark:hover:border-[#2E3442] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 transition-colors shadow-xs dark:shadow-none"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-zinc-500 dark:text-[#6B7280]">
                  Live Orders
                </span>
                <ShoppingBag className="h-4 w-4 text-blue-600 dark:text-[#60A5FA]" />
              </div>
              <p className="text-2xl font-semibold text-blue-600 dark:text-[#60A5FA] tabular-nums mt-2">
                {data.liveOrders}
              </p>
              <p className="text-[11px] text-zinc-500 dark:text-[#9CA3AF] mt-1 tabular-nums">
                {data.todayOrders} today · {data.failedOrders} cancelled
              </p>
            </Link>

            <Link
              href="/vendors"
              className="group bg-white hover:border-zinc-300 dark:bg-[#111318] dark:hover:border-[#2E3442] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 transition-colors shadow-xs dark:shadow-none"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-zinc-500 dark:text-[#6B7280]">
                  Active Vendors
                </span>
                <Store className="h-4 w-4 text-[#F59A08]" />
              </div>
              <p className="text-2xl font-semibold text-zinc-900 dark:text-white tabular-nums mt-2">
                {data.activeVendors}
              </p>
              <p className="text-[11px] text-zinc-500 dark:text-[#9CA3AF] mt-1 tabular-nums">
                {data.pendingVendors} pending · {data.suspendedVendors} suspended
              </p>
            </Link>

            <Link
              href="/users"
              className="group bg-white hover:border-zinc-300 dark:bg-[#111318] dark:hover:border-[#2E3442] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 transition-colors shadow-xs dark:shadow-none"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-zinc-500 dark:text-[#6B7280]">
                  Active Users
                </span>
                <Users className="h-4 w-4 text-purple-600 dark:text-[#C084FC]" />
              </div>
              <p className="text-2xl font-semibold text-zinc-900 dark:text-white tabular-nums mt-2">
                {data.activeUsers}
              </p>
              <p className="text-[11px] text-zinc-500 dark:text-[#9CA3AF] mt-1 tabular-nums">
                {data.totalOrders} total platform orders
              </p>
            </Link>
          </div>

          {/* Recent Platform Orders */}
          <div>
            <div className="flex items-center justify-between mb-3">
              <div>
                <h2 className="text-sm font-semibold text-zinc-900 dark:text-white">
                  Recent Platform Orders
                </h2>
                <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
                  Click any row to inspect order items and payment details
                </p>
              </div>
              <Link
                href="/orders"
                className="inline-flex items-center gap-1 text-xs text-zinc-500 hover:text-zinc-900 dark:text-[#9CA3AF] dark:hover:text-white"
              >
                View all orders
                <ArrowRight className="h-3.5 w-3.5" />
              </Link>
            </div>
            <DataTable<Order>
              data={data.recentOrders}
              keyExtractor={(o) => o.orderId}
              emptyMessage="No orders recorded yet."
              onRowClick={(o) => setSelectedOrder(o)}
              columns={[
                {
                  key: "id",
                  header: "Order",
                  render: (o) => (
                    <span className="font-mono text-xs text-zinc-900 dark:text-white">
                      #{o.orderId.slice(-6)}
                    </span>
                  ),
                },
                {
                  key: "customer",
                  header: "Customer",
                  render: (o) =>
                    o.customerName || o.customerId.slice(0, 8),
                },
                {
                  key: "type",
                  header: "Type",
                  render: (o) => <StatusBadge label={o.orderType} />,
                },
                {
                  key: "status",
                  header: "Status",
                  render: (o) => <StatusBadge label={o.orderStatus} />,
                },
                {
                  key: "created",
                  header: "Placed",
                  render: (o) => (
                    <span className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
                      {formatDateTime(o.createdAt)}
                    </span>
                  ),
                },
                {
                  key: "amount",
                  header: "Total",
                  align: "right",
                  render: (o) => (
                    <span className="font-mono font-medium text-zinc-900 dark:text-white tabular-nums">
                      {formatETB(o.totalAmount)}
                    </span>
                  ),
                },
              ]}
            />
          </div>
        </div>
      ) : null}

      <OrderDetailDrawer
        order={selectedOrder}
        onClose={() => setSelectedOrder(null)}
      />

      {broadcastOpen && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <form
            onSubmit={handleSendBroadcast}
            className="w-full max-w-md bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#232732] rounded-xl p-5 space-y-4 shadow-xl"
          >
            <div>
              <h3 className="text-base font-semibold text-zinc-900 dark:text-white">
                Send Broadcast Notification
              </h3>
              <p className="text-xs text-zinc-500 dark:text-[#6B7280] mt-1">
                Writes an active announcement to Firestore (`broadcasts`) shown
                on Customer and Vendor apps.
              </p>
            </div>
            <textarea
              rows={3}
              value={broadcastMessage}
              onChange={(e) => setBroadcastMessage(e.target.value)}
              placeholder="Enter announcement message..."
              className="w-full bg-zinc-50 dark:bg-[#090A0D] border border-zinc-200 dark:border-[#232732] focus:border-[#F59A08] focus:outline-none rounded-lg p-3 text-sm text-zinc-900 dark:text-white placeholder:text-zinc-400"
              required
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setBroadcastOpen(false)}
                className="px-3 py-1.5 rounded-lg border border-zinc-200 dark:border-[#232732] text-xs text-zinc-600 dark:text-[#9CA3AF] cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={sending || !broadcastMessage.trim()}
                className="px-4 py-1.5 rounded-lg bg-[#161515] text-[#F59A08] dark:bg-[#F59A08] dark:text-black disabled:opacity-50 text-xs font-semibold cursor-pointer"
              >
                {sending ? "Sending..." : "Send Broadcast"}
              </button>
            </div>
          </form>
        </div>
      )}

      <Toast message={toast} onDismiss={() => setToast(null)} />
    </Layout>
  );
}
