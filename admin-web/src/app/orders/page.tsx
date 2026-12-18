"use client";

import React, { useEffect, useMemo, useState } from "react";
import { Download, Search } from "lucide-react";
import { Layout } from "@/components/Layout";
import { DataTable } from "@/components/DataTable";
import { StatusBadge } from "@/components/StatusBadge";
import { OrderDetailDrawer } from "@/components/OrderDetailDrawer";
import { observeDashboardData } from "@/services/adminService";
import { downloadCsv, formatDateTime, formatETB } from "@/lib/format";
import type { Order, OrderStatus, OrderType } from "@/types/admin";

const STATUS_FILTERS: (OrderStatus | "ALL")[] = [
  "ALL",
  "PENDING",
  "PREPARING",
  "READY",
  "ON_THE_WAY",
  "DELIVERED",
  "CANCELLED",
];

const TYPE_FILTERS: (OrderType | "ALL")[] = [
  "ALL",
  "DELIVERY",
  "TAKEAWAY",
  "DINE_IN",
];

export default function OrdersPage() {
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<OrderStatus | "ALL">("ALL");
  const [typeFilter, setTypeFilter] = useState<OrderType | "ALL">("ALL");
  const [searchQuery, setSearchQuery] = useState("");
  const [selectedOrder, setSelectedOrder] = useState<Order | null>(null);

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

  const statusCounts = useMemo(() => {
    const map: Record<string, number> = { ALL: orders.length };
    for (const o of orders) {
      map[o.orderStatus] = (map[o.orderStatus] || 0) + 1;
    }
    return map;
  }, [orders]);

  const filtered = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return orders.filter((o) => {
      if (statusFilter !== "ALL" && o.orderStatus !== statusFilter) return false;
      if (typeFilter !== "ALL" && o.orderType !== typeFilter) return false;
      if (!q) return true;
      return (
        o.orderId.toLowerCase().includes(q) ||
        (o.customerName || "").toLowerCase().includes(q) ||
        (o.businessName || "").toLowerCase().includes(q)
      );
    });
  }, [orders, statusFilter, typeFilter, searchQuery]);

  const handleExport = () => {
    downloadCsv(
      `zapfood-orders-${new Date().toISOString().slice(0, 10)}.csv`,
      ["Order ID", "Customer", "Vendor", "Type", "Status", "Payment", "Total ETB", "Placed"],
      filtered.map((o) => [
        o.orderId,
        o.customerName || o.customerId,
        o.businessName || o.vendorId,
        o.orderType,
        o.orderStatus,
        o.paymentStatus,
        o.totalAmount,
        formatDateTime(o.createdAt),
      ])
    );
  };

  return (
    <Layout
      title="Order Monitoring"
      subtitle="Real-time global order feed across all vendors"
      actions={
        <button
          type="button"
          onClick={handleExport}
          disabled={filtered.length === 0}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-zinc-200 dark:border-[#232732] bg-white dark:bg-[#111318] hover:bg-zinc-50 dark:hover:bg-[#181B22] text-xs font-medium text-zinc-700 dark:text-[#E5E7EB] disabled:opacity-40 cursor-pointer"
        >
          <Download className="h-3.5 w-3.5" />
          <span className="hidden sm:inline">Export CSV</span>
        </button>
      }
    >
      <div className="space-y-4">
        <div className="flex flex-col md:flex-row gap-3 justify-between">
          <div className="relative flex-1 max-w-md">
            <Search className="h-4 w-4 text-zinc-400 dark:text-[#6B7280] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search by Order ID, customer, or vendor..."
              className="w-full bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] focus:border-[#F59A08] focus:outline-none rounded-lg pl-9 pr-3 py-2 text-sm text-zinc-900 dark:text-white placeholder:text-zinc-400"
            />
          </div>

          <div className="flex items-center gap-1.5 flex-wrap">
            {TYPE_FILTERS.map((t) => (
              <button
                key={t}
                onClick={() => setTypeFilter(t)}
                className={`px-2.5 py-1.5 rounded-lg text-xs font-mono border transition-colors cursor-pointer ${
                  typeFilter === t
                    ? "bg-amber-50 text-zinc-900 border-[#F59A08] dark:bg-[#181B22] dark:text-white dark:border-[#F59A08]"
                    : "bg-white text-zinc-600 border-zinc-200 hover:text-zinc-900 dark:bg-[#111318] dark:text-[#9CA3AF] dark:border-[#1E222B] dark:hover:text-white"
                }`}
              >
                {t}
              </button>
            ))}
          </div>
        </div>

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
              {s} ({statusCounts[s] || 0})
            </button>
          ))}
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
            {error}
          </div>
        )}

        {loading ? (
          <div className="h-64 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse" />
        ) : (
          <DataTable<Order>
            data={filtered}
            keyExtractor={(o) => o.orderId}
            emptyMessage="No orders match your filters."
            onRowClick={(o) => setSelectedOrder(o)}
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
                render: (o) => <StatusBadge label={o.orderType} />,
              },
              {
                key: "status",
                header: "Order Status",
                render: (o) => <StatusBadge label={o.orderStatus} />,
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
                key: "totalAmount",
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
        )}
      </div>

      <OrderDetailDrawer
        order={selectedOrder}
        onClose={() => setSelectedOrder(null)}
      />
    </Layout>
  );
}
