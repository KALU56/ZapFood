"use client";

import React, {
  createContext,
  useContext,
  useEffect,
  useState,
  useCallback,
} from "react";
import { useRouter } from "next/navigation";
import { isFirebaseConfigured } from "@/config/firebase";
import {
  fetchUserProfile,
  loginAdmin,
  logoutAdmin,
  subscribeToAuth,
} from "@/services/authService";
import type { User } from "@/types/admin";

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  error: string | null;
  signIn: (email: string, password: string) => Promise<void>;
  signOut: () => Promise<void>;
  clearError: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isFirebaseConfigured()) {
      setError(
        "Firebase is not configured. Add NEXT_PUBLIC_FIREBASE_* values to .env.local."
      );
      setLoading(false);
      return;
    }

    const unsub = subscribeToAuth(async (fbUser) => {
      if (!fbUser) {
        setUser(null);
        setLoading(false);
        return;
      }

      try {
        const profile = await fetchUserProfile(fbUser.uid);
        if (!profile || profile.role !== "ADMIN") {
          await logoutAdmin();
          setUser(null);
          setError("Access denied: admin only");
        } else if (!profile.isActive) {
          await logoutAdmin();
          setUser(null);
          setError("This admin account is deactivated.");
        } else {
          setUser(profile);
          setError(null);
        }
      } catch (err) {
        setError(
          err instanceof Error ? err.message : "Failed to verify admin session"
        );
        setUser(null);
      } finally {
        setLoading(false);
      }
    });

    return () => unsub();
  }, []);

  const signIn = useCallback(async (email: string, password: string) => {
    setLoading(true);
    setError(null);
    try {
      const profile = await loginAdmin(email, password);
      setUser(profile);
    } catch (err) {
      const message =
        err instanceof Error ? err.message : "Failed to sign in";
      setError(message);
      throw err;
    } finally {
      setLoading(false);
    }
  }, []);

  const signOut = useCallback(async () => {
    await logoutAdmin();
    setUser(null);
  }, []);

  const clearError = useCallback(() => setError(null), []);

  return (
    <AuthContext.Provider
      value={{ user, loading, error, signIn, signOut, clearError }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return ctx;
}

export function useAdminGuard() {
  const { user, loading } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (!loading && !user) {
      router.replace("/login");
    }
  }, [loading, user, router]);

  return { user, loading };
}
