export type UserRole = "CUSTOMER" | "VENDOR" | "ADMIN";

export interface User {
  userId: string;
  displayName?: string | null;
  email: string;
  phoneNumber?: string | null;
  photoUrl?: string | null;
  role: UserRole;
  rewardPoints?: number;
  createdAt: number;
  lastLogin?: number;
  isActive: boolean;
  fcmToken?: string | null;
  bio?: string | null;
  gender?: string | null;
  businessName?: string | null;
}

export type VerificationStatus =
  | "PENDING_REVIEW"
  | "PENDING"
  | "VERIFYING"
  | "APPROVED"
  | "ACTIVE"
  | "VERIFIED"
  | "REJECTED"
  | "SUSPENDED";

export type VendorAction =
  | "APPROVE"
  | "REJECT"
  | "SUSPEND"
  | "REQUEST_INFO"
  | "FLAG";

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
  status?: "pending" | "approved" | "suspended" | "rejected";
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
  verificationStatus: VerificationStatus;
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
  | "INITIATED"
  | "PAYMENT_PENDING"
  | "PAYMENT_PROCESSING"
  | "PAID"
  | "SENT_TO_VENDOR"
  | "PENDING"
  | "ACCEPTED"
  | "PREPARING"
  | "READY"
  | "ON_THE_WAY"
  | "DELIVERED"
  | "COMPLETED"
  | "CANCELLED"
  | "BOOKED"
  | "ARRIVED";

export type OrderType = "DELIVERY" | "TAKEAWAY" | "DINE_IN";

export type PaymentStatus =
  | "INITIATED"
  | "PROCESSING"
  | "SUCCESS"
  | "FAILED"
  | "REFUNDED";

export type PaymentMethod = "CARD" | "MOBILE_MONEY" | "CASH";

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
  customerPhone?: string;
  vendorId: string;
  businessName?: string;
  mealPlanId?: string | null;
  items: OrderItem[];
  totalAmount: number;
  deliveryFee?: number;
  orderStatus: OrderStatus;
  paymentStatus: PaymentStatus;
  paymentMethod: PaymentMethod;
  orderType: OrderType;
  createdAt: number;
  updatedAt: number;
}

export interface Payment {
  paymentId: string;
  orderId: string;
  userId: string;
  amount: number;
  currency: string;
  method: PaymentMethod;
  status: PaymentStatus;
  transactionRef?: string | null;
  chapaRef?: string | null;
  checkoutUrl?: string | null;
  createdAt: number;
  updatedAt: number;
}

export type TicketCategory = "PAYMENT" | "DELIVERY" | "TECHNICAL" | "GENERAL";
export type TicketStatus = "OPEN" | "IN_PROGRESS" | "RESOLVED" | "CLOSED";

export interface SupportTicket {
  ticketId: string;
  userId: string;
  userName: string;
  relatedOrderId?: string | null;
  category: TicketCategory;
  message: string;
  status: TicketStatus;
  createdAt: number;
  updatedAt: number;
}

export interface TicketResponse {
  responseId: string;
  ticketId: string;
  senderId: string;
  senderName: string;
  message: string;
  timestamp: number;
}

export interface Feedback {
  feedbackId: string;
  userId: string;
  userName: string;
  orderId?: string | null;
  vendorId?: string | null;
  vendorName?: string | null;
  rating: number;
  comment: string;
  createdAt: number;
}

export interface SystemBroadcast {
  id: string;
  message: string;
  timestamp: number;
  senderId: string;
  active: boolean;
}

export interface SystemConfig {
  commissionRate: number;
  maintenanceMode: boolean;
}

export interface AdminLog {
  id: string;
  adminId: string;
  action: string;
  details: string;
  timestamp: number;
}

export interface AdminDashboardData {
  totalRevenue: number;
  totalOrders: number;
  activeUsers: number;
  pendingVendors: number;
  activeVendors: number;
  suspendedVendors: number;
  liveOrders: number;
  failedOrders: number;
  todayOrders: number;
  commission: number;
  pendingPayout: number;
  systemWarnings: number;
  recentOrders: Order[];
  allOrders: Order[];
  revenueByDay: { day: string; revenue: number }[];
  topSellingMeals: { mealId: string; name: string; count: number }[];
  categoryDistribution: { category: string; count: number }[];
  fastingRatio: number;
  hourlyDistribution: Record<number, number>;
}
