import {
  addDoc,
  collection,
  doc,
  getDocs,
  limit,
  onSnapshot,
  orderBy,
  query,
  setDoc,
  Timestamp,
  updateDoc,
  where,
} from "firebase/firestore";
import { getFirebaseDb } from "@/config/firebase";
import type {
  AdminAnalyticsData,
  AdminDashboardCounts,
  AdminDashboardData,
  AdminLog,
  BillingConfig,
  DelivererPerformanceOrder,
  Order,
  OrderStatus,
  OrderType,
  Payment,
  PaymentStatus,
  SystemBroadcast,
  SystemConfig,
  User,
  Vendor,
  VendorApplication,
  VendorFeeRecord,
  VendorFeeStatus,
  VendorStatus,
} from "@/types/admin";

function mapUser(id: string, value: Record<string, unknown>): User {
  return {
    userId: typeof value.userId === "string" ? value.userId : id,
    displayName: typeof value.displayName === "string" ? value.displayName : null,
    email: typeof value.email === "string" ? value.email : "",
    phoneNumber: typeof value.phoneNumber === "string" ? value.phoneNumber : null,
    photoUrl: typeof value.photoUrl === "string" ? value.photoUrl : null,
    role:
      value.role === "VENDOR" || value.role === "ADMIN"
        ? value.role
        : "CUSTOMER",
    createdAt: typeof value.createdAt === "number" ? value.createdAt : 0,
    lastLogin: typeof value.lastLogin === "number" ? value.lastLogin : undefined,
    isActive: value.isActive !== false,
    studentId: typeof value.studentId === "string" ? value.studentId : "",
    nationalId: typeof value.nationalId === "string" ? value.nationalId : "",
    department: typeof value.department === "string" ? value.department : "",
    deliveryStatus:
      value.deliveryStatus === "pending" ||
      value.deliveryStatus === "approved" ||
      value.deliveryStatus === "rejected"
        ? value.deliveryStatus
        : "none",
    deliveryGender:
      value.deliveryGender === "MALE" || value.deliveryGender === "FEMALE"
        ? value.deliveryGender
        : undefined,
  };
}

function mapVendor(id: string, value: Record<string, unknown>): Vendor {
  const status: VendorStatus =
    value.status === "approved" ||
    value.status === "suspended" ||
    value.status === "rejected" ||
    value.status === "pending"
      ? value.status
      : "pending";

  return {
    id,
    userId: typeof value.userId === "string" ? value.userId : id,
    businessName:
      typeof value.businessName === "string" ? value.businessName : "",
    businessAddress:
      typeof value.businessAddress === "string" ? value.businessAddress : "",
    payAccountType:
      typeof value.payAccountType === "string" ? value.payAccountType : "",
    payAccountNumber:
      typeof value.payAccountNumber === "string" ? value.payAccountNumber : "",
    payAccountName:
      typeof value.payAccountName === "string" ? value.payAccountName : "",
    status,
    businessTypes: Array.isArray(value.businessTypes)
      ? value.businessTypes.filter((item): item is string => typeof item === "string")
      : [],
    description: typeof value.description === "string" ? value.description : "",
    cuisineTypes: Array.isArray(value.cuisineTypes)
      ? value.cuisineTypes.filter((item): item is string => typeof item === "string")
      : [],
    deliveryRadiusKm:
      typeof value.deliveryRadiusKm === "number" ? value.deliveryRadiusKm : 0,
    phoneNumber: typeof value.phoneNumber === "string" ? value.phoneNumber : "",
    serviceTags: Array.isArray(value.serviceTags)
      ? value.serviceTags.filter((item): item is string => typeof item === "string")
      : [],
    logoUrl: typeof value.logoUrl === "string" ? value.logoUrl : "",
    coverImageUrl:
      typeof value.coverImageUrl === "string" ? value.coverImageUrl : "",
    rating: typeof value.rating === "number" ? value.rating : 0,
    reviewCount: typeof value.reviewCount === "number" ? value.reviewCount : 0,
    totalOrders: typeof value.totalOrders === "number" ? value.totalOrders : 0,
    deliveryFee: typeof value.deliveryFee === "number" ? value.deliveryFee : 0,
    verified: status === "approved",
    profileCompleted: value.profileCompleted === true,
    isActive: value.isActive !== false,
    createdAt: typeof value.createdAt === "number" ? value.createdAt : 0,
    approvedAt: timestampMillis(value.approvedAt),
    latitude: typeof value.latitude === "number" ? value.latitude : null,
    longitude: typeof value.longitude === "number" ? value.longitude : null,
  };
}

