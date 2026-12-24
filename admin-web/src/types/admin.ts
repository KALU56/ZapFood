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
  approvedAt?: number | null;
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

export interface Payment {
  paymentId: string;
  orderId: string;
  userId: string;
  amount: number;
  currency: string;
  method: string;
  status: string;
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

export interface BillingConfig {
  feeRate: number;
  accountType: string;
  accountNumber: string;
  accountName: string;
}

export type VendorFeeStatus = "UNPAID" | "PENDING_CHECK" | "PAID" | "REJECTED";

export interface VendorFeeRecord {
  id: string;
  vendorId: string;
  vendorName: string;
  cycleIndex: number;
  cycleStart: number;
  cycleEnd: number;
  totalSales: number;
  feeRate: number;
  feeAmount: number;
  status: VendorFeeStatus;
  paymentRef?: string | null;
  notifiedAt?: number | null;
  submittedAt?: number | null;
  paidAt?: number | null;
}
