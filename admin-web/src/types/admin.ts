export type UserRole = "CUSTOMER" | "VENDOR" | "ADMIN";

export interface User {
  userId: string;
  displayName?: string | null;
  email: string;
  phoneNumber?: string | null;
  photoUrl?: string | null;
  role: UserRole;
  createdAt: number;
  lastLogin?: number;
  isActive: boolean;
  fcmToken?: string | null;
  bio?: string | null;
  gender?: string | null;
  businessName?: string | null;
  studentId?: string;
  nationalId?: string;
  department?: string;
  deliveryStatus?: "none" | "pending" | "approved" | "rejected";
}

export type VendorStatus = "pending" | "approved" | "suspended" | "rejected";

export interface VendorVerificationInfo {
  businessLicenseUrl?: string;
  taxId?: string;
  sanitationCertificateUrl?: string;
  bankAccountInfo?: string;
  mobileMoneyNumber?: string;
  nationalIdUrl?: string;
  payoutAccountName?: string;
}

export interface Vendor {
  id: string;
  userId: string;
  businessName: string;
  status: VendorStatus;
  businessTypes?: string[];
  description?: string;
  cuisineTypes?: string[];
  deliveryRadiusKm?: number;
  phoneNumber: string;
  serviceTags?: string[];
  logoUrl?: string;
  coverImageUrl?: string;
  rating?: number;
  reviewCount?: number;
  totalOrders?: number;
  deliveryFee?: number;
  verified: boolean;
  profileCompleted: boolean;
  isActive: boolean;
  createdAt: number;
  verificationInfo?: VendorVerificationInfo | null;
  latitude?: number | null;
  longitude?: number | null;
}

export interface VendorApplication {
  user: User;
  vendor: Vendor | null;
}

export type OrderStatus =
  | "PLACED"
  | "ACCEPTED"
  | "PREPARING"
  | "READY"
  | "PICKED_UP"
  | "DELIVERED"
  | "COMPLETED"
  | "CANCELLED"
  | "REJECTED";

export type OrderType = "TAKEAWAY" | "ONSITE" | "DELIVERY";

export type PaymentStatus = "NOT_REQUIRED" | "PENDING_CHECK" | "PAID" | "FAILED";

export type PaymentType = "CASH" | "TRANSFER";

export interface OrderItem {
  mealId: string;
  name: string;
  price: number;
  quantity: number;
  category: string;
  fastingFriendly: boolean;
}

export interface Order {
  orderId: string;
  customerId: string;
  customerName: string;
  vendorId: string;
  businessName?: string;
  items: OrderItem[];
  foodTotal: number;
  deliveryFee: number;
  total: number;
  type: OrderType;
  deliveryArea?: string;
  tableNote?: string;
  paymentRef?: string | null;
  receiptUrl?: string | null;
  paymentStatus: PaymentStatus;
  paymentType: PaymentType;
  status: OrderStatus;
  delivererId?: string;
  delivererName?: string;
  delivererPhone?: string;
  createdAt: number;
}

export interface AdminDashboardCounts {
  pendingVendors: number;
  pendingDeliverers: number;
  todayOrders: number;
}
