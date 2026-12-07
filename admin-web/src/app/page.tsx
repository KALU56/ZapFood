"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "@/hooks/useAuth";

export default function HomePage() {
  const { user, loading } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (!loading) {
      router.replace(user ? "/dashboard" : "/login");
    }
  }, [user, loading, router]);

  return (
    <div className="min-h-screen bg-[#090A0D] flex items-center justify-center">
      <div className="h-6 w-6 rounded-full border-2 border-[#232732] border-t-[#F25C05] animate-spin" />
    </div>
  );
}
