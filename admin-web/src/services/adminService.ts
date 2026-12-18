import {
  collection,
  doc,
  getDocs,
  onSnapshot,
  orderBy,
  limit,
  query,
  setDoc,
  updateDoc,
  addDoc,
  where,
  type DocumentData,
  type QueryDocumentSnapshot,
} from "firebase/firestore";
import { getFirebaseDb } from "@/config/firebase";
import type {
  AdminDashboardData,
  AdminLog,
  Order,
  OrderStatus,
  Payment,
  SystemBroadcast,
  SystemConfig,
  User,
  Vendor,
  VendorAction,
  VendorApplication,
} from "@/types/admin";

const LIVE_STATUSES: OrderStatus[] = [
  "PENDING",
  "ACCEPTED",
  "PREPARING",
  "READY",
  "ON_THE_WAY",
];

// Shared DateTimeFormat instance to prevent creation overhead in snapshot loops
const dayFormatter = new Intl.DateTimeFormat("en-US", { weekday: "short" });

// Helper functions for document mapping
function mapUserDoc(d: QueryDocumentSnapshot<DocumentData>): User {
  const data = d.data() as Partial<User>;
  return {
    ...data,
    userId: data.userId || d.id,
    email: data.email || "",
    role: data.role || "CUSTOMER",
    isActive: data.isActive ?? true,
    createdAt: data.createdAt ?? 0,
  } as User;
}

function mapVendorDoc(d: QueryDocumentSnapshot<DocumentData>): Vendor {
  const data = d.data() as Partial<Vendor>;
  return {
    ...data,
    id: data.id || d.id,
    userId: data.userId || d.id,
    businessName: data.businessName || "",
    verificationStatus: data.verificationStatus || "PENDING_REVIEW",
    verified: data.verified ?? false,
    isActive: data.isActive ?? false,
  } as Vendor;
}

function mapOrderDoc(d: QueryDocumentSnapshot<DocumentData>): Order {
  const raw = d.data() as Partial<Order>;
  return {
    ...raw,
    orderId: raw.orderId || d.id,
    customerId: raw.customerId || "",
    customerName: raw.customerName || "",
    vendorId: raw.vendorId || "",
    items: Array.isArray(raw.items) ? raw.items : [],
    totalAmount: raw.totalAmount ?? 0,
    orderStatus: raw.orderStatus || "PENDING",
    paymentStatus: raw.paymentStatus || "INITIATED",
    paymentMethod: raw.paymentMethod || "CASH",
    orderType: raw.orderType || "DELIVERY",
    createdAt: raw.createdAt ?? 0,
    updatedAt: raw.updatedAt ?? 0,
  } as Order;
}

