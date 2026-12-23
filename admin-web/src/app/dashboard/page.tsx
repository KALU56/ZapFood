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
        <p role="alert" className="mb-4 text-sm text-zf-error dark:text-zf-error">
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
            className="rounded-xl border border-zf-border bg-zf-card p-5 dark:border-zf-border dark:bg-zf-card"
          >
            <h2 className="text-sm text-zf-secondary-text dark:text-zf-secondary-text">
              {label}
            </h2>
            <p className="mt-2 text-3xl font-semibold tabular-nums text-zf-text dark:text-zf-text">
              {loading ? "…" : count}
            </p>
          </section>
        ))}
      </div>
      <div className="rounded-xl border border-zf-border bg-zf-background-secondary p-4 dark:border-zf-border dark:bg-zf-card/50">
        <p className="text-xs text-zf-muted dark:text-zf-secondary-text">
          Admin sees totals only. Payment checks are done by the vendor.
        </p>
      </div>
    </Layout>
  );
}