function mapOrder(id: string, value: Record<string, unknown>): Order {
  const raw = value as Partial<Order>;
  if (!isOrderStatus(raw.status)) {
    throw new Error(`Order ${id} has an unsupported status.`);
  }
  if (!isOrderType(raw.type)) {
    throw new Error(`Order ${id} has an unsupported type.`);
  }

  return {
    ...raw,
    orderId: typeof raw.orderId === "string" ? raw.orderId : id,
    customerId: typeof raw.customerId === "string" ? raw.customerId : "",
    customerName: typeof raw.customerName === "string" ? raw.customerName : "",
    vendorId: typeof raw.vendorId === "string" ? raw.vendorId : "",
    items: Array.isArray(raw.items) ? raw.items : [],
    foodTotal: typeof raw.foodTotal === "number" ? raw.foodTotal : 0,
    deliveryFee: typeof raw.deliveryFee === "number" ? raw.deliveryFee : 0,
    total: typeof raw.total === "number" ? raw.total : 0,
    type: raw.type,
    paymentStatus:
      raw.paymentStatus === "PAID" ||
      raw.paymentStatus === "PENDING_CHECK" ||
      raw.paymentStatus === "FAILED"
        ? (raw.paymentStatus as PaymentStatus)
        : "NOT_REQUIRED",
    paymentType: raw.paymentType === "TRANSFER" ? "TRANSFER" : "CASH",
    status: raw.status,
    createdAt: typeof raw.createdAt === "number" ? raw.createdAt : 0,
    deliveredAt: timestampMillis(value.deliveredAt),
    pickedUpAt: timestampMillis(value.pickedUpAt),
    arrivedAt: timestampMillis(value.arrivedAt),
    problemReported: value.problemReported === true,
  };
}

function timestampMillis(value: unknown): number | null {
  if (typeof value === "number") return value;
  if (value instanceof Date) return value.getTime();
  if (value instanceof Timestamp) return value.toMillis();
  return null;
}

function isOrderType(value: unknown): value is OrderType {
  return value === "TAKEAWAY" || value === "ONSITE" || value === "DELIVERY";
}

function isOrderStatus(value: unknown): value is OrderStatus {
  return (
    value === "PLACED" ||
    value === "ACCEPTED" ||
    value === "PREPARING" ||
    value === "READY" ||
    value === "PICKED_UP" ||
    value === "DELIVERED" ||
    value === "COMPLETED" ||
    value === "CANCELLED" ||
    value === "REJECTED"
  );
}

export async function getAllUsers(): Promise<User[]> {
  const snapshot = await getDocs(collection(getFirebaseDb(), "users"));
  return snapshot.docs.map((userDoc) =>
    mapUser(userDoc.id, userDoc.data()),
  );
}

export async function updateUserStatus(
  userId: string,
  isActive: boolean,
): Promise<void> {
  await updateDoc(doc(getFirebaseDb(), "users", userId), { isActive });
}

export async function getVendorApplications(): Promise<VendorApplication[]> {
  const db = getFirebaseDb();
  const [usersSnapshot, vendorsSnapshot] = await Promise.all([
    getDocs(collection(db, "users")),
    getDocs(collection(db, "vendors")),
  ]);
  const vendorUsers = usersSnapshot.docs
    .map((userDoc) => mapUser(userDoc.id, userDoc.data()))
    .filter((user) => user.role === "VENDOR");
  const vendors = vendorsSnapshot.docs.map((vendorDoc) =>
    mapVendor(vendorDoc.id, vendorDoc.data()),
  );

  return vendorUsers.map((user) => ({
    user,
    vendor: vendors.find((vendor) => vendor.userId === user.userId) ?? null,
  }));
}

export async function updateVendorStatus(
  userId: string,
  status: VendorStatus,
): Promise<void> {
  const payload: Record<string, unknown> = { status };
  if (status === "approved") {
    payload.approvedAt = Date.now();
  }
  await updateDoc(doc(getFirebaseDb(), "vendors", userId), payload);
}