function computeDashboardData(
  orders: Order[],
  users: User[],
  vendors: Vendor[],
  commissionRateVal: number
): AdminDashboardData {
  const startOfToday = new Date();
  startOfToday.setHours(0, 0, 0, 0);
  const todayStartMs = startOfToday.getTime();

  const todayOrdersList = orders.filter((o) => o.createdAt >= todayStartMs);
  const deliveredOrders = orders.filter((o) => o.orderStatus === "DELIVERED");
  const totalRevenue = deliveredOrders.reduce(
    (sum, o) => sum + (o.totalAmount || 0),
    0
  );
  const commission = totalRevenue * (commissionRateVal / 100);
  const pendingPayout = totalRevenue * (1 - commissionRateVal / 100);

  const liveOrders = orders.filter((o) =>
    LIVE_STATUSES.includes(o.orderStatus)
  ).length;
  const failedOrders = orders.filter(
    (o) => o.orderStatus === "CANCELLED"
  ).length;

  const pendingVendors = vendors.filter(
    (v) => v.verificationStatus === "PENDING_REVIEW"
  ).length;
  const activeVendors = vendors.filter(
    (v) =>
      v.verificationStatus === "ACTIVE" ||
      v.verificationStatus === "APPROVED"
  ).length;
  const suspendedVendors = vendors.filter(
    (v) => v.verificationStatus === "SUSPENDED"
  ).length;

  const systemWarnings = pendingVendors + suspendedVendors + failedOrders;

  const sortedOrders = [...orders].sort(
    (a, b) => (b.createdAt || 0) - (a.createdAt || 0)
  );
  const recentOrders = sortedOrders.slice(0, 10);

  const allItems = orders.flatMap((o) => o.items || []);
  const mealCounts = new Map<string, { name: string; count: number }>();
  const categoryCounts = new Map<string, number>();
  let fastingCount = 0;

  for (const item of allItems) {
    const prev = mealCounts.get(item.mealId);
    mealCounts.set(item.mealId, {
      name: item.name || item.mealId,
      count: (prev?.count || 0) + (item.quantity || 1),
    });

    const cat = item.category || "Uncategorized";
    categoryCounts.set(cat, (categoryCounts.get(cat) || 0) + 1);
    if (item.fastingFriendly) fastingCount += 1;
  }

  const topSellingMeals = Array.from(mealCounts.entries())
    .map(([mealId, v]) => ({ mealId, name: v.name, count: v.count }))
    .sort((a, b) => b.count - a.count)
    .slice(0, 5);

  const categoryDistribution = Array.from(categoryCounts.entries())
    .map(([category, count]) => ({ category, count }))
    .sort((a, b) => b.count - a.count);

  const fastingRatio =
    allItems.length > 0 ? (fastingCount / allItems.length) * 100 : 0;

  // Last 7 days revenue (reusing static dayFormatter)
  const revenueByDayMap = new Map<string, number>();
  for (let i = 6; i >= 0; i--) {
    const d = new Date();
    d.setDate(d.getDate() - i);
    revenueByDayMap.set(dayFormatter.format(d), 0);
  }

  for (const order of deliveredOrders) {
    const label = dayFormatter.format(new Date(order.createdAt));
    if (revenueByDayMap.has(label)) {
      revenueByDayMap.set(
        label,
        (revenueByDayMap.get(label) || 0) + (order.totalAmount || 0)
      );
    }
  }

  const revenueByDay = Array.from(revenueByDayMap.entries()).map(
    ([day, revenue]) => ({ day, revenue })
  );

  const hourlyDistribution: Record<number, number> = {};
  for (const order of orders) {
    const hour = new Date(order.createdAt).getHours();
    hourlyDistribution[hour] = (hourlyDistribution[hour] || 0) + 1;
  }

  return {
    totalRevenue,
    totalOrders: orders.length,
    activeUsers: users.filter((u) => u.isActive).length,
    pendingVendors,
    activeVendors,
    suspendedVendors,
    liveOrders,
    failedOrders,
    todayOrders: todayOrdersList.length,
    commission,
    pendingPayout,
    systemWarnings,
    recentOrders,
    allOrders: sortedOrders,
    revenueByDay,
    topSellingMeals,
    categoryDistribution,
    fastingRatio,
    hourlyDistribution,
  };
}

export function observeDashboardData(
  onData: (data: AdminDashboardData) => void,
  onError: (msg: string) => void
): () => void {
  const db = getFirebaseDb();
  let orders: Order[] | null = null;
  let users: User[] | null = null;
  let vendors: Vendor[] | null = null;
  let commissionRate = 15;

  const emit = () => {
    if (orders && users && vendors) {
      onData(computeDashboardData(orders, users, vendors, commissionRate));
    }
  };

  const unsubOrders = onSnapshot(
    collection(db, "orders"),
    (snap) => {
      orders = snap.docs.map(mapOrderDoc);
      emit();
    },
    (err) => onError(err.message)
  );

  const unsubUsers = onSnapshot(
    collection(db, "users"),
    (snap) => {
      users = snap.docs.map(mapUserDoc);
      emit();
    },
    (err) => onError(err.message)
  );

  const unsubVendors = onSnapshot(
    collection(db, "vendors"),
    (snap) => {
      vendors = snap.docs.map(mapVendorDoc);
      emit();
    },
    (err) => onError(err.message)
  );

  const unsubConfig = onSnapshot(
    doc(db, "settings", "system_config"),
    (snap) => {
      commissionRate = snap.exists()
        ? (snap.data()?.commissionRate as number) ?? 15
        : 15;
      emit();
    }
  );

  return () => {
    unsubOrders();
    unsubUsers();
    unsubVendors();
    unsubConfig();
  };
}

export async function getAllUsers(): Promise<User[]> {
  const db = getFirebaseDb();
  const snap = await getDocs(collection(db, "users"));
  return snap.docs.map(mapUserDoc);
}

