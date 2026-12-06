"use client";

import React, { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { sendPasswordResetEmail } from "firebase/auth";
import { AlertCircle, Check, Eye, EyeOff } from "lucide-react";
import { getFirebaseAuth } from "@/config/firebase";
import { useAuth } from "@/hooks/useAuth";
import { ThemeToggle } from "@/components/ThemeToggle";

const HERO_SLIDES = [
  {
    line1: "Deliver Smarter.",
    line2: "Manage Faster.",
    subline:
      "Oversee vendors, live orders, and platform analytics in real time across Ethiopia.",
  },
  {
    line1: "Approve Vendors.",
    line2: "Ensure Quality.",
    subline:
      "Review business licenses, verify payouts, and keep every kitchen running smoothly.",
  },
  {
    line1: "Real-Time Ops.",
    line2: "Total Control.",
    subline:
      "Monitor revenue, resolve support tickets, and broadcast updates instantaneously.",
  },
];

// Warm editorial food photography plate
const FOOD_HERO_IMAGE =
  "https://images.unsplash.com/photo-1504674900247-0877df9cc836?auto=format&fit=crop&w=1800&q=85";

export default function LoginPage() {
  const { user, loading, error, signIn, clearError } = useAuth();
  const router = useRouter();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [activeSlide, setActiveSlide] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [localError, setLocalError] = useState<string | null>(null);
  const [resetNotice, setResetNotice] = useState<string | null>(null);

  useEffect(() => {
    if (!loading && user) {
      router.replace("/dashboard");
    }
  }, [loading, user, router]);

  useEffect(() => {
    const timer = setInterval(() => {
      setActiveSlide((prev) => (prev + 1) % HERO_SLIDES.length);
    }, 5500);
    return () => clearInterval(timer);
  }, []);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLocalError(null);
    setResetNotice(null);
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

  const handleForgotPassword = async () => {
    setLocalError(null);
    setResetNotice(null);
    if (!email.trim()) {
      setLocalError("Enter your admin email first to receive a reset link.");
      return;
    }
    try {
      await sendPasswordResetEmail(getFirebaseAuth(), email.trim());
      setResetNotice(`Password reset link sent to ${email.trim()}.`);
    } catch (err) {
      setLocalError(
        err instanceof Error ? err.message : "Could not send reset email."
      );
    }
  };

  const displayError = localError || error;
  const slide = HERO_SLIDES[activeSlide];

  return (
    <div className="relative min-h-screen w-full overflow-hidden flex flex-col lg:flex-row bg-[#140B02]">
      {/* Full-bleed food photography background */}
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img
        src={FOOD_HERO_IMAGE}
        alt="ZapFood culinary spread"
        className="absolute inset-0 h-full w-full object-cover object-center"
      />

      {/* Readability washes matching warm cinematic overlay */}
      <div
        className="absolute inset-0 pointer-events-none"
        style={{
          background:
            "linear-gradient(90deg, rgba(16,10,4,0.72) 0%, rgba(16,10,4,0.35) 55%, rgba(16,10,4,0.22) 100%)",
        }}
      />
      <div
        className="absolute inset-x-0 top-0 h-36 pointer-events-none"
        style={{
          background:
            "linear-gradient(180deg, rgba(16,10,4,0.65) 0%, rgba(16,10,4,0) 100%)",
        }}
      />
      <div
        className="absolute inset-x-0 bottom-0 h-80 pointer-events-none"
        style={{
          background:
            "linear-gradient(0deg, rgba(20,10,0,0.78) 0%, rgba(20,10,0,0) 100%)",
        }}
      />

      {/* Left Hero Column */}
      <div className="relative z-10 flex-1 flex flex-col justify-between p-6 sm:p-10 lg:p-14 min-h-[300px] lg:min-h-screen">
        {/* Top Bar */}
        <div className="flex items-center justify-between zf-enter">
          <div className="flex items-center gap-3">
            <div className="h-10 w-10 rounded-xl bg-[#161515] flex items-center justify-center shadow-lg">
              <span
                className="text-xl font-extrabold bg-clip-text text-transparent"
                style={{
                  backgroundImage:
                    "linear-gradient(180deg, #FFC233 0%, #F58A07 100%)",
                }}
              >
                Z
              </span>
            </div>
            <span className="text-2xl font-bold tracking-tight text-white">
              ZapFood
            </span>
          </div>

          <div className="flex items-center gap-3">
            <span className="hidden sm:inline text-sm font-medium text-[#FBAE05]">
              Admin Operations
            </span>
            <ThemeToggle />
          </div>
        </div>

        {/* Bottom-left Pitch */}
        <div className="max-w-xl mt-8 lg:mt-0 zf-enter">
          <h2 className="text-3xl sm:text-5xl lg:text-[54px] font-semibold text-white leading-[1.1] tracking-tight">
            <span className="block">{slide.line1}</span>
            <span className="block">{slide.line2}</span>
          </h2>
          <p className="mt-4 text-sm sm:text-base text-white/85 max-w-md leading-relaxed">
            {slide.subline}
          </p>

          {/* Slider Dots */}
          <div className="flex items-center gap-2.5 mt-7">
            {HERO_SLIDES.map((_, idx) => {
              const active = idx === activeSlide;
              return (
                <button
                  key={idx}
                  type="button"
                  aria-label={`Slide ${idx + 1}`}
                  onClick={() => setActiveSlide(idx)}
                  className={`h-2 rounded-full transition-all cursor-pointer ${
                    active
                      ? "w-8 bg-[#F59A08]"
                      : "w-2 bg-white/55 hover:bg-white/80"
                  }`}
                />
              );
            })}
          </div>
        </div>
      </div>

      {/* Right Card Panel */}
      <div className="relative z-10 w-full lg:w-[540px] xl:w-[600px] p-4 sm:p-5 lg:py-5 lg:pr-5 lg:pl-0 flex items-stretch">
        <div className="zf-enter w-full rounded-[20px] bg-[#FEFEFE] dark:bg-[#111318] border border-transparent dark:border-[#1E222B] shadow-2xl flex items-center justify-center px-6 py-10 sm:px-12 lg:px-14">
          <div className="w-full max-w-[420px]">
            <h1 className="text-3xl sm:text-4xl font-bold tracking-tight text-black dark:text-white">
              Welcome Back!
            </h1>
            <p className="mt-2 text-sm sm:text-[15px] text-[#5F636B] dark:text-[#9CA3AF]">
              Log in to manage ZapFood vendors, orders, and platform health.
            </p>

            <form onSubmit={handleSubmit} className="mt-8 space-y-5">
              {displayError && (
                <div className="flex items-start gap-2.5 p-3 rounded-xl bg-red-50 dark:bg-red-500/10 border border-red-200 dark:border-red-500/25 text-xs text-red-700 dark:text-red-300">
                  <AlertCircle className="h-4 w-4 text-red-600 dark:text-red-400 shrink-0 mt-0.5" />
                  <span>{displayError}</span>
                </div>
              )}

              {resetNotice && (
                <div className="p-3 rounded-xl bg-emerald-50 dark:bg-emerald-500/10 border border-emerald-200 dark:border-emerald-500/25 text-xs text-emerald-700 dark:text-emerald-300">
                  {resetNotice}
                </div>
              )}

              <div>
                <label
                  htmlFor="email"
                  className="block text-sm font-medium text-black dark:text-[#E5E7EB] mb-2"
                >
                  Email
                </label>
                <input
                  id="email"
                  type="email"
                  autoComplete="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="Input your email"
                  className="w-full h-12 rounded-[10px] border border-[#E2E4E7] dark:border-[#262B36] bg-white dark:bg-[#090A0D] px-4 text-sm text-black dark:text-white placeholder:text-[#95999F] dark:placeholder:text-[#6B7280] focus:border-[#F59A08] focus:outline-none transition-colors"
                  required
                />
              </div>

              <div>
                <label
                  htmlFor="password"
                  className="block text-sm font-medium text-black dark:text-[#E5E7EB] mb-2"
                >
                  Password
                </label>
                <div className="relative">
                  <input
                    id="password"
                    type={showPassword ? "text" : "password"}
                    autoComplete="current-password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Input your password"
                    className="w-full h-12 rounded-[10px] border border-[#E2E4E7] dark:border-[#262B36] bg-white dark:bg-[#090A0D] pl-4 pr-11 text-sm text-black dark:text-white placeholder:text-[#95999F] dark:placeholder:text-[#6B7280] focus:border-[#F59A08] focus:outline-none transition-colors"
                    required
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((v) => !v)}
                    aria-label={
                      showPassword ? "Hide password" : "Show password"
                    }
                    className="absolute right-3.5 top-1/2 -translate-y-1/2 text-[#898D94] hover:text-black dark:hover:text-white cursor-pointer"
                  >
                    {showPassword ? (
                      <EyeOff className="h-4 w-4" />
                    ) : (
                      <Eye className="h-4 w-4" />
                    )}
                  </button>
                </div>
              </div>

              {/* Remember Me + Forgot Password */}
              <div className="flex items-center justify-between text-xs sm:text-sm pt-1">
                <button
                  type="button"
                  onClick={() => setRememberMe((v) => !v)}
                  className="inline-flex items-center gap-2.5 text-[#5F636B] dark:text-[#9CA3AF] cursor-pointer"
                >
                  <span
                    className={`h-5 w-5 rounded-[6px] border flex items-center justify-center transition-colors ${
                      rememberMe
                        ? "bg-[#161515] border-[#161515] dark:bg-[#F59A08] dark:border-[#F59A08]"
                        : "bg-white border-[#E2E4E7] dark:bg-[#090A0D] dark:border-[#262B36]"
                    }`}
                  >
                    {rememberMe && (
                      <Check className="h-3.5 w-3.5 text-white dark:text-black stroke-[3]" />
                    )}
                  </span>
                  <span>Remember Me</span>
                </button>

                <button
                  type="button"
                  onClick={handleForgotPassword}
                  className="font-medium text-[#F59A08] hover:underline cursor-pointer"
                >
                  Forgot Password?
                </button>
              </div>

              {/* Pill Login Button */}
              <div className="pt-3">
                <button
                  type="submit"
                  disabled={submitting}
                  className="w-full h-12 rounded-full bg-[#161515] hover:bg-black hover:shadow-lg dark:bg-[#1F232C] dark:hover:bg-[#2A2F3A] text-[#F59A08] font-semibold text-sm transition-all disabled:opacity-50 cursor-pointer"
                >
                  {submitting ? "Signing in..." : "Login"}
                </button>
              </div>
            </form>

            <p className="mt-8 text-center text-xs text-[#898D94] dark:text-[#6B7280]">
              Authorized ZapFood administrators only.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
