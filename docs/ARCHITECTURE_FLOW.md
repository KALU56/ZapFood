# ZapFood Architecture, Screen Flow, and Data Flow Guide

This document provides a comprehensive technical overview of the **ZapFood** platform architecture, mobile & web screen navigation flows, data flow patterns, and project file organization.

---

## 1. Architectural Overview

ZapFood is engineered as a modern, real-time food discovery and flexible ordering ecosystem built for the Ethiopian market. It operates under the **Firebase Spark Plan** (fully on-device & serverless using Firebase Authentication and Cloud Firestore, without paid Cloud Storage or server-side Cloud Functions).

### Core Architectural Patterns:
- **MVVM (Model-View-ViewModel)** for Android Kotlin and **Next.js App Router (React + TypeScript)** for the Admin Web Console.
- **Clean Separation of Concerns**:
  - `app/src/main/java/com/example/food/`: Android Customer & Vendor applications.
  - `admin-web/`: Standalone Next.js Admin Console.
  - `data/repository/` & `admin-web/src/services/`: Data access layers communicating with Cloud Firestore and Firebase Auth.

---

## 2. Project File Structure & Key Files

### Android App (`app/`)
```text
com.example.food/
├── MainActivity.kt                      # Single activity hosting Jetpack Navigation graph
├── core/
│   └── util/                            # Utility classes
│       ├── MealImageEncoder.kt          # Resizes & compresses meal photos to base64 (<150KB)
│       └── LocalNotificationHelper.kt   # Manages local push notifications for order status changes
├── data/
│   ├── model/                           # Data models & enums (Order, Meal, Vendor, User)
│   └── repository/                      # Firestore repositories (Order, Meal, Vendor, UserProfile)
└── ui/
    ├── navigation/                      # AppNavigation graph
    ├── screens/
    │   ├── auth/                        # Login & SignUp screens
    │   ├── cart/                        # Shopping cart screen
    │   ├── checkout/                    # Checkout & payment selection (Cash / Transfer)
    │   ├── details/                     # Product details screen
    │   ├── home/                        # Customer discovery home screen
    │   ├── orders/                      # Order history & real-time tracking screens
    │   └── vendor/                      # Vendor dashboard, menu management, & order fulfillment
    └── viewmodel/                       # ViewModels supporting each screen
```

### Admin Web Console (`admin-web/`)
```text
admin-web/
├── src/
    ├── app/
    │   ├── dashboard/page.tsx           # System overview & platform metrics
    │   ├── vendors/page.tsx             # Vendor review & approval workflow (no doc previews)
    │   ├── users/page.tsx               # User account management & role assignments
    │   ├── orders/page.tsx              # Order monitoring & financial oversight
    │   ├── deliverers/page.tsx          # Delivery personnel verification hub
    │   ├── controls/page.tsx            # Platform operational controls
    │   ├── analytics/page.tsx           # Business insights & performance metrics
    │   ├── support/page.tsx             # Support ticket resolution center
    │   └── login/page.tsx               # Admin authentication portal
    ├── components/                      # Reusable UI components (DataTable, Sidebar, Layout)
    ├── services/                        # adminService.ts & authService.ts (Firestore & Auth bindings)
    └── types/                           # TypeScript interfaces and type definitions
```

---

## 3. Comprehensive Screen Flow & Operation Guide

### 3.1 Mobile App Screen Flows (Customer & Vendor)

```mermaid
graph TD
    A[Splash / Welcome] --> B{Authenticated?}
    B -->|No| C[Login / SignUp Screen]
    C --> B
    B -->|Yes| D{User Role}
    
    D -->|Customer| E[Customer Home / Discovery Hub]
    E --> F[Product Details Screen]
    F --> G[Cart Screen]
    G --> H[Checkout Screen (Cash / Transfer Reference)]
    H --> I[Order Tracking Screen & Real-time Notifications]
    
    D -->|Vendor| J[Vendor Dashboard]
    J --> K[Vendor Menu Management (Base64 Image Upload)]
    J --> L[Vendor Orders Fulfillment Screen]
```

#### Detailed Mobile Screen Descriptions:
1. **Auth Screens (`ui/screens/auth/`)**:
   - **LoginScreen.kt**: Authenticates users via email/password. Checks user role and routes accordingly.
   - **SignUpScreen.kt**: Registers new users and creates corresponding profile records in Firestore (`users`, `customers`, or `vendors`).
