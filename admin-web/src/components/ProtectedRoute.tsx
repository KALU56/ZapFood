"use client";

import React from "react";
import { useAdminGuard } from "@/hooks/useAuth";

export function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAdminGuard();

  if (loading || !user) {
    return (
      <div className="min-h-screen bg-[#090A0D] flex items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <div className="h-7 w-7 rounded-full border-2 border-[#232732] border-t-[#F25C05] animate-spin" />
          <p className="text-xs tracking-wide uppercase text-[#9CA3AF]">
            Verifying admin session
          </p>
        </div>
      </div>
    );
  }

  return <>{children}</>;
}
