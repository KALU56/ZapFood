"use client";

import React, { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Lock, Mail, AlertCircle } from "lucide-react";
import { useAuth } from "@/hooks/useAuth";

export default function LoginPage() {
  const { user, loading, error, signIn, clearError } = useAuth();
  const router = useRouter();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [localError, setLocalError] = useState<string | null>(null);

  useEffect(() => {
    if (!loading && user) {
      router.replace("/dashboard");
    }
  }, [loading, user, router]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLocalError(null);
    clearError();

    if (!email.trim() || !password) {
      setLocalError("Enter both email and password.");
      return;
    }

    setSubmitting(true);
    try {
      await signIn(email, password);
      router.replace("/dashboard");
    } catch (err) {
      setLocalError(
        err instanceof Error ? err.message : "Authentication failed."
      );
    } finally {
      setSubmitting(false);
    }
  };

  const displayError = localError || error;

  return (
    <div className="min-h-screen bg-[#090A0D] flex items-center justify-center p-4">
      <div className="w-full max-w-sm">
        <div className="mb-8">
          <div className="flex items-center gap-2.5 mb-3">
            <span className="h-3 w-3 rounded-sm bg-[#F25C05]" />
            <span className="text-sm font-semibold tracking-tight text-white">
              ZapFood
            </span>
            <span className="text-[11px] font-mono uppercase tracking-wider text-[#9CA3AF] bg-[#181B22] border border-[#232732] px-1.5 py-0.5 rounded">
              Admin
            </span>
          </div>
          <h1 className="text-2xl font-semibold text-white tracking-tight">
            Sign in to Operations
          </h1>
          <p className="text-sm text-[#6B7280] mt-1">
            Restricted to authorized platform administrators.
          </p>
        </div>

        <form
          onSubmit={handleSubmit}
          className="bg-[#111318] border border-[#1E222B] rounded-xl p-6 space-y-4"
        >
          {displayError && (
            <div className="flex items-start gap-2.5 p-3 rounded-lg bg-[#EF4444]/10 border border-[#EF4444]/25 text-xs text-[#FCA5A5]">
              <AlertCircle className="h-4 w-4 text-[#EF4444] shrink-0 mt-0.5" />
              <span>{displayError}</span>
            </div>
          )}

          <div>
            <label
              htmlFor="email"
              className="block text-xs font-medium text-[#9CA3AF] mb-1.5"
            >
              Admin Email
            </label>
            <div className="relative">
              <Mail className="h-4 w-4 text-[#6B7280] absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                id="email"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="admin@zapfood.com"
                className="w-full bg-[#090A0D] border border-[#232732] focus:border-[#F25C05] focus:outline-none rounded-lg pl-9 pr-3 py-2.5 text-sm text-white placeholder:text-[#4B5563]"
                required
              />
            </div>
          </div>

          <div>
            <label
              htmlFor="password"
              className="block text-xs font-medium text-[#9CA3AF] mb-1.5"
            >
              Password
            </label>
            <div className="relative">
              <Lock className="h-4 w-4 text-[#6B7280] absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                id="password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="w-full bg-[#090A0D] border border-[#232732] focus:border-[#F25C05] focus:outline-none rounded-lg pl-9 pr-3 py-2.5 text-sm text-white placeholder:text-[#4B5563]"
                required
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full bg-[#F25C05] hover:bg-[#D94E00] disabled:opacity-50 text-white font-medium text-sm py-2.5 rounded-lg transition-colors cursor-pointer"
          >
            {submitting ? "Verifying access..." : "Sign in"}
          </button>
        </form>
      </div>
    </div>
  );
}
