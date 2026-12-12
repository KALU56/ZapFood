"use client";

import React, { useEffect, useMemo, useState } from "react";
import { Layout } from "@/components/Layout";
import { DataTable } from "@/components/DataTable";
import { StatusBadge } from "@/components/StatusBadge";
import { observeDashboardData } from "@/services/adminService";
import { formatDateTime, formatETB } from "@/lib/format";
import type { Order, OrderStatus } from "@/types/admin";

const STATUS_FILTERS: (OrderStatus | "ALL")[] = [
  "ALL",
  "PLACED",
  "ACCEPTED",
  "PREPARING",
  "READY",
  "PICKED_UP",
  "DELIVERED",
  "COMPLETED",
  "CANCELLED",
  "REJECTED",
];

export default function OrdersPage() {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<OrderStatus | "ALL">("ALL");

  useEffect(() => {
    const unsub = observeDashboardData(
      (data) => {
        setOrders(data.allOrders);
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

  const filtered = useMemo(() => {
    if (statusFilter === "ALL") return orders;
    return orders.filter((o) => o.status === statusFilter);
  }, [orders, statusFilter]);

  const monthlyVendorTotals = useMemo(() => {
    const now = new Date();
    const monthStart = new Date(now.getFullYear(), now.getMonth(), 1).getTime();
    const nextMonthStart = new Date(now.getFullYear(), now.getMonth() + 1, 1).getTime();
    const totals = new Map<
      string,
      { vendorName: string; completedOrders: number; foodTotal: number }
    >();

    orders
      .filter(
        (order) =>
          order.status === "COMPLETED" &&
          order.createdAt >= monthStart &&
          order.createdAt < nextMonthStart
      )
      .forEach((order) => {
        const current = totals.get(order.vendorId) ?? {
          vendorName: order.businessName || order.vendorId,
          completedOrders: 0,
          foodTotal: 0,
        };
        current.completedOrders += 1;
        current.foodTotal += order.foodTotal;
        totals.set(order.vendorId, current);
      });

    return [...totals.entries()]
      .map(([vendorId, total]) => ({ vendorId, ...total }))
      .sort((a, b) => b.foodTotal - a.foodTotal);
  }, [orders]);

  return (
    <Layout
      title="Order Monitoring"
      subtitle="Real-time global order feed across all vendors"
    >
      <div className="space-y-4">
        <div className="flex items-center gap-1.5 flex-wrap">
          {STATUS_FILTERS.map((s) => (
            <button
              key={s}
              onClick={() => setStatusFilter(s)}
              className={`px-3 py-1.5 rounded-lg text-xs font-mono border transition-colors cursor-pointer ${
                statusFilter === s
                  ? "bg-[#161515] text-[#F59A08] border-[#161515] dark:bg-[#F59A08] dark:text-black dark:border-[#F59A08]"
                  : "bg-white text-zinc-600 border-zinc-200 hover:text-zinc-900 dark:bg-[#111318] dark:text-[#9CA3AF] dark:border-[#1E222B] dark:hover:text-white"
              }`}
            >
              {s}
            </button>
          ))}
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
            {error}
          </div>
        )}

        <section className="rounded-xl border border-zinc-200 bg-white p-4 dark:border-[#1E222B] dark:bg-[#111318]">
          <h2 className="mb-3 text-sm font-semibold text-zinc-900 dark:text-white">
            This month: completed orders by vendor
          </h2>
          {monthlyVendorTotals.length === 0 ? (
            <p className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
              No completed orders this month.
            </p>
          ) : (
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
              {monthlyVendorTotals.map((vendor) => (
                <div
                  key={vendor.vendorId}
                  className="rounded-lg border border-zinc-100 p-3 dark:border-[#1E222B]"
                >
                  <p className="truncate text-xs font-medium text-zinc-900 dark:text-white">
                    {vendor.vendorName}
                  </p>
                  <p className="mt-1 text-[11px] text-zinc-500 dark:text-[#9CA3AF]">
                    {vendor.completedOrders} completed · food total{" "}
                    {formatETB(vendor.foodTotal)}
                  </p>
                </div>
              ))}
            </div>
          )}
        </section>

        {loading ? (
          <div className="h-64 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse" />
        ) : (
          <DataTable<Order>
            data={filtered}
            keyExtractor={(o) => o.orderId}
            emptyMessage="No orders match this status."
            columns={[
              {
                key: "orderId",
                header: "Order ID",
                render: (o) => (
                  <span className="font-mono text-xs text-zinc-900 dark:text-white">
                    #{o.orderId.slice(-6)}
                  </span>
                ),
              },
              {
                key: "customer",
                header: "Customer",
                render: (o) => (
                  <div>
                    <p className="text-zinc-900 dark:text-white text-xs font-medium">
                      {o.customerName || o.customerId.slice(0, 8)}
                    </p>
                    {o.businessName && (
                      <p className="text-[11px] text-zinc-500 dark:text-[#6B7280]">
                        {o.businessName}
                      </p>
                    )}
                  </div>
                ),
              },
              {
                key: "type",
                header: "Type",
                render: (o) => <StatusBadge label={o.type} />,
              },
              {
                key: "status",
                header: "Order Status",
                render: (o) => <StatusBadge label={o.status} />,
              },
              {
                key: "payment",
                header: "Payment",
                render: (o) => <StatusBadge label={o.paymentStatus} />,
              },
              {
                key: "createdAt",
                header: "Placed",
                render: (o) => (
                  <span className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
                    {formatDateTime(o.createdAt)}
                  </span>
                ),
              },
              {
                key: "total",
                header: "Total",
                align: "right",
                render: (o) => (
                  <span className="font-mono font-medium text-zinc-900 dark:text-white tabular-nums">
                    {formatETB(o.total)}
                  </span>
                ),
              },
            ]}
          />
        )}
      </div>
    </Layout>
  );
}
