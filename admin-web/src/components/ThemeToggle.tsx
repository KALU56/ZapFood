"use client";

import React from "react";
import { Moon, Sun } from "lucide-react";
import { useTheme } from "@/hooks/useTheme";

export function ThemeToggle({ className = "" }: { className?: string }) {
  const { theme, toggleTheme } = useTheme();

  return (
    <button
      type="button"
      onClick={toggleTheme}
      aria-label={`Switch to ${theme === "light" ? "dark" : "light"} mode`}
      title={`Switch to ${theme === "light" ? "dark" : "light"} mode`}
      className={`inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg border text-xs font-medium transition-colors cursor-pointer border-zf-border bg-zf-card text-zf-secondary-text hover:bg-zf-elevated dark:border-zf-border dark:bg-zf-card dark:text-zf-secondary-text dark:hover:bg-zf-elevated ${className}`}
    >
      {theme === "light" ? (
        <>
          <Moon className="h-3.5 w-3.5 text-zf-secondary-text" />
          <span className="hidden sm:inline">Dark</span>
        </>
      ) : (
        <>
          <Sun className="h-3.5 w-3.5 text-zf-warning" />
          <span className="hidden sm:inline">Light</span>
        </>
      )}
    </button>
  );
}
