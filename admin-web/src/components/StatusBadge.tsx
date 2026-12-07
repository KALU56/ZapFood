import React from "react";

type Tone = "green" | "amber" | "red" | "blue" | "purple" | "neutral";

const TONE_MAP: Record<Tone, string> = {
  green:
    "bg-emerald-50 text-emerald-700 border-emerald-200 dark:bg-[#22C55E]/10 dark:text-[#4ADE80] dark:border-[#22C55E]/25",
  amber:
    "bg-amber-50 text-amber-700 border-amber-200 dark:bg-[#F59E0B]/10 dark:text-[#FBBF24] dark:border-[#F59E0B]/25",
  red: "bg-red-50 text-red-700 border-red-200 dark:bg-[#EF4444]/10 dark:text-[#F87171] dark:border-[#EF4444]/25",
  blue: "bg-blue-50 text-blue-700 border-blue-200 dark:bg-[#3B82F6]/10 dark:text-[#60A5FA] dark:border-[#3B82F6]/25",
  purple:
    "bg-purple-50 text-purple-700 border-purple-200 dark:bg-[#A855F7]/10 dark:text-[#C084FC] dark:border-[#A855F7]/25",
  neutral:
    "bg-zinc-100 text-zinc-700 border-zinc-200 dark:bg-[#6B7280]/10 dark:text-[#9CA3AF] dark:border-[#6B7280]/25",
};

export function inferStatusTone(status?: string | null): Tone {
  switch ((status ?? "").toUpperCase()) {
    case "APPROVED":
    case "ACTIVE":
    case "VERIFIED":
    case "DELIVERED":
    case "COMPLETED":
    case "SUCCESS":
    case "RESOLVED":
    case "READY":
    case "ARRIVED":
      return "green";
    case "PENDING_REVIEW":
    case "PENDING":
    case "VERIFYING":
    case "BOOKED":
    case "IN_PROGRESS":
    case "PROCESSING":
    case "TAKEAWAY":
      return "amber";
    case "REJECTED":
    case "SUSPENDED":
    case "CANCELLED":
    case "FAILED":
    case "DEACTIVATED":
      return "red";
    case "ACCEPTED":
    case "ON_THE_WAY":
    case "DELIVERY":
    case "OPEN":
      return "blue";
    case "PREPARING":
    case "PAID":
    case "SENT_TO_VENDOR":
    case "DINE_IN":
      return "purple";
    default:
      return "neutral";
  }
}

export function StatusBadge({
  label,
  tone,
}: {
  label?: string | null;
  tone?: Tone;
}) {
  const display = label && label.trim().length > 0 ? label : "UNKNOWN";
  const resolved = tone ?? inferStatusTone(display);
  return (
    <span
      className={`inline-flex items-center px-2 py-0.5 rounded-md text-[11px] font-mono font-medium border ${TONE_MAP[resolved]}`}
    >
      {display}
    </span>
  );
}
