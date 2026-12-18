"use client";

import React, { useEffect, useState } from "react";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import {
  observeDeliverers,
  updateDelivererStatus,
} from "@/services/adminService";
import type { User } from "@/types/admin";

export default function DeliverersPage() {
  const [pending, setPending] = useState<User[]>([]);
  const [approved, setApproved] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);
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
      (message) => {
        setError(message);
        setLoading(false);
      },
    );
    return unsubscribe;
  }, []);

  const updateStatus = async (
    deliverer: User,
    status: "approved" | "rejected",
  ) => {
    setProcessingId(deliverer.userId);
    setError(null);
    try {
      await updateDelivererStatus(deliverer.userId, status);
    } catch (reason) {
      setError(
        reason instanceof Error
          ? reason.message
          : "Failed to update deliverer status.",
      );
    } finally {
      setProcessingId(null);
    }
  };

  const renderDeliverer = (
    deliverer: User,
    status: "pending" | "approved",
  ) => (
    <article
      key={deliverer.userId}
      className="rounded-lg border border-zinc-200 p-4 dark:border-[#232732]"
    >
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h3 className="text-sm font-semibold text-zinc-900 dark:text-white">
            {deliverer.displayName || "Student"}
          </h3>
          <p className="mt-1 text-xs text-zinc-500 dark:text-[#9CA3AF]">
            Student ID: {deliverer.studentId || "—"} · National ID:{" "}
            {deliverer.nationalId || "—"} · Gender:{" "}
            <span className="font-semibold text-zinc-700 dark:text-zinc-200">
              {deliverer.deliveryGender || "Not specified"}
            </span>
          </p>
          <p className="mt-0.5 text-[11px] italic text-amber-600 dark:text-amber-400">
            Compare with the ID before approving
          </p>
          <p className="mt-1 text-xs text-zinc-500 dark:text-[#9CA3AF]">
            {deliverer.department || "—"} ·{" "}
            {deliverer.phoneNumber || "No phone number"}
          </p>
        </div>
        <StatusBadge label={status} />
      </div>
      <div className="mt-3 flex gap-2">
        {status === "pending" ? (
          <>
            <button
              type="button"
              disabled={processingId === deliverer.userId}
              onClick={() => updateStatus(deliverer, "approved")}
              className="rounded-md bg-emerald-600 px-3 py-1.5 text-xs font-medium text-white disabled:opacity-50"
            >
              Approve
            </button>
            <button
              type="button"
              disabled={processingId === deliverer.userId}
              onClick={() => updateStatus(deliverer, "rejected")}
              className="rounded-md border border-red-300 px-3 py-1.5 text-xs font-medium text-red-700 disabled:opacity-50 dark:border-red-800 dark:text-red-400"
            >
              Reject
            </button>
          </>
        ) : (
          <button
            type="button"
            disabled={processingId === deliverer.userId}
            onClick={() => updateStatus(deliverer, "rejected")}
            className="rounded-md border border-red-300 px-3 py-1.5 text-xs font-medium text-red-700 disabled:opacity-50 dark:border-red-800 dark:text-red-400"
          >
            Remove
          </button>
        )}
      </div>
    </article>
  );

  return (
    <Layout
      title="Deliverers"
      subtitle="Review student applications and manage approved deliverers"
    >
      {error && (
        <p role="alert" className="mb-4 text-sm text-red-600 dark:text-red-400">
          {error}
        </p>
      )}
      {loading ? (
        <p className="text-sm text-zinc-500 dark:text-[#9CA3AF]">Loading…</p>
      ) : (
        <div className="grid gap-6 lg:grid-cols-2">
          <section className="space-y-3">
            <h2 className="text-base font-semibold text-zinc-900 dark:text-white">
              Pending applications ({pending.length})
            </h2>
            {pending.length === 0 ? (
              <p className="text-sm text-zinc-500 dark:text-[#9CA3AF]">
                No pending applications.
              </p>
            ) : (
              pending.map((deliverer) =>
                renderDeliverer(deliverer, "pending"),
              )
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
              approved.map((deliverer) =>
                renderDeliverer(deliverer, "approved"),
              )
            )}
          </section>
        </div>
      )}
    </Layout>
  );
}
