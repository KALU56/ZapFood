"use client";

import React, { useEffect, useState, useMemo } from "react";
import Link from "next/link";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import { observeAdminAnalytics } from "@/services/adminService";
import type { AdminAnalyticsData, Order } from "@/types/admin";
import {
  TrendingUp,
  ShoppingBag,
  Clock,
  CheckCircle2,
  Users,
  Store,
  Bike,
  AlertCircle,
  Search,
  DollarSign,
  ArrowRight,
} from "lucide-react";

export default function DashboardPage() {
  const [data, setData] = useState<AdminAnalyticsData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [statusFilter, setStatusFilter] = useState<"ALL" | "ACTIVE" | "COMPLETED" | "CANCELLED">("ALL");
  const [searchQuery, setSearchQuery] = useState("");

  useEffect(() => {
    const unsubscribe = observeAdminAnalytics(
      (nextData) => {
        setData(nextData);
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

  const filteredOrders = useMemo(() => {
    if (!data?.recentOrders) return [];
    let list = data.recentOrders;

    if (statusFilter === "ACTIVE") {
      list = list.filter((o) =>
        ["PLACED", "ACCEPTED", "PREPARING", "READY", "PICKED_UP"].includes(o.status)
      );
    } else if (statusFilter === "COMPLETED") {
      list = list.filter((o) => o.status === "DELIVERED" || o.status === "COMPLETED");
    } else if (statusFilter === "CANCELLED") {
      list = list.filter((o) => o.status === "CANCELLED" || o.status === "REJECTED");
    }

    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase().trim();
      list = list.filter(
        (o) =>
          o.orderId.toLowerCase().includes(q) ||
          (o.customerName && o.customerName.toLowerCase().includes(q)) ||
          (o.businessName && o.businessName.toLowerCase().includes(q))
      );
    }

    return list;
  }, [data?.recentOrders, statusFilter, searchQuery]);

  const totalOrdersAll = (data?.completedOrdersCount || 0) + (data?.activeOrdersCount || 0) + (data?.cancelledOrdersCount || 0);

  return (
    <Layout title="Dashboard & Analytics" subtitle="Real-time campus food app performance, revenue & live order tracking">
      {error && (
        <div role="alert" className="mb-6 p-4 rounded-xl bg-zf-error/10 border border-zf-error/30 text-sm text-zf-error flex items-center gap-2">
          <AlertCircle className="h-5 w-5 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Pending Approvals Notification Bar */}
      {((data?.counts.pendingVendors || 0) > 0 || (data?.counts.pendingDeliverers || 0) > 0) && (
        <div className="mb-6 p-4 rounded-xl border border-amber-500/30 bg-amber-500/10 text-amber-600 dark:text-amber-400 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-2 text-sm font-medium">
            <AlertCircle className="h-5 w-5 shrink-0" />
            <span>
              Action Required: {(data?.counts.pendingVendors || 0)} pending vendor application(s) and {(data?.counts.pendingDeliverers || 0)} pending deliverer application(s) awaiting review.
            </span>
          </div>
          <div className="flex items-center gap-3 text-xs font-semibold">
            {(data?.counts.pendingVendors || 0) > 0 && (
              <Link
                href="/vendors"
                className="px-3 py-1.5 rounded-lg bg-amber-500 text-white hover:bg-amber-600 transition-colors flex items-center gap-1"
              >
                Review Vendors <ArrowRight className="h-3.5 w-3.5" />
              </Link>
            )}
            {(data?.counts.pendingDeliverers || 0) > 0 && (
              <Link
                href="/deliverers"
                className="px-3 py-1.5 rounded-lg bg-amber-500 text-white hover:bg-amber-600 transition-colors flex items-center gap-1"
              >
                Review Deliverers <ArrowRight className="h-3.5 w-3.5" />
              </Link>
            )}
          </div>
        </div>
      )}

      {/* Primary KPI Summary Cards */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4 mb-6">
        <section className="rounded-xl border border-zf-border bg-zf-card p-5 dark:border-zf-border dark:bg-zf-card flex flex-col justify-between shadow-xs">
          <div className="flex items-center justify-between text-zf-secondary-text dark:text-zf-secondary-text">
            <span className="text-xs font-medium uppercase tracking-wider">Total Sales</span>
            <div className="p-2 rounded-lg bg-emerald-500/10 text-emerald-600 dark:text-emerald-400">
              <DollarSign className="h-5 w-5" />
            </div>
          </div>
          <div className="mt-3">
            <p className="text-2xl font-bold tabular-nums text-zf-text dark:text-zf-text">
              {loading ? "…" : `ETB ${(data?.totalRevenue || 0).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`}
            </p>
            <p className="mt-1 text-xs text-zf-muted dark:text-zf-secondary-text flex items-center gap-1">
              <TrendingUp className="h-3.5 w-3.5 text-emerald-500" />
              <span>Month Revenue: ETB ${(data?.monthRevenue || 0).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</span>
            </p>
          </div>
        </section>

        <section className="rounded-xl border border-zf-border bg-zf-card p-5 dark:border-zf-border dark:bg-zf-card flex flex-col justify-between shadow-xs">
          <div className="flex items-center justify-between text-zf-secondary-text dark:text-zf-secondary-text">
            <span className="text-xs font-medium uppercase tracking-wider">Active In-Progress</span>
            <div className="p-2 rounded-lg bg-blue-500/10 text-blue-600 dark:text-blue-400 flex items-center gap-1.5">
              <span className="relative flex h-2 w-2">
                <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-blue-400 opacity-75"></span>
                <span className="relative inline-flex rounded-full h-2 w-2 bg-blue-500"></span>
              </span>
              <Clock className="h-5 w-5" />
            </div>
          </div>
          <div className="mt-3">
            <p className="text-2xl font-bold tabular-nums text-zf-text dark:text-zf-text">
              {loading ? "…" : data?.activeOrdersCount}
            </p>
            <p className="mt-1 text-xs text-zf-muted dark:text-zf-secondary-text">
              Live orders being prepared or delivered
            </p>
          </div>
        </section>

        <section className="rounded-xl border border-zf-border bg-zf-card p-5 dark:border-zf-border dark:bg-zf-card flex flex-col justify-between shadow-xs">
          <div className="flex items-center justify-between text-zf-secondary-text dark:text-zf-secondary-text">
            <span className="text-xs font-medium uppercase tracking-wider">Completed Orders</span>
            <div className="p-2 rounded-lg bg-emerald-500/10 text-emerald-600 dark:text-emerald-400">
              <CheckCircle2 className="h-5 w-5" />
            </div>
          </div>
          <div className="mt-3">
            <p className="text-2xl font-bold tabular-nums text-zf-text dark:text-zf-text">
              {loading ? "…" : data?.completedOrdersCount}
            </p>
            <p className="mt-1 text-xs text-zf-muted dark:text-zf-secondary-text">
              {(data?.counts.monthOrders || 0)} orders placed this month
            </p>
          </div>
        </section>

        <section className="rounded-xl border border-zf-border bg-zf-card p-5 dark:border-zf-border dark:bg-zf-card flex flex-col justify-between shadow-xs">
          <div className="flex items-center justify-between text-zf-secondary-text dark:text-zf-secondary-text">
            <span className="text-xs font-medium uppercase tracking-wider">Active Vendors</span>
            <div className="p-2 rounded-lg bg-amber-500/10 text-amber-600 dark:text-amber-400">
              <Store className="h-5 w-5" />
            </div>
          </div>
          <div className="mt-3">
            <p className="text-2xl font-bold tabular-nums text-zf-text dark:text-zf-text">
              {loading ? "…" : data?.counts.totalVendors}
            </p>
            <p className="mt-1 text-xs text-zf-muted dark:text-zf-secondary-text">
              {(data?.counts.pendingVendors || 0)} vendor applications pending
            </p>
          </div>
        </section>
      </div>

      {/* Performance Analytics Grid */}
      <div className="grid gap-6 md:grid-cols-2 xl:grid-cols-3 mb-8">
        {/* Order Fulfillment Breakdown */}
        <section className="rounded-xl border border-zf-border bg-zf-card p-5 dark:border-zf-border dark:bg-zf-card shadow-xs">
          <h2 className="text-sm font-semibold text-zf-text dark:text-zf-text mb-4 flex items-center gap-2">
            <ShoppingBag className="h-4 w-4 text-zf-primary" />
            Order Fulfillment Breakdown
          </h2>
          <div className="space-y-4 text-xs">
            <div>
              <div className="flex justify-between mb-1.5 font-medium">
                <span className="text-emerald-600 dark:text-emerald-400">Completed / Delivered</span>
                <span className="font-mono text-zf-text dark:text-zf-text">
                  {data?.completedOrdersCount} ({totalOrdersAll > 0 ? Math.round(((data?.completedOrdersCount || 0) / totalOrdersAll) * 100) : 0}%)
                </span>
              </div>
              <div className="w-full h-2 rounded-full bg-zf-background-secondary dark:bg-zf-elevated overflow-hidden">
                <div
                  className="h-full bg-emerald-500 rounded-full transition-all"
                  style={{ width: `${totalOrdersAll > 0 ? ((data?.completedOrdersCount || 0) / totalOrdersAll) * 100 : 0}%` }}
                />
              </div>
            </div>

            <div>
              <div className="flex justify-between mb-1.5 font-medium">
                <span className="text-blue-600 dark:text-blue-400">Active In-Progress</span>
                <span className="font-mono text-zf-text dark:text-zf-text">
                  {data?.activeOrdersCount} ({totalOrdersAll > 0 ? Math.round(((data?.activeOrdersCount || 0) / totalOrdersAll) * 100) : 0}%)
                </span>
              </div>
              <div className="w-full h-2 rounded-full bg-zf-background-secondary dark:bg-zf-elevated overflow-hidden">
                <div
                  className="h-full bg-blue-500 rounded-full transition-all"
                  style={{ width: `${totalOrdersAll > 0 ? ((data?.activeOrdersCount || 0) / totalOrdersAll) * 100 : 0}%` }}
                />
              </div>
            </div>

            <div>
              <div className="flex justify-between mb-1.5 font-medium">
                <span className="text-rose-600 dark:text-rose-400">Cancelled / Rejected</span>
                <span className="font-mono text-zf-text dark:text-zf-text">
                  {data?.cancelledOrdersCount} ({totalOrdersAll > 0 ? Math.round(((data?.cancelledOrdersCount || 0) / totalOrdersAll) * 100) : 0}%)
                </span>
              </div>
              <div className="w-full h-2 rounded-full bg-zf-background-secondary dark:bg-zf-elevated overflow-hidden">
                <div
                  className="h-full bg-rose-500 rounded-full transition-all"
                  style={{ width: `${totalOrdersAll > 0 ? ((data?.cancelledOrdersCount || 0) / totalOrdersAll) * 100 : 0}%` }}
                />
              </div>
            </div>
          </div>
        </section>

        {/* Order Types Distribution */}
        <section className="rounded-xl border border-zf-border bg-zf-card p-5 dark:border-zf-border dark:bg-zf-card shadow-xs">
          <h2 className="text-sm font-semibold text-zf-text dark:text-zf-text mb-4 flex items-center gap-2">
            <Bike className="h-4 w-4 text-zf-primary" />
            Order Types Distribution
          </h2>
          <div className="space-y-4 text-xs">
            <div>
              <div className="flex justify-between mb-1.5 font-medium">
                <span className="text-zf-text dark:text-zf-text">Campus Delivery</span>
                <span className="font-mono text-zf-text dark:text-zf-text">{data?.deliveryOrdersCount}</span>
              </div>
              <div className="w-full h-2 rounded-full bg-zf-background-secondary dark:bg-zf-elevated overflow-hidden">
                <div
                  className="h-full bg-zf-primary rounded-full transition-all"
                  style={{ width: `${totalOrdersAll > 0 ? ((data?.deliveryOrdersCount || 0) / totalOrdersAll) * 100 : 0}%` }}
                />
              </div>
            </div>

            <div>
              <div className="flex justify-between mb-1.5 font-medium">
                <span className="text-zf-text dark:text-zf-text">Takeaway Pickup</span>
                <span className="font-mono text-zf-text dark:text-zf-text">{data?.takeawayOrdersCount}</span>
              </div>
              <div className="w-full h-2 rounded-full bg-zf-background-secondary dark:bg-zf-elevated overflow-hidden">
                <div
                  className="h-full bg-amber-500 rounded-full transition-all"
                  style={{ width: `${totalOrdersAll > 0 ? ((data?.takeawayOrdersCount || 0) / totalOrdersAll) * 100 : 0}%` }}
                />
              </div>
            </div>

            <div>
              <div className="flex justify-between mb-1.5 font-medium">
                <span className="text-zf-text dark:text-zf-text">On-Site Dining</span>
                <span className="font-mono text-zf-text dark:text-zf-text">{data?.onsiteOrdersCount}</span>
              </div>
              <div className="w-full h-2 rounded-full bg-zf-background-secondary dark:bg-zf-elevated overflow-hidden">
                <div
                  className="h-full bg-indigo-500 rounded-full transition-all"
                  style={{ width: `${totalOrdersAll > 0 ? ((data?.onsiteOrdersCount || 0) / totalOrdersAll) * 100 : 0}%` }}
                />
              </div>
            </div>
          </div>
        </section>

        {/* User Network Stats */}
        <section className="rounded-xl border border-zf-border bg-zf-card p-5 dark:border-zf-border dark:bg-zf-card shadow-xs md:col-span-2 xl:col-span-1">
          <h2 className="text-sm font-semibold text-zf-text dark:text-zf-text mb-4 flex items-center gap-2">
            <Users className="h-4 w-4 text-zf-primary" />
            Campus User Network
          </h2>
          <div className="grid grid-cols-2 gap-3 text-xs">
            <div className="p-3 rounded-lg bg-zf-background-secondary dark:bg-zf-elevated border border-zf-border dark:border-zf-border">
              <span className="text-zf-secondary-text dark:text-zf-secondary-text block mb-1">Registered Users</span>
              <span className="text-lg font-bold font-mono text-zf-text dark:text-zf-text">{loading ? "…" : data?.totalUsersCount}</span>
            </div>
            <div className="p-3 rounded-lg bg-zf-background-secondary dark:bg-zf-elevated border border-zf-border dark:border-zf-border">
              <span className="text-zf-secondary-text dark:text-zf-secondary-text block mb-1">Customers</span>
              <span className="text-lg font-bold font-mono text-zf-text dark:text-zf-text">{loading ? "…" : data?.customersCount}</span>
            </div>
            <div className="p-3 rounded-lg bg-zf-background-secondary dark:bg-zf-elevated border border-zf-border dark:border-zf-border">
              <span className="text-zf-secondary-text dark:text-zf-secondary-text block mb-1">Active Vendors</span>
              <span className="text-lg font-bold font-mono text-zf-text dark:text-zf-text">{loading ? "…" : data?.counts.totalVendors}</span>
            </div>
            <div className="p-3 rounded-lg bg-zf-background-secondary dark:bg-zf-elevated border border-zf-border dark:border-zf-border">
              <span className="text-zf-secondary-text dark:text-zf-secondary-text block mb-1">Approved Deliverers</span>
              <span className="text-lg font-bold font-mono text-zf-text dark:text-zf-text">{loading ? "…" : data?.approvedDeliverersCount}</span>
            </div>
          </div>
        </section>
      </div>

      {/* Real-time Recent Orders Live Feed / Table */}
      <div className="rounded-xl border border-zf-border bg-zf-card shadow-sm dark:border-zf-border dark:bg-zf-card overflow-hidden">
        <div className="p-5 border-b border-zf-border dark:border-zf-border flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-base font-semibold text-zf-text dark:text-zf-text flex items-center gap-2">
              <span>Live Order Monitor</span>
              <span className="relative flex h-2 w-2">
                <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75"></span>
                <span className="relative inline-flex rounded-full h-2 w-2 bg-emerald-500"></span>
              </span>
            </h2>
            <p className="text-xs text-zf-muted dark:text-zf-secondary-text mt-0.5">
              Real-time feed of recent campus orders across all vendors and deliverers
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            {/* Filter Buttons */}
            <div className="flex items-center gap-1 rounded-lg border border-zf-border bg-zf-background-secondary p-1 dark:border-zf-border dark:bg-zf-elevated text-xs font-medium">
              {(["ALL", "ACTIVE", "COMPLETED", "CANCELLED"] as const).map((filter) => (
                <button
                  key={filter}
                  onClick={() => setStatusFilter(filter)}
                  className={`px-2.5 py-1 rounded-md transition-colors ${
                    statusFilter === filter
                      ? "bg-zf-card dark:bg-zf-card text-zf-primary shadow-xs font-semibold"
                      : "text-zf-secondary-text hover:text-zf-text dark:text-zf-secondary-text dark:hover:text-zf-text"
                  }`}
                >
                  {filter}
                </button>
              ))}
            </div>

            {/* Search Box */}
            <div className="relative">
              <Search className="absolute left-2.5 top-2.5 h-3.5 w-3.5 text-zf-muted" />
              <input
                type="text"
                placeholder="Search orders, customers..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="pl-8 pr-3 py-1.5 text-xs rounded-lg border border-zf-border bg-zf-background-secondary dark:border-zf-border dark:bg-zf-elevated text-zf-text dark:text-zf-text focus:outline-none focus:border-zf-primary"
              />
            </div>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-zf-border bg-zf-background-secondary font-semibold uppercase text-zf-muted dark:border-zf-border dark:bg-zf-elevated dark:text-zf-muted">
              <tr>
                <th className="px-5 py-3">Order ID</th>
                <th className="px-5 py-3">Customer</th>
                <th className="px-5 py-3">Vendor</th>
                <th className="px-5 py-3">Type</th>
                <th className="px-5 py-3">Status</th>
                <th className="px-5 py-3">Payment</th>
                <th className="px-5 py-3 text-right">Amount (ETB)</th>
                <th className="px-5 py-3 text-right">Time</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zf-border dark:divide-zf-border">
              {loading ? (
                <tr>
                  <td colSpan={8} className="px-5 py-8 text-center text-zf-muted dark:text-zf-muted">
                    Loading live orders…
                  </td>
                </tr>
              ) : filteredOrders.length === 0 ? (
                <tr>
                  <td colSpan={8} className="px-5 py-8 text-center text-zf-muted dark:text-zf-muted">
                    No matching orders found.
                  </td>
                </tr>
              ) : (
                filteredOrders.map((order: Order) => (
                  <tr key={order.orderId} className="hover:bg-zf-background-secondary/50 dark:hover:bg-zf-elevated/50 transition-colors">
                    <td className="px-5 py-3.5 font-mono font-medium text-zf-text dark:text-zf-text">
                      #{order.orderId.slice(0, 8)}
                    </td>
                    <td className="px-5 py-3.5 text-zf-text dark:text-zf-text font-medium">
                      {order.customerName || "Customer"}
                    </td>
                    <td className="px-5 py-3.5 text-zf-secondary-text dark:text-zf-secondary-text">
                      {order.businessName || "Vendor"}
                    </td>
                    <td className="px-5 py-3.5">
                      <span className="px-2 py-0.5 rounded text-[10px] font-semibold bg-zf-elevated text-zf-secondary-text dark:bg-zf-elevated dark:text-zf-secondary-text uppercase">
                        {order.type}
                      </span>
                    </td>
                    <td className="px-5 py-3.5">
                      <StatusBadge label={order.status} />
                    </td>
                    <td className="px-5 py-3.5">
                      <StatusBadge label={order.paymentStatus} />
                    </td>
                    <td className="px-5 py-3.5 text-right font-mono font-semibold text-zf-text dark:text-zf-text">
                      ETB {(order.total || 0).toFixed(2)}
                    </td>
                    <td className="px-5 py-3.5 text-right text-zf-muted dark:text-zf-secondary-text font-mono text-[11px]">
                      {order.createdAt ? new Date(order.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : "—"}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </Layout>
  );
}
