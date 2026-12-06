"use client";

import React, { useEffect, useMemo, useState } from "react";
import { X, Send } from "lucide-react";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import {
  observeAllFeedback,
  observeAllTickets,
  observeTicketResponses,
  sendTicketResponse,
  updateTicketStatus,
} from "@/services/supportService";
import { useAuth } from "@/hooks/useAuth";
import { formatDateTime } from "@/lib/format";
import type {
  Feedback,
  SupportTicket,
  TicketResponse,
  TicketStatus,
} from "@/types/admin";

const TICKET_STATUSES: TicketStatus[] = [
  "OPEN",
  "IN_PROGRESS",
  "RESOLVED",
  "CLOSED",
];

export default function SupportPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState<"TICKETS" | "FEEDBACK">("TICKETS");
  const [tickets, setTickets] = useState<SupportTicket[]>([]);
  const [feedbackList, setFeedbackList] = useState<Feedback[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<TicketStatus | "ALL">("ALL");

  const [selectedTicket, setSelectedTicket] = useState<SupportTicket | null>(
    null
  );
  const [responses, setResponses] = useState<TicketResponse[]>([]);
  const [replyText, setReplyText] = useState("");
  const [sending, setSending] = useState(false);

  useEffect(() => {
    const unsubTickets = observeAllTickets(
      (list) => {
        setTickets(list);
        setLoading(false);
      },
      (msg) => {
        setError(msg);
        setLoading(false);
      }
    );
    const unsubFeedback = observeAllFeedback(
      (list) => setFeedbackList(list),
      (msg) => setError(msg)
    );
    return () => {
      unsubTickets();
      unsubFeedback();
    };
  }, []);

  useEffect(() => {
    if (!selectedTicket) {
      setResponses([]);
      return;
    }
    const unsub = observeTicketResponses(
      selectedTicket.ticketId,
      setResponses
    );
    return () => unsub();
  }, [selectedTicket]);

  const filteredTickets = useMemo(() => {
    if (statusFilter === "ALL") return tickets;
    return tickets.filter((t) => t.status === statusFilter);
  }, [tickets, statusFilter]);

  const activeTicket = useMemo(() => {
    if (!selectedTicket) return null;
    return (
      tickets.find((t) => t.ticketId === selectedTicket.ticketId) ||
      selectedTicket
    );
  }, [tickets, selectedTicket]);

  const handleStatusChange = async (ticketId: string, status: TicketStatus) => {
    try {
      await updateTicketStatus(ticketId, status);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to update ticket status."
      );
    }
  };

  const handleSendReply = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeTicket || !user || !replyText.trim()) return;
    setSending(true);
    try {
      await sendTicketResponse(
        activeTicket.ticketId,
        user.userId,
        user.displayName || "Admin",
        replyText
      );
      setReplyText("");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to send reply.");
    } finally {
      setSending(false);
    }
  };

  return (
    <Layout
      title="Support & Feedback"
      subtitle="Resolve user tickets and monitor platform ratings"
    >
      <div className="space-y-4">
        <div className="flex items-center gap-2 border-b border-zinc-200 dark:border-[#1E222B] pb-3">
          <button
            onClick={() => setTab("TICKETS")}
            className={`px-3 py-1.5 rounded-lg text-xs font-medium cursor-pointer ${
              tab === "TICKETS"
                ? "bg-[#161515] text-[#F59A08] dark:bg-[#F59A08] dark:text-black"
                : "bg-white text-zinc-600 border border-zinc-200 dark:bg-[#111318] dark:text-[#9CA3AF] dark:border-[#1E222B]"
            }`}
          >
            Support Tickets ({tickets.length})
          </button>
          <button
            onClick={() => setTab("FEEDBACK")}
            className={`px-3 py-1.5 rounded-lg text-xs font-medium cursor-pointer ${
              tab === "FEEDBACK"
                ? "bg-[#161515] text-[#F59A08] dark:bg-[#F59A08] dark:text-black"
                : "bg-white text-zinc-600 border border-zinc-200 dark:bg-[#111318] dark:text-[#9CA3AF] dark:border-[#1E222B]"
            }`}
          >
            Platform Feedback ({feedbackList.length})
          </button>
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
            {error}
          </div>
        )}

        {tab === "TICKETS" ? (
          <div className="space-y-4">
            <div className="flex items-center gap-1.5 flex-wrap">
              {(["ALL", ...TICKET_STATUSES] as const).map((s) => (
                <button
                  key={s}
                  onClick={() => setStatusFilter(s)}
                  className={`px-2.5 py-1 rounded-md text-xs font-mono border cursor-pointer ${
                    statusFilter === s
                      ? "bg-amber-50 text-zinc-900 border-[#F59A08] dark:bg-[#181B22] dark:text-white dark:border-[#F59A08]"
                      : "bg-white text-zinc-600 border-zinc-200 dark:bg-[#111318] dark:text-[#9CA3AF] dark:border-[#1E222B]"
                  }`}
                >
                  {s}
                </button>
              ))}
            </div>

            {loading ? (
              <div className="h-48 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse" />
            ) : filteredTickets.length === 0 ? (
              <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-10 text-center">
                <p className="text-sm text-zinc-500 dark:text-[#6B7280]">
                  No tickets found.
                </p>
              </div>
            ) : (
              <div className="space-y-3">
                {filteredTickets.map((t) => (
                  <div
                    key={t.ticketId}
                    onClick={() => setSelectedTicket(t)}
                    className="bg-white hover:border-zinc-300 dark:bg-[#111318] dark:hover:border-[#2C3240] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 cursor-pointer transition-colors shadow-xs dark:shadow-none"
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div>
                        <div className="flex items-center gap-2">
                          <span className="text-sm font-medium text-zinc-900 dark:text-white">
                            {t.userName || t.userId}
                          </span>
                          <StatusBadge label={t.category} tone="neutral" />
                        </div>
                        <p className="text-sm text-zinc-700 dark:text-[#D1D5DB] mt-1.5">
                          {t.message}
                        </p>
                      </div>
                      <StatusBadge label={t.status} />
                    </div>
                    <p className="text-[11px] text-zinc-500 dark:text-[#6B7280] mt-3">
                      {formatDateTime(t.createdAt)}
                      {t.relatedOrderId
                        ? ` · Order #${t.relatedOrderId.slice(-6)}`
                        : ""}
                    </p>
                  </div>
                ))}
              </div>
            )}
          </div>
        ) : feedbackList.length === 0 ? (
          <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-10 text-center">
            <p className="text-sm text-zinc-500 dark:text-[#6B7280]">
              No platform feedback yet.
            </p>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {feedbackList.map((f) => (
              <div
                key={f.feedbackId}
                className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-4 space-y-2 shadow-xs dark:shadow-none"
              >
                <div className="flex items-center justify-between">
                  <span className="text-sm font-medium text-zinc-900 dark:text-white">
                    {f.userName || "Customer"}
                  </span>
                  <span className="font-mono text-xs text-[#F59A08] font-semibold">
                    {f.rating} / 5
                  </span>
                </div>
                {f.vendorName && (
                  <p className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
                    Vendor: {f.vendorName}
                  </p>
                )}
                <p className="text-sm text-zinc-700 dark:text-[#D1D5DB]">
                  {f.comment || "—"}
                </p>
                <p className="text-[11px] text-zinc-400 dark:text-[#6B7280]">
                  {formatDateTime(f.createdAt)}
                </p>
              </div>
            ))}
          </div>
        )}
      </div>

      {activeTicket && (
        <div className="fixed inset-0 z-50 bg-black/50 flex justify-end">
          <div className="w-full max-w-lg bg-white dark:bg-[#111318] border-l border-zinc-200 dark:border-[#232732] p-5 flex flex-col h-full space-y-4 shadow-2xl">
            <div className="flex items-start justify-between gap-3">
              <div>
                <h3 className="text-base font-semibold text-zinc-900 dark:text-white">
                  Ticket · {activeTicket.userName}
                </h3>
                <p className="text-xs text-zinc-500 dark:text-[#6B7280] mt-0.5">
                  Category: {activeTicket.category}
                </p>
              </div>
              <button
                onClick={() => setSelectedTicket(null)}
                className="p-1 text-zinc-500 dark:text-[#9CA3AF] hover:text-zinc-900 dark:hover:text-white cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="bg-zinc-50 dark:bg-[#090A0D] border border-zinc-200 dark:border-[#1E222B] rounded-lg p-3 text-sm text-zinc-800 dark:text-[#E5E7EB]">
              {activeTicket.message}
            </div>

            <div className="flex items-center gap-1.5 flex-wrap">
              <span className="text-xs text-zinc-500 dark:text-[#6B7280] mr-1">
                Status:
              </span>
              {TICKET_STATUSES.map((s) => (
                <button
                  key={s}
                  onClick={() => handleStatusChange(activeTicket.ticketId, s)}
                  className={`px-2 py-1 rounded text-[11px] font-mono border cursor-pointer ${
                    activeTicket.status === s
                      ? "bg-[#161515] text-[#F59A08] border-[#161515] dark:bg-[#F59A08] dark:text-black dark:border-[#F59A08]"
                      : "bg-white text-zinc-600 border-zinc-200 dark:bg-[#090A0D] dark:text-[#9CA3AF] dark:border-[#232732]"
                  }`}
                >
                  {s}
                </button>
              ))}
            </div>

            <div className="flex-1 overflow-y-auto space-y-2 border-t border-b border-zinc-200 dark:border-[#1E222B] py-3">
              {responses.length === 0 ? (
                <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
                  No responses yet.
                </p>
              ) : (
                responses.map((r) => {
                  const isMe = r.senderId === user?.userId;
                  return (
                    <div
                      key={r.responseId}
                      className={`flex ${
                        isMe ? "justify-end" : "justify-start"
                      }`}
                    >
                      <div
                        className={`max-w-[80%] rounded-lg px-3 py-2 text-xs ${
                          isMe
                            ? "bg-amber-50 border border-amber-200 text-zinc-900 dark:bg-[#F59A08]/20 dark:border-[#F59A08]/30 dark:text-white"
                            : "bg-zinc-100 border border-zinc-200 text-zinc-800 dark:bg-[#181B22] dark:border-[#232732] dark:text-[#E5E7EB]"
                        }`}
                      >
                        <p className="font-semibold text-[11px] mb-0.5">
                          {r.senderName}
                        </p>
                        <p>{r.message}</p>
                      </div>
                    </div>
                  );
                })
              )}
            </div>

            <form onSubmit={handleSendReply} className="flex gap-2">
              <input
                type="text"
                value={replyText}
                onChange={(e) => setReplyText(e.target.value)}
                placeholder="Write a response..."
                className="flex-1 bg-zinc-50 dark:bg-[#090A0D] border border-zinc-200 dark:border-[#232732] focus:border-[#F59A08] focus:outline-none rounded-lg px-3 py-2 text-sm text-zinc-900 dark:text-white"
              />
              <button
                type="submit"
                disabled={sending || !replyText.trim()}
                className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-[#161515] text-[#F59A08] dark:bg-[#F59A08] dark:text-black disabled:opacity-50 text-xs font-semibold cursor-pointer"
              >
                <Send className="h-3.5 w-3.5" />
                Send
              </button>
            </form>
          </div>
        </div>
      )}
    </Layout>
  );
}
