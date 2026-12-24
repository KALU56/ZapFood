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
        className="rounded-lg border border-zf-border bg-zf-card p-4"
      >
        <div className="grid gap-4 md:grid-cols-[minmax(11rem,1.3fr)_repeat(5,minmax(3.5rem,0.7fr))_auto] md:items-center">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h3 className="text-sm font-semibold text-zf-text dark:text-zf-text">
                {deliverer.displayName || "Student"}
              </h3>
              <StatusBadge label={status} />
              {!ordersLoading && (stats?.lateCount ?? 0) >= 3 && (
                <span className="rounded-full bg-zf-error/10 px-2 py-0.5 text-xs font-semibold text-zf-error dark:bg-zf-error/10 dark:text-zf-error">
                  Review
                </span>
              )}
            </div>
            <p className="mt-1 text-xs text-zf-muted dark:text-zf-secondary-text">
              Student ID: {deliverer.studentId || "—"}
            </p>
            <p className="text-xs text-zf-muted dark:text-zf-secondary-text">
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
          <div className="flex flex-wrap items-center gap-2 md:justify-end">
            {status === "pending" ? (
              <>
                <button
                  type="button"
                  disabled={processingId === deliverer.userId}
                  onClick={() => updateStatus(deliverer, "approved")}
                  className="min-h-11 rounded-md bg-zf-success px-3 text-xs font-medium text-white disabled:opacity-50"
                >
                  Approve
                </button>
                <button
                  type="button"
                  disabled={processingId === deliverer.userId}
                  onClick={() => updateStatus(deliverer, "rejected")}
                  className="min-h-11 rounded-md border border-zf-error/30 px-3 text-xs font-medium text-zf-error disabled:opacity-50 dark:border-zf-error/30 dark:text-zf-error"
                >
                  Reject
                </button>
              </>
            ) : (
              <button
                type="button"
                disabled={processingId === deliverer.userId}
                onClick={() => updateStatus(deliverer, "suspended")}
                className="min-h-11 rounded-md border border-zf-error/30 px-3 text-xs font-medium text-zf-error disabled:opacity-50 dark:border-zf-error/30 dark:text-zf-error"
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
        <p role="alert" className="mb-4 text-sm text-zf-error dark:text-zf-error">
          {error}
        </p>
      )}
      <div className="mb-4 flex flex-wrap items-center gap-3">
        <label
          htmlFor="deliverer-month"
          className="text-sm font-medium text-zf-secondary-text dark:text-zf-secondary-text"
        >
          Performance month
        </label>
        <input
          id="deliverer-month"
          type="month"
          value={selectedMonth}
          onChange={(event) => setSelectedMonth(event.target.value)}
          className="min-h-11 rounded-lg border border-zf-border bg-zf-card px-3 text-sm text-zf-text dark:border-zf-border dark:bg-zf-card dark:text-zf-text"
        />
        <p className="text-sm text-zf-secondary-text dark:text-zf-muted">
          3 or more late deliveries in a month: talk to the student, then suspend if needed.
        </p>
      </div>
      {!ordersLoading && orders.length === 0 && (
        <p className="mb-4 text-sm text-zf-muted dark:text-zf-secondary-text">
          No delivered orders for the selected month yet.
        </p>
      )}

      {loading ? (
        <p className="text-sm text-zf-muted dark:text-zf-secondary-text">
          Loading deliverer applications…
        </p>
      ) : (
        <div className="space-y-6">
          <section className="space-y-3">
            <h2 className="text-base font-semibold text-zf-text dark:text-zf-text">
              Pending applications ({pending.length})
            </h2>
            {pending.length === 0 ? (
              <p className="text-sm text-zf-muted dark:text-zf-secondary-text">
                No pending applications.
              </p>
            ) : (
              pending.map((deliverer) => renderDeliverer(deliverer, "pending"))
            )}
          </section>
          <section className="space-y-3">
            <h2 className="text-base font-semibold text-zf-text dark:text-zf-text">
              Approved deliverers ({approved.length})
            </h2>
            {approved.length === 0 ? (
              <p className="text-sm text-zf-muted dark:text-zf-secondary-text">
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
      <p className="text-[11px] text-zf-muted dark:text-zf-secondary-text">{label}</p>
      <p className="mt-1 text-sm font-semibold text-zf-text dark:text-zf-text">
        {value}
      </p>
    </div>
  );
}
