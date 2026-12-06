"use client";

import React, { useEffect, useState } from "react";
import { Layout } from "@/components/Layout";
import { DataTable } from "@/components/DataTable";
import { StatusBadge } from "@/components/StatusBadge";
import { getAllPayments } from "@/services/adminService";
import { formatDateTime, formatETB } from "@/lib/format";
import type { Payment } from "@/types/admin";

export default function PaymentsPage() {
  const [payments, setPayments] = useState<Payment[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    getAllPayments()
      .then((list) => {
        setPayments(list);
        setLoading(false);
      })
      .catch((err) => {
        setError(
          err instanceof Error ? err.message : "Failed to load payments."
        );
        setLoading(false);
      });
  }, []);

  return (
    <Layout
      title="Payments"
      subtitle="Transaction records from the payments collection"
    >
      {error && (
        <div className="mb-4 px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
          {error}
        </div>
      )}

      {loading ? (
        <div className="h-64 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse" />
      ) : (
        <DataTable<Payment>
          data={payments}
          keyExtractor={(p) => p.paymentId}
          emptyMessage="No payment records found."
          columns={[
            {
              key: "paymentId",
              header: "Payment",
              render: (p) => (
                <span className="font-mono text-xs text-zinc-900 dark:text-white">
                  {p.paymentId.slice(-8)}
                </span>
              ),
            },
            {
              key: "orderId",
              header: "Order",
              render: (p) => (
                <span className="font-mono text-xs text-zinc-500 dark:text-[#9CA3AF]">
                  #{p.orderId.slice(-6)}
                </span>
              ),
            },
            {
              key: "method",
              header: "Method",
              render: (p) => <StatusBadge label={p.method} />,
            },
            {
              key: "status",
              header: "Status",
              render: (p) => <StatusBadge label={p.status} />,
            },
            {
              key: "txRef",
              header: "Reference",
              render: (p) => (
                <span className="font-mono text-xs text-zinc-500 dark:text-[#9CA3AF]">
                  {p.transactionRef || p.chapaRef || "—"}
                </span>
              ),
            },
            {
              key: "created",
              header: "Created",
              render: (p) => (
                <span className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
                  {formatDateTime(p.createdAt)}
                </span>
              ),
            },
            {
              key: "amount",
              header: "Amount",
              align: "right",
              render: (p) => (
                <span className="font-mono font-medium text-zinc-900 dark:text-white tabular-nums">
                  {formatETB(p.amount)}
                </span>
              ),
            },
          ]}
        />
      )}
    </Layout>
  );
}
