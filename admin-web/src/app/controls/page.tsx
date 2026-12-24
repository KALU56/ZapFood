"use client";

import React, { useEffect, useState } from "react";
import { Database, Percent, Shield, Wrench, X } from "lucide-react";
import { Layout } from "@/components/Layout";
import {
  logAdminActivity,
  observeAdminLogs,
  observeBillingConfig,
  observeLastBackupTime,
  observeSystemConfig,
  saveBillingConfig,
  triggerBackup,
  updateSystemConfig,
} from "@/services/adminService";
import { useAuth } from "@/hooks/useAuth";
import { formatDateTime, formatTimeAgo } from "@/lib/format";
import type { AdminLog, BillingConfig, SystemConfig } from "@/types/admin";

export default function ControlsPage() {
  const { user } = useAuth();
  const [config, setConfig] = useState<SystemConfig>({
    commissionRate: 0.15,
    maintenanceMode: false,
  });
  const [billing, setBilling] = useState<BillingConfig>({
    feeRate: 0.02,
    accountType: "Telebirr",
    accountNumber: "",
    accountName: "",
  });
  const [feePercentInput, setFeePercentInput] = useState("2");
  const [logs, setLogs] = useState<AdminLog[]>([]);
  const [lastBackupTime, setLastBackupTime] = useState(0);
  const [showBillingModal, setShowBillingModal] = useState(false);
  const [saving, setSaving] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const unsubConfig = observeSystemConfig(setConfig);
    const unsubBilling = observeBillingConfig((b) => {
      setBilling(b);
      setFeePercentInput(String(Math.round(b.feeRate * 10000) / 100));
    });
    const unsubLogs = observeAdminLogs(setLogs);
    const unsubBackup = observeLastBackupTime(setLastBackupTime);
    return () => {
      unsubConfig();
      unsubBilling();
      unsubLogs();
      unsubBackup();
    };
  }, []);

  const flash = (msg: string) => {
    setNotice(msg);
    setTimeout(() => setNotice(null), 4000);
  };

  const handleSaveBilling = async (e: React.FormEvent) => {
    e.preventDefault();
    const pct = Number.parseFloat(feePercentInput);
    if (Number.isNaN(pct) || pct < 0 || pct > 100) {
      setError("Platform fee must be between 0% and 100%.");
      return;
    }
    if (!billing.accountNumber.trim() || !billing.accountName.trim()) {
      setError("Enter both admin receiving account number and account name.");
      return;
    }
    setSaving(true);
    setError(null);
    try {
      const next: BillingConfig = {
        feeRate: pct / 100,
        accountType: billing.accountType.trim() || "Telebirr",
        accountNumber: billing.accountNumber.trim(),
        accountName: billing.accountName.trim(),
      };
      await saveBillingConfig(next);
      await logAdminActivity(
        user?.userId || "admin",
        "Platform Billing Updated",
        `Fee ${pct}% -> ${next.accountType} ${next.accountNumber} (${next.accountName})`
      );
      setShowBillingModal(false);
      flash("Platform billing account saved.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to save billing config.");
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
        "Maintenance Mode",
        `Maintenance mode ${next ? "enabled" : "disabled"}`
      );
      flash(`Maintenance mode ${next ? "enabled" : "disabled"}.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to toggle maintenance mode.");
    } finally {
      setSaving(false);
    }
  };

  const handleBackup = async () => {
    setSaving(true);
    setError(null);
    try {
      await triggerBackup(user?.userId || "admin");
      flash("Backup snapshot recorded.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to trigger backup.");
    } finally {
      setSaving(false);
    }
  };

  const feePct = Math.round(billing.feeRate * 10000) / 100;

  return (
    <Layout title="Control Center">
      <div className="space-y-6 max-w-4xl">
        {notice && (
          <div className="px-4 py-2.5 rounded-lg bg-emerald-500/10 border border-emerald-500/30 text-xs text-emerald-600 dark:text-emerald-400">
            {notice}
          </div>
        )}
        {error && (
          <div className="px-4 py-3 rounded-lg bg-zf-error/10 border border-zf-error/30 text-xs text-zf-error">
            {error}
          </div>
        )}

        <div className="bg-zf-card border border-zf-border rounded-xl divide-y divide-zf-border">
          <button
            type="button"
            onClick={() => setShowBillingModal(true)}
            className="w-full flex items-center justify-between p-4 text-left hover:bg-zf-elevated transition-colors cursor-pointer"
          >
            <div className="flex items-center gap-3">
              <Percent className="h-4 w-4 text-zf-primary shrink-0" />
              <div>
                <p className="text-sm font-medium text-zf-text">
                  Platform Fee Account ({feePct}%)
                </p>
                <p className="text-xs text-zf-muted">
                  {billing.accountNumber
                    ? `${billing.accountType} · ${billing.accountNumber} (${billing.accountName})`
                    : "Configure admin receiving account"}
                </p>
              </div>
            </div>
            <span className="text-xs font-medium text-zf-primary">Edit</span>
          </button>

          <div className="flex items-center justify-between p-4">
            <div className="flex items-center gap-3">
              <Wrench
                className={`h-4 w-4 shrink-0 ${
                  config.maintenanceMode ? "text-zf-warning" : "text-zf-muted"
                }`}
              />
              <div>
                <p className="text-sm font-medium text-zf-text">Maintenance Mode</p>
                <p className="text-xs text-zf-muted">
                  {config.maintenanceMode ? "System is in maintenance" : "System is online"}
                </p>
              </div>
            </div>
            <button
              type="button"
              disabled={saving}
              onClick={handleToggleMaintenance}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors cursor-pointer disabled:opacity-50 ${
                config.maintenanceMode
                  ? "bg-zf-warning/15 text-zf-warning border-zf-warning/40"
                  : "bg-zf-card text-zf-text border-zf-border hover:bg-zf-elevated"
              }`}
            >
              {config.maintenanceMode ? "Disable" : "Enable"}
            </button>
          </div>

          <div className="flex items-center justify-between p-4">
            <div className="flex items-center gap-3">
              <Database className="h-4 w-4 text-zf-muted shrink-0" />
              <div>
                <p className="text-sm font-medium text-zf-text">Data Backup</p>
                <p className="text-xs text-zf-muted">
                  {lastBackupTime > 0
                    ? `Last backup ${formatTimeAgo(lastBackupTime)}`
                    : "No backup recorded yet"}
                </p>
              </div>
            </div>
            <button
              type="button"
              disabled={saving}
              onClick={handleBackup}
              className="px-3 py-1.5 rounded-lg text-xs font-medium border border-zf-border bg-zf-card text-zf-text hover:bg-zf-elevated transition-colors cursor-pointer disabled:opacity-50"
            >
              Run Backup
            </button>
          </div>
        </div>

        <div className="bg-zf-card border border-zf-border rounded-xl overflow-hidden">
          <div className="px-4 py-3 border-b border-zf-border flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Shield className="h-4 w-4 text-zf-muted" />
              <h2 className="text-sm font-semibold text-zf-text">Admin Activity Logs</h2>
            </div>
            <span className="text-xs text-zf-muted font-mono">{logs.length}</span>
          </div>
          {logs.length === 0 ? (
            <p className="p-6 text-center text-xs text-zf-muted">No activity logs yet.</p>
          ) : (
            <div className="divide-y divide-zf-border">
              {logs.slice(0, 10).map((log) => (
                <div key={log.id} className="px-4 py-3 flex items-center justify-between gap-4 text-xs">
                  <div className="min-w-0">
                    <p className="font-medium text-zf-text">{log.action}</p>
                    <p className="text-zf-secondary-text truncate">{log.details}</p>
                  </div>
                  <span className="text-zf-muted font-mono shrink-0">
                    {formatDateTime(log.timestamp)}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {showBillingModal && (
        <div className="fixed inset-0 z-50 bg-black/60 flex items-center justify-center p-4">
          <div className="w-full max-w-md bg-zf-card border border-zf-border rounded-xl p-5 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-semibold text-zf-text">
                Platform Billing Account
              </h3>
              <button
                type="button"
                onClick={() => setShowBillingModal(false)}
                className="text-zf-muted hover:text-zf-text cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <form onSubmit={handleSaveBilling} className="space-y-3 text-xs">
              <div>
                <label className="block text-zf-secondary-text mb-1">
                  Monthly Fee Rate (%)
                </label>
                <input
                  type="number"
                  step="0.1"
                  min="0"
                  max="100"
                  value={feePercentInput}
                  onChange={(e) => setFeePercentInput(e.target.value)}
                  className="w-full bg-zf-background-secondary border border-zf-border rounded-lg px-3 py-2 text-sm text-zf-text"
                />
              </div>
              <div>
                <label className="block text-zf-secondary-text mb-1">
                  Account Type (e.g. Telebirr, CBE)
                </label>
                <input
                  type="text"
                  value={billing.accountType}
                  onChange={(e) =>
                    setBilling((b) => ({ ...b, accountType: e.target.value }))
                  }
                  className="w-full bg-zf-background-secondary border border-zf-border rounded-lg px-3 py-2 text-sm text-zf-text"
                />
              </div>
              <div>
                <label className="block text-zf-secondary-text mb-1">
                  Admin Account Number
                </label>
                <input
                  type="text"
                  value={billing.accountNumber}
                  onChange={(e) =>
                    setBilling((b) => ({ ...b, accountNumber: e.target.value }))
                  }
                  placeholder="e.g. 0911223344 or 1000..."
                  className="w-full bg-zf-background-secondary border border-zf-border rounded-lg px-3 py-2 text-sm text-zf-text"
                />
              </div>
              <div>
                <label className="block text-zf-secondary-text mb-1">
                  Account Holder Name
                </label>
                <input
                  type="text"
                  value={billing.accountName}
                  onChange={(e) =>
                    setBilling((b) => ({ ...b, accountName: e.target.value }))
                  }
                  placeholder="e.g. ZapFood Platform"
                  className="w-full bg-zf-background-secondary border border-zf-border rounded-lg px-3 py-2 text-sm text-zf-text"
                />
              </div>
              <button
                type="submit"
                disabled={saving}
                className="w-full py-2 rounded-lg bg-zf-primary text-white font-semibold disabled:opacity-50 cursor-pointer"
              >
                {saving ? "Saving..." : "Save Billing Account"}
              </button>
            </form>
          </div>
        </div>
      )}
    </Layout>
  );
}
