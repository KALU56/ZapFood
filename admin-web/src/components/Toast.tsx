"use client";

import React, { useEffect } from "react";
import { CheckCircle2, AlertCircle, X } from "lucide-react";

export function Toast({
  message,
  tone = "success",
  onDismiss,
}: {
  message: string | null;
  tone?: "success" | "error";
  onDismiss: () => void;
}) {
  useEffect(() => {
    if (!message) return;
    const t = setTimeout(onDismiss, 4000);
    return () => clearTimeout(t);
  }, [message, onDismiss]);

  if (!message) return null;

  return (
    <div className="fixed bottom-5 right-5 z-[70] max-w-sm animate-in fade-in slide-in-from-bottom-2">
      <div
        className={`flex items-center gap-2.5 px-4 py-3 rounded-xl border shadow-lg text-xs font-medium ${
          tone === "error"
            ? "bg-white dark:bg-[#14171D] border-red-200 dark:border-red-500/30 text-red-700 dark:text-red-300"
            : "bg-white dark:bg-[#14171D] border-emerald-200 dark:border-emerald-500/30 text-zinc-900 dark:text-white"
        }`}
      >
        {tone === "error" ? (
          <AlertCircle className="h-4 w-4 text-red-500 shrink-0" />
        ) : (
          <CheckCircle2 className="h-4 w-4 text-emerald-500 shrink-0" />
        )}
        <span className="flex-1">{message}</span>
        <button
          type="button"
          onClick={onDismiss}
          className="text-zinc-400 hover:text-zinc-700 dark:hover:text-white cursor-pointer"
          aria-label="Dismiss"
        >
          <X className="h-3.5 w-3.5" />
        </button>
      </div>
    </div>
  );
}
