"use client";

import React, { useEffect, useMemo, useState } from "react";
import { Send, MessageSquare } from "lucide-react";
import { Layout } from "@/components/Layout";
import { StatusBadge } from "@/components/StatusBadge";
import { Toast } from "@/components/Toast";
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

  const [selectedTicketId, setSelectedTicketId] = useState<string | null>(null);
  const [responses, setResponses] = useState<TicketResponse[]>([]);
  const [replyText, setReplyText] = useState("");
  const [sending, setSending] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  useEffect(() => {
    const unsubTickets = observeAllTickets(
      (list) => {
        setTickets(list);
        setLoading(false);
        setSelectedTicketId((prev) => prev ?? list[0]?.ticketId ?? null);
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

  const filteredTickets = useMemo(() => {
    if (statusFilter === "ALL") return tickets;
    return tickets.filter((t) => t.status === statusFilter);
  }, [tickets, statusFilter]);

  const activeTicket = useMemo(() => {
    if (!selectedTicketId) return null;
    return tickets.find((t) => t.ticketId === selectedTicketId) || null;
  }, [tickets, selectedTicketId]);

  useEffect(() => {
    if (!activeTicket) {
      setResponses([]);
      return;
    }
    const unsub = observeTicketResponses(activeTicket.ticketId, setResponses);
    return () => unsub();
  }, [activeTicket]);

  const handleStatusChange = async (ticketId: string, status: TicketStatus) => {
    try {
      await updateTicketStatus(ticketId, status);
      setToast(`Ticket marked ${status}.`);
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
        <div className="flex items-center justify-between flex-wrap gap-3 border-b border-zinc-200 dark:border-[#1E222B] pb-3">
          <div className="flex items-center gap-2">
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

          {tab === "TICKETS" && (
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
          )}
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
            {error}
          </div>
        )}

        {tab === "TICKETS" ? (
          loading ? (
            <div className="h-64 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse" />
          ) : filteredTickets.length === 0 ? (
            <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-10 text-center">
              <p className="text-sm text-zinc-500 dark:text-[#6B7280]">
                No tickets found.
              </p>
            </div>
          ) : (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-start">
              {/* Left: Ticket List */}
              <div className="lg:col-span-5 space-y-2.5 max-h-[calc(100vh-220px)] overflow-y-auto pr-1">
                {filteredTickets.map((t) => {
                  const selected = activeTicket?.ticketId === t.ticketId;
                  return (
                    <div
                      key={t.ticketId}
                      onClick={() => setSelectedTicketId(t.ticketId)}
                      className={`bg-white dark:bg-[#111318] border rounded-xl p-4 cursor-pointer transition-colors ${
                        selected
                          ? "border-[#F59A08] ring-1 ring-[#F59A08]/30"
                          : "border-zinc-200 dark:border-[#1E222B] hover:border-zinc-300 dark:hover:border-[#2C3240]"
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="flex items-center gap-2 min-w-0">
                          <span className="text-sm font-medium text-zinc-900 dark:text-white truncate">
                            {t.userName || t.userId}
                          </span>
                          <StatusBadge label={t.category} tone="neutral" />
                        </div>
                        <StatusBadge label={t.status} />
                      </div>
                      <p className="text-xs text-zinc-600 dark:text-[#D1D5DB] mt-2 line-clamp-2">
                        {t.message}
                      </p>
                      <p className="text-[11px] text-zinc-400 dark:text-[#6B7280] mt-2">
                        {formatDateTime(t.createdAt)}
                        {t.relatedOrderId
                          ? ` · Order #${t.relatedOrderId.slice(-6)}`
                          : ""}
                      </p>
                    </div>
                  );
                })}
              </div>

              {/* Right: Live Thread Pane */}
              <div className="lg:col-span-7 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-5 flex flex-col min-h-[460px] max-h-[calc(100vh-220px)] shadow-xs dark:shadow-none">
                {activeTicket ? (
                  <>
                    <div className="flex flex-wrap items-start justify-between gap-3 pb-3 border-b border-zinc-200 dark:border-[#1E222B]">
                      <div>
                        <h3 className="text-sm font-semibold text-zinc-900 dark:text-white">
                          {activeTicket.userName || activeTicket.userId}
                        </h3>
                        <p className="text-xs text-zinc-500 dark:text-[#6B7280] mt-0.5">
                          {activeTicket.category} ·{" "}
                          {formatDateTime(activeTicket.createdAt)}
                        </p>
                      </div>
                      <div className="flex items-center gap-1.5 flex-wrap">
                        {TICKET_STATUSES.map((s) => (
                          <button
                            key={s}
                            onClick={() =>
                              handleStatusChange(activeTicket.ticketId, s)
                            }
                            className={`px-2 py-1 rounded text-[11px] font-mono border cursor-pointer ${
                              activeTicket.status === s
                                ? "bg-[#161515] text-[#F59A08] border-[#161515] dark:bg-[#F59A08] dark:text-black dark:border-[#F59A08]"
                                : "bg-zinc-50 text-zinc-600 border-zinc-200 dark:bg-[#090A0D] dark:text-[#9CA3AF] dark:border-[#232732]"
                            }`}
                          >
                            {s}
                          </button>
                        ))}
                      </div>
                    </div>

                    <div className="my-3 bg-zinc-50 dark:bg-[#090A0D] border border-zinc-200 dark:border-[#1E222B] rounded-lg p-3 text-sm text-zinc-800 dark:text-[#E5E7EB]">
                      {activeTicket.message}
                    </div>

                    <div className="flex-1 overflow-y-auto space-y-2.5 py-2">
                      {responses.length === 0 ? (
                        <div className="h-full flex flex-col items-center justify-center text-zinc-400 dark:text-[#6B7280] py-8">
                          <MessageSquare className="h-5 w-5 mb-2 opacity-60" />
                          <p className="text-xs">No responses yet.</p>
                        </div>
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

                    <form
                      onSubmit={handleSendReply}
                      className="flex gap-2 pt-3 border-t border-zinc-200 dark:border-[#1E222B]"
                    >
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
                        className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-[#161515] text-[#F59A08] dark:bg-[#F59A08] dark:text-black disabled:opacity-50 text-xs font-semibold cursor-pointer"
                      >
                        <Send className="h-3.5 w-3.5" />
                        Send
                      </button>
                    </form>
                  </>
                ) : (
                  <div className="flex-1 flex items-center justify-center text-xs text-zinc-500">
                    Select a ticket to view and reply.
                  </div>
                )}
              </div>
            </div>
          )
        ) : feedbackList.length === 0 ? (
          <div className="bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl p-10 text-center">
            <p className="text-sm text-zinc-500 dark:text-[#6B7280]">
              No platform feedback yet.
            </p>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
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

      <Toast message={toast} onDismiss={() => setToast(null)} />
    </Layout>
  );
}