export async function getVendors(): Promise<Vendor[]> {
  const snapshot = await getDocs(collection(getFirebaseDb(), "vendors"));
  return snapshot.docs.map((d) => mapVendor(d.id, d.data()));
}

export async function getOrders(): Promise<Order[]> {
  const snapshot = await getDocs(collection(getFirebaseDb(), "orders"));
  return snapshot.docs.map((d) => mapOrder(d.id, d.data()));
}

export function observeAdminDashboardCounts(
  onData: (counts: AdminDashboardCounts) => void,
  onError: (message: string) => void,
): () => void {
  const db = getFirebaseDb();
  const startOfMonth = new Date();
  startOfMonth.setDate(1);
  startOfMonth.setHours(0, 0, 0, 0);

  let pendingVendors: number | null = null;
  let pendingDeliverers: number | null = null;
  let totalVendors: number | null = null;
  let monthOrders: number | null = null;

  const emit = () => {
    if (
      pendingVendors !== null &&
      pendingDeliverers !== null &&
      totalVendors !== null &&
      monthOrders !== null
    ) {
      onData({ pendingVendors, pendingDeliverers, totalVendors, monthOrders });
    }
  };
  const handleError = (error: Error) => onError(error.message);
  const unsubscribers = [
    onSnapshot(
      query(collection(db, "vendors"), where("status", "==", "pending")),
      (snapshot) => {
        pendingVendors = snapshot.size;
        emit();
      },
      handleError,
    ),
    onSnapshot(
      query(collection(db, "users"), where("deliveryStatus", "==", "pending")),
      (snapshot) => {
        pendingDeliverers = snapshot.size;
        emit();
      },
      handleError,
    ),
    onSnapshot(
      collection(db, "vendors"),
      (snapshot) => {
        totalVendors = snapshot.size;
        emit();
      },
      handleError,
    ),
    onSnapshot(
      query(
        collection(db, "orders"),
        where("createdAt", ">=", startOfMonth.getTime()),
      ),
      (snapshot) => {
        monthOrders = snapshot.size;
        emit();
      },
      handleError,
    ),
  ];

  return () => unsubscribers.forEach((unsubscribe) => unsubscribe());
}

export function observeAdminAnalytics(
  onData: (analytics: AdminAnalyticsData) => void,
  onError: (message: string) => void,
): () => void {
  const db = getFirebaseDb();
  const startOfMonth = new Date();
  startOfMonth.setDate(1);
  startOfMonth.setHours(0, 0, 0, 0);
  const monthStartMs = startOfMonth.getTime();

  let vendorsDocs: Vendor[] | null = null;
  let usersDocs: User[] | null = null;
  let ordersDocs: Order[] | null = null;

  const emit = () => {
    if (!vendorsDocs || !usersDocs || !ordersDocs) return;

    const pendingVendors = vendorsDocs.filter((v) => v.status === "pending").length;
    const totalVendors = vendorsDocs.length;
    const pendingDeliverers = usersDocs.filter((u) => u.deliveryStatus === "pending").length;
    const approvedDeliverersCount = usersDocs.filter((u) => u.deliveryStatus === "approved").length;
    const customersCount = usersDocs.filter((u) => u.role === "CUSTOMER").length;
    const totalUsersCount = usersDocs.length;

    const monthOrders = ordersDocs.filter((o) => o.createdAt >= monthStartMs).length;
    const monthRevenue = ordersDocs
      .filter((o) => (o.status === "DELIVERED" || o.status === "COMPLETED") && o.createdAt >= monthStartMs)
      .reduce((sum, o) => sum + (o.total || 0), 0);
    const totalRevenue = ordersDocs
      .filter((o) => o.status === "DELIVERED" || o.status === "COMPLETED")
      .reduce((sum, o) => sum + (o.total || 0), 0);

    const completedOrdersCount = ordersDocs.filter((o) => o.status === "DELIVERED" || o.status === "COMPLETED").length;
    const activeOrdersCount = ordersDocs.filter((o) =>
      ["PLACED", "ACCEPTED", "PREPARING", "READY", "PICKED_UP"].includes(o.status)
    ).length;
    const cancelledOrdersCount = ordersDocs.filter((o) => o.status === "CANCELLED" || o.status === "REJECTED").length;

    const deliveryOrdersCount = ordersDocs.filter((o) => o.type === "DELIVERY").length;
    const takeawayOrdersCount = ordersDocs.filter((o) => o.type === "TAKEAWAY").length;
    const onsiteOrdersCount = ordersDocs.filter((o) => o.type === "ONSITE").length;

    const recentOrders = [...ordersDocs].sort((a, b) => b.createdAt - a.createdAt).slice(0, 50);

    onData({
      counts: {
        pendingVendors,
        pendingDeliverers,
        totalVendors,
        monthOrders,
      },
      totalRevenue,
      monthRevenue,
      completedOrdersCount,
      activeOrdersCount,
      cancelledOrdersCount,
      deliveryOrdersCount,
      takeawayOrdersCount,
      onsiteOrdersCount,
      totalUsersCount,
      customersCount,
      approvedDeliverersCount,
      recentOrders,
    });
  };

  const handleError = (error: Error) => onError(error.message);

  const unsub1 = onSnapshot(collection(db, "vendors"), (snapshot) => {
    vendorsDocs = snapshot.docs.map((d) => mapVendor(d.id, d.data()));
    emit();
  }, handleError);

  const unsub2 = onSnapshot(collection(db, "users"), (snapshot) => {
    usersDocs = snapshot.docs.map((d) => mapUser(d.id, d.data()));
    emit();
  }, handleError);

  const unsub3 = onSnapshot(collection(db, "orders"), (snapshot) => {
    ordersDocs = snapshot.docs.map((d) => mapOrder(d.id, d.data()));
    emit();
  }, handleError);

  return () => {
    unsub1();
    unsub2();
    unsub3();
  };
}

