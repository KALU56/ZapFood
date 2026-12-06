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
} from "lucide-react";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import { DataTable } from "@/components/DataTable";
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

  const [broadcastOpen, setBroadcastOpen] = useState(false);
  const [broadcastMessage, setBroadcastMessage] = useState("");
  const [sending, setSending] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);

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
      setFeedback("Broadcast sent to all active apps.");
      setTimeout(() => setFeedback(null), 4000);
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
          className="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg bg-[#F25C05] hover:bg-[#D94E00] text-white text-xs font-medium transition-colors cursor-pointer"
        >
          <Megaphone className="h-3.5 w-3.5" />
          <span>Send Broadcast</span>
        </button>
      }
    >
      {feedback && (
        <div className="mb-4 px-4 py-2.5 rounded-lg bg-[#22C55E]/10 border border-[#22C55E]/25 text-xs text-[#4ADE80]">
          {feedback}
        </div>
      )}

      {error && (
        <div className="mb-4 px-4 py-3 rounded-lg bg-[#EF4444]/10 border border-[#EF4444]/25 text-xs text-[#FCA5A5]">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          {[1, 2, 3].map((i) => (
            <div
              key={i}
              className="h-36 bg-[#111318] border border-[#1E222B] rounded-xl animate-pulse"
            />
          ))}
        </div>
      ) : data ? (
        <div className="space-y-6">
          {/* Status Strip + Quick Links */}
          <div className="flex flex-wrap items-center justify-between gap-3 bg-[#111318] border border-[#1E222B] rounded-xl px-4 py-3">
            <div className="flex items-center gap-2.5 text-xs">
              {data.systemWarnings > 0 ? (
                <>
                  <AlertTriangle className="h-4 w-4 text-[#F59E0B]" />
                  <span className="text-[#F3F4F6] font-medium">
                    {data.systemWarnings} attention item
                    {data.systemWarnings === 1 ? "" : "s"}
                  </span>
                  <span className="text-[#6B7280]">
                    ({data.pendingVendors} pending vendors,{" "}
                    {data.suspendedVendors} suspended, {data.failedOrders}{" "}
                    cancelled orders)
                  </span>
                </>
              ) : (
                <>
                  <CheckCircle2 className="h-4 w-4 text-[#22C55E]" />
                  <span className="text-[#F3F4F6] font-medium">
                    All systems operational
                  </span>
                </>
              )}
            </div>
            <div className="flex items-center gap-2">
              <Link
                href="/vendors"
                className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-[#181B22] hover:bg-[#1F232C] border border-[#232732] text-xs text-[#E5E7EB]"
              >
                <Store className="h-3.5 w-3.5 text-[#F25C05]" />
                Approvals ({data.pendingVendors})
              </Link>
              <Link
                href="/users"
                className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-[#181B22] hover:bg-[#1F232C] border border-[#232732] text-xs text-[#E5E7EB]"
              >
                <Users className="h-3.5 w-3.5 text-[#60A5FA]" />
                Users ({data.activeUsers})
              </Link>
            </div>
          </div>

          {/* 3 Primary Operation Cards */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
            <Link
              href="/vendors"
              className="group bg-[#111318] hover:border-[#2E3442] border border-[#1E222B] rounded-xl p-5 transition-colors"
            >
              <div className="flex items-center justify-between mb-4">
                <div className="flex items-center gap-2.5">
                  <Store className="h-4 w-4 text-[#F25C05]" />
                  <h2 className="text-sm font-medium text-white">
                    Vendor Operations
                  </h2>
                </div>
                <ArrowRight className="h-4 w-4 text-[#6B7280] group-hover:text-white transition-colors" />
              </div>
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <p className="text-[11px] text-[#6B7280]">Pending</p>
                  <p className="text-xl font-semibold text-[#FBBF24] tabular-nums mt-0.5">
                    {data.pendingVendors}
                  </p>
                </div>
                <div>
                  <p className="text-[11px] text-[#6B7280]">Active</p>
                  <p className="text-xl font-semibold text-white tabular-nums mt-0.5">
                    {data.activeVendors}
                  </p>
                </div>
                <div>
                  <p className="text-[11px] text-[#6B7280]">Suspended</p>
                  <p className="text-xl font-semibold text-[#F87171] tabular-nums mt-0.5">
                    {data.suspendedVendors}
                  </p>
                </div>
              </div>
            </Link>

            <Link
              href="/orders"
              className="group bg-[#111318] hover:border-[#2E3442] border border-[#1E222B] rounded-xl p-5 transition-colors"
            >
              <div className="flex items-center justify-between mb-4">
                <div className="flex items-center gap-2.5">
                  <ShoppingBag className="h-4 w-4 text-[#60A5FA]" />
                  <h2 className="text-sm font-medium text-white">
                    Order Monitoring
                  </h2>
                </div>
                <ArrowRight className="h-4 w-4 text-[#6B7280] group-hover:text-white transition-colors" />
              </div>
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <p className="text-[11px] text-[#6B7280]">Live</p>
                  <p className="text-xl font-semibold text-[#60A5FA] tabular-nums mt-0.5">
                    {data.liveOrders}
                  </p>
                </div>
                <div>
                  <p className="text-[11px] text-[#6B7280]">Today</p>
                  <p className="text-xl font-semibold text-white tabular-nums mt-0.5">
                    {data.todayOrders}
                  </p>
                </div>
                <div>
                  <p className="text-[11px] text-[#6B7280]">Cancelled</p>
                  <p className="text-xl font-semibold text-[#F87171] tabular-nums mt-0.5">
                    {data.failedOrders}
                  </p>
                </div>
              </div>
            </Link>

            <Link
              href="/analytics"
              className="group bg-[#111318] hover:border-[#2E3442] border border-[#1E222B] rounded-xl p-5 transition-colors"
            >
              <div className="flex items-center justify-between mb-4">
                <div className="flex items-center gap-2.5">
                  <span className="text-xs font-mono font-bold text-[#4ADE80]">
                    ETB
                  </span>
                  <h2 className="text-sm font-medium text-white">
                    Revenue Engine
                  </h2>
                </div>
                <ArrowRight className="h-4 w-4 text-[#6B7280] group-hover:text-white transition-colors" />
              </div>
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <p className="text-[11px] text-[#6B7280]">Delivered</p>
                  <p className="text-base font-semibold text-[#4ADE80] tabular-nums mt-0.5">
                    {formatETB(data.totalRevenue)}
                  </p>
                </div>
                <div>
                  <p className="text-[11px] text-[#6B7280]">Commission</p>
                  <p className="text-base font-semibold text-white tabular-nums mt-0.5">
                    {formatETB(data.commission)}
                  </p>
                </div>
                <div>
                  <p className="text-[11px] text-[#6B7280]">Payout Owed</p>
                  <p className="text-base font-semibold text-[#9CA3AF] tabular-nums mt-0.5">
                    {formatETB(data.pendingPayout)}
                  </p>
                </div>
              </div>
            </Link>
          </div>

          {/* Recent Orders */}
          <div>
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-sm font-medium text-white">
                Recent Platform Orders
              </h2>
              <Link
                href="/orders"
                className="text-xs text-[#9CA3AF] hover:text-white"
              >
                View all orders →
              </Link>
            </div>
            <DataTable<Order>
              data={data.recentOrders}
              keyExtractor={(o) => o.orderId}
              emptyMessage="No orders recorded yet."
              columns={[
                {
                  key: "id",
                  header: "Order",
                  render: (o) => (
                    <span className="font-mono text-xs text-white">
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
                    <span className="text-xs text-[#9CA3AF]">
                      {formatDateTime(o.createdAt)}
                    </span>
                  ),
                },
                {
                  key: "amount",
                  header: "Total",
                  align: "right",
                  render: (o) => (
                    <span className="font-mono font-medium text-white tabular-nums">
                      {formatETB(o.totalAmount)}
                    </span>
                  ),
                },
              ]}
            />
          </div>
        </div>
      ) : null}

      {/* Broadcast Modal */}
      {broadcastOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <form
            onSubmit={handleSendBroadcast}
            className="w-full max-w-md bg-[#111318] border border-[#232732] rounded-xl p-5 space-y-4"
          >
            <div>
              <h3 className="text-base font-semibold text-white">
                Send Broadcast Notification
              </h3>
              <p className="text-xs text-[#6B7280] mt-1">
                Writes an active announcement to Firestore (`broadcasts`) shown
                on Customer and Vendor apps.
              </p>
            </div>
            <textarea
              rows={3}
              value={broadcastMessage}
              onChange={(e) => setBroadcastMessage(e.target.value)}
              placeholder="Enter announcement message..."
              className="w-full bg-[#090A0D] border border-[#232732] focus:border-[#F25C05] focus:outline-none rounded-lg p-3 text-sm text-white placeholder:text-[#4B5563]"
              required
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setBroadcastOpen(false)}
                className="px-3 py-1.5 rounded-lg border border-[#232732] text-xs text-[#9CA3AF] hover:text-white cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={sending || !broadcastMessage.trim()}
                className="px-4 py-1.5 rounded-lg bg-[#F25C05] hover:bg-[#D94E00] disabled:opacity-50 text-xs font-medium text-white cursor-pointer"
              >
                {sending ? "Sending..." : "Send Broadcast"}
              </button>
            </div>
          </form>
        </div>
      )}
    </Layout>
  );
}
