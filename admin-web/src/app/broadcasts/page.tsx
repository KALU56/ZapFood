"use client";

import React, { useEffect, useState } from "react";
import { Megaphone } from "lucide-react";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import {
  logAdminActivity,
  observeBroadcasts,
  sendBroadcast,
} from "@/services/adminService";
import { useAuth } from "@/hooks/useAuth";
import { formatDateTime } from "@/lib/format";
import type { SystemBroadcast } from "@/types/admin";

export default function BroadcastsPage() {
  const { user } = useAuth();
  const [broadcasts, setBroadcasts] = useState<SystemBroadcast[]>([]);
  const [message, setMessage] = useState("");
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  useEffect(() => {
    const unsub = observeBroadcasts(setBroadcasts);
    return () => unsub();
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!message.trim()) return;
    setSending(true);
    setError(null);
    try {
      await sendBroadcast(message, user?.userId || "admin");
      await logAdminActivity(
        user?.userId || "admin",
        "Broadcast Sent",
        `Broadcast message: '${message.trim()}'`
      );
      setMessage("");
      setNotice("Broadcast published to Firestore.");
      setTimeout(() => setNotice(null), 4000);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to publish broadcast."
      );
    } finally {
      setSending(false);
    }
  };

  return (
    <Layout
      title="System Broadcasts"
      subtitle="Publish announcements shown in real time on Customer & Vendor apps"
    >
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <form
          onSubmit={handleSubmit}
          className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-5 space-y-4 h-fit shadow-xs dark:shadow-none"
        >
          <div className="flex items-center gap-2">
            <Megaphone className="h-4 w-4 text-[#F59A08]" />
            <h2 className="text-sm font-semibold text-zinc-900 dark:text-white">
              New Broadcast
            </h2>
          </div>

          {error && (
            <div className="p-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
              {error}
            </div>
          )}
          {notice && (
            <div className="p-3 rounded-lg bg-emerald-50 dark:bg-[#22C55E]/10 border border-emerald-200 dark:border-[#22C55E]/25 text-xs text-emerald-700 dark:text-[#4ADE80]">
              {notice}
            </div>
          )}

          <textarea
            rows={4}
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            placeholder="Write an announcement for all users..."
            className="w-full bg-zinc-50 dark:bg-[#090A0D] border border-zinc-200 dark:border-[#232732] focus:border-[#F59A08] focus:outline-none rounded-lg p-3 text-sm text-zinc-900 dark:text-white placeholder:text-zinc-400"
            required
          />

          <button
            type="submit"
            disabled={sending || !message.trim()}
            className="w-full bg-[#161515] hover:bg-black text-[#F59A08] dark:bg-[#F59A08] dark:hover:bg-[#E08A00] dark:text-black disabled:opacity-50 text-xs font-semibold py-2.5 rounded-lg transition-colors cursor-pointer"
          >
            {sending ? "Publishing..." : "Publish Broadcast"}
          </button>
        </form>

        <div className="lg:col-span-2 space-y-3">
          <h2 className="text-sm font-semibold text-zinc-900 dark:text-white">
            Recent Broadcasts
          </h2>
          {broadcasts.length === 0 ? (
            <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-10 text-center">
              <p className="text-sm text-zinc-500 dark:text-[#6B7280]">
                No broadcasts sent yet.
              </p>
            </div>
          ) : (
            broadcasts.map((b) => (
              <div
                key={b.id}
                className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 flex items-start justify-between gap-4 shadow-xs dark:shadow-none"
              >
                <div>
                  <p className="text-sm text-zinc-900 dark:text-white">
                    {b.message}
                  </p>
                  <p className="text-xs text-zinc-500 dark:text-[#6B7280] mt-1.5">
                    {formatDateTime(b.timestamp)} · Sender: {b.senderId}
                  </p>
                </div>
                <StatusBadge
                  label={b.active ? "ACTIVE" : "INACTIVE"}
                  tone={b.active ? "green" : "neutral"}
                />
              </div>
            ))
          )}
        </div>
      </div>
    </Layout>
  );
}
