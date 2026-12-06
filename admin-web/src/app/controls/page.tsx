"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import {
  Shield,
  Database,
  Percent,
  AlertTriangle,
  Wrench,
  Wallet,
  Tag,
  Megaphone,
  MapPin,
  Headphones,
  ChevronRight,
  LogOut,
  X,
} from "lucide-react";
import { Layout } from "@/components/Layout";
import {
  logAdminActivity,
  observeAbuseReportsCount,
  observeAdminLogs,
  observeLastBackupTime,
  observeSystemConfig,
  sendBroadcast,
  triggerBackup,
  updateSystemConfig,
} from "@/services/adminService";
import { useAuth } from "@/hooks/useAuth";
import { formatDateTime, formatTimeAgo } from "@/lib/format";
import type { AdminLog, SystemConfig } from "@/types/admin";

type ActiveModal =
  | null
  | "logs"
  | "abuse"
  | "commission"
  | "payouts"
  | "promotions"
  | "broadcast"
  | "geofencing";

export default function ControlsPage() {
  const { user, signOut } = useAuth();
  const [config, setConfig] = useState<SystemConfig>({
    commissionRate: 15,
    maintenanceMode: false,
  });
  const [rateInput, setRateInput] = useState("15");
  const [zoneRadius, setZoneRadius] = useState("15");
  const [promoEnabled, setPromoEnabled] = useState(true);
  const [broadcastMessage, setBroadcastMessage] = useState("");
  const [logs, setLogs] = useState<AdminLog[]>([]);
  const [abuseCount, setAbuseCount] = useState(0);
  const [lastBackupTime, setLastBackupTime] = useState(0);
  const [activeModal, setActiveModal] = useState<ActiveModal>(null);
  const [saving, setSaving] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const unsubConfig = observeSystemConfig((c) => {
      setConfig(c);
      setRateInput(String(c.commissionRate));
    });
    const unsubLogs = observeAdminLogs(setLogs);
    const unsubAbuse = observeAbuseReportsCount(setAbuseCount);
    const unsubBackup = observeLastBackupTime(setLastBackupTime);
    return () => {
      unsubConfig();
      unsubLogs();
      unsubAbuse();
      unsubBackup();
    };
  }, []);

  const flash = (msg: string) => {
    setNotice(msg);
    setTimeout(() => setNotice(null), 4000);
  };

  const handleSaveCommission = async (e: React.FormEvent) => {
    e.preventDefault();
    const parsed = Number.parseInt(rateInput, 10);
    if (Number.isNaN(parsed) || parsed < 0 || parsed > 100) {
      setError("Commission rate must be between 0 and 100.");
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await updateSystemConfig({ ...config, commissionRate: parsed });
      await logAdminActivity(
        user?.userId || "admin",
        "Commission Rate Change",
        `Commission rate updated from ${config.commissionRate}% to ${parsed}%`
      );
      setActiveModal(null);
      flash(`Commission rate updated to ${parsed}%.`);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to update commission."
      );
    } finally {
      setSaving(false);
    }
  };

  const handleToggleMaintenance = async () => {
    setSaving(true);
    setError(null);
    const next = !config.maintenanceMode;
    try {
      await updateSystemConfig({ ...config, maintenanceMode: next });
      await logAdminActivity(
        user?.userId || "admin",
        "Maintenance Mode Toggle",
        `Maintenance mode is now ${next ? "ENABLED" : "DISABLED"}`
      );
      flash(`Maintenance mode ${next ? "enabled" : "disabled"}.`);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to toggle maintenance."
      );
    } finally {
      setSaving(false);
    }
  };

  const handleBackup = async () => {
    setSaving(true);
    setError(null);
    try {
      await triggerBackup(user?.userId || "admin");
      flash("System data backup completed successfully.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Backup failed.");
    } finally {
      setSaving(false);
    }
  };

  const handleSendBroadcast = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!broadcastMessage.trim()) return;
    setSaving(true);
    setError(null);
    try {
      await sendBroadcast(broadcastMessage, user?.userId || "admin");
      await logAdminActivity(
        user?.userId || "admin",
        "Broadcast Sent",
        `Broadcast message: '${broadcastMessage.trim()}'`
      );
      setBroadcastMessage("");
      setActiveModal(null);
      flash("Broadcast alert sent to all users!");
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to send broadcast."
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <Layout
      title="Control Center"
      subtitle="Security, economics, system preferences, and audit logs"
    >
      <div className="space-y-6">
        {notice && (
          <div className="px-4 py-2.5 rounded-lg bg-[#22C55E]/10 border border-[#22C55E]/25 text-xs text-[#4ADE80]">
            {notice}
          </div>
        )}
        {error && (
          <div className="px-4 py-3 rounded-lg bg-[#EF4444]/10 border border-[#EF4444]/25 text-xs text-[#FCA5A5]">
            {error}
          </div>
        )}

        {/* Admin Profile Card */}
        <div className="bg-[#111318] border border-[#1E222B] rounded-xl p-5 flex items-center gap-4">
          <div className="h-14 w-14 rounded-full bg-[#673AB7] flex items-center justify-center text-white text-xl font-semibold shrink-0">
            {(user?.displayName || "A").slice(0, 1).toUpperCase()}
          </div>
          <div className="min-w-0">
            <p className="text-base font-semibold text-white truncate">
              {user?.displayName || "Super Admin"}
            </p>
            <p className="text-xs text-[#9CA3AF] truncate">
              {user?.email || "admin@zapfood.com"}
            </p>
            <span className="inline-block mt-1.5 px-2 py-0.5 rounded bg-[#673AB7]/20 text-[#C084FC] text-[10px] font-mono font-semibold tracking-wider">
              ROOT ACCESS
            </span>
          </div>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Security & Operations */}
          <div className="space-y-2.5">
            <h2 className="text-xs font-mono uppercase tracking-wider text-[#6B7280] px-1">
              Security & Operations
            </h2>
            <div className="bg-[#111318] border border-[#1E222B] rounded-xl divide-y divide-[#1E222B]">
              <ControlRow
                icon={<Shield className="h-4 w-4 text-[#C084FC]" />}
                title="Admin Activity Logs"
                subtitle={`${logs.length} logs available`}
                onClick={() => setActiveModal("logs")}
              />
              <ControlRow
                icon={
                  <AlertTriangle
                    className={`h-4 w-4 ${
                      abuseCount > 0 ? "text-[#F87171]" : "text-[#9CA3AF]"
                    }`}
                  />
                }
                title="Abuse Reports"
                subtitle={
                  abuseCount > 0
                    ? `${abuseCount} unreviewed reports`
                    : "All reports reviewed"
                }
                titleClass={abuseCount > 0 ? "text-[#F87171]" : "text-white"}
                onClick={() => setActiveModal("abuse")}
              />
              <ControlRow
                icon={<Database className="h-4 w-4 text-[#60A5FA]" />}
                title="Data Backup"
                subtitle={
                  lastBackupTime > 0
                    ? `Last backup: ${formatTimeAgo(lastBackupTime)}`
                    : "Never backed up"
                }
                onClick={handleBackup}
                disabled={saving}
              />
            </div>
          </div>

          {/* Economics */}
          <div className="space-y-2.5">
            <h2 className="text-xs font-mono uppercase tracking-wider text-[#6B7280] px-1">
              Economics
            </h2>
            <div className="bg-[#111318] border border-[#1E222B] rounded-xl divide-y divide-[#1E222B]">
              <ControlRow
                icon={<Percent className="h-4 w-4 text-[#4ADE80]" />}
                title="Commission Rates"
                subtitle={`Current base rate: ${config.commissionRate}%`}
                onClick={() => setActiveModal("commission")}
              />
              <ControlRow
                icon={<Wallet className="h-4 w-4 text-[#9CA3AF]" />}
                title="Vendor Payouts"
                subtitle="Review pending transfers"
                onClick={() => setActiveModal("payouts")}
              />
              <ControlRow
                icon={<Tag className="h-4 w-4 text-[#9CA3AF]" />}
                title="Promotional Engine"
                subtitle="Manage active discounts"
                onClick={() => setActiveModal("promotions")}
              />
            </div>
          </div>

          {/* System Preferences */}
          <div className="space-y-2.5">
            <h2 className="text-xs font-mono uppercase tracking-wider text-[#6B7280] px-1">
              System Preferences
            </h2>
            <div className="bg-[#111318] border border-[#1E222B] rounded-xl divide-y divide-[#1E222B]">
              <ControlRow
                icon={<Megaphone className="h-4 w-4 text-[#F25C05]" />}
                title="Notification Broadcasts"
                subtitle="Send push alerts to all users"
                onClick={() => setActiveModal("broadcast")}
              />
              <ControlRow
                icon={<MapPin className="h-4 w-4 text-[#9CA3AF]" />}
                title="Geofencing Rules"
                subtitle="Active delivery zones"
                onClick={() => setActiveModal("geofencing")}
              />
              <Link
                href="/support"
                className="flex items-center justify-between p-4 hover:bg-[#161920] transition-colors"
              >
                <div className="flex items-center gap-3">
                  <div className="h-9 w-9 rounded-full bg-[#181B22] border border-[#232732] flex items-center justify-center">
                    <Headphones className="h-4 w-4 text-[#9CA3AF]" />
                  </div>
                  <div>
                    <p className="text-sm font-medium text-white">
                      Support Dashboard
                    </p>
                    <p className="text-xs text-[#6B7280]">
                      Manage user tickets and feedback
                    </p>
                  </div>
                </div>
                <ChevronRight className="h-4 w-4 text-[#4B5563]" />
              </Link>
              <ControlRow
                icon={
                  <Wrench
                    className={`h-4 w-4 ${
                      config.maintenanceMode
                        ? "text-[#F87171]"
                        : "text-[#4ADE80]"
                    }`}
                  />
                }
                title="Maintenance Mode"
                subtitle={
                  config.maintenanceMode
                    ? "Currently offline"
                    : "System is online"
                }
                titleClass={
                  config.maintenanceMode ? "text-[#F87171]" : "text-white"
                }
                onClick={handleToggleMaintenance}
                disabled={saving}
              />
            </div>
          </div>
        </div>

        {/* Terminate Session */}
        <div className="pt-2">
          <button
            onClick={() => signOut()}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-[#EF4444]/10 hover:bg-[#EF4444]/20 border border-[#EF4444]/25 text-[#F87171] text-xs font-semibold cursor-pointer transition-colors"
          >
            <LogOut className="h-4 w-4" />
            <span>Terminate Session</span>
          </button>
        </div>

        {/* Inline Activity Logs Preview */}
        <div className="bg-[#111318] border border-[#1E222B] rounded-xl p-5">
          <div className="flex items-center justify-between mb-3">
            <div className="flex items-center gap-2">
              <Shield className="h-4 w-4 text-[#C084FC]" />
              <h2 className="text-sm font-medium text-white">
                Recent Admin Activity Logs
              </h2>
            </div>
            <span className="text-xs font-mono text-[#6B7280]">
              Latest {logs.length}
            </span>
          </div>
          {logs.length === 0 ? (
            <p className="text-sm text-[#6B7280]">
              No administrative activities logged yet.
            </p>
          ) : (
            <div className="divide-y divide-[#1E222B]">
              {logs.slice(0, 10).map((log) => (
                <div
                  key={log.id}
                  className="py-2.5 flex flex-col sm:flex-row sm:items-center justify-between gap-1"
                >
                  <div>
                    <p className="text-xs font-semibold text-[#C084FC]">
                      {log.action}
                    </p>
                    <p className="text-xs text-[#D1D5DB] mt-0.5">
                      {log.details}
                    </p>
                  </div>
                  <span className="text-[11px] font-mono text-[#6B7280] shrink-0">
                    {formatDateTime(log.timestamp)}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Modals */}
      {activeModal === "logs" && (
        <Modal
          title="Admin Activity Logs"
          onClose={() => setActiveModal(null)}
        >
          <div className="max-h-96 overflow-y-auto divide-y divide-[#1E222B]">
            {logs.length === 0 ? (
              <p className="text-xs text-[#6B7280]">
                No administrative activities logged yet.
              </p>
            ) : (
              logs.map((log) => (
                <div key={log.id} className="py-2.5">
                  <p className="text-xs font-semibold text-[#C084FC]">
                    {log.action}
                  </p>
                  <p className="text-xs text-[#D1D5DB] mt-0.5">{log.details}</p>
                  <p className="text-[10px] font-mono text-[#6B7280] mt-1">
                    {formatDateTime(log.timestamp)}
                  </p>
                </div>
              ))
            )}
          </div>
        </Modal>
      )}

      {activeModal === "abuse" && (
        <Modal title="Abuse Reports" onClose={() => setActiveModal(null)}>
          <div className="space-y-3 text-xs">
            <p className="text-[#9CA3AF]">
              Unreviewed Reports ({abuseCount})
            </p>
            {abuseCount === 0 ? (
              <p className="text-[#6B7280]">
                No pending abuse reports found. The system is clean!
              </p>
            ) : (
              <div className="bg-[#090A0D] border border-[#1E222B] rounded-lg p-3 space-y-2">
                <p className="text-white font-medium">
                  Report #1: Fraudulent discount tags
                </p>
                <p className="text-[#9CA3AF]">
                  Reported against Vendor: Aster&apos;s Kitchen
                </p>
                <button
                  onClick={async () => {
                    await logAdminActivity(
                      user?.userId || "admin",
                      "Abuse Report Resolved",
                      "Resolved fraud report against Aster's Kitchen"
                    );
                    setActiveModal(null);
                    flash("Abuse report resolved.");
                  }}
                  className="px-3 py-1.5 rounded-lg bg-[#EF4444] text-white font-medium cursor-pointer"
                >
                  Resolve & Flag Vendor
                </button>
              </div>
            )}
          </div>
        </Modal>
      )}

      {activeModal === "commission" && (
        <Modal
          title="Update Commission Rate"
          onClose={() => setActiveModal(null)}
        >
          <form onSubmit={handleSaveCommission} className="space-y-4">
            <div>
              <label className="block text-xs text-[#9CA3AF] mb-1.5">
                Rate (%)
              </label>
              <input
                type="number"
                min={0}
                max={100}
                value={rateInput}
                onChange={(e) => setRateInput(e.target.value)}
                className="w-full bg-[#090A0D] border border-[#232732] rounded-lg px-3 py-2 text-sm text-white font-mono"
              />
            </div>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setActiveModal(null)}
                className="px-3 py-1.5 rounded-lg border border-[#232732] text-xs text-[#9CA3AF] cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={saving}
                className="px-4 py-1.5 rounded-lg bg-[#22C55E] text-xs font-medium text-white cursor-pointer"
              >
                Save
              </button>
            </div>
          </form>
        </Modal>
      )}

      {activeModal === "payouts" && (
        <Modal
          title="Vendor Payout Transfers"
          onClose={() => setActiveModal(null)}
        >
          <div className="space-y-3 text-xs">
            <p className="text-[#9CA3AF]">
              Pending Bank/Mobile Money Settlements:
            </p>
            <div className="bg-[#090A0D] border border-[#1E222B] rounded-lg p-3 space-y-1">
              <p className="text-white font-semibold">Vendor: Habesha Bites</p>
              <p className="text-[#D1D5DB]">Pending Payout: ETB 12,450.00</p>
              <p className="text-[#6B7280] font-mono">
                CBE Birr: +251 912 345 678
              </p>
            </div>
            <button
              onClick={async () => {
                await logAdminActivity(
                  user?.userId || "admin",
                  "Payout Transferred",
                  "Settled ETB 12,450.00 to Habesha Bites via CBE Birr."
                );
                setActiveModal(null);
                flash("Payout settlement processed successfully!");
              }}
              className="w-full py-2 rounded-lg bg-[#22C55E] text-white font-medium cursor-pointer"
            >
              Mark as Transferred
            </button>
          </div>
        </Modal>
      )}

      {activeModal === "promotions" && (
        <Modal
          title="Promotional Engine"
          onClose={() => setActiveModal(null)}
        >
          <div className="space-y-4 text-xs">
            <div className="flex items-center justify-between bg-[#090A0D] border border-[#1E222B] rounded-lg p-3">
              <span className="text-white">
                Global Platform Discount (10% OFF)
              </span>
              <button
                onClick={async () => {
                  const next = !promoEnabled;
                  setPromoEnabled(next);
                  await logAdminActivity(
                    user?.userId || "admin",
                    "Promotion Toggle",
                    "Toggled global platform discount"
                  );
                  flash("Global platform promo updated.");
                }}
                className={`px-3 py-1 rounded-md font-medium cursor-pointer ${
                  promoEnabled
                    ? "bg-[#22C55E]/20 text-[#4ADE80]"
                    : "bg-[#181B22] text-[#9CA3AF]"
                }`}
              >
                {promoEnabled ? "Enabled" : "Disabled"}
              </button>
            </div>
          </div>
        </Modal>
      )}

      {activeModal === "broadcast" && (
        <Modal
          title="Send Push Broadcast Alert"
          onClose={() => setActiveModal(null)}
        >
          <form onSubmit={handleSendBroadcast} className="space-y-4">
            <textarea
              rows={3}
              value={broadcastMessage}
              onChange={(e) => setBroadcastMessage(e.target.value)}
              placeholder="Broadcast Message"
              className="w-full bg-[#090A0D] border border-[#232732] rounded-lg p-3 text-sm text-white"
              required
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setActiveModal(null)}
                className="px-3 py-1.5 rounded-lg border border-[#232732] text-xs text-[#9CA3AF] cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={saving || !broadcastMessage.trim()}
                className="px-4 py-1.5 rounded-lg bg-[#673AB7] text-xs font-medium text-white cursor-pointer"
              >
                Send Broadcast
              </button>
            </div>
          </form>
        </Modal>
      )}

      {activeModal === "geofencing" && (
        <Modal
          title="Geofencing Delivery Zones"
          onClose={() => setActiveModal(null)}
        >
          <div className="space-y-4 text-xs">
            <p className="text-[#9CA3AF]">Core Delivery Zone: Addis Ababa</p>
            <div>
              <label className="block text-[#9CA3AF] mb-1.5">
                Delivery Radius Limit (km)
              </label>
              <input
                type="number"
                value={zoneRadius}
                onChange={(e) => setZoneRadius(e.target.value)}
                className="w-full bg-[#090A0D] border border-[#232732] rounded-lg px-3 py-2 text-sm text-white font-mono"
              />
            </div>
            <div className="flex justify-end gap-2">
              <button
                onClick={() => setActiveModal(null)}
                className="px-3 py-1.5 rounded-lg border border-[#232732] text-[#9CA3AF] cursor-pointer"
              >
                Cancel
              </button>
              <button
                onClick={async () => {
                  await logAdminActivity(
                    user?.userId || "admin",
                    "Geofencing Radius Changed",
                    `Updated Addis Ababa delivery limit to ${zoneRadius} km`
                  );
                  setActiveModal(null);
                  flash("Geofencing limits updated!");
                }}
                className="px-4 py-1.5 rounded-lg bg-[#22C55E] text-white font-medium cursor-pointer"
              >
                Apply
              </button>
            </div>
          </div>
        </Modal>
      )}
    </Layout>
  );
}

function ControlRow({
  icon,
  title,
  subtitle,
  titleClass = "text-white",
  onClick,
  disabled,
}: {
  icon: React.ReactNode;
  title: string;
  subtitle: string;
  titleClass?: string;
  onClick: () => void;
  disabled?: boolean;
}) {
  return (
    <button
      type="button"
      disabled={disabled}
      onClick={onClick}
      className="w-full flex items-center justify-between p-4 hover:bg-[#161920] transition-colors text-left cursor-pointer disabled:opacity-50"
    >
      <div className="flex items-center gap-3 min-w-0">
        <div className="h-9 w-9 rounded-full bg-[#181B22] border border-[#232732] flex items-center justify-center shrink-0">
          {icon}
        </div>
        <div className="min-w-0">
          <p className={`text-sm font-medium truncate ${titleClass}`}>
            {title}
          </p>
          <p className="text-xs text-[#6B7280] truncate">{subtitle}</p>
        </div>
      </div>
      <ChevronRight className="h-4 w-4 text-[#4B5563] shrink-0" />
    </button>
  );
}

function Modal({
  title,
  onClose,
  children,
}: {
  title: string;
  onClose: () => void;
  children: React.ReactNode;
}) {
  return (
    <div className="fixed inset-0 z-50 bg-black/75 flex items-center justify-center p-4">
      <div className="w-full max-w-md bg-[#111318] border border-[#232732] rounded-xl p-5 space-y-4">
        <div className="flex items-center justify-between">
          <h3 className="text-sm font-semibold text-white">{title}</h3>
          <button
            onClick={onClose}
            className="p-1 text-[#9CA3AF] hover:text-white cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}