export function observeDeliverers(
  onData: (lists: { pending: User[]; approved: User[] }) => void,
  onError: (message: string) => void,
): () => void {
  return onSnapshot(
    query(
      collection(getFirebaseDb(), "users"),
      where("deliveryStatus", "in", ["pending", "approved"]),
    ),
    (snapshot) => {
      const deliverers = snapshot.docs.map((userDoc) =>
        mapUser(userDoc.id, userDoc.data()),
      );
      onData({
        pending: deliverers.filter(
          (deliverer) => deliverer.deliveryStatus === "pending",
        ),
        approved: deliverers.filter(
          (deliverer) => deliverer.deliveryStatus === "approved",
        ),
      });
    },
    (error) => onError(error.message),
  );
}

export function observeMonthlyDeliveredOrders(
  month: string,
  onData: (orders: DelivererPerformanceOrder[]) => void,
  onError: (message: string) => void,
): () => void {
  const parsed = /^(\d{4})-(\d{2})$/.exec(month);
  if (!parsed) {
    onError("Choose a valid month to load delivery totals.");
    return () => undefined;
  }
  const year = Number(parsed[1]);
  const monthIndex = Number(parsed[2]) - 1;
  if (monthIndex < 0 || monthIndex > 11) {
    onError("Choose a valid month to load delivery totals.");
    return () => undefined;
  }
  const startMs = new Date(year, monthIndex, 1).getTime();
  const endMs = new Date(year, monthIndex + 1, 1).getTime();

  return onSnapshot(
    query(
      collection(getFirebaseDb(), "orders"),
      where("status", "==", "DELIVERED"),
    ),
    (snapshot) => {
      onData(
        snapshot.docs.flatMap((orderDoc) => {
          const value = orderDoc.data();
          const deliveredAt = timestampMillis(value.deliveredAt);
          const refTime = deliveredAt ?? timestampMillis(value.createdAt);
          if (refTime === null || refTime < startMs || refTime >= endMs) {
            return [];
          }
          return [
            {
              delivererId:
                typeof value.delivererId === "string" ? value.delivererId : "",
              pickedUpAt: timestampMillis(value.pickedUpAt),
              arrivedAt: timestampMillis(value.arrivedAt),
              deliveredAt,
              problemReported: value.problemReported === true,
            },
          ];
        }),
      );
    },
    () => onError("Could not load delivery totals for this month. Try again."),
  );
}

export async function updateDelivererStatus(
  userId: string,
  deliveryStatus: "approved" | "rejected" | "suspended",
): Promise<void> {
  const update =
    deliveryStatus === "approved"
      ? { deliveryStatus, isActive: true }
      : deliveryStatus === "suspended"
        ? { deliveryStatus: "rejected", isActive: false }
        : { deliveryStatus };
  await updateDoc(doc(getFirebaseDb(), "users", userId), update);
}

