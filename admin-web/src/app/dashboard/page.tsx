"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { Layout } from "@/components/Layout";
import { DataTable } from "@/components/DataTable";
import { StatusBadge } from "@/components/StatusBadge";
import { observeAdminAnalytics } from "@/services/adminService";
import { formatDateTime, formatETB } from "@/lib/format";
import type { AdminAnalyticsData, Order } from "@/types/admin";

export default function DashboardPage() {
  const [data, setData] = useState<AdminAnalyticsData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const unsubscribe = observeAdminAnalytics(
      (nextData) => {
        setData(nextData);
        setLoading(false);
        setError(null);
      },
      (message) => {
        setError(message);
        setLoading(false);
      },
    );
    return unsubscribe;
  }, []);

  const pendingVendors = data?.counts.pendingVendors ?? 0;
  const pendingDeliverers = data?.counts.pendingDeliverers ?? 0;

  return (
    <Layout title="Overview">
      {error && (
        <div
          role="alert"
          className="mb-5 px-4 py-3 rounded-lg bg-zf-error/10 border border-zf-error/30 text-xs text-zf-error"
        >
          {error}
        </div>
      )}

      {(pendingVendors > 0 || pendingDeliverers > 0) && (
        <div className="mb-5 px-4 py-3 rounded-lg border border-zf-border bg-zf-card flex flex-wrap items-center justify-between gap-3 text-xs">
          <span className="text-zf-text font-medium">
            {pendingVendors > 0 && `${pendingVendors} pending vendor${pendingVendors > 1 ? "s" : ""}`}
            {pendingVendors > 0 && pendingDeliverers > 0 && " · "}
            {pendingDeliverers > 0 && `${pendingDeliverers} pending deliverer${pendingDeliverers > 1 ? "s" : ""}`}
          </span>
          <div className="flex items-center gap-3">
            {pendingVendors > 0 && (
              <Link href="/vendors" className="text-zf-primary hover:underline font-medium">
                Review vendors →
              </Link>
            )}
            {pendingDeliverers > 0 && (
              <Link href="/deliverers" className="text-zf-primary hover:underline font-medium">
                Review deliverers →
              </Link>
            )}
          </div>
        </div>
      )}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4 mb-6">
        <SummaryCard
          label="Total revenue"
          value={loading ? "—" : formatETB(data?.totalRevenue)}
          hint={loading ? "" : `This month: ${formatETB(data?.monthRevenue)}`}
        />
        <SummaryCard
          label="Active orders"
          value={loading ? "—" : String(data?.activeOrdersCount ?? 0)}
          hint="In progress"
        />
        <SummaryCard
          label="Completed"
          value={loading ? "—" : String(data?.completedOrdersCount ?? 0)}
          hint={loading ? "" : `${data?.counts.monthOrders ?? 0} placed this month`}
        />
        <SummaryCard
          label="Vendors & deliverers"
          value={loading ? "—" : `${data?.counts.totalVendors ?? 0} vendors`}
          hint={loading ? "" : `${data?.approvedDeliverersCount ?? 0} deliverers · ${data?.customersCount ?? 0} customers`}
        />
      </div>

      <div className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="text-sm font-semibold text-zf-text">Recent orders</h2>
          <Link
            href="/orders"
            className="inline-flex items-center gap-1 text-xs font-medium text-zf-secondary-text hover:text-zf-primary transition-colors"
          >
            View all
            <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>

        {loading ? (
          <div className="bg-zf-card border border-zf-border rounded-xl p-10 text-center text-sm text-zf-muted">
            Loading orders…
          </div>
        ) : (
          <DataTable<Order>
            data={data?.recentOrders ?? []}
            keyExtractor={(o) => o.orderId}
            emptyMessage="No orders yet."
            pageSize={8}
            columns={[
              {
                key: "orderId",
                header: "Order",
                render: (o) => (
                  <span className="font-mono text-xs text-zf-text">
                    #{o.orderId.slice(-6)}
                  </span>
                ),
              },
              {
                key: "customer",
                header: "Customer",
                render: (o) => (
                  <span className="font-medium text-zf-text">
                    {o.customerName || "Guest"}
                  </span>
                ),
              },
              {
                key: "type",
                header: "Type",
                render: (o) => <StatusBadge label={o.type} />,
              },
              {
                key: "status",
                header: "Status",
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
                  <span className="text-xs text-zf-muted">
                    {formatDateTime(o.createdAt)}
                  </span>
                ),
              },
              {
                key: "total",
                header: "Total",
                align: "right",
                render: (o) => (
                  <span className="font-mono font-medium tabular-nums text-zf-text">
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

function SummaryCard({
  label,
  value,
  hint,
}: {
  label: string;
  value: string;
  hint: string;
}) {
  return (
    <div className="rounded-xl border border-zf-border bg-zf-card p-5">
      <p className="text-xs font-medium text-zf-muted">{label}</p>
      <p className="mt-2 text-2xl font-semibold tabular-nums text-zf-text">
        {value}
      </p>
      {hint && <p className="mt-1 text-xs text-zf-secondary-text">{hint}</p>}
    </div>
  );
}
