"use client";

import React, { useEffect, useState } from "react";
import { Layout } from "@/components/Layout";
import { getVendors, getOrders } from "@/services/adminService";
import type { Vendor, Order } from "@/types/admin";

export default function VendorTotalsPage() {
  const [vendors, setVendors] = useState<Vendor[]>([]);
  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [selectedMonth, setSelectedMonth] = useState(() => {
    const now = new Date();
    const year = now.getFullYear();
    const month = String(now.getMonth() + 1).padStart(2, "0");
    return `${year}-${month}`;
  });

  useEffect(() => {
    async function loadData() {
      try {
        const [vList, oList] = await Promise.all([getVendors(), getOrders()]);
        setVendors(vList);
        setOrders(oList);
        setLoading(false);
      } catch (err) {
        setError(err instanceof Error ? err.message : "Failed to load vendor totals.");
        setLoading(false);
      }
    }
    loadData();
  }, []);

  const [yearStr, monthStr] = selectedMonth.split("-");
  const targetYear = parseInt(yearStr, 10);
  const targetMonth = parseInt(monthStr, 10) - 1;

  const filteredOrders = orders.filter((order) => {
    if (order.status !== "COMPLETED" && order.status !== "DELIVERED") return false;
    const d = new Date(order.createdAt);
    return d.getFullYear() === targetYear && d.getMonth() === targetMonth;
  });

  const vendorStats = vendors.map((vendor) => {
    const vOrders = filteredOrders.filter((o) => o.vendorId === vendor.id || o.vendorId === vendor.userId);
    const completedCount = vOrders.length;
    const totalFoodSales = vOrders.reduce((sum, o) => sum + (o.foodTotal || 0), 0);
    return {
      vendor,
      completedCount,
      totalFoodSales,
    };
  });

  const grandTotalOrders = vendorStats.reduce((sum, v) => sum + v.completedCount, 0);
  const grandTotalSales = vendorStats.reduce((sum, v) => sum + v.totalFoodSales, 0);

  return (
    <Layout title="Vendor Totals" subtitle="Monthly food sales and completed order metrics per vendor">
      {error && (
        <p role="alert" className="mb-4 text-sm text-red-600 dark:text-red-400">
          {error}
        </p>
      )}

      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <label htmlFor="month-picker" className="text-sm font-medium text-zinc-700 dark:text-zinc-300">
            Select Month:
          </label>
          <input
            id="month-picker"
            type="month"
            value={selectedMonth}
            onChange={(e) => setSelectedMonth(e.target.value)}
            className="rounded-lg border border-zinc-300 bg-white px-3 py-1.5 text-sm text-zinc-900 dark:border-zinc-700 dark:bg-[#111318] dark:text-white"
          />
        </div>
        <div className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
          Admin sees totals only. Payment checks are done by the vendor.
        </div>
      </div>

      <div className="rounded-xl border border-zinc-200 bg-white shadow-sm dark:border-[#1E222B] dark:bg-[#111318] overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-zinc-200 bg-zinc-50 text-xs font-semibold uppercase text-zinc-500 dark:border-[#1E222B] dark:bg-[#181B22] dark:text-zinc-400">
              <tr>
                <th className="px-5 py-3">Vendor Name</th>
                <th className="px-5 py-3">Business Address</th>
                <th className="px-5 py-3 text-center">Completed Orders</th>
                <th className="px-5 py-3 text-right">Food Sales (ETB)</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-200 dark:divide-[#1E222B]">
              {loading ? (
                <tr>
                  <td colSpan={4} className="px-5 py-8 text-center text-zinc-500 dark:text-zinc-400">
                    Loading vendor totals…
                  </td>
                </tr>
              ) : vendorStats.length === 0 ? (
                <tr>
                  <td colSpan={4} className="px-5 py-8 text-center text-zinc-500 dark:text-zinc-400">
                    No vendors found.
                  </td>
                </tr>
              ) : (
                vendorStats.map(({ vendor, completedCount, totalFoodSales }) => (
                  <tr key={vendor.id} className="hover:bg-zinc-50/50 dark:hover:bg-[#13161C]/50">
                    <td className="px-5 py-4 font-medium text-zinc-900 dark:text-white">
                      {vendor.businessName || "Unnamed Vendor"}
                    </td>
                    <td className="px-5 py-4 text-zinc-600 dark:text-zinc-400">
                      {vendor.businessAddress || "—"}
                    </td>
                    <td className="px-5 py-4 text-center font-mono text-zinc-900 dark:text-white">
                      {completedCount}
                    </td>
                    <td className="px-5 py-4 text-right font-mono font-semibold text-zinc-900 dark:text-white">
                      ETB {totalFoodSales.toFixed(2)}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
            {!loading && vendorStats.length > 0 && (
              <tfoot className="border-t border-zinc-200 bg-zinc-50 font-semibold text-zinc-900 dark:border-[#1E222B] dark:bg-[#181B22] dark:text-white">
                <tr>
                  <td colSpan={2} className="px-5 py-3.5">Grand Total</td>
                  <td className="px-5 py-3.5 text-center font-mono">{grandTotalOrders}</td>
                  <td className="px-5 py-3.5 text-right font-mono">ETB {grandTotalSales.toFixed(2)}</td>
                </tr>
              </tfoot>
            )}
          </table>
        </div>
      </div>
    </Layout>
  );
}
