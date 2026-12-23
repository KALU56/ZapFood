import React from "react";

type Tone = "green" | "amber" | "red" | "blue" | "purple" | "neutral";

const TONE_MAP: Record<Tone, string> = {
  green:
    "bg-zf-success/10 text-zf-success border-zf-success/30 dark:bg-zf-success/10 dark:text-zf-success dark:border-zf-success/30",
  amber:
    "bg-zf-warning/10 text-zf-warning border-zf-warning/30 dark:bg-zf-warning/10 dark:text-zf-warning dark:border-zf-warning/30",
  red: "bg-zf-error/10 text-zf-error border-zf-error/30 dark:bg-zf-error/10 dark:text-zf-error dark:border-zf-error/30",
  blue: "bg-zf-secondary/10 text-zf-secondary border-zf-secondary/30 dark:bg-zf-secondary/10 dark:text-zf-secondary dark:border-zf-secondary/30",
  purple:
    "bg-zf-secondary/10 text-zf-secondary border-zf-secondary/30 dark:bg-zf-secondary/10 dark:text-zf-secondary dark:border-zf-secondary/30",
  neutral:
    "bg-zf-elevated text-zf-secondary-text border-zf-border dark:bg-zf-elevated dark:text-zf-secondary-text dark:border-zf-border",
};

export function inferStatusTone(status?: string | null): Tone {
  switch ((status ?? "").toUpperCase()) {
    case "APPROVED":
    case "ACTIVE":
    case "DELIVERED":
    case "COMPLETED":
    case "READY":
    case "PICKED_UP":
      return "green";
    case "PENDING":
    case "PENDING_CHECK":
    case "TAKEAWAY":
    case "PLACED":
      return "amber";
    case "REJECTED":
    case "SUSPENDED":
    case "CANCELLED":
    case "FAILED":
    case "DEACTIVATED":
      return "red";
    case "ACCEPTED":
    case "DELIVERY":
      return "blue";
    case "PREPARING":
    case "PAID":
    case "ONSITE":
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
