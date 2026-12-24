"use client";

import React, { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import {
  computeVendorCycle,
  getOrders,
  getVendors,
  observeBillingConfig,
  observeVendorFees,
  sendVendorFeeNotice,
  updateVendorFeeStatus,
} from "@/services/adminService";
import type { BillingConfig, Order, Vendor, VendorFeeRecord } from "@/types/admin";

export default function VendorTotalsPage() {
  const [vendors, setVendors] = useState<Vendor[]>([]);
  const [orders, setOrders] = useState<Order[]>([]);
  const [fees, setFees] = useState<VendorFeeRecord[]>([]);
  const [billing, setBilling] = useState<BillingConfig>({
    feeRate: 0.02,
    accountType: "Telebirr",
    accountNumber: "",
    accountName: "",
  });
  const [loading, setLoading] = useState(true);
  const [feesLoaded, setFeesLoaded] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const autoNotifiedRef = useRef<Set<string>>(new Set());

  useEffect(() => {
    Promise.all([getVendors(), getOrders()])
      .then(([vList, oList]) => {
        setVendors(vList);
        setOrders(oList);
        setLoading(false);
      })
      .catch((err) => {
        setError(err instanceof Error ? err.message : "Failed to load vendor totals.");
        setLoading(false);
      });

    const unsubFees = observeVendorFees(
      (list) => {
        setFees(list);
        setFeesLoaded(true);
      },
      setError,
    );
    const unsubBilling = observeBillingConfig(setBilling);
    return () => {
      unsubFees();
      unsubBilling();
    };
  }, []);

  const now = Date.now();
  const feeRate = billing.feeRate || 0.02;
  const feePctLabel = `${Math.round(feeRate * 10000) / 100}%`;

  const rows = vendors.map((vendor) => {
    const cycle = computeVendorCycle(vendor.approvedAt, vendor.createdAt, now);
    const cycleOrders = orders.filter((o) => {
      if (o.status !== "COMPLETED" && o.status !== "DELIVERED") return false;
      if (o.vendorId !== vendor.id && o.vendorId !== vendor.userId) return false;
      return o.createdAt >= cycle.cycleStart && o.createdAt < cycle.cycleEnd;
    });
    const totalFoodSales = cycleOrders.reduce((sum, o) => sum + (o.foodTotal || 0), 0);
    const feeAmount = Math.round(totalFoodSales * feeRate * 100) / 100;
    const feeId = `${vendor.id}_${cycle.cycleIndex}`;
    const feeRecord = fees.find((f) => f.id === feeId) || null;
    return { vendor, cycle, completedCount: cycleOrders.length, totalFoodSales, feeAmount, feeId, feeRecord };
  });

  useEffect(() => {
    if (loading || !feesLoaded) return;
    rows.forEach((row) => {
      if (
        row.vendor.status === "approved" &&
        row.feeAmount > 0 &&
        row.cycle.daysRemaining <= 3 &&
        !row.feeRecord?.notifiedAt &&
        !autoNotifiedRef.current.has(row.feeId)
      ) {
        autoNotifiedRef.current.add(row.feeId);
        void sendVendorFeeNotice({
          vendorId: row.vendor.id,
          vendorUserId: row.vendor.userId || row.vendor.id,
          vendorName: row.vendor.businessName || "Vendor",
          cycleIndex: row.cycle.cycleIndex,
          cycleStart: row.cycle.cycleStart,
          cycleEnd: row.cycle.cycleEnd,
          totalSales: row.totalFoodSales,
          feeRate,
          feeAmount: row.feeAmount,
          billing,
        });
      }
    });
  }, [loading, feesLoaded, rows, feeRate, billing]);

  const grandTotalOrders = rows.reduce((sum, r) => sum + r.completedCount, 0);
  const grandTotalSales = rows.reduce((sum, r) => sum + r.totalFoodSales, 0);
  const grandTotalFee = rows.reduce((sum, r) => sum + r.feeAmount, 0);

  const handleSendNotice = async (row: (typeof rows)[number]) => {
    setBusyId(row.feeId);
    setError(null);
    try {
      await sendVendorFeeNotice({
        vendorId: row.vendor.id,
        vendorUserId: row.vendor.userId || row.vendor.id,
        vendorName: row.vendor.businessName || "Vendor",
        cycleIndex: row.cycle.cycleIndex,
        cycleStart: row.cycle.cycleStart,
        cycleEnd: row.cycle.cycleEnd,
        totalSales: row.totalFoodSales,
        feeRate,
        feeAmount: row.feeAmount,
        billing,
      });
      setNotice(`Fee notice sent to ${row.vendor.businessName || "vendor"}.`);
      setTimeout(() => setNotice(null), 4000);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to send fee notice.");
    } finally {
      setBusyId(null);
    }
  };

  const handleUpdateFee = async (feeId: string, status: "PAID" | "REJECTED") => {
    setBusyId(feeId);
    setError(null);
    try {
      await updateVendorFeeStatus(feeId, status);
      setNotice(`Marked fee as ${status}.`);
      setTimeout(() => setNotice(null), 4000);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to update fee status.");
    } finally {
      setBusyId(null);
    }
  };

  return (
    <Layout title="Vendor Totals">
      {error && (
        <div className="mb-4 px-4 py-3 rounded-lg bg-zf-error/10 border border-zf-error/30 text-xs text-zf-error">
          {error}
        </div>
      )}
      {notice && (
        <div className="mb-4 px-4 py-3 rounded-lg bg-emerald-500/10 border border-emerald-500/30 text-xs text-emerald-600 dark:text-emerald-400">
          {notice}
        </div>
      )}

      <div className="mb-5 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-zf-border bg-zf-card px-4 py-3 text-xs">
        <div className="text-zf-secondary-text">
          <span className="font-medium text-zf-text">
            {feePctLabel} Platform Fee
          </span>
          {" · "}
          {billing.accountNumber
            ? `Admin account: ${billing.accountType} ${billing.accountNumber} (${billing.accountName})`
            : "No admin receiving account configured yet"}
        </div>
        <Link href="/controls" className="text-zf-primary font-medium hover:underline">
          Configure account →
        </Link>
      </div>

      <div className="rounded-xl border border-zf-border bg-zf-card shadow-xs overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-zf-border bg-zf-background-secondary text-[11px] font-mono uppercase tracking-wider text-zf-muted">
              <tr>
                <th className="px-4 py-3">Vendor</th>
                <th className="px-4 py-3">30-Day Cycle</th>
                <th className="px-4 py-3 text-center">Orders</th>
                <th className="px-4 py-3 text-right">Sales (ETB)</th>
                <th className="px-4 py-3 text-right">{feePctLabel} Fee</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zf-border">
              {loading ? (
                <tr>
                  <td colSpan={7} className="px-5 py-8 text-center text-zf-muted">
                    Loading vendor totals…
                  </td>
                </tr>
              ) : rows.length === 0 ? (
                <tr>
                  <td colSpan={7} className="px-5 py-8 text-center text-zf-muted">
                    No vendors found.
                  </td>
                </tr>
              ) : (
                rows.map((row) => {
                  const status = row.feeRecord?.status ?? "UNPAID";
                  const busy = busyId === row.feeId;
                  return (
                    <tr key={row.vendor.id} className="hover:bg-zf-background-secondary/60">
                      <td className="px-4 py-3.5">
                        <p className="font-medium text-zf-text">
                          {row.vendor.businessName || "Unnamed Vendor"}
                        </p>
                        {row.feeRecord?.paymentRef && (
                          <p className="text-[11px] font-mono text-zf-muted mt-0.5">
                            Ref: {row.feeRecord.paymentRef}
                          </p>
                        )}
                      </td>
                      <td className="px-4 py-3.5 text-xs text-zf-secondary-text tabular-nums">
                        {row.cycle.daysRemaining}d left
                      </td>
                      <td className="px-4 py-3.5 text-center font-mono text-zf-text">
                        {row.completedCount}
                      </td>
                      <td className="px-4 py-3.5 text-right font-mono text-zf-text tabular-nums">
                        ETB {row.totalFoodSales.toFixed(2)}
                      </td>
                      <td className="px-4 py-3.5 text-right font-mono font-semibold text-zf-primary tabular-nums">
                        ETB {row.feeAmount.toFixed(2)}
                      </td>
                      <td className="px-4 py-3.5">
                        <StatusBadge label={status} />
                      </td>
                      <td className="px-4 py-3.5 text-right">
                        <div className="inline-flex items-center gap-1.5">
                          {status === "PENDING_CHECK" ? (
                            <>
                              <button
                                type="button"
                                disabled={busy}
                                onClick={() => handleUpdateFee(row.feeId, "PAID")}
                                className="px-2.5 py-1 rounded-md bg-emerald-600 text-white text-xs font-medium disabled:opacity-50 cursor-pointer"
                              >
                                Mark Paid
                              </button>
                              <button
                                type="button"
                                disabled={busy}
                                onClick={() => handleUpdateFee(row.feeId, "REJECTED")}
                                className="px-2.5 py-1 rounded-md border border-zf-error/40 text-zf-error text-xs font-medium disabled:opacity-50 cursor-pointer"
                              >
                                Reject
                              </button>
                            </>
                          ) : status !== "PAID" ? (
                            <button
                              type="button"
                              disabled={busy}
                              onClick={() => handleSendNotice(row)}
                              className="px-2.5 py-1 rounded-md border border-zf-border bg-zf-card hover:bg-zf-elevated text-zf-text text-xs font-medium disabled:opacity-50 cursor-pointer"
                            >
                              {row.feeRecord?.notifiedAt ? "Resend Notice" : "Send Notice"}
                            </button>
                          ) : (
                            <span className="text-xs text-zf-muted">Settled</span>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
            {!loading && rows.length > 0 && (
              <tfoot className="border-t border-zf-border bg-zf-background-secondary font-semibold text-zf-text">
                <tr>
                  <td colSpan={2} className="px-4 py-3.5">Grand Total</td>
                  <td className="px-4 py-3.5 text-center font-mono">{grandTotalOrders}</td>
                  <td className="px-4 py-3.5 text-right font-mono tabular-nums">ETB {grandTotalSales.toFixed(2)}</td>
                  <td className="px-4 py-3.5 text-right font-mono text-zf-primary tabular-nums">ETB {grandTotalFee.toFixed(2)}</td>
                  <td colSpan={2} />
                </tr>
              </tfoot>
            )}
          </table>
        </div>
      </div>
    </Layout>
  );
}