export function observeDashboardData(
  onData: (data: AdminDashboardData) => void,
  onError: (message: string) => void,
): () => void {
  const db = getFirebaseDb();
  let orders: Order[] = [];
  let users: User[] = [];
  let vendors: Vendor[] = [];
  let commissionRate = 0.15;
  let openTickets = 0;

  const emit = () => {
    const completed = orders.filter((o) => o.status === "DELIVERED" || o.status === "COMPLETED");
    const totalRevenue = completed.reduce((sum, o) => sum + (o.total || 0), 0);
    const activeUsers = users.filter((u) => u.isActive !== false).length;
    const pendingVendors = vendors.filter((v) => v.status === "pending").length;
    const activeVendors = vendors.filter((v) => v.status === "approved").length;
    const suspendedVendors = vendors.filter((v) => v.status === "suspended").length;
    const liveOrders = orders.filter((o) =>
      ["PLACED", "ACCEPTED", "PREPARING", "READY", "PICKED_UP"].includes(o.status),
    ).length;
    const failedOrders = orders.filter((o) => o.status === "CANCELLED" || o.status === "REJECTED").length;
    const dayStart = new Date();
    dayStart.setHours(0, 0, 0, 0);
    const todayOrders = orders.filter((o) => o.createdAt >= dayStart.getTime()).length;
    const commission = totalRevenue * commissionRate;
    const pendingPayout = Math.max(0, totalRevenue - commission);

    const dayBuckets = new Map<string, number>();
    for (let i = 6; i >= 0; i--) {
      const d = new Date(Date.now() - i * 86400000);
      dayBuckets.set(d.toLocaleDateString("en-US", { weekday: "short" }), 0);
    }
    completed.forEach((o) => {
      if (!o.createdAt) return;
      const label = new Date(o.createdAt).toLocaleDateString("en-US", { weekday: "short" });
      if (dayBuckets.has(label)) {
        dayBuckets.set(label, (dayBuckets.get(label) || 0) + (o.total || 0));
      }
    });
    const revenueByDay = Array.from(dayBuckets.entries()).map(([day, revenue]) => ({ day, revenue }));

    const mealCounts = new Map<string, { mealId: string; name: string; count: number }>();
    const categoryCounts = new Map<string, number>();
    let totalItems = 0;
    let fastingItems = 0;
    const hourlyDistribution: Record<number, number> = {};

    orders.forEach((o) => {
      if (o.createdAt) {
        const hr = new Date(o.createdAt).getHours();
        hourlyDistribution[hr] = (hourlyDistribution[hr] || 0) + 1;
      }
      (o.items || []).forEach((item) => {
        const qty = item.quantity || 1;
        totalItems += qty;
        if (item.fastingFriendly) fastingItems += qty;
        const prev = mealCounts.get(item.mealId || item.name) || {
          mealId: item.mealId || item.name,
          name: item.name || "Meal",
          count: 0,
        };
        prev.count += qty;
        mealCounts.set(item.mealId || item.name, prev);
        const cat = item.category || "Other";
        categoryCounts.set(cat, (categoryCounts.get(cat) || 0) + qty);
      });
    });

    const sortedOrders = [...orders].sort((a, b) => b.createdAt - a.createdAt);
    onData({
      totalRevenue,
      totalOrders: orders.length,
      activeUsers,
      pendingVendors,
      activeVendors,
      suspendedVendors,
      liveOrders,
      failedOrders,
      todayOrders,
      commission,
      pendingPayout,
      systemWarnings: pendingVendors + suspendedVendors + failedOrders + openTickets,
      recentOrders: sortedOrders.slice(0, 20),
      allOrders: sortedOrders,
      revenueByDay,
      topSellingMeals: Array.from(mealCounts.values()).sort((a, b) => b.count - a.count).slice(0, 6),
      categoryDistribution: Array.from(categoryCounts.entries())
        .map(([category, count]) => ({ category, count }))
        .sort((a, b) => b.count - a.count),
      fastingRatio: totalItems > 0 ? fastingItems / totalItems : 0,
      hourlyDistribution,
    });
  };

  const handleError = (err: Error) => onError(err.message);
  const unsubs = [
    onSnapshot(collection(db, "orders"), (snap) => {
      orders = snap.docs.flatMap((d) => {
        try {
          return [mapOrder(d.id, d.data())];
        } catch {
          return [];
        }
      });
      emit();
    }, handleError),
    onSnapshot(collection(db, "users"), (snap) => {
      users = snap.docs.map((d) => mapUser(d.id, d.data()));
      emit();
    }, handleError),
    onSnapshot(collection(db, "vendors"), (snap) => {
      vendors = snap.docs.map((d) => mapVendor(d.id, d.data()));
      emit();
    }, handleError),
    onSnapshot(doc(db, "system_config", "global"), (snap) => {
      if (snap.exists() && typeof snap.data().commissionRate === "number") {
        commissionRate = snap.data().commissionRate;
      }
      emit();
    }, () => {}),
    onSnapshot(
      query(collection(db, "support_tickets"), where("status", "==", "OPEN")),
      (snap) => {
        openTickets = snap.size;
        emit();
      },
      () => {},
    ),
  ];

  return () => unsubs.forEach((u) => u());
}

