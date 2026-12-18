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
  "SUCCESS",
  "PROCESSING",
  "INITIATED",
  "FAILED",
  "REFUNDED",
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
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-zinc-200 dark:border-[#232732] bg-white dark:bg-[#111318] hover:bg-zinc-50 dark:hover:bg-[#181B22] text-xs font-medium text-zinc-700 dark:text-[#E5E7EB] disabled:opacity-40 cursor-pointer"
        >
          <Download className="h-3.5 w-3.5" />
          <span className="hidden sm:inline">Export CSV</span>
        </button>
      }
    >
      <div className="space-y-4">
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 shadow-xs dark:shadow-none">
            <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
              Total Records
            </p>
            <p className="text-xl font-semibold text-zinc-900 dark:text-white tabular-nums mt-1">
              {payments.length}
            </p>
          </div>
          <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 shadow-xs dark:shadow-none">
            <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
              Successful Volume
            </p>
            <p className="text-xl font-semibold text-emerald-600 dark:text-[#4ADE80] tabular-nums mt-1">
              {formatETB(totalSuccessAmount)}
            </p>
          </div>
          <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 shadow-xs dark:shadow-none">
            <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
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
            <Search className="h-4 w-4 text-zinc-400 dark:text-[#6B7280] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search by payment ID, order ID, or txRef..."
              className="w-full bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] focus:border-[#F59A08] focus:outline-none rounded-lg pl-9 pr-3 py-2 text-sm text-zinc-900 dark:text-white placeholder:text-zinc-400"
            />
          </div>

          <div className="flex items-center gap-1.5 flex-wrap">
            {PAYMENT_FILTERS.map((s) => (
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
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
            {error}
          </div>
        )}

        {loading ? (
          <div className="h-64 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse" />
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
      </div>
    </Layout>
  );
}