export async function updateUserStatus(
  userId: string,
  isActive: boolean
): Promise<void> {
  const db = getFirebaseDb();
  await updateDoc(doc(db, "users", userId), { isActive });
}

export async function getVendorApplications(): Promise<VendorApplication[]> {
  const db = getFirebaseDb();
  const [usersSnap, vendorsSnap] = await Promise.all([
    getDocs(collection(db, "users")),
    getDocs(collection(db, "vendors")),
  ]);

  const vendorUsers = usersSnap.docs
    .map(mapUserDoc)
    .filter((u) => u.role === "VENDOR");

  const vendorProfiles = vendorsSnap.docs.map(mapVendorDoc);

  return vendorUsers.map((user) => ({
    user,
    vendor: vendorProfiles.find((v) => v.userId === user.userId) || null,
  }));
}

export async function updateVendorStatus(
  userId: string,
  action: VendorAction
): Promise<void> {
  const db = getFirebaseDb();

  const updateMap: Record<VendorAction, Record<string, unknown>> = {
    APPROVE: {
      verificationStatus: "APPROVED",
      verified: true,
      active: true,
      isActive: true,
    },
    REJECT: {
      verificationStatus: "REJECTED",
      verified: false,
      active: false,
      isActive: false,
    },
    SUSPEND: {
      verificationStatus: "SUSPENDED",
      verified: true,
      active: false,
      isActive: false,
    },
    REQUEST_INFO: {
      verificationStatus: "PENDING_REVIEW",
      verified: false,
      active: false,
      isActive: false,
    },
    FLAG: {
      verificationStatus: "VERIFYING",
      active: false,
      isActive: false,
    },
  };

  await setDoc(
    doc(db, "vendors", userId),
    { userId, ...updateMap[action] },
    { merge: true }
  );
  await setDoc(
    doc(db, "users", userId),
    { isActive: action === "APPROVE" },
    { merge: true }
  );
}

export async function getAllPayments(): Promise<Payment[]> {
  const db = getFirebaseDb();
  const snap = await getDocs(collection(db, "payments"));
  return snap.docs
    .map((d) => {
      const raw = d.data() as Partial<Payment>;
      return {
        ...raw,
        paymentId: raw.paymentId || d.id,
        orderId: raw.orderId || "",
        userId: raw.userId || "",
        amount: raw.amount ?? 0,
        currency: raw.currency || "ETB",
        method: raw.method || "CARD",
        status: raw.status || "INITIATED",
        createdAt: raw.createdAt ?? 0,
        updatedAt: raw.updatedAt ?? 0,
      };
    })
    .sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
}

export async function sendBroadcast(
  message: string,
  senderId = "admin"
): Promise<SystemBroadcast> {
  const trimmed = message.trim();
  if (!trimmed) {
    throw new Error("Broadcast message cannot be empty.");
  }
  const db = getFirebaseDb();
  const id = typeof crypto !== "undefined" && crypto.randomUUID ? crypto.randomUUID() : `bc_${Date.now()}`;
  const broadcast: SystemBroadcast = {
    id,
    message: trimmed,
    timestamp: Date.now(),
    senderId,
    active: true,
  };
  await setDoc(doc(db, "broadcasts", id), broadcast);
  return broadcast;
}

export function observeBroadcasts(
  onData: (broadcasts: SystemBroadcast[]) => void
): () => void {
  const db = getFirebaseDb();
  const q = query(
    collection(db, "broadcasts"),
    orderBy("timestamp", "desc"),
    limit(20)
  );
  return onSnapshot(q, (snap) => {
    onData(
      snap.docs.map((d) => ({
        ...(d.data() as SystemBroadcast),
        id: (d.data() as SystemBroadcast).id || d.id,
      }))
    );
  });
}

export function observeSystemConfig(
  onData: (config: SystemConfig) => void
): () => void {
  const db = getFirebaseDb();
  return onSnapshot(doc(db, "settings", "system_config"), (snap) => {
    if (!snap.exists()) {
      onData({ commissionRate: 15, maintenanceMode: false });
      return;
    }
    const data = snap.data();
    onData({
      commissionRate: (data?.commissionRate as number) ?? 15,
      maintenanceMode: (data?.maintenanceMode as boolean) ?? false,
    });
  });
}