export async function getAllPayments(): Promise<Payment[]> {
  const db = getFirebaseDb();
  const snap = await getDocs(collection(db, "payments"));
  if (!snap.empty) {
    return snap.docs
      .map((d) => {
        const data = d.data();
        return {
          paymentId: String(data.paymentId ?? d.id),
          orderId: String(data.orderId ?? ""),
          userId: String(data.userId ?? ""),
          amount: Number(data.amount ?? 0),
          currency: String(data.currency ?? "ETB"),
          method: String(data.method ?? "TRANSFER"),
          status: String(data.status ?? "PENDING_CHECK"),
          transactionRef: (data.transactionRef as string | null) ?? null,
          chapaRef: (data.chapaRef as string | null) ?? null,
          checkoutUrl: (data.checkoutUrl as string | null) ?? null,
          createdAt: timestampMillis(data.createdAt) ?? 0,
          updatedAt: timestampMillis(data.updatedAt) ?? 0,
        };
      })
      .sort((a, b) => b.createdAt - a.createdAt);
  }
  const ordersSnap = await getDocs(collection(db, "orders"));
  return ordersSnap.docs
    .map((d) => {
      const data = d.data();
      return {
        paymentId: d.id,
        orderId: String(data.orderId ?? d.id),
        userId: String(data.customerId ?? ""),
        amount: Number(data.total ?? 0),
        currency: "ETB",
        method: String(data.paymentType ?? "CASH"),
        status: String(data.paymentStatus ?? "NOT_REQUIRED"),
        transactionRef: (data.paymentRef as string | null) ?? null,
        chapaRef: null,
        checkoutUrl: null,
        createdAt: timestampMillis(data.createdAt) ?? 0,
        updatedAt: timestampMillis(data.createdAt) ?? 0,
      };
    })
    .sort((a, b) => b.createdAt - a.createdAt);
}

export async function sendBroadcast(message: string, senderId: string): Promise<void> {
  const db = getFirebaseDb();
  const payload = { message, timestamp: Date.now(), senderId, active: true };
  await addDoc(collection(db, "broadcasts"), payload);
  await setDoc(doc(db, "system_config", "broadcast"), payload);
}

export function observeBroadcasts(
  onData: (items: SystemBroadcast[]) => void,
  onError?: (message: string) => void,
): () => void {
  const db = getFirebaseDb();
  return onSnapshot(
    query(collection(db, "broadcasts"), orderBy("timestamp", "desc"), limit(30)),
    (snap) => {
      onData(
        snap.docs.map((d) => {
          const data = d.data();
          return {
            id: d.id,
            message: String(data.message ?? ""),
            timestamp: Number(data.timestamp ?? 0),
            senderId: String(data.senderId ?? "admin"),
            active: data.active !== false,
          };
        }),
      );
    },
    (err) => onError?.(err.message),
  );
}

export function observeSystemConfig(
  onData: (config: SystemConfig) => void,
  onError?: (message: string) => void,
): () => void {
  const db = getFirebaseDb();
  return onSnapshot(
    doc(db, "system_config", "global"),
    (snap) => {
      const data = snap.exists() ? snap.data() : {};
      onData({
        commissionRate: typeof data.commissionRate === "number" ? data.commissionRate : 0.15,
        maintenanceMode: data.maintenanceMode === true,
      });
    },
    (err) => onError?.(err.message),
  );
}

