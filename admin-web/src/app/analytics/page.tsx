"use client";

import React, { useEffect, useState } from "react";
import { Layout } from "@/components/Layout";
import { observeDashboardData } from "@/services/adminService";
import { formatETB } from "@/lib/format";
import type { AdminDashboardData } from "@/types/admin";

const PEAK_HOURS = [
  { hour: 10, label: "10A" },
  { hour: 12, label: "12P" },
  { hour: 14, label: "2P" },
  { hour: 16, label: "4P" },
  { hour: 18, label: "6P" },
  { hour: 20, label: "8P" },
  { hour: 22, label: "10P" },
];

export default function AnalyticsPage() {
  const [data, setData] = useState<AdminDashboardData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [hoveredDay, setHoveredDay] = useState<string | null>(null);
  const [hoveredHour, setHoveredHour] = useState<number | null>(null);

  useEffect(() => {
    const unsub = observeDashboardData(
      (next) => {
        setData(next);
        setLoading(false);
        setError(null);
      },
      (msg) => {
        setError(msg);
        setLoading(false);
      }
    );
    return () => unsub();
  }, []);

  return (
    <Layout
      title="Platform Analytics"
      subtitle="Revenue trajectory, peak ordering hours, top meals, and categories"
    >
      {error && (
        <div className="mb-4 px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
          {error}
        </div>
      )}

      {loading ? (
        <div className="space-y-4">
          <div className="h-56 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse" />
          <div className="h-40 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse" />
        </div>
      ) : data ? (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 shadow-xs dark:shadow-none">
              <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
                Avg Order Value
              </p>
              <p className="text-xl font-semibold text-zinc-900 dark:text-white tabular-nums mt-1">
                {formatETB(
                  data.totalOrders > 0
                    ? data.totalRevenue / data.totalOrders
                    : 0
                )}
              </p>
            </div>
            <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 shadow-xs dark:shadow-none">
              <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
                Active Users
              </p>
              <p className="text-xl font-semibold text-zinc-900 dark:text-white tabular-nums mt-1">
                {data.activeUsers}
              </p>
            </div>
            <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 shadow-xs dark:shadow-none">
              <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
                Fasting Meal Ratio
              </p>
              <p className="text-xl font-semibold text-emerald-600 dark:text-[#4ADE80] tabular-nums mt-1">
                {data.fastingRatio.toFixed(1)}%
              </p>
            </div>
            <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 shadow-xs dark:shadow-none">
              <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
                Total Orders
              </p>
              <p className="text-xl font-semibold text-zinc-900 dark:text-white tabular-nums mt-1">
                {data.totalOrders}
              </p>
            </div>
          </div>

          {/* 7-Day Revenue Area Chart */}
          <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-5 shadow-xs dark:shadow-none">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-sm font-semibold text-zinc-900 dark:text-white">
                Revenue Trajectory (Last 7 Days)
              </h2>
              {hoveredDay && (
                <span className="text-xs font-mono text-emerald-600 dark:text-[#4ADE80]">
                  {hoveredDay}:{" "}
                  {formatETB(
                    data.revenueByDay.find((d) => d.day === hoveredDay)
                      ?.revenue ?? 0
                  )}
                </span>
              )}
            </div>
            {(() => {
              const maxRev = Math.max(
                1,
                ...data.revenueByDay.map((d) => d.revenue)
              );
              const w = 640;
              const h = 180;
              const padX = 24;
              const padY = 20;
              const pts = data.revenueByDay.map((d, idx) => {
                const x =
                  data.revenueByDay.length > 1
                    ? (idx / (data.revenueByDay.length - 1)) * (w - padX * 2) +
                      padX
                    : w / 2;
                const y =
                  h - padY - (d.revenue / maxRev) * (h - padY * 2);
                return { x, y, ...d };
              });
              const polyline = pts.map((p) => `${p.x},${p.y}`).join(" ");
              const areaPath =
                pts.length > 0
                  ? `M ${pts[0].x},${h - padY} L ${pts
                      .map((p) => `${p.x},${p.y}`)
                      .join(" L ")} L ${pts[pts.length - 1].x},${h - padY} Z`
                  : "";

              return (
                <div>
                  <svg
                    viewBox={`0 0 ${w} ${h}`}
                    className="w-full h-48 overflow-visible"
                  >
                    <defs>
                      <linearGradient
                        id="revFill"
                        x1="0"
                        y1="0"
                        x2="0"
                        y2="1"
                      >
                        <stop
                          offset="0%"
                          stopColor="#16A34A"
                          stopOpacity="0.28"
                        />
                        <stop
                          offset="100%"
                          stopColor="#16A34A"
                          stopOpacity="0"
                        />
                      </linearGradient>
                    </defs>

                    {[0.25, 0.5, 0.75, 1].map((ratio) => {
                      const gy = h - padY - ratio * (h - padY * 2);
                      return (
                        <line
                          key={ratio}
                          x1={padX}
                          x2={w - padX}
                          y1={gy}
                          y2={gy}
                          stroke="currentColor"
                          className="text-zinc-200 dark:text-[#1E222B]"
                          strokeDasharray="3 3"
                        />
                      );
                    })}

                    {areaPath && <path d={areaPath} fill="url(#revFill)" />}

                    <polyline
                      fill="none"
                      stroke="#16A34A"
                      strokeWidth="2.5"
                      points={polyline}
                    />
                    {pts.map((p) => (
                      <g
                        key={p.day}
                        onMouseEnter={() => setHoveredDay(p.day)}
                        onMouseLeave={() => setHoveredDay(null)}
                        className="cursor-pointer"
                      >
                        <circle
                          cx={p.x}
                          cy={p.y}
                          r={hoveredDay === p.day ? 6 : 4}
                          fill="#16A34A"
                        />
                        <circle
                          cx={p.x}
                          cy={p.y}
                          r={14}
                          fill="transparent"
                        />
                      </g>
                    ))}
                  </svg>
                  <div className="grid grid-cols-7 gap-2 mt-2 text-center">
                    {data.revenueByDay.map((d) => (
                      <div key={d.day}>
                        <p className="text-[11px] font-mono text-zinc-500 dark:text-[#6B7280]">
                          {d.day}
                        </p>
                        <p className="text-[11px] font-mono text-zinc-800 dark:text-[#E5E7EB] tabular-nums">
                          {formatETB(d.revenue)}
                        </p>
                      </div>
                    ))}
                  </div>
                </div>
              );
            })()}
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
            {/* Peak Ordering Times */}
            <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-5 shadow-xs dark:shadow-none">
              <div className="flex items-center justify-between mb-4">
                <h2 className="text-sm font-semibold text-zinc-900 dark:text-white">
                  Peak Ordering Times
                </h2>
                {hoveredHour !== null && (
                  <span className="text-xs font-mono text-[#F59A08]">
                    {data.hourlyDistribution[hoveredHour] || 0} orders
                  </span>
                )}
              </div>
              {(() => {
                const counts = PEAK_HOURS.map(
                  (h) => data.hourlyDistribution[h.hour] || 0
                );
                const maxCount = Math.max(1, ...counts);
                return (
                  <div className="h-44 flex items-end justify-around gap-2 pt-4">
                    {PEAK_HOURS.map((slot, i) => {
                      const count = counts[i];
                      const pct = Math.max(8, (count / maxCount) * 100);
                      return (
                        <div
                          key={slot.hour}
                          onMouseEnter={() => setHoveredHour(slot.hour)}
                          onMouseLeave={() => setHoveredHour(null)}
                          className="flex-1 flex flex-col items-center h-full justify-end gap-2 cursor-pointer"
                        >
                          <span className="text-[11px] font-mono text-zinc-500 dark:text-[#9CA3AF] tabular-nums">
                            {count}
                          </span>
                          <div
                            className={`w-full max-w-[26px] rounded-t transition-colors ${
                              hoveredHour === slot.hour
                                ? "bg-[#D97706]"
                                : "bg-[#F59A08]"
                            }`}
                            style={{ height: `${pct}%` }}
                          />
                          <span className="text-[11px] font-mono text-zinc-500 dark:text-[#6B7280]">
                            {slot.label}
                          </span>
                        </div>
                      );
                    })}
                  </div>
                );
              })()}
            </div>

            {/* Top Categories */}
            <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-5 shadow-xs dark:shadow-none">
              <h2 className="text-sm font-semibold text-zinc-900 dark:text-white mb-4">
                Top Categories
              </h2>
              {data.categoryDistribution.length === 0 ? (
                <p className="text-sm text-zinc-500 dark:text-[#6B7280]">
                  No category data available yet.
                </p>
              ) : (
                <div className="space-y-3">
                  {(() => {
                    const top = data.categoryDistribution.slice(0, 5);
                    const max = Math.max(1, ...top.map((c) => c.count));
                    return top.map((c) => (
                      <div key={c.category} className="space-y-1.5">
                        <div className="flex justify-between text-xs">
                          <span className="text-zinc-900 dark:text-white font-medium">
                            {c.category}
                          </span>
                          <span className="font-mono text-[#F59A08] tabular-nums">
                            {c.count} items
                          </span>
                        </div>
                        <div className="h-1.5 bg-zinc-100 dark:bg-[#1E222B] rounded-full overflow-hidden">
                          <div
                            className="h-full bg-emerald-600 dark:bg-[#22C55E] rounded-full"
                            style={{ width: `${(c.count / max) * 100}%` }}
                          />
                        </div>
                      </div>
                    ));
                  })()}
                </div>
              )}
            </div>

            {/* Top Selling Meals */}
            <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-5 shadow-xs dark:shadow-none">
              <h2 className="text-sm font-semibold text-zinc-900 dark:text-white mb-4">
                Top Selling Meals
              </h2>
              {data.topSellingMeals.length === 0 ? (
                <p className="text-sm text-zinc-500 dark:text-[#6B7280]">
                  No meal sales recorded yet.
                </p>
              ) : (
                <div className="divide-y divide-zinc-200 dark:divide-[#1E222B]">
                  {data.topSellingMeals.map((meal, idx) => (
                    <div
                      key={meal.mealId}
                      className="py-2.5 flex items-center justify-between gap-3 text-xs"
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        <span className="font-mono text-[11px] text-zinc-400 dark:text-[#6B7280]">
                          0{idx + 1}
                        </span>
                        <span className="font-medium text-zinc-900 dark:text-white truncate">
                          {meal.name}
                        </span>
                      </div>
                      <span className="font-mono font-semibold text-zinc-700 dark:text-[#D1D5DB] tabular-nums shrink-0">
                        {meal.count} sold
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      ) : null}
    </Layout>
  );
}
