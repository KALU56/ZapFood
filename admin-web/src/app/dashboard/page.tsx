"use client";

import React, { useEffect, useState } from "react";
import { Layout } from "@/components/Layout";
import { observeAdminDashboardCounts } from "@/services/adminService";
import type { AdminDashboardCounts } from "@/types/admin";

export default function DashboardPage() {
  const [counts, setCounts] = useState<AdminDashboardCounts | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const unsubscribe = observeAdminDashboardCounts(
      (nextCounts) => {
        setCounts(nextCounts);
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

  return (
    <Layout title="Dashboard" subtitle="Current campus food app activity">
      {error && (
        <p role="alert" className="mb-4 text-sm text-red-600 dark:text-red-400">
          {error}
        </p>
      )}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4 mb-6">
        {[
          ["Pending vendors", counts?.pendingVendors],
          ["Pending deliverers", counts?.pendingDeliverers],
          ["Total vendors", counts?.totalVendors],
          ["Orders this month", counts?.monthOrders],
        ].map(([label, count]) => (
          <section
            key={label}
            className="rounded-xl border border-zinc-200 bg-white p-5 dark:border-[#1E222B] dark:bg-[#111318]"
          >
            <h2 className="text-sm text-zinc-600 dark:text-[#9CA3AF]">
              {label}
            </h2>
            <p className="mt-2 text-3xl font-semibold tabular-nums text-zinc-900 dark:text-white">
              {loading ? "…" : count}
            </p>
          </section>
        ))}
      </div>
      <div className="rounded-xl border border-zinc-200 bg-zinc-50 p-4 dark:border-[#1E222B] dark:bg-[#111318]/50">
        <p className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
          Admin sees totals only. Payment checks are done by the vendor.
        </p>
      </div>
    </Layout>
  );
}