export async function updateSystemConfig(config: SystemConfig): Promise<void> {
  await setDoc(doc(getFirebaseDb(), "system_config", "global"), config, { merge: true });
}

export async function logAdminActivity(adminId: string, action: string, details: string): Promise<void> {
  await addDoc(collection(getFirebaseDb(), "admin_logs"), {
    adminId,
    action,
    details,
    timestamp: Date.now(),
  });
}

export function observeAdminLogs(
  onData: (logs: AdminLog[]) => void,
  onError?: (message: string) => void,
): () => void {
  return onSnapshot(
    query(collection(getFirebaseDb(), "admin_logs"), orderBy("timestamp", "desc"), limit(50)),
    (snap) => {
      onData(
        snap.docs.map((d) => {
          const data = d.data();
          return {
            id: d.id,
            adminId: String(data.adminId ?? "admin"),
            action: String(data.action ?? ""),
            details: String(data.details ?? ""),
            timestamp: Number(data.timestamp ?? 0),
          };
        }),
      );
    },
    (err) => onError?.(err.message),
  );
}

export function observeAbuseReportsCount(onData: (count: number) => void): () => void {
  return onSnapshot(
    query(collection(getFirebaseDb(), "support_tickets"), where("status", "==", "OPEN")),
    (snap) => onData(snap.size),
    () => onData(0),
  );
}

export function observeLastBackupTime(onData: (ts: number) => void): () => void {
  return onSnapshot(
    doc(getFirebaseDb(), "system_config", "backup"),
    (snap) => onData(snap.exists() && typeof snap.data().lastBackupAt === "number" ? snap.data().lastBackupAt : 0),
    () => onData(0),
  );
}

export async function triggerBackup(adminId: string): Promise<void> {
  const ts = Date.now();
  await setDoc(doc(getFirebaseDb(), "system_config", "backup"), { lastBackupAt: ts, triggeredBy: adminId }, { merge: true });
  await logAdminActivity(adminId, "BACKUP_TRIGGERED", "Triggered system data backup snapshot");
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
  onData: (items: AdminNotificationItem[]) => void,
): () => void {
  const db = getFirebaseDb();
  return onSnapshot(
    query(collection(db, "notifications"), where("userId", "==", userId), limit(20)),
    (snap) => {
      const list = snap.docs
        .map((d) => {
          const data = d.data();
          return {
            id: d.id,
            title: String(data.title ?? "Notification"),
            message: String(data.message ?? data.body ?? ""),
            createdAt: timestampMillis(data.createdAt ?? data.timestamp) ?? 0,
            isRead: data.isRead === true || data.read === true,
          };
        })
        .sort((a, b) => b.createdAt - a.createdAt);
      onData(list);
    },
    () => onData([]),
  );
}

export async function markNotificationRead(id: string): Promise<void> {
  await updateDoc(doc(getFirebaseDb(), "notifications", id), { isRead: true, read: true });
}

export function observeSystemWarnings(
  onData: (warnings: { total: number; pendingVendors: number; suspendedVendors: number; failedOrders: number }) => void,
): () => void {
  return observeDashboardData(
    (d) =>
      onData({
        total: d.pendingVendors + d.suspendedVendors + d.failedOrders,
        pendingVendors: d.pendingVendors,
        suspendedVendors: d.suspendedVendors,
        failedOrders: d.failedOrders,
      }),
    () => {},
  );
}

const CYCLE_MS = 30 * 24 * 60 * 60 * 1000;

export function computeVendorCycle(
  approvedAt: number | null | undefined,
  createdAt: number,
  now: number = Date.now(),
): { cycleIndex: number; cycleStart: number; cycleEnd: number; daysRemaining: number } {
  const anchor = approvedAt && approvedAt > 0 ? approvedAt : createdAt > 0 ? createdAt : now;
  const elapsed = Math.max(0, now - anchor);
  const cycleIndex = Math.floor(elapsed / CYCLE_MS);
  const cycleStart = anchor + cycleIndex * CYCLE_MS;
  const cycleEnd = cycleStart + CYCLE_MS;
  const daysRemaining = Math.max(0, Math.ceil((cycleEnd - now) / (24 * 60 * 60 * 1000)));
  return { cycleIndex, cycleStart, cycleEnd, daysRemaining };
}

