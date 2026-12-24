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
  deliveryGender?: "MALE" | "FEMALE";
}

export type VendorStatus = "pending" | "approved" | "suspended" | "rejected";

export interface Vendor {
  id: string;
  userId: string;
  businessName: string;
  businessAddress?: string;
  payAccountType?: string;
  payAccountNumber?: string;
  payAccountName?: string;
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

export type PaymentStatus = "INITIATED" | "AWAITING_PAYMENT" | "NOT_REQUIRED" | "PENDING_CHECK" | "PAID" | "FAILED";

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
  dropOffKey?: string;
  dropOffGroup?: "MALE_DORM" | "FEMALE_DORM" | "GATE" | "OTHER";
  tableNote?: string;
  paymentBank?: string | null;
  paymentRef?: string | null;
  paymentExtra?: string | null;
  paymentStatus: PaymentStatus;
  paymentType: PaymentType;
  status: OrderStatus;
  delivererId?: string;
  delivererName?: string;
  delivererPhone?: string;
  createdAt: number;
  deliveredAt?: number | null;
  pickedUpAt?: number | null;
  arrivedAt?: number | null;
  problemReported?: boolean;
}

export interface DelivererPerformanceOrder {
  delivererId: string;
  pickedUpAt: number | null;
  arrivedAt: number | null;
  deliveredAt: number | null;
  problemReported: boolean;
}

export interface DelivererMonthlyStats {
  deliveries: number;
  averageStars: number | null;
  lateCount: number;
  noTimeRecorded: number;
  problemReports: number;
}

export interface AdminDashboardCounts {
  pendingVendors: number;
  pendingDeliverers: number;
  totalVendors: number;
  monthOrders: number;
}

export interface AdminAnalyticsData {
  counts: AdminDashboardCounts;
  totalRevenue: number;
  monthRevenue: number;
  completedOrdersCount: number;
  activeOrdersCount: number;
  cancelledOrdersCount: number;
  deliveryOrdersCount: number;
  takeawayOrdersCount: number;
  onsiteOrdersCount: number;
  totalUsersCount: number;
  customersCount: number;
  approvedDeliverersCount: number;
  recentOrders: Order[];
}
