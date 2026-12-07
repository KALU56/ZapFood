"use client";

import React, { useEffect, useMemo, useState } from "react";
import { Search } from "lucide-react";
import { Layout } from "@/components/Layout";
import { DataTable } from "@/components/DataTable";
import { StatusBadge } from "@/components/StatusBadge";
import { getAllUsers, updateUserStatus } from "@/services/adminService";
import { formatDateTime } from "@/lib/format";
import type { User, UserRole } from "@/types/admin";

const ROLE_FILTERS: { label: string; value: UserRole | "ALL" }[] = [
  { label: "All", value: "ALL" },
  { label: "Customers", value: "CUSTOMER" },
  { label: "Vendors", value: "VENDOR" },
  { label: "Admins", value: "ADMIN" },
];

export default function UsersPage() {
  const [users, setUsers] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [queryText, setQueryText] = useState("");
  const [roleFilter, setRoleFilter] = useState<UserRole | "ALL">("ALL");
  const [updatingId, setUpdatingId] = useState<string | null>(null);

  const loadUsers = async () => {
    setLoading(true);
    setError(null);
    try {
      const list = await getAllUsers();
      setUsers(list);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Failed to load users.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadUsers();
  }, []);

  const filtered = useMemo(() => {
    const q = queryText.trim().toLowerCase();
    return users.filter((u) => {
      if (roleFilter !== "ALL" && u.role !== roleFilter) return false;
      if (!q) return true;
      return (
        (u.displayName || "").toLowerCase().includes(q) ||
        (u.email || "").toLowerCase().includes(q) ||
        (u.phoneNumber || "").toLowerCase().includes(q)
      );
    });
  }, [users, queryText, roleFilter]);

  const handleToggleStatus = async (u: User) => {
    setUpdatingId(u.userId);
    try {
      await updateUserStatus(u.userId, !u.isActive);
      setUsers((prev) =>
        prev.map((item) =>
          item.userId === u.userId
            ? { ...item, isActive: !item.isActive }
            : item
        )
      );
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Failed to update user status."
      );
    } finally {
      setUpdatingId(null);
    }
  };

  return (
    <Layout
      title="User Management"
      subtitle="Search and manage Customer, Vendor, and Admin accounts"
    >
      <div className="space-y-4">
        <div className="flex flex-col sm:flex-row gap-3 justify-between">
          <div className="relative flex-1 max-w-md">
            <Search className="h-4 w-4 text-zinc-400 dark:text-[#6B7280] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={queryText}
              onChange={(e) => setQueryText(e.target.value)}
              placeholder="Search by name, email, or phone..."
              className="w-full bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] focus:border-[#F59A08] focus:outline-none rounded-lg pl-9 pr-3 py-2 text-sm text-zinc-900 dark:text-white placeholder:text-zinc-400"
            />
          </div>

          <div className="flex items-center gap-1.5 flex-wrap">
            {ROLE_FILTERS.map((f) => (
              <button
                key={f.value}
                onClick={() => setRoleFilter(f.value)}
                className={`px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors cursor-pointer ${
                  roleFilter === f.value
                    ? "bg-[#161515] text-[#F59A08] border-[#161515] dark:bg-[#F59A08] dark:text-black dark:border-[#F59A08]"
                    : "bg-white text-zinc-600 border-zinc-200 hover:text-zinc-900 dark:bg-[#111318] dark:text-[#9CA3AF] dark:border-[#1E222B] dark:hover:text-white"
                }`}
              >
                {f.label}
              </button>
            ))}
          </div>
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-red-50 dark:bg-[#EF4444]/10 border border-red-200 dark:border-[#EF4444]/25 text-xs text-red-700 dark:text-[#FCA5A5]">
            {error}
          </div>
        )}

        {loading ? (
          <div className="h-64 bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] rounded-xl animate-pulse" />
        ) : (
          <DataTable<User>
            data={filtered}
            keyExtractor={(u) => u.userId}
            emptyMessage="No users match your filter."
            columns={[
              {
                key: "user",
                header: "User",
                render: (u) => (
                  <div>
                    <p className="font-medium text-zinc-900 dark:text-white">
                      {u.displayName || "Unnamed User"}
                    </p>
                    <p className="text-xs text-zinc-500 dark:text-[#6B7280]">
                      {u.email}
                    </p>
                  </div>
                ),
              },
              {
                key: "phone",
                header: "Phone",
                render: (u) => (
                  <span className="font-mono text-xs text-zinc-600 dark:text-[#9CA3AF]">
                    {u.phoneNumber || "—"}
                  </span>
                ),
              },
              {
                key: "role",
                header: "Role",
                render: (u) => <StatusBadge label={u.role} />,
              },
              {
                key: "status",
                header: "Account",
                render: (u) => (
                  <StatusBadge
                    label={u.isActive ? "ACTIVE" : "DEACTIVATED"}
                    tone={u.isActive ? "green" : "red"}
                  />
                ),
              },
              {
                key: "created",
                header: "Joined",
                render: (u) => (
                  <span className="text-xs text-zinc-500 dark:text-[#9CA3AF]">
                    {formatDateTime(u.createdAt)}
                  </span>
                ),
              },
              {
                key: "actions",
                header: "Action",
                align: "right",
                render: (u) => (
                  <button
                    disabled={updatingId === u.userId}
                    onClick={() => handleToggleStatus(u)}
                    className={`px-2.5 py-1 rounded-md text-xs font-medium border transition-colors cursor-pointer disabled:opacity-50 ${
                      u.isActive
                        ? "border-red-200 text-red-600 hover:bg-red-50 dark:border-[#EF4444]/30 dark:text-[#F87171] dark:hover:bg-[#EF4444]/10"
                        : "border-emerald-200 text-emerald-700 hover:bg-emerald-50 dark:border-[#22C55E]/30 dark:text-[#4ADE80] dark:hover:bg-[#22C55E]/10"
                    }`}
                  >
                    {u.isActive ? "Deactivate" : "Activate"}
                  </button>
                ),
              },
            ]}
          />
        )}
      </div>
    </Layout>
  );
}