export function observeBillingConfig(
  onData: (config: BillingConfig) => void,
  onError?: (message: string) => void,
): () => void {
  return onSnapshot(
    doc(getFirebaseDb(), "system_config", "billing"),
    (snap) => {
      const data = snap.exists() ? snap.data() : {};
      onData({
        feeRate: typeof data.feeRate === "number" ? data.feeRate : 0.02,
        accountType: typeof data.accountType === "string" ? data.accountType : "Telebirr",
        accountNumber: typeof data.accountNumber === "string" ? data.accountNumber : "",
        accountName: typeof data.accountName === "string" ? data.accountName : "",
      });
    },
    (err) => onError?.(err.message),
  );
}

export async function saveBillingConfig(config: BillingConfig): Promise<void> {
  await setDoc(doc(getFirebaseDb(), "system_config", "billing"), config, { merge: true });
}

export function observeVendorFees(
  onData: (fees: VendorFeeRecord[]) => void,
  onError?: (message: string) => void,
): () => void {
  return onSnapshot(
    collection(getFirebaseDb(), "vendor_fees"),
    (snap) => {
      onData(
        snap.docs.map((d) => {
          const data = d.data();
          const status = data.status;
          const validStatus: VendorFeeStatus =
            status === "PENDING_CHECK" || status === "PAID" || status === "REJECTED"
              ? status
              : "UNPAID";
          return {
            id: d.id,
            vendorId: String(data.vendorId ?? ""),
            vendorName: String(data.vendorName ?? ""),
            cycleIndex: Number(data.cycleIndex ?? 0),
            cycleStart: Number(data.cycleStart ?? 0),
            cycleEnd: Number(data.cycleEnd ?? 0),
            totalSales: Number(data.totalSales ?? 0),
            feeRate: Number(data.feeRate ?? 0.02),
            feeAmount: Number(data.feeAmount ?? 0),
            status: validStatus,
            paymentRef: typeof data.paymentRef === "string" ? data.paymentRef : null,
            notifiedAt: timestampMillis(data.notifiedAt),
            submittedAt: timestampMillis(data.submittedAt),
            paidAt: timestampMillis(data.paidAt),
          };
        }),
      );
    },
    (err) => onError?.(err.message),
  );
}

export async function sendVendorFeeNotice(params: {
  vendorId: string;
  vendorUserId: string;
  vendorName: string;
  cycleIndex: number;
  cycleStart: number;
  cycleEnd: number;
  totalSales: number;
  feeRate: number;
  feeAmount: number;
  billing: BillingConfig;
}): Promise<void> {
  const db = getFirebaseDb();
  const id = `${params.vendorId}_${params.cycleIndex}`;
  const now = Date.now();
  await setDoc(
    doc(db, "vendor_fees", id),
    {
      vendorId: params.vendorId,
      vendorName: params.vendorName,
      cycleIndex: params.cycleIndex,
      cycleStart: params.cycleStart,
      cycleEnd: params.cycleEnd,
      totalSales: params.totalSales,
      feeRate: params.feeRate,
      feeAmount: params.feeAmount,
      status: "UNPAID",
      notifiedAt: now,
    },
    { merge: true },
  );

  const accountDetails = params.billing.accountNumber
    ? `Send to ${params.billing.accountType}: ${params.billing.accountNumber} (${params.billing.accountName || "ZapFood Admin"}).`
    : "Check your dashboard for payment instructions.";

  await addDoc(collection(db, "notifications"), {
    userId: params.vendorUserId,
    title: "Monthly Platform Fee (2%)",
    message: `Sales: ETB ${params.totalSales.toFixed(2)} · Fee due: ETB ${params.feeAmount.toFixed(2)}. ${accountDetails}`,
    type: "PLATFORM_FEE",
    createdAt: now,
    isRead: false,
    read: false,
  });
}

export async function updateVendorFeeStatus(
  feeId: string,
  status: "PAID" | "REJECTED",
): Promise<void> {
  const payload: Record<string, unknown> = { status };
  if (status === "PAID") {
    payload.paidAt = Date.now();
  }
  await updateDoc(doc(getFirebaseDb(), "vendor_fees", feeId), payload);
}
