import {
  collection,
  doc,
  getDocs,
  onSnapshot,
  query,
  updateDoc,
  where,
} from "firebase/firestore";
import { getFirebaseDb } from "@/config/firebase";
import type {
  AdminDashboardCounts,
  Order,
  OrderStatus,
  OrderType,
  PaymentStatus,
  User,
  Vendor,
  VendorApplication,
  VendorStatus,
  VendorVerificationInfo,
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
  };
}

function mapVendorVerificationInfo(value: unknown): VendorVerificationInfo | null {
  if (typeof value !== "object" || value === null) return null;
  const raw = value as Record<string, unknown>;
  return {
    businessLicenseUrl:
      typeof raw.businessLicenseUrl === "string"
        ? raw.businessLicenseUrl
        : undefined,
    taxId: typeof raw.taxId === "string" ? raw.taxId : undefined,
    sanitationCertificateUrl:
      typeof raw.sanitationCertificateUrl === "string"
        ? raw.sanitationCertificateUrl
        : undefined,
    bankAccountInfo:
      typeof raw.bankAccountInfo === "string" ? raw.bankAccountInfo : undefined,
    mobileMoneyNumber:
      typeof raw.mobileMoneyNumber === "string"
        ? raw.mobileMoneyNumber
        : undefined,
    nationalIdUrl:
      typeof raw.nationalIdUrl === "string" ? raw.nationalIdUrl : undefined,
    payoutAccountName:
      typeof raw.payoutAccountName === "string"
        ? raw.payoutAccountName
        : undefined,
  };
}

function mapVendor(id: string, value: Record<string, unknown>): Vendor {
  const legacyStatus = value.verificationStatus;
  const status: VendorStatus =
    value.status === "approved" ||
    value.status === "suspended" ||
    value.status === "rejected" ||
    value.status === "pending"
      ? value.status
      : legacyStatus === "APPROVED" ||
          legacyStatus === "ACTIVE" ||
          legacyStatus === "VERIFIED"
        ? "approved"
        : legacyStatus === "SUSPENDED"
          ? "suspended"
          : legacyStatus === "REJECTED"
            ? "rejected"
            : "pending";

  return {
    id,
    userId: typeof value.userId === "string" ? value.userId : id,
    businessName:
      typeof value.businessName === "string" ? value.businessName : "",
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
    verificationInfo: mapVendorVerificationInfo(value.verificationInfo),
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
  };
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

export function observeAdminDashboardCounts(
  onData: (counts: AdminDashboardCounts) => void,
  onError: (message: string) => void,
): () => void {
  const db = getFirebaseDb();
  const startOfToday = new Date();
  startOfToday.setHours(0, 0, 0, 0);

  let pendingVendors: number | null = null;
  let pendingDeliverers: number | null = null;
  let ordersToday: number | null = null;
  const emit = () => {
    if (
      pendingVendors !== null &&
      pendingDeliverers !== null &&
      ordersToday !== null
    ) {
      onData({ pendingVendors, pendingDeliverers, todayOrders: ordersToday });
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
      query(
        collection(db, "orders"),
        where("createdAt", ">=", startOfToday.getTime()),
      ),
      (snapshot) => {
        ordersToday = snapshot.size;
        emit();
      },
      handleError,
    ),
  ];

  return () => unsubscribers.forEach((unsubscribe) => unsubscribe());
}

export function observeOrders(
  onData: (orders: Order[]) => void,
  onError: (message: string) => void,
): () => void {
  return onSnapshot(
    collection(getFirebaseDb(), "orders"),
    (snapshot) => {
      try {
        const orders = snapshot.docs
          .map((orderDoc) => mapOrder(orderDoc.id, orderDoc.data()))
          .sort((a, b) => b.createdAt - a.createdAt);
        onData(orders);
      } catch (error) {
        onError(
          error instanceof Error ? error.message : "Failed to read orders.",
        );
      }
    },
    (error) => onError(error.message),
  );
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

export async function updateDelivererStatus(
  userId: string,
  deliveryStatus: "approved" | "rejected",
): Promise<void> {
  await updateDoc(doc(getFirebaseDb(), "users", userId), { deliveryStatus });
}
