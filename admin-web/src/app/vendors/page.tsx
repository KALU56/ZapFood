"use client";

import React, { useEffect, useMemo, useState } from "react";
import {
  MapPin,
  FileText,
  ExternalLink,
  X,
  Check,
  Ban,
  Flag,
  Info,
  Search,
} from "lucide-react";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import { Toast } from "@/components/Toast";
import {
  getVendorApplications,
  updateVendorStatus,
  logAdminActivity,
} from "@/services/adminService";
import { useAuth } from "@/hooks/useAuth";
import type { VendorAction, VendorApplication } from "@/types/admin";

type VendorTab = "ALL" | "PENDING" | "APPROVED" | "SUSPENDED" | "REJECTED";

const VENDOR_TABS: { label: string; value: VendorTab }[] = [
  { label: "All", value: "ALL" },
  { label: "Pending", value: "PENDING" },
  { label: "Approved", value: "APPROVED" },
  { label: "Suspended", value: "SUSPENDED" },
  { label: "Rejected", value: "REJECTED" },
];

export default function VendorsPage() {
  const { user: adminUser } = useAuth();
  const [applications, setApplications] = useState<VendorApplication[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selected, setSelected] = useState<VendorApplication | null>(null);
  const [activeDoc, setActiveDoc] = useState<{
    title: string;
    url: string;
  } | null>(null);
  const [processingId, setProcessingId] = useState<string | null>(null);
  const [tab, setTab] = useState<VendorTab>("ALL");
  const [searchQuery, setSearchQuery] = useState("");
  const [toast, setToast] = useState<string | null>(null);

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

  const bucketOf = (app: VendorApplication): VendorTab => {
    const s = app.vendor?.verificationStatus || "PENDING_REVIEW";
    if (s === "APPROVED" || s === "ACTIVE" || s === "VERIFIED") return "APPROVED";
    if (s === "SUSPENDED") return "SUSPENDED";
    if (s === "REJECTED") return "REJECTED";
    return "PENDING";
  };

  const tabCounts = useMemo(() => {
    const counts: Record<VendorTab, number> = {
      ALL: applications.length,
      PENDING: 0,
      APPROVED: 0,
      SUSPENDED: 0,
      REJECTED: 0,
    };
    for (const app of applications) {
      counts[bucketOf(app)] += 1;
    }
    return counts;
  }, [applications]);

  const filtered = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return applications.filter((app) => {
      if (tab !== "ALL" && bucketOf(app) !== tab) return false;
      if (!q) return true;
      return (
        (app.vendor?.businessName || "").toLowerCase().includes(q) ||
        (app.user.displayName || "").toLowerCase().includes(q) ||
        (app.user.email || "").toLowerCase().includes(q) ||
        (app.vendor?.phoneNumber || "").toLowerCase().includes(q)
      );
    });
  }, [applications, tab, searchQuery]);

  const handleAction = async (userId: string, action: VendorAction) => {
    setProcessingId(userId);
    setError(null);
    try {
      await updateVendorStatus(userId, action);
      await logAdminActivity(
        adminUser?.userId || "admin",
        `Vendor ${action}`,
        `Updated vendor ${userId} with action ${action}`
      );
      await load();
      if (selected?.user.userId === userId) {
        setSelected(null);
      }
      setToast(`Vendor updated (${action}).`);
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
      subtitle="Review applications, inspect verification documents, and moderate stores"
    >
      <div className="space-y-4">
        <div className="flex flex-col md:flex-row gap-3 justify-between">
          <div className="relative flex-1 max-w-md">
            <Search className="h-4 w-4 text-zinc-400 dark:text-[#6B7280] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search business name, owner, email, or phone..."
              className="w-full bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] focus:border-[#F59A08] focus:outline-none rounded-lg pl-9 pr-3 py-2 text-sm text-zinc-900 dark:text-white placeholder:text-zinc-400"
            />
          </div>

          <div className="flex items-center gap-1.5 flex-wrap">
            {VENDOR_TABS.map((t) => (
              <button
                key={t.value}
                onClick={() => setTab(t.value)}
                className={`px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors cursor-pointer ${
                  tab === t.value
                    ? "bg-[#161515] text-[#F59A08] border-[#161515] dark:bg-[#F59A08] dark:text-black dark:border-[#F59A08]"
                    : "bg-white text-zinc-600 border-zinc-200 hover:text-zinc-900 dark:bg-[#111318] dark:text-[#9CA3AF] dark:border-[#1E222B] dark:hover:text-white"
                }`}
              >
                {t.label} ({tabCounts[t.value]})
              </button>
            ))}
          </div>
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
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
        ) : filtered.length === 0 ? (
          <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-10 text-center">
            <p className="text-sm text-zinc-500 dark:text-[#6B7280]">
              No vendor applications match your filter.
            </p>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
            {filtered.map((app) => {
              const vendor = app.vendor;
              const status = vendor?.verificationStatus || "PENDING_REVIEW";
              const busy = processingId === app.user.userId;
              const title =
                vendor?.businessName ||
                app.user.displayName ||
                "Unnamed Vendor";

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
                      <div className="flex items-center gap-3 min-w-0">
                        <div className="h-9 w-9 rounded-lg bg-amber-50 dark:bg-[#181B22] border border-amber-200/70 dark:border-[#232732] flex items-center justify-center text-xs font-bold text-[#F59A08] shrink-0">
                          {title.slice(0, 1).toUpperCase()}
                        </div>
                        <div className="min-w-0">
                          <h3 className="text-sm font-semibold text-zinc-900 dark:text-white truncate">
                            {title}
                          </h3>
                          <p className="text-xs text-zinc-500 dark:text-[#6B7280] mt-0.5 truncate">
                            Owner: {app.user.displayName || app.user.email}
                          </p>
                        </div>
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
                            Tax ID
                          </p>
                          <p className="text-zinc-800 dark:text-[#E5E7EB] font-mono mt-0.5">
                            {vendor.verificationInfo?.taxId || "N/A"}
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
                    {(status === "PENDING_REVIEW" ||
                      status === "PENDING" ||
                      status === "REJECTED") && (
                      <button
                        disabled={busy}
                        onClick={() => handleAction(app.user.userId, "APPROVE")}
                        className="flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-medium disabled:opacity-50 cursor-pointer"
                      >
                        <Check className="h-3.5 w-3.5" />
                        Approve
                      </button>
                    )}

                    {(status === "PENDING_REVIEW" ||
                      status === "PENDING" ||
                      status === "VERIFYING") && (
                      <button
                        disabled={busy}
                        onClick={() => handleAction(app.user.userId, "REJECT")}
                        className="flex-1 px-3 py-1.5 rounded-lg border border-red-200 dark:border-[#EF4444]/40 text-red-600 dark:text-[#F87171] hover:bg-red-50 dark:hover:bg-[#EF4444]/10 text-xs font-medium disabled:opacity-50 cursor-pointer"
                      >
                        Reject
                      </button>
                    )}

                    {(status === "ACTIVE" ||
                      status === "APPROVED" ||
                      status === "VERIFIED") && (
                      <button
                        disabled={busy}
                        onClick={() => handleAction(app.user.userId, "SUSPEND")}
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
      </div>

      {selected?.vendor && (
        <div className="fixed inset-0 z-50 bg-black/50 flex justify-end">
          <div className="w-full max-w-xl h-full overflow-y-auto bg-white dark:bg-[#111318] border-l border-zinc-200 dark:border-[#232732] p-6 space-y-5 shadow-2xl">
            <div className="flex items-start justify-between gap-4">
              <div>
                <div className="flex items-center gap-2.5">
                  <h2 className="text-lg font-semibold text-zinc-900 dark:text-white">
                    {selected.vendor.businessName}
                  </h2>
                  <StatusBadge label={selected.vendor.verificationStatus} />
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

            <div className="bg-zinc-50 dark:bg-[#0D0F14] border border-zinc-200 dark:border-[#1E222B] rounded-lg p-4">
              <p className="text-xs font-medium text-zinc-500 dark:text-[#9CA3AF] mb-2">
                Geotag Coordinates
              </p>
              {(() => {
                const lat = selected.vendor.latitude ?? 9.03;
                const lng = selected.vendor.longitude ?? 38.74;
                return (
                  <a
                    href={`https://maps.google.com/?q=${lat},${lng}`}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-2 text-sm text-[#F59A08] hover:underline"
                  >
                    <MapPin className="h-4 w-4" />
                    <span className="font-mono">
                      {lat}, {lng}
                    </span>
                    <ExternalLink className="h-3.5 w-3.5" />
                  </a>
                );
              })()}
            </div>

            <div className="bg-zinc-50 dark:bg-[#0D0F14] border border-zinc-200 dark:border-[#1E222B] rounded-lg p-4 space-y-2.5">
              <p className="text-xs font-medium text-zinc-500 dark:text-[#9CA3AF]">
                Verification Documents
              </p>
              {[
                {
                  title: "Business License",
                  url: selected.vendor.verificationInfo?.businessLicenseUrl,
                },
                {
                  title: "Sanitation Certificate",
                  url: selected.vendor.verificationInfo
                    ?.sanitationCertificateUrl,
                },
                {
                  title: "National ID / Passport",
                  url: selected.vendor.verificationInfo?.nationalIdUrl,
                },
              ].map((docItem) => (
                <div
                  key={docItem.title}
                  className="flex items-center justify-between py-2 border-b last:border-0 border-zinc-200 dark:border-[#1E222B]"
                >
                  <div className="flex items-center gap-2 text-sm text-zinc-900 dark:text-white">
                    <FileText className="h-4 w-4 text-zinc-400 dark:text-[#6B7280]" />
                    <span>{docItem.title}</span>
                  </div>
                  {docItem.url ? (
                    <button
                      onClick={() =>
                        setActiveDoc({
                          title: docItem.title,
                          url: docItem.url!,
                        })
                      }
                      className="text-xs font-medium text-[#F59A08] hover:underline cursor-pointer"
                    >
                      Preview
                    </button>
                  ) : (
                    <span className="text-xs text-zinc-400 dark:text-[#6B7280]">
                      Not uploaded
                    </span>
                  )}
                </div>
              ))}
            </div>

            <div className="bg-zinc-50 dark:bg-[#0D0F14] border border-zinc-200 dark:border-[#1E222B] rounded-lg p-4 grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <div>
                <p className="text-zinc-500 dark:text-[#6B7280]">
                  Payout Account Holder
                </p>
                <p className="text-zinc-900 dark:text-white mt-0.5">
                  {selected.vendor.verificationInfo?.payoutAccountName || "N/A"}
                </p>
              </div>
              <div>
                <p className="text-zinc-500 dark:text-[#6B7280]">
                  Bank Account Info
                </p>
                <p className="text-zinc-900 dark:text-white font-mono mt-0.5">
                  {selected.vendor.verificationInfo?.bankAccountInfo || "N/A"}
                </p>
              </div>
              <div>
                <p className="text-zinc-500 dark:text-[#6B7280]">
                  Mobile Money Number
                </p>
                <p className="text-zinc-900 dark:text-white font-mono mt-0.5">
                  {selected.vendor.verificationInfo?.mobileMoneyNumber || "N/A"}
                </p>
              </div>
              <div>
                <p className="text-zinc-500 dark:text-[#6B7280]">
                  Tax ID / TIN
                </p>
                <p className="text-zinc-900 dark:text-white font-mono mt-0.5">
                  {selected.vendor.verificationInfo?.taxId || "N/A"}
                </p>
              </div>
            </div>

            <div className="flex flex-wrap gap-2 pt-3 border-t border-zinc-200 dark:border-[#1E222B]">
              <button
                onClick={() => handleAction(selected.user.userId, "APPROVE")}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-medium cursor-pointer"
              >
                <Check className="h-3.5 w-3.5" />
                Approve
              </button>
              <button
                onClick={() => handleAction(selected.user.userId, "REJECT")}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-red-200 dark:border-[#EF4444]/40 text-red-600 dark:text-[#F87171] hover:bg-red-50 dark:hover:bg-[#EF4444]/10 text-xs font-medium cursor-pointer"
              >
                <X className="h-3.5 w-3.5" />
                Reject
              </button>
              <button
                onClick={() => handleAction(selected.user.userId, "SUSPEND")}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-red-200 dark:border-[#EF4444]/40 text-red-600 dark:text-[#F87171] hover:bg-red-50 dark:hover:bg-[#EF4444]/10 text-xs font-medium cursor-pointer"
              >
                <Ban className="h-3.5 w-3.5" />
                Suspend
              </button>
              <button
                onClick={() =>
                  handleAction(selected.user.userId, "REQUEST_INFO")
                }
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-zinc-200 dark:border-[#232732] text-zinc-700 dark:text-[#E5E7EB] hover:bg-zinc-100 dark:hover:bg-[#181B22] text-xs font-medium cursor-pointer"
              >
                <Info className="h-3.5 w-3.5" />
                Request Info
              </button>
              <button
                onClick={() => handleAction(selected.user.userId, "FLAG")}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-amber-300 dark:border-[#F59E0B]/40 text-amber-700 dark:text-[#FBBF24] hover:bg-amber-50 dark:hover:bg-[#F59E0B]/10 text-xs font-medium cursor-pointer"
              >
                <Flag className="h-3.5 w-3.5" />
                Flag
              </button>
            </div>
          </div>
        </div>
      )}

      {activeDoc && (
        <div className="fixed inset-0 z-[60] bg-black/75 flex items-center justify-center p-4">
          <div className="w-full max-w-2xl bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#232732] rounded-xl p-4 space-y-3">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-semibold text-zinc-900 dark:text-white">
                {activeDoc.title}
              </h3>
              <button
                onClick={() => setActiveDoc(null)}
                className="p-1 rounded-md text-zinc-500 dark:text-[#9CA3AF] hover:text-zinc-900 dark:hover:text-white cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="bg-zinc-100 dark:bg-[#090A0D] rounded-lg p-2 flex items-center justify-center max-h-[70vh] overflow-auto">
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img
                src={activeDoc.url}
                alt={activeDoc.title}
                className="max-h-[65vh] object-contain rounded"
              />
            </div>
          </div>
        </div>
      )}

      <Toast message={toast} onDismiss={() => setToast(null)} />
    </Layout>
  );
}
