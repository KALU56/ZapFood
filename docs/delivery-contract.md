# Delivery Module Data Contract & Data Models Specification

## 1. Goal
Define ONE shared data structure for the ZapFood delivery module so multiple developers can build driver-related features concurrently without data model or database schema conflicts.

---

## 2. Shared Data Contract

### 3.1 UserRole
`DRIVER` is added to `UserRole`.
- Role values: `CUSTOMER`, `VENDOR`, `ADMIN`, `DRIVER`.
- Stored in Firestore document `users/{uid}.role` as a `String` name (`"DRIVER"`).

---

### 3.2 Collection `drivers/{uid}` (Private Driver Profile)
Document ID = driver's Firebase User ID (`uid`).

| Field Name | Type | Default Value | Notes |
| :--- | :--- | :--- | :--- |
| `uid` | `String` | `""` | Same as document ID |
| `name` | `String` | `""` | Driver full name |
| `phone` | `String` | `""` | Driver contact phone number |
| `vehicleType` | `String` | `"MOTORBIKE"` | Options: `"MOTORBIKE"`, `"BICYCLE"`, `"CAR"`, `"ON_FOOT"` |
| `plateNumber` | `String?` | `null` | Vehicle license plate number |
| `verificationStatus` | `String` | `"PENDING"` | Options: `"PENDING"`, `"APPROVED"`, `"REJECTED"`, `"SUSPENDED"` |
| `rating` | `Double` | `0.0` | Driver aggregate rating |
| `totalDeliveries` | `Int` | `0` | Number of completed deliveries |
| `createdAt` | `Timestamp?` | `null` | Account creation timestamp |
| `verifiedAt` | `Timestamp?` | `null` | Optional verification timestamp |
| `verifiedBy` | `String?` | `null` | Optional admin UID who verified |
| `rejectionReason` | `String?` | `null` | Optional rejection details |
| `suspendedReason` | `String?` | `null` | Optional suspension details |

---

### 3.3 Collection `driver_presence/{uid}` (Public Presence & Availability)
Readable by vendors and dispatch services. Contains NO phone number and NO location.

| Field Name | Type | Default Value | Notes |
| :--- | :--- | :--- | :--- |
| `uid` | `String` | `""` | Driver UID |
| `name` | `String` | `""` | Driver display name |
| `vehicleType` | `String` | `"MOTORBIKE"` | Vehicle type |
| `isOnline` | `Boolean` | `false` | Whether driver is active on duty |
| `isAvailable` | `Boolean` | `false` | Formula: `isOnline == true && currentOrderId == null` |
| `currentOrderId` | `String?` | `null` | ID of currently assigned order |
| `updatedAt` | `Timestamp?` | `null` | Last presence heartbeat timestamp |

---

### 3.4 Collection `driver_locations/{uid}` (Latest Location Position)
ONE document per driver. Stores real-time GPS location.

| Field Name | Type | Default Value | Notes |
| :--- | :--- | :--- | :--- |
| `uid` | `String` | `""` | Driver UID |
| `orderId` | `String?` | `null` | Active order ID or `null` |
| `location` | `GeoPoint?` | `null` | Firebase `GeoPoint(latitude, longitude)` |
| `updatedAt` | `Timestamp?` | `null` | Server timestamp of last location update |

---

### 3.5 Collection `delivery_requests/{orderId}` (Delivery Requests)
Document ID = Order ID.