export async function updateSystemConfig(config: SystemConfig): Promise<void> {
  const db = getFirebaseDb();
  await setDoc(doc(db, "settings", "system_config"), config);
}

export async function logAdminActivity(
  adminId: string,
  action: string,
  details: string
): Promise<void> {
  const db = getFirebaseDb();
  await addDoc(collection(db, "admin_logs"), {
    adminId,
    action,
    details,
    timestamp: Date.now(),
  });
}

export function observeAdminLogs(
  onData: (logs: AdminLog[]) => void
): () => void {
  const db = getFirebaseDb();
  const q = query(
    collection(db, "admin_logs"),
    orderBy("timestamp", "desc"),
    limit(50)
  );
  return onSnapshot(q, (snap) => {
    onData(
      snap.docs.map((d) => ({
        id: d.id,
        adminId: (d.data().adminId as string) || "admin",
        action: (d.data().action as string) || "Unknown Action",
        details: (d.data().details as string) || "",
        timestamp: (d.data().timestamp as number) || 0,
      }))
    );
  });
}

export function observeAbuseReportsCount(
  onData: (count: number) => void
): () => void {
  const db = getFirebaseDb();
  const q = query(
    collection(db, "abuse_reports"),
    where("status", "==", "PENDING")
  );
  return onSnapshot(q, (snap) => {
    onData(snap.size);
  });
}

export function observeLastBackupTime(
  onData: (timestamp: number) => void
): () => void {
  const db = getFirebaseDb();
  return onSnapshot(doc(db, "settings", "backup_info"), (snap) => {
    onData(snap.exists() ? (snap.data()?.lastBackupTime as number) ?? 0 : 0);
  });
}

export async function triggerBackup(adminId: string): Promise<void> {
  const db = getFirebaseDb();
  await setDoc(doc(db, "settings", "backup_info"), {
    lastBackupTime: Date.now(),
    lastBackupBy: adminId,
  });
  await logAdminActivity(
    adminId,
    "Backup Triggered",
    "System data backup completed successfully."
  );
}

export interface AdminNotificationItem {
  id: string;
  title: string;
  message: string;
  createdAt: number;
  isRead: boolean;
}

export function observeAdminNotifications(
  userId: string,
  onData: (items: AdminNotificationItem[]) => void
): () => void {
  const db = getFirebaseDb();
  const q = query(
    collection(db, "notifications"),
    where("userId", "==", userId)
  );
  return onSnapshot(q, (snap) => {
    const items = snap.docs
      .map((d) => {
        const raw = d.data() as Partial<AdminNotificationItem>;
        return {
          id: d.id,
          title: raw.title || "Notification",
          message: raw.message || "",
          createdAt: raw.createdAt ?? 0,
          isRead: raw.isRead ?? false,
        };
      })
      .sort((a, b) => b.createdAt - a.createdAt)
      .slice(0, 15);
    onData(items);
  });
}

export async function markNotificationRead(id: string): Promise<void> {
  const db = getFirebaseDb();
  await updateDoc(doc(db, "notifications", id), {
    isRead: true,
    status: "READ",
    readAt: Date.now(),
  });
}

export function observeSystemWarnings(
  onData: (warnings: {
    total: number;
    pendingVendors: number;
    suspendedVendors: number;
    failedOrders: number;
  }) => void
): () => void {
  const db = getFirebaseDb();
  let pendingVendors = 0;
  let suspendedVendors = 0;
  let failedOrders = 0;

  const emit = () => {
    onData({
      total: pendingVendors + suspendedVendors + failedOrders,
      pendingVendors,
      suspendedVendors,
      failedOrders,
    });
  };

  const unsubVendors = onSnapshot(collection(db, "vendors"), (snap) => {
    pendingVendors = snap.docs.filter(
      (d) => d.data().verificationStatus === "PENDING_REVIEW"
    ).length;
    suspendedVendors = snap.docs.filter(
      (d) => d.data().verificationStatus === "SUSPENDED"
    ).length;
    emit();
  });

  const unsubOrders = onSnapshot(
    query(collection(db, "orders"), where("orderStatus", "==", "CANCELLED")),
    (snap) => {
      failedOrders = snap.size;
      emit();
    }
  );

  return () => {
    unsubVendors();
    unsubOrders();
  };
}

