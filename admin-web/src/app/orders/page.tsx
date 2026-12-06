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
  "PENDING",
  "PREPARING",
  "READY",
  "ON_THE_WAY",
  "DELIVERED",
  "CANCELLED",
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
    return orders.filter((o) => o.orderStatus === statusFilter);
  }, [orders, statusFilter]);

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
                  ? "bg-[#F25C05] text-white border-[#F25C05]"
                  : "bg-[#111318] text-[#9CA3AF] border-[#1E222B] hover:text-white"
              }`}
            >
              {s}
            </button>
          ))}
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-[#EF4444]/10 border border-[#EF4444]/25 text-xs text-[#FCA5A5]">
            {error}
          </div>
        )}

        {loading ? (
          <div className="h-64 bg-[#111318] border border-[#1E222B] rounded-xl animate-pulse" />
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
                  <span className="font-mono text-xs text-white">
                    #{o.orderId.slice(-6)}
                  </span>
                ),
              },
              {
                key: "customer",
                header: "Customer",
                render: (o) => (
                  <div>
                    <p className="text-white text-xs font-medium">
                      {o.customerName || o.customerId.slice(0, 8)}
                    </p>
                    {o.businessName && (
                      <p className="text-[11px] text-[#6B7280]">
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
                  <span className="text-xs text-[#9CA3AF]">
                    {formatDateTime(o.createdAt)}
                  </span>
                ),
              },
              {
                key: "totalAmount",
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
        )}
      </div>
    </Layout>
  );
}
