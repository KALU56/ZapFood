import {
  collection,
  doc,
  getDocs,
  onSnapshot,
  query,
  Timestamp,
  updateDoc,
  where,
} from "firebase/firestore";
import { getFirebaseDb } from "@/config/firebase";
import type {
  AdminAnalyticsData,
  AdminDashboardCounts,
  DelivererPerformanceOrder,
  Order,
  OrderStatus,
  OrderType,
  PaymentStatus,
  User,
  Vendor,
  VendorApplication,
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
  await updateDoc(doc(getFirebaseDb(), "vendors", userId), { status });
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
  const start = Timestamp.fromDate(new Date(year, monthIndex, 1));
  const end = Timestamp.fromDate(new Date(year, monthIndex + 1, 1));

  return onSnapshot(
    query(
      collection(getFirebaseDb(), "orders"),
      where("status", "==", "DELIVERED"),
      where("deliveredAt", ">=", start),
      where("deliveredAt", "<", end),
    ),
    (snapshot) => {
      onData(
        snapshot.docs.map((orderDoc) => {
          const value = orderDoc.data();
          return {
            delivererId:
              typeof value.delivererId === "string" ? value.delivererId : "",
            pickedUpAt: timestampMillis(value.pickedUpAt),
            arrivedAt: timestampMillis(value.arrivedAt),
            deliveredAt: timestampMillis(value.deliveredAt),
            problemReported: value.problemReported === true,
          };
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
