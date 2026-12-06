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
            <Search className="h-4 w-4 text-[#6B7280] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={queryText}
              onChange={(e) => setQueryText(e.target.value)}
              placeholder="Search by name, email, or phone..."
              className="w-full bg-[#111318] border border-[#1E222B] focus:border-[#F25C05] focus:outline-none rounded-lg pl-9 pr-3 py-2 text-sm text-white placeholder:text-[#6B7280]"
            />
          </div>

          <div className="flex items-center gap-1.5 flex-wrap">
            {ROLE_FILTERS.map((f) => (
              <button
                key={f.value}
                onClick={() => setRoleFilter(f.value)}
                className={`px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors cursor-pointer ${
                  roleFilter === f.value
                    ? "bg-[#F25C05] text-white border-[#F25C05]"
                    : "bg-[#111318] text-[#9CA3AF] border-[#1E222B] hover:text-white"
                }`}
              >
                {f.label}
              </button>
            ))}
          </div>
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-[#EF4444]/10 border border-[#EF4444]/25 text-xs text-[#FCA5A5]">
            {error}
          </div>
        )}

        {loading ? (
          <div className="h-64 bg-[#111318] border border-[#1E222B] rounded-xl animate-pulse" />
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
                    <p className="font-medium text-white">
                      {u.displayName || "Unnamed User"}
                    </p>
                    <p className="text-xs text-[#6B7280]">{u.email}</p>
                  </div>
                ),
              },
              {
                key: "phone",
                header: "Phone",
                render: (u) => (
                  <span className="font-mono text-xs text-[#9CA3AF]">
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
                  <span className="text-xs text-[#9CA3AF]">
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
                        ? "border-[#EF4444]/30 text-[#F87171] hover:bg-[#EF4444]/10"
                        : "border-[#22C55E]/30 text-[#4ADE80] hover:bg-[#22C55E]/10"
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
