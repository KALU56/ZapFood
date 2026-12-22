"use client";

import React, { useEffect, useState } from "react";
import {
  MapPin,
  ExternalLink,
  X,
  Check,
  Ban,
} from "lucide-react";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import { getVendorApplications, updateVendorStatus } from "@/services/adminService";
import type { VendorApplication, VendorStatus } from "@/types/admin";

export default function VendorsPage() {
  const [applications, setApplications] = useState<VendorApplication[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selected, setSelected] = useState<VendorApplication | null>(null);
  const [processingId, setProcessingId] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const list = await getVendorApplications();
      setApplications(list);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to load vendors."
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleAction = async (userId: string, status: VendorStatus) => {
    setProcessingId(userId);
    setError(null);
    try {
      await updateVendorStatus(userId, status);
      await load();
      if (selected?.user.userId === userId) {
        setSelected(null);
      }
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to update vendor status."
      );
    } finally {
      setProcessingId(null);
    }
  };

  return (
    <Layout
      title="Vendor Management"
      subtitle="Review applications and moderate stores"
    >
      {error && (
        <div className="mb-4 px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {[1, 2, 3].map((i) => (
            <div
              key={i}
              className="h-44 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse"
            />
          ))}
        </div>
      ) : applications.length === 0 ? (
        <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-10 text-center">
          <p className="text-sm text-zinc-500 dark:text-[#6B7280]">
            No vendor applications found.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {applications.map((app) => {
            const vendor = app.vendor;
            const status = vendor?.status || "pending";
            const busy = processingId === app.user.userId;

            return (
              <div
                key={app.user.userId}
                className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] hover:border-zinc-300 dark:hover:border-[#2C3240] rounded-xl p-5 flex flex-col justify-between gap-4 transition-colors shadow-xs dark:shadow-none"
              >
                <div
                  onClick={() => vendor && setSelected(app)}
                  className={vendor ? "cursor-pointer" : ""}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <h3 className="text-sm font-semibold text-zinc-900 dark:text-white">
                        {vendor?.businessName ||
                          app.user.displayName ||
                          "Unnamed Vendor"}
                      </h3>
                      <p className="text-xs text-zinc-500 dark:text-[#6B7280] mt-0.5">
                        Owner: {app.user.displayName || app.user.email}
                      </p>
                    </div>
                    <StatusBadge label={status} />
                  </div>

                  {vendor ? (
                    <div className="grid grid-cols-2 gap-3 mt-4 pt-3 border-t border-zinc-100 dark:border-[#1E222B] text-xs">
                      <div>
                        <p className="text-zinc-500 dark:text-[#6B7280]">
                          Business Phone
                        </p>
                        <p className="text-zinc-800 dark:text-[#E5E7EB] font-mono mt-0.5">
                          {vendor.phoneNumber || "—"}
                        </p>
                      </div>
                      <div>
                        <p className="text-zinc-500 dark:text-[#6B7280]">
                          Location
                        </p>
                        <p className="text-zinc-800 dark:text-[#E5E7EB] mt-0.5 truncate">
                          {vendor.businessAddress || "—"}
                        </p>
                      </div>
                    </div>
                  ) : (
                    <p className="text-xs text-zinc-500 dark:text-[#6B7280] mt-3">
                      Vendor profile document not submitted yet.
                    </p>
                  )}
                </div>

                <div className="flex items-center gap-2 pt-2">
                  {vendor && status !== "approved" && (
                    <button
                      disabled={busy}
                      onClick={() => handleAction(app.user.userId, "approved")}
                      className="flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-medium disabled:opacity-50 cursor-pointer"
                    >
                      <Check className="h-3.5 w-3.5" />
                      Approve
                    </button>
                  )}

                  {vendor && status !== "rejected" && (
                    <button
                      disabled={busy}
                      onClick={() => handleAction(app.user.userId, "rejected")}
                      className="flex-1 px-3 py-1.5 rounded-lg border border-red-200 dark:border-[#EF4444]/40 text-red-600 dark:text-[#F87171] hover:bg-red-50 dark:hover:bg-[#EF4444]/10 text-xs font-medium disabled:opacity-50 cursor-pointer"
                    >
                      Reject
                    </button>
                  )}

                  {vendor && status !== "suspended" && (
                    <button
                      disabled={busy}
                      onClick={() => handleAction(app.user.userId, "suspended")}
                      className="flex-1 px-3 py-1.5 rounded-lg border border-red-200 dark:border-[#EF4444]/40 text-red-600 dark:text-[#F87171] hover:bg-red-50 dark:hover:bg-[#EF4444]/10 text-xs font-medium disabled:opacity-50 cursor-pointer"
                    >
                      Suspend
                    </button>
                  )}

                  {vendor && (
                    <button
                      onClick={() => setSelected(app)}
                      className="px-3 py-1.5 rounded-lg border border-zinc-200 dark:border-[#232732] text-zinc-600 dark:text-[#9CA3AF] hover:text-zinc-900 dark:hover:text-white text-xs font-medium cursor-pointer"
                    >
                      Inspect
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {selected?.vendor && (
        <div className="fixed inset-0 z-50 bg-black/50 flex justify-end">
          <div className="w-full max-w-xl h-full overflow-y-auto bg-white dark:bg-[#111318] border-l border-zinc-200 dark:border-[#232732] p-6 space-y-5 shadow-2xl">
            <div className="flex items-start justify-between gap-4">
              <div>
                <div className="flex items-center gap-2.5">
                  <h2 className="text-lg font-semibold text-zinc-900 dark:text-white">
                    {selected.vendor.businessName}
                  </h2>
                  <StatusBadge label={selected.vendor.status} />
                </div>
                <p className="text-xs text-zinc-500 dark:text-[#9CA3AF] mt-1">
                  {selected.user.email} · {selected.vendor.phoneNumber}
                </p>
              </div>
              <button
                onClick={() => setSelected(null)}
                className="p-1.5 rounded-lg border border-zinc-200 dark:border-[#232732] text-zinc-500 dark:text-[#9CA3AF] hover:text-zinc-900 dark:hover:text-white cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="bg-zinc-50 dark:bg-[#0D0F14] border border-zinc-200 dark:border-[#1E222B] rounded-lg p-4 space-y-3">
              <div>
                <p className="text-xs font-medium text-zinc-500 dark:text-[#9CA3AF]">
                  Shop Location
                </p>
                <p className="text-sm text-zinc-900 dark:text-white mt-1">
                  {selected.vendor.businessAddress || "Not provided"}
                </p>
              </div>
              {selected.vendor.latitude != null &&
                selected.vendor.longitude != null && (
                  <div>
                    <p className="text-xs font-medium text-zinc-500 dark:text-[#9CA3AF] mb-1">
                      Geotag Coordinates
                    </p>
                    <a
                      href={`https://maps.google.com/?q=${selected.vendor.latitude},${selected.vendor.longitude}`}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-2 text-sm text-[#F59A08] hover:underline"
                    >
                      <MapPin className="h-4 w-4" />
                      <span className="font-mono">
                        {selected.vendor.latitude}, {selected.vendor.longitude}
                      </span>
                      <ExternalLink className="h-3.5 w-3.5" />
                    </a>
                  </div>
                )}
              <p className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
                Verification is completed in person by an admin; no documents are uploaded.
              </p>
            </div>

            <div className="bg-zinc-50 dark:bg-[#0D0F14] border border-zinc-200 dark:border-[#1E222B] rounded-lg p-4 grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <div>
                <p className="text-zinc-500 dark:text-[#6B7280]">
                  Payment Account Type
                </p>
                <p className="text-zinc-900 dark:text-white mt-0.5">
                  {selected.vendor.payAccountType || "N/A"}
                </p>
              </div>
              <div>
                <p className="text-zinc-500 dark:text-[#6B7280]">
                  Payment Account Number
                </p>
                <p className="text-zinc-900 dark:text-white font-mono mt-0.5">
                  {selected.vendor.payAccountNumber || "N/A"}
                </p>
              </div>
              <div>
                <p className="text-zinc-500 dark:text-[#6B7280]">
                  Account Holder Name
                </p>
                <p className="text-zinc-900 dark:text-white mt-0.5">
                  {selected.vendor.payAccountName || "N/A"}
                </p>
              </div>
            </div>

            <div className="flex flex-wrap gap-2 pt-3 border-t border-zinc-200 dark:border-[#1E222B]">
              <button
                onClick={() =>
                  handleAction(selected.user.userId, "approved")
                }
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-medium cursor-pointer"
              >
                <Check className="h-3.5 w-3.5" />
                Approve
              </button>
              <button
                onClick={() => handleAction(selected.user.userId, "rejected")}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-red-200 dark:border-[#EF4444]/40 text-red-600 dark:text-[#F87171] hover:bg-red-50 dark:hover:bg-[#EF4444]/10 text-xs font-medium cursor-pointer"
              >
                <X className="h-3.5 w-3.5" />
                Reject
              </button>
              <button
                onClick={() => handleAction(selected.user.userId, "suspended")}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-red-200 dark:border-[#EF4444]/40 text-red-600 dark:text-[#F87171] hover:bg-red-50 dark:hover:bg-[#EF4444]/10 text-xs font-medium cursor-pointer"
              >
                <Ban className="h-3.5 w-3.5" />
                Suspend
              </button>
            </div>
          </div>
        </div>
      )}
    </Layout>
  );
}