2. **Customer Screens (`ui/screens/`)**:
   - **HomeScreen.kt**: Discovery hub with fasting/vegan dietary filters, featured restaurants, and meal recommendations.
   - **ProductDetailsScreen.kt**: Displays meal details, pricing, vendor info, and decoded base64 `imageData` (with placeholder fallback).
   - **CartScreen.kt**: Shopping cart management with item quantity adjustment and totals.
   - **CheckoutScreen.kt**: Order placement supporting **Cash** or **Bank Transfer** (using transfer reference numbers only).
   - **OrderTrackingScreen.kt & OrderHistoryScreen.kt**: Real-time tracking of order status (`PLACED` -> `PREPARING` -> `READY` -> `DELIVERED`) with local notification alerts via `LocalNotificationHelper`.
3. **Vendor Screens (`ui/screens/vendor/`)**:
   - **VendorRegistrationScreen.kt**: Business text details submission (shop name, location, phone, bank account info).
   - **VendorMenuManagementScreen.kt**: Menu CRUD with client-side image compression ([MealImageEncoder.kt](file:///home/liora_/ZapFood/app/src/main/java/com/example/food/core/util/MealImageEncoder.kt)) ensuring images remain under 150 KB as Base64 strings.
   - **VendorOrdersScreen.kt**: Real-time incoming order queue for fulfillment and payment validation.

---

### 3.2 Admin Web Console Screen Flows (`admin-web/`)

```mermaid
graph TD
    A[Admin Login Page] -->|Firebase Auth Admin| B[Dashboard Overview]
    B --> C[Vendors Management Page]
    B --> D[Users Management Page]
    B --> E[Orders Oversight Page]
    B --> F[Deliverers Review Page]
    B --> G[Support Tickets Resolution Hub]
    B --> H[Analytics & Platform Controls]
```

#### Detailed Admin Web Page Descriptions:
1. **`admin-web/src/app/login/page.tsx` (Admin Login)**:
   - Authenticates administrative users against Firebase Auth. Verifies admin custom claims / Firestore admin role before granting dashboard access.
2. **`admin-web/src/app/dashboard/page.tsx` (System Overview)**:
   - Central command center displaying live platform metrics (total active orders, registered users, pending vendor approvals, and system revenue summaries).
3. **`admin-web/src/app/vendors/page.tsx` (Vendor Review & Approval)**:
   - Lists registered vendors and their application status (`pending`, `approved`, `suspended`).
   - Admins review vendor business text details (shop name, location, bank account) and approve/reject vendors in person without document file previews (Spark plan optimization).
4. **`admin-web/src/app/users/page.tsx` (User Management)**:
   - Lists all platform users, allowing administrators to inspect user roles, contact info, and manage account statuses.
5. **`admin-web/src/app/orders/page.tsx` (Order Oversight)**:
   - Comprehensive audit log of all customer orders, payment types (Cash/Transfer), payment statuses (`PENDING_CHECK`, `PAID`, `FAILED`), and order lifecycles.
6. **`admin-web/src/app/deliverers/page.tsx` (Delivery Personnel Management)**:
   - Manages delivery student applications, background checks, and delivery board approvals.
7. **`admin-web/src/app/support/page.tsx` (Support Ticket Hub)**:
   - Resolution center for customer and vendor support requests, allowing admins to triage and resolve reported issues.
8. **`admin-web/src/app/analytics/ & controls/`**:
   - Platform controls and performance analytics dashboards.

---

## 4. Data Flow Architecture

```mermaid
sequenceDiagram
    participant UI as Mobile UI / Admin Web UI
    participant VM_Service as ViewModel / Admin Service
    participant Repo as Repository / Firestore SDK
    participant DB as Cloud Firestore

    UI->>VM_Service: User Interaction / Action
    VM_Service->>Repo: Query / Mutation Request
    Repo->>DB: Firestore Read / Write (.await() / onSnapshot)
    DB-->>Repo: Document / Snapshot Data
    Repo-->>VM_Service: Return Data / Flow Emission
    VM_Service-->>UI: State Update / Recomposition
```

### Key Data Flow Mechanisms:
1. **Spark Plan Image Optimization ([MealImageEncoder.kt](file:///home/liora_/ZapFood/app/src/main/java/com/example/food/core/util/MealImageEncoder.kt))**:
   - Vendor meal images are resized (max 480px) and compressed as JPEG (~70 quality, <150 KB) into Base64 strings stored in Firestore (`imageData`).
2. **Real-time Order Synchronization & Local Notifications**:
   - The customer app listens to order changes in real time via Firestore `snapshotListener` (`callbackFlow`).
   - When order status changes, `LocalNotificationHelper` fires a local notification.
3. **Admin Web-to-Firestore Real-Time Binding**:
   - The Next.js admin console uses Firebase SDK listeners (`adminService.ts`) to query and update Firestore collections (`vendors`, `orders`, `users`) in real time.
