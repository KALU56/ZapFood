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
            <Search className="h-4 w-4 text-zf-muted dark:text-zf-muted absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={queryText}
              onChange={(e) => setQueryText(e.target.value)}
              placeholder="Search by name, email, or phone..."
              className="w-full bg-zf-card dark:bg-zf-card border border-zf-border dark:border-zf-border focus:border-zf-primary focus:outline-none rounded-lg pl-9 pr-3 py-2 text-sm text-zf-text dark:text-zf-text placeholder:text-zf-muted"
            />
          </div>

          <div className="flex items-center gap-1.5 flex-wrap">
            {ROLE_FILTERS.map((f) => (
              <button
                key={f.value}
                onClick={() => setRoleFilter(f.value)}
                className={`px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors cursor-pointer ${
                  roleFilter === f.value
                    ? "bg-zf-primary text-zf-background border-zf-primary dark:bg-zf-primary dark:text-zf-background dark:border-zf-primary"
                    : "bg-zf-card text-zf-secondary-text border-zf-border hover:text-zf-text dark:bg-zf-card dark:text-zf-secondary-text dark:border-zf-border dark:hover:text-white"
                }`}
              >
                {f.label}
              </button>
            ))}
          </div>
        </div>

        {error && (
          <div className="px-4 py-3 rounded-lg bg-zf-error/10 dark:bg-zf-error/10 border border-zf-error/30 dark:border-zf-error/30 text-xs text-zf-error dark:text-zf-error">
            {error}
          </div>
        )}

        {loading ? (
          <div className="h-64 bg-zf-card dark:bg-zf-card border border-zf-border dark:border-zf-border rounded-xl animate-pulse" />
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
                    <p className="font-medium text-zf-text dark:text-zf-text">
                      {u.displayName || "Unnamed User"}
                    </p>
                    <p className="text-xs text-zf-muted dark:text-zf-muted">
                      {u.email}
                    </p>
                  </div>
                ),
              },
              {
                key: "phone",
                header: "Phone",
                render: (u) => (
                  <span className="font-mono text-xs text-zf-secondary-text dark:text-zf-secondary-text">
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
                  <span className="text-xs text-zf-muted dark:text-zf-secondary-text">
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
                        ? "border-zf-error/30 text-zf-error hover:bg-zf-error/10 dark:border-zf-error/30 dark:text-zf-error dark:hover:bg-zf-error/10"
                        : "border-zf-success/30 text-zf-success hover:bg-zf-success/10 dark:border-zf-success/30 dark:text-zf-success dark:hover:bg-zf-success/10"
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