| Field Name | Type | Default Value | Notes |
| :--- | :--- | :--- | :--- |
| `orderId` | `String` | `""` | Associated Order ID |
| `vendorId` | `String` | `""` | Restaurant / Vendor ID |
| `vendorName` | `String` | `""` | Restaurant business name |
| `pickupAddress` | `String` | `""` | Street address for pickup |
| `pickupLocation` | `GeoPoint?` | `null` | Vendor location coordinates |
| `dropoffArea` | `String` | `""` | Neighbourhood/Area name (NOT full address) |
| `dropoffLocation` | `GeoPoint?` | `null` | Customer dropoff coordinates |
| `deliveryFee` | `Double` | `0.0` | Delivery earnings fee |
| `status` | `String` | `"OPEN"` | Status (`OPEN`, `OFFERED`, `ACCEPTED`, `PICKED_UP`, `DELIVERED`, `CANCELLED`, `EXPIRED`) |
| `offeredToDriverId` | `String?` | `null` | UID of driver offered targeted dispatch |
| `driverId` | `String?` | `null` | UID of driver who accepted |
| `createdAt` | `Timestamp?` | `null` | Creation timestamp |
| `acceptedAt` | `Timestamp?` | `null` | Accept timestamp |
| `pickedUpAt` | `Timestamp?` | `null` | Pickup timestamp |
| `deliveredAt` | `Timestamp?` | `null` | Delivery completion timestamp |
| `expiresAt` | `Timestamp?` | `null` | Expiration timestamp for targeted offers |
| `declinedBy` | `List<String>` | `emptyList()` | List of driver UIDs who declined or timed out |

---

### 3.6 Order Document Addition: `deliveryAssignment` Map
Optional embedded map on `orders/{orderId}` documents. `null` for old orders and non-delivery orders.

| Field Name | Type | Notes |
| :--- | :--- | :--- |
| `driverId` | `String?` | Assigned driver UID |
| `driverName` | `String?` | Assigned driver name |
| `driverPhone` | `String?` | Assigned driver contact phone |
| `vehicleType` | `String?` | Assigned driver vehicle type |
| `status` | `String?` | Values match `DeliveryStatus` |
| `assignedAt` | `Timestamp?` | Assignment timestamp |
| `pickedUpAt` | `Timestamp?` | Pickup timestamp |
| `deliveredAt` | `Timestamp?` | Delivery completion timestamp |
| `estimatedMinutes` | `Int?` | Estimated delivery time in minutes |
| `estimatedArrivalAt` | `Timestamp?` | Estimated arrival timestamp |

*Note: Customers read driver info exclusively from `orders/{orderId}.deliveryAssignment`, preserving privacy for `drivers/{uid}` profiles.*

---

### 3.7 Delivery Status Flow & State Machine Rules
`OrderStatus` is NOT modified. Delivery progress is tracked via `DeliveryStatus` and `delivery_requests.status`.

```
[Request Created] ──> OPEN ────┬──> OFFERED ──┬──> ACCEPTED ──> PICKED_UP ──> DELIVERED
                        │      │              │
                        │      └──> EXPIRED ──┘
                        │              │
                        └──────────────┴─────────────────────────> CANCELLED
```

#### Allowed State Transitions:
- `OPEN` $\rightarrow$ `OFFERED`, `ACCEPTED`, `CANCELLED`
- `OFFERED` $\rightarrow$ `ACCEPTED`, `OPEN`, `EXPIRED`, `CANCELLED`
- `EXPIRED` $\rightarrow$ `OPEN` (Vendor re-opens request)
- `ACCEPTED` $\rightarrow$ `PICKED_UP`, `CANCELLED`
- `PICKED_UP` $\rightarrow$ `DELIVERED`
- `(OPEN | OFFERED | ACCEPTED)` $\rightarrow$ `CANCELLED`

*Rule: Nothing leaves `DELIVERED` or `CANCELLED`. A cancelled request can only be replaced by a newly created request for the order.*

---

### 3.8 Document `delivery_requests/{orderId}/private/contact` (Protected Customer Info)
Subcollection document stored under `delivery_requests/{orderId}/private/contact`. Accessible ONLY by the vendor and the assigned driver.

| Field Name | Type | Notes |
| :--- | :--- | :--- |
| `customerName` | `String` | Customer first name |
| `customerPhone` | `String` | Customer contact phone |
| `cashToCollect` | `Double?` | Amount to collect for Cash-on-Delivery, or `null` for paid orders |

*Rule: Sensitive customer contact details are NEVER stored in the top-level `delivery_requests/{orderId}` document.*
