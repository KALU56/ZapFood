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
        <div className="mb-4 px-4 py-3 rounded-lg bg-zf-error/10 dark:bg-zf-error/10 border border-zf-error/30 dark:border-zf-error/30 text-xs text-zf-error dark:text-zf-error">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {[1, 2, 3].map((i) => (
            <div
              key={i}
              className="h-44 bg-zf-card dark:bg-zf-card border border-zf-border dark:border-zf-border rounded-xl animate-pulse"
            />
          ))}
        </div>
      ) : applications.length === 0 ? (
        <div className="bg-zf-card dark:bg-zf-card border border-zf-border dark:border-zf-border rounded-xl p-10 text-center">
          <p className="text-sm text-zf-muted dark:text-zf-muted">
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
                className="bg-zf-card dark:bg-zf-card border border-zf-border dark:border-zf-border hover:border-zf-border dark:hover:border-zf-border rounded-xl p-5 flex flex-col justify-between gap-4 transition-colors shadow-xs dark:shadow-none"
              >
                <div
                  onClick={() => vendor && setSelected(app)}
                  className={vendor ? "cursor-pointer" : ""}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <h3 className="text-sm font-semibold text-zf-text dark:text-zf-text">
                        {vendor?.businessName ||
                          app.user.displayName ||
                          "Unnamed Vendor"}
                      </h3>
                      <p className="text-xs text-zf-muted dark:text-zf-muted mt-0.5">
                        Owner: {app.user.displayName || app.user.email}
                      </p>
                    </div>
                    <StatusBadge label={status} />
                  </div>

                  {vendor ? (
                    <div className="grid grid-cols-2 gap-3 mt-4 pt-3 border-t border-zf-border dark:border-zf-border text-xs">
                      <div>
                        <p className="text-zf-muted dark:text-zf-muted">
                          Business Phone
                        </p>
                        <p className="text-zf-text dark:text-zf-secondary-text font-mono mt-0.5">
                          {vendor.phoneNumber || "—"}
                        </p>
                      </div>
                      <div>
                        <p className="text-zf-muted dark:text-zf-muted">
                          Location
                        </p>
                        <p className="text-zf-text dark:text-zf-secondary-text mt-0.5 truncate">
                          {vendor.businessAddress || "—"}
                        </p>
                      </div>
                    </div>
                  ) : (
                    <p className="text-xs text-zf-muted dark:text-zf-muted mt-3">
                      Vendor profile document not submitted yet.
                    </p>
                  )}
                </div>

                <div className="flex items-center gap-2 pt-2">
                  {vendor && status !== "approved" && (
                    <button
                      disabled={busy}
                      onClick={() => handleAction(app.user.userId, "approved")}
                      className="flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-1.5 rounded-lg bg-zf-success hover:bg-zf-success text-white text-xs font-medium disabled:opacity-50 cursor-pointer"
                    >
                      <Check className="h-3.5 w-3.5" />
                      Approve
                    </button>
                  )}

                  {vendor && status !== "rejected" && (
                    <button
                      disabled={busy}
                      onClick={() => handleAction(app.user.userId, "rejected")}
                      className="flex-1 px-3 py-1.5 rounded-lg border border-zf-error/30 dark:border-zf-error/30 text-zf-error dark:text-zf-error hover:bg-zf-error/10 dark:hover:bg-zf-error/10 text-xs font-medium disabled:opacity-50 cursor-pointer"
                    >
                      Reject
                    </button>
                  )}

                  {vendor && status !== "suspended" && (
                    <button
                      disabled={busy}
                      onClick={() => handleAction(app.user.userId, "suspended")}
                      className="flex-1 px-3 py-1.5 rounded-lg border border-zf-error/30 dark:border-zf-error/30 text-zf-error dark:text-zf-error hover:bg-zf-error/10 dark:hover:bg-zf-error/10 text-xs font-medium disabled:opacity-50 cursor-pointer"
                    >
                      Suspend
                    </button>
                  )}

                  {vendor && (
                    <button
                      onClick={() => setSelected(app)}
                      className="px-3 py-1.5 rounded-lg border border-zf-border dark:border-zf-border text-zf-secondary-text dark:text-zf-secondary-text hover:text-zf-text dark:hover:text-white text-xs font-medium cursor-pointer"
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
        <div className="fixed inset-0 z-50 bg-zf-background/60 flex justify-end">
          <div className="w-full max-w-xl h-full overflow-y-auto bg-zf-card dark:bg-zf-card border-l border-zf-border dark:border-zf-border p-6 space-y-5 shadow-2xl">
            <div className="flex items-start justify-between gap-4">
              <div>
                <div className="flex items-center gap-2.5">
                  <h2 className="text-lg font-semibold text-zf-text dark:text-zf-text">
                    {selected.vendor.businessName}
                  </h2>
                  <StatusBadge label={selected.vendor.status} />
                </div>
                <p className="text-xs text-zf-muted dark:text-zf-secondary-text mt-1">
                  {selected.user.email} · {selected.vendor.phoneNumber}
                </p>
              </div>
              <button
                onClick={() => setSelected(null)}
                className="p-1.5 rounded-lg border border-zf-border dark:border-zf-border text-zf-muted dark:text-zf-secondary-text hover:text-zf-text dark:hover:text-white cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="bg-zf-background-secondary dark:bg-zf-background-secondary border border-zf-border dark:border-zf-border rounded-lg p-4 space-y-3">
              <div>
                <p className="text-xs font-medium text-zf-muted dark:text-zf-secondary-text">
                  Shop Location
                </p>
                <p className="text-sm text-zf-text dark:text-zf-text mt-1">
                  {selected.vendor.businessAddress || "Not provided"}
                </p>
              </div>
              {selected.vendor.latitude != null &&
                selected.vendor.longitude != null && (
                  <div>
                    <p className="text-xs font-medium text-zf-muted dark:text-zf-secondary-text mb-1">
                      Geotag Coordinates
                    </p>
                    <a
                      href={`https://maps.google.com/?q=${selected.vendor.latitude},${selected.vendor.longitude}`}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-2 text-sm text-zf-primary hover:underline"
                    >
                      <MapPin className="h-4 w-4" />
                      <span className="font-mono">
                        {selected.vendor.latitude}, {selected.vendor.longitude}
                      </span>
                      <ExternalLink className="h-3.5 w-3.5" />
                    </a>
                  </div>
                )}
              <p className="text-xs text-zf-muted dark:text-zf-secondary-text">
                Verification is completed in person by an admin; no documents are uploaded.
              </p>
            </div>

            <div className="bg-zf-background-secondary dark:bg-zf-background-secondary border border-zf-border dark:border-zf-border rounded-lg p-4 grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <div>
                <p className="text-zf-muted dark:text-zf-muted">
                  Payment Account Type
                </p>
                <p className="text-zf-text dark:text-zf-text mt-0.5">
                  {selected.vendor.payAccountType || "N/A"}
                </p>
              </div>
              <div>
                <p className="text-zf-muted dark:text-zf-muted">
                  Payment Account Number
                </p>
                <p className="text-zf-text dark:text-zf-text font-mono mt-0.5">
                  {selected.vendor.payAccountNumber || "N/A"}
                </p>
              </div>
              <div>
                <p className="text-zf-muted dark:text-zf-muted">
                  Account Holder Name
                </p>
                <p className="text-zf-text dark:text-zf-text mt-0.5">
                  {selected.vendor.payAccountName || "N/A"}
                </p>
              </div>
            </div>

            <div className="flex flex-wrap gap-2 pt-3 border-t border-zf-border dark:border-zf-border">
              <button
                onClick={() =>
                  handleAction(selected.user.userId, "approved")
                }
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-zf-success hover:bg-zf-success text-white text-xs font-medium cursor-pointer"
              >
                <Check className="h-3.5 w-3.5" />
                Approve
              </button>
              <button
                onClick={() => handleAction(selected.user.userId, "rejected")}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-zf-error/30 dark:border-zf-error/30 text-zf-error dark:text-zf-error hover:bg-zf-error/10 dark:hover:bg-zf-error/10 text-xs font-medium cursor-pointer"
              >
                <X className="h-3.5 w-3.5" />
                Reject
              </button>
              <button
                onClick={() => handleAction(selected.user.userId, "suspended")}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-zf-error/30 dark:border-zf-error/30 text-zf-error dark:text-zf-error hover:bg-zf-error/10 dark:hover:bg-zf-error/10 text-xs font-medium cursor-pointer"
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
