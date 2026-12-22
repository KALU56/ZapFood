"use client";

import React, { useEffect, useMemo, useState } from "react";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import {
  observeDeliverers,
  observeMonthlyDeliveredOrders,
  updateDelivererStatus,
} from "@/services/adminService";
import { calculateDelivererMonthlyStats } from "@/lib/delivererStats";
import type {
  DelivererPerformanceOrder,
  User,
} from "@/types/admin";

function currentMonth(): string {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}`;
}

export default function DeliverersPage() {
  const [pending, setPending] = useState<User[]>([]);
  const [approved, setApproved] = useState<User[]>([]);
  const [orders, setOrders] = useState<DelivererPerformanceOrder[]>([]);
  const [selectedMonth, setSelectedMonth] = useState(currentMonth);
  const [loading, setLoading] = useState(true);
  const [ordersLoading, setOrdersLoading] = useState(true);
  const [processingId, setProcessingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const unsubscribe = observeDeliverers(
      (lists) => {
        setPending(lists.pending);
        setApproved(lists.approved);
        setLoading(false);
        setError(null);
      },
      () => {
        setError("Could not load deliverer applications. Try refreshing the page.");
        setLoading(false);
      },
    );
    return unsubscribe;
  }, []);

  useEffect(() => {
    setOrdersLoading(true);
    const unsubscribe = observeMonthlyDeliveredOrders(
      selectedMonth,
      (monthlyOrders) => {
        setOrders(monthlyOrders);
        setOrdersLoading(false);
        setError(null);
      },
      (message) => {
        setError(message);
        setOrders([]);
        setOrdersLoading(false);
      },
    );
    return unsubscribe;
  }, [selectedMonth]);

  const statsByDeliverer = useMemo(() => {
    const stats = new Map(
      [...pending, ...approved].map((deliverer) => [
        deliverer.userId,
        calculateDelivererMonthlyStats(deliverer.userId, orders),
      ]),
    );
    return stats;
  }, [approved, orders, pending]);

  const updateStatus = async (
    deliverer: User,
    status: "approved" | "rejected" | "suspended",
  ) => {
    setProcessingId(deliverer.userId);
    setError(null);
    try {
      await updateDelivererStatus(deliverer.userId, status);
    } catch {
      setError("Could not update this deliverer. Refresh and try again.");
    } finally {
      setProcessingId(null);
    }
  };

  const renderDeliverer = (
    deliverer: User,
    status: "pending" | "approved",
  ) => {
    const stats = statsByDeliverer.get(deliverer.userId);
    return (
      <article
        key={deliverer.userId}
        className="rounded-lg border border-zinc-200 p-4 dark:border-[#232732]"
      >
        <div className="grid gap-4 xl:grid-cols-[minmax(15rem,1.5fr)_repeat(5,minmax(5rem,0.7fr))_auto]">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h3 className="text-sm font-semibold text-zinc-900 dark:text-white">
                {deliverer.displayName || "Student"}
              </h3>
              <StatusBadge label={status} />
              {!ordersLoading && (stats?.lateCount ?? 0) >= 3 && (
                <span className="rounded-full bg-red-100 px-2 py-0.5 text-xs font-semibold text-red-700 dark:bg-red-950 dark:text-red-300">
                  Review
                </span>
              )}
            </div>
            <p className="mt-1 text-xs text-zinc-500 dark:text-[#9CA3AF]">
              Student ID: {deliverer.studentId || "—"}
            </p>
            <p className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
              {deliverer.department || "—"} · {deliverer.deliveryGender || "Gender not specified"}
            </p>
          </div>
          <Metric label="Deliveries" value={ordersLoading ? "…" : String(stats?.deliveries ?? 0)} />
          <Metric
            label="Average stars"
            value={
              ordersLoading
                ? "…"
                : stats?.averageStars === null || stats?.averageStars === undefined
                  ? "—"
                  : stats.averageStars.toFixed(1)
            }
          />
          <Metric label="Late" value={ordersLoading ? "…" : String(stats?.lateCount ?? 0)} />
          <Metric
            label="No time recorded"
            value={ordersLoading ? "…" : String(stats?.noTimeRecorded ?? 0)}
          />
          <Metric
            label="Problem reports"
            value={ordersLoading ? "…" : String(stats?.problemReports ?? 0)}
          />
          <div className="flex flex-wrap items-center gap-2 xl:justify-end">
            {status === "pending" ? (
              <>
                <button
                  type="button"
                  disabled={processingId === deliverer.userId}
                  onClick={() => updateStatus(deliverer, "approved")}
                  className="min-h-11 rounded-md bg-emerald-600 px-3 text-xs font-medium text-white disabled:opacity-50"
                >
                  Approve
                </button>
                <button
                  type="button"
                  disabled={processingId === deliverer.userId}
                  onClick={() => updateStatus(deliverer, "rejected")}
                  className="min-h-11 rounded-md border border-red-300 px-3 text-xs font-medium text-red-700 disabled:opacity-50 dark:border-red-800 dark:text-red-400"
                >
                  Reject
                </button>
              </>
            ) : (
              <button
                type="button"
                disabled={processingId === deliverer.userId}
                onClick={() => updateStatus(deliverer, "suspended")}
                className="min-h-11 rounded-md border border-red-300 px-3 text-xs font-medium text-red-700 disabled:opacity-50 dark:border-red-800 dark:text-red-400"
              >
                Suspend
              </button>
            )}
          </div>
        </div>
      </article>
    );
  };

  return (
    <Layout
      title="Deliverers"
      subtitle="Review student applications and monthly delivery performance"
    >
      {error && (
        <p role="alert" className="mb-4 text-sm text-red-600 dark:text-red-400">
          {error}
        </p>
      )}
      <div className="mb-4 flex flex-wrap items-center gap-3">
        <label
          htmlFor="deliverer-month"
          className="text-sm font-medium text-zinc-700 dark:text-zinc-300"
        >
          Performance month
        </label>
        <input
          id="deliverer-month"
          type="month"
          value={selectedMonth}
          onChange={(event) => setSelectedMonth(event.target.value)}
          className="min-h-11 rounded-lg border border-zinc-300 bg-white px-3 text-sm text-zinc-900 dark:border-zinc-700 dark:bg-[#111318] dark:text-white"
        />
        <p className="text-sm text-zinc-600 dark:text-zinc-400">
          3 or more late deliveries in a month: talk to the student, then suspend if needed.
        </p>
      </div>
      {!ordersLoading && orders.length === 0 && (
        <p className="mb-4 text-sm text-zinc-500 dark:text-[#9CA3AF]">
          No delivered orders for the selected month yet.
        </p>
      )}

      {loading ? (
        <p className="text-sm text-zinc-500 dark:text-[#9CA3AF]">
          Loading deliverer applications…
        </p>
      ) : (
        <div className="space-y-6">
          <section className="space-y-3">
            <h2 className="text-base font-semibold text-zinc-900 dark:text-white">
              Pending applications ({pending.length})
            </h2>
            {pending.length === 0 ? (
              <p className="text-sm text-zinc-500 dark:text-[#9CA3AF]">
                No pending applications.
              </p>
            ) : (
              pending.map((deliverer) => renderDeliverer(deliverer, "pending"))
            )}
          </section>
          <section className="space-y-3">
            <h2 className="text-base font-semibold text-zinc-900 dark:text-white">
              Approved deliverers ({approved.length})
            </h2>
            {approved.length === 0 ? (
              <p className="text-sm text-zinc-500 dark:text-[#9CA3AF]">
                No approved deliverers.
              </p>
            ) : (
              approved.map((deliverer) => renderDeliverer(deliverer, "approved"))
            )}
          </section>
        </div>
      )}
    </Layout>
  );
}

function Metric({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <p className="text-[11px] text-zinc-500 dark:text-[#9CA3AF]">{label}</p>
      <p className="mt-1 text-sm font-semibold text-zinc-900 dark:text-white">
        {value}
      </p>
    </div>
  );
}
