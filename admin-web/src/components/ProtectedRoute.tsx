"use client";

import React from "react";
import { useAdminGuard } from "@/hooks/useAuth";

export function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAdminGuard();

  if (loading || !user) {
    return (
      <div className="min-h-screen bg-zf-background dark:bg-zf-background flex items-center justify-center">
        <div className="flex flex-col items-center gap-3">
          <div className="h-7 w-7 rounded-full border-2 border-zf-border dark:border-zf-border border-t-zf-primary animate-spin" />
          <p className="text-xs tracking-wide uppercase text-zf-muted dark:text-zf-secondary-text">
            Verifying admin session
          </p>
        </div>
      </div>
    );
  }

  return <>{children}</>;
}
