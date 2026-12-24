"use client";

import React from "react";
import { X, Package, User as UserIcon, Store, CreditCard } from "lucide-react";
import { StatusBadge } from "@/components/StatusBadge";
import { formatDateTime, formatETB } from "@/lib/format";
import type { Order } from "@/types/admin";

export function OrderDetailDrawer({
  order,
  onClose,
}: {
  order: Order | null;
  onClose: () => void;
}) {
  if (!order) return null;

  return (
    <div className="fixed inset-0 z-50 bg-black/50 flex justify-end">
      <div className="w-full max-w-lg h-full overflow-y-auto bg-zf-card border-l border-zf-border p-6 space-y-5 shadow-2xl">
        <div className="flex items-start justify-between gap-4">
          <div>
            <div className="flex items-center gap-2.5 flex-wrap">
              <h2 className="text-base font-semibold text-zf-text font-mono">
                Order #{order.orderId.slice(-6)}
              </h2>
              <StatusBadge label={order.status} />
              <StatusBadge label={order.type} />
            </div>
            <p className="text-xs text-zf-muted mt-1">
              Placed {formatDateTime(order.createdAt)} · ID: {order.orderId}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-lg border border-zf-border text-zf-secondary-text hover:text-zf-text cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* Customer & Vendor */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div className="bg-zf-background-secondary border border-zf-border rounded-lg p-3.5 space-y-1">
            <div className="flex items-center gap-1.5 text-[11px] font-mono uppercase text-zf-muted">
              <UserIcon className="h-3.5 w-3.5" />
              <span>Customer</span>
            </div>
            <p className="text-sm font-medium text-zf-text">
              {order.customerName || "Guest"}
            </p>
            <p className="text-xs font-mono text-zf-secondary-text">
              {order.customerId.slice(0, 12)}
            </p>
          </div>

          <div className="bg-zf-background-secondary border border-zf-border rounded-lg p-3.5 space-y-1">
            <div className="flex items-center gap-1.5 text-[11px] font-mono uppercase text-zf-muted">
              <Store className="h-3.5 w-3.5" />
              <span>Vendor</span>
            </div>
            <p className="text-sm font-medium text-zf-text">
              {order.businessName || "Vendor"}
            </p>
            <p className="text-xs font-mono text-zf-secondary-text">
              {order.vendorId ? order.vendorId.slice(0, 12) : "—"}
            </p>
          </div>
        </div>

        {/* Payment */}
        <div className="bg-zf-background-secondary border border-zf-border rounded-lg p-3.5 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <CreditCard className="h-4 w-4 text-zf-muted" />
            <div>
              <p className="text-xs font-medium text-zf-text">
                Payment ({order.paymentType})
              </p>
              <p className="text-[11px] text-zf-muted">
                Placed {formatDateTime(order.createdAt)}
              </p>
            </div>
          </div>
          <StatusBadge label={order.paymentStatus} />
        </div>

        {/* Items */}
        <div className="bg-zf-background-secondary border border-zf-border rounded-lg p-4 space-y-3">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-1.5 text-xs font-semibold text-zf-text">
              <Package className="h-4 w-4 text-zf-primary" />
              <span>Order Items ({order.items.length})</span>
            </div>
          </div>
          {order.items.length === 0 ? (
            <p className="text-xs text-zf-muted">
              No line items recorded.
            </p>
          ) : (
            <div className="divide-y divide-zf-border">
              {order.items.map((item, idx) => (
                <div
                  key={`${item.mealId}-${idx}`}
                  className="py-2.5 flex items-center justify-between gap-3 text-xs"
                >
                  <div>
                    <p className="font-medium text-zf-text">
                      {item.quantity}x {item.name || item.mealId}
                    </p>
                    <p className="text-[11px] text-zf-muted">
                      {item.category || "Uncategorized"}
                      {item.fastingFriendly ? " · Fasting-friendly" : ""}
                    </p>
                  </div>
                  <span className="font-mono text-zf-text tabular-nums">
                    {formatETB((item.price || 0) * (item.quantity || 1))}
                  </span>
                </div>
              ))}
            </div>
          )}

          <div className="pt-3 border-t border-zf-border space-y-1 text-xs">
            {typeof order.deliveryFee === "number" && order.deliveryFee > 0 && (
              <div className="flex justify-between text-zf-secondary-text">
                <span>Delivery Fee</span>
                <span className="font-mono tabular-nums">
                  {formatETB(order.deliveryFee)}
                </span>
              </div>
            )}
            <div className="flex justify-between text-sm font-semibold text-zf-text pt-1">
              <span>Total Amount</span>
              <span className="font-mono tabular-nums">
                {formatETB(order.total)}
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
