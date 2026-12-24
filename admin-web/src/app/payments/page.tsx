"use client";

import React, { useEffect, useMemo, useState } from "react";
import { Download, Search } from "lucide-react";
import { Layout } from "@/components/Layout";
import { DataTable } from "@/components/DataTable";
import { StatusBadge } from "@/components/StatusBadge";
import { getAllPayments } from "@/services/adminService";
import { downloadCsv, formatDateTime, formatETB } from "@/lib/format";
import type { Payment, PaymentStatus } from "@/types/admin";

const PAYMENT_FILTERS: (PaymentStatus | "ALL")[] = [
  "ALL",
  "PAID",
  "PENDING_CHECK",
  "AWAITING_PAYMENT",
  "INITIATED",
  "FAILED",
  "NOT_REQUIRED",
];

export default function PaymentsPage() {
  const [payments, setPayments] = useState<Payment[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<PaymentStatus | "ALL">("ALL");
  const [searchQuery, setSearchQuery] = useState("");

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

  const filtered = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return payments.filter((p) => {
      if (statusFilter !== "ALL" && p.status !== statusFilter) return false;
      if (!q) return true;
      return (
        p.paymentId.toLowerCase().includes(q) ||
        p.orderId.toLowerCase().includes(q) ||
        (p.transactionRef || "").toLowerCase().includes(q) ||
        (p.chapaRef || "").toLowerCase().includes(q)
      );
    });
  }, [payments, statusFilter, searchQuery]);

  const totalSuccessAmount = useMemo(
    () =>
      payments
        .filter((p) => p.status === "SUCCESS")
        .reduce((sum, p) => sum + (p.amount || 0), 0),
    [payments]
  );

  const handleExport = () => {
    downloadCsv(
      `zapfood-payments-${new Date().toISOString().slice(0, 10)}.csv`,
      ["Payment ID", "Order ID", "Method", "Status", "Reference", "Amount ETB", "Created"],
      filtered.map((p) => [
        p.paymentId,
        p.orderId,
        p.method,
        p.status,
        p.transactionRef || p.chapaRef || "",
        p.amount,
        formatDateTime(p.createdAt),
      ])
    );
  };

  return (
    <Layout
      title="Payments"
      subtitle="Transaction records from the payments collection"
      actions={
        <button
          type="button"
          onClick={handleExport}
          disabled={filtered.length === 0}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-zf-border bg-zf-card hover:bg-zf-elevated text-xs font-medium text-zf-secondary-text disabled:opacity-40 cursor-pointer"
        >
          <Download className="h-3.5 w-3.5" />
          <span className="hidden sm:inline">Export CSV</span>
        </button>
      }
    >
      <div className="space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div className="bg-zf-card border border-zf-border rounded-xl p-4 shadow-xs dark:shadow-none">
            <p className="text-xs text-zf-muted">
              Total Records
            </p>
            <p className="text-xl font-semibold text-zf-text tabular-nums mt-1">
              {payments.length}
            </p>
          </div>
          <div className="bg-zf-card border border-zf-border rounded-xl p-4 shadow-xs dark:shadow-none">
            <p className="text-xs text-zf-muted">
              Successful Volume
            </p>
            <p className="text-xl font-semibold text-emerald-600 dark:text-[#4ADE80] tabular-nums mt-1">
              {formatETB(totalSuccessAmount)}
            </p>
          </div>
          <div className="bg-zf-card border border-zf-border rounded-xl p-4 shadow-xs dark:shadow-none">
            <p className="text-xs text-zf-muted">
              Failed / Refunded
            </p>
            <p className="text-xl font-semibold text-red-600 dark:text-[#F87171] tabular-nums mt-1">
              {
                payments.filter(
                  (p) => p.status === "FAILED" || p.status === "REFUNDED"
                ).length
              }
            </p>
          </div>
        </div>

        <div className="flex flex-col md:flex-row gap-3 justify-between">
          <div className="relative flex-1 max-w-md">
            <Search className="h-4 w-4 text-zf-muted absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search by payment ID, order ID, or txRef..."
              className="w-full bg-zf-card border border-zf-border focus:border-zf-primary focus:outline-none rounded-lg pl-9 pr-3 py-2 text-sm text-zf-text placeholder:text-zf-muted"
            />
          </div>

          <div className="flex items-center gap-1.5 flex-wrap">
            {PAYMENT_FILTERS.map((s) => (
              <button
                key={s}
                onClick={() => setStatusFilter(s)}
                className={`px-3 py-1.5 rounded-lg text-xs font-mono border transition-colors cursor-pointer ${
                  statusFilter === s
                    ? "bg-zf-primary text-white border-zf-primary"
                    : "bg-zf-card text-zf-secondary-text border-zf-border hover:text-zf-text"
                }`}
              >
                {s}
              </button>
            ))}
          </div>
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
            {error}
          </div>
        )}

        {loading ? (
          <div className="h-64 bg-zf-card border border-zf-border rounded-xl animate-pulse" />
        ) : (
          <DataTable<Payment>
            data={filtered}
            keyExtractor={(p) => p.paymentId}
            emptyMessage="No payment records match your filters."
            columns={[
              {
                key: "paymentId",
                header: "Payment",
                render: (p) => (
                  <span className="font-mono text-xs text-zf-text">
                    {p.paymentId.slice(-8)}
                  </span>
                ),
              },
              {
                key: "orderId",
                header: "Order",
                render: (p) => (
                  <span className="font-mono text-xs text-zf-secondary-text">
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
                  <span className="font-mono text-xs text-zf-secondary-text">
                    {p.transactionRef || p.chapaRef || "—"}
                  </span>
                ),
              },
              {
                key: "created",
                header: "Created",
                render: (p) => (
                  <span className="text-xs text-zf-secondary-text">
                    {formatDateTime(p.createdAt)}
                  </span>
                ),
              },
              {
                key: "amount",
                header: "Amount",
                align: "right",
                render: (p) => (
                  <span className="font-mono font-medium text-zf-text tabular-nums">
                    {formatETB(p.amount)}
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
