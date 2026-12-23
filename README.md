# ZapFood Admin Web

Standalone Next.js (App Router + TypeScript) administration console for ZapFood, connected directly to Firebase Auth and Cloud Firestore on the free Spark plan (no Cloud Storage).

Local notifications need the app to be running and online to see new orders.

- **Setup & Deployment**: See [docs/DEPLOY.md](docs/DEPLOY.md) and [admin-web/README.md](admin-web/README.md)
 
 
# 🍽️ ZapFood — A Real-Time Food Discovery and Flexible Ordering Platform for the Ethiopian Market

> A next-generation Ethiopian food delivery ecosystem combining intelligent meal discovery, smart dine-in experiences, real-time order management, and AI-ready culinary intelligence.



Built with **Kotlin**, **Jetpack Compose**, **Firebase**, and **FastAPI**, ZapFood serves three interconnected platforms:

* 👤 **Customers**
* 🏪 **Vendors**
* 🛡️ **Administrators**

Designed from the ground up for scalability, personalization, and the unique dynamics of Ethiopian dining culture.

---
# ✨ Overview

ZapFood goes beyond traditional food delivery applications.

The platform introduces an intelligent restaurant ecosystem where customers can discover culturally relevant meals, vendors can manage operations in real time, and administrators can monitor platform health through centralized controls.

### Core Innovations

✅ AI-Ready Food Recommendation Engine

✅ QR-Based "Arrive & Eat" Smart Dining

✅ Real-Time Order Synchronization

✅ Ethiopian Fasting-Aware Meal Discovery

✅ Vendor Command Center

✅ Admin Operations Dashboard

✅ Secure Digital Payments with Chapa

✅ Support Ticket Resolution System

---

# 📱 Application Preview

### Customer Experience

| Onboarding: Discover Foods                | Onboarding: Order Your Way                | Onboarding: Smart Recommendations          |
| ----------------------------------------- | ----------------------------------------- | ----------------------------------------- |
| ![](images/customer_onboarding_1.jpg)     | ![](images/customer_onboarding_2.jpg)     | ![](images/customer_onboarding_3.jpg)     |

| Welcome                                   | Authentication                            | Discovery Hub                             |
| ----------------------------------------- | ----------------------------------------- | ----------------------------------------- |
| ![](images/photo_2026-05-17_06-48-19.jpg) | ![](images/photo_2026-05-17_06-50-36.jpg) | ![](images/photo_2026-05-17_06-51-06.jpg) |

| Smart Dine-In                             | Order History                             | Profile                                   |
| ----------------------------------------- | ----------------------------------------- | ----------------------------------------- |
| ![](images/photo_2026-05-17_06-53-13.jpg) | ![](images/photo_2026-05-17_06-36-09.jpg) | ![](images/photo_2026-05-17_06-51-28.jpg) |

### Platform Support Center

| Ticket Resolution Hub                     | Support Tickets Dashboard                 | Platform Feedback Reviews                 |
| ----------------------------------------- | ----------------------------------------- | ----------------------------------------- |
| ![](images/photo_2026-05-17_06-54-41.jpg) | ![](images/support_dashboard_1.jpg)       | ![](images/support_dashboard_2.jpg)       |

---

### 🏪 Vendor Experience

| Dashboard                                 | Order Management                          | Menu Management                           |
| ----------------------------------------- | ----------------------------------------- | ----------------------------------------- |
| ![](images/vendor_dashboard.jpg)          | ![](images/vendor_orders.jpg)             | ![](images/vendor_menu.jpg)               |

| Business Insights                         | Scan Pickup QR                            |
| ----------------------------------------- | ----------------------------------------- |
| ![](images/vendor_analytics.jpg)          | ![](images/vendor_qr_scan.jpg)            |

---

### 🛡️ Admin Experience

| System Overview                           | Control Center                            |
| ----------------------------------------- | ----------------------------------------- |
| ![](images/admin_dashboard.jpg)           | ![](images/admin_control.jpg)             |

---

# 🚀 Key Features

## 👤 Customer Platform

### Intelligent Food Discovery

An adaptive recommendation engine designed specifically for Ethiopian dining habits.

Features include:

* Fasting-aware meal recommendations
* Meat, vegan, and vegetarian categorization
* Personalized food suggestions
* Cuisine-based filtering
* Behavioral preference learning

The recommendation infrastructure is powered by:

```kotlin
EthiopianBehaviorIntelligence
```

allowing future AI personalization and predictive recommendations.

---

### 🍽️ Smart "Arrive & Eat" Experience

Traditional dine-in experiences often require waiting for menus, waiters, and billing.

ZapFood introduces a QR-powered dining workflow:

1. Scan table QR code
2. Automatically check in
3. Browse menu packages
4. Order directly to your table
5. Pay digitally
6. Leave without waiting

Benefits:

* Reduced waiter dependency
* Faster table turnover
* Better customer experience
* Seamless digital payments

---

### 💳 Payments & Spark Plan Architecture

ZapFood runs on the free **Firebase Spark plan** (Firebase Authentication + Cloud Firestore, without Cloud Storage or paid server triggers):

* **Cash or Transfer**: Customers pay with Cash or Transfer using the transfer reference number only (no receipt image uploads).
* **Meal Photos**: Vendors pick a meal photo that is resized to at most 480 px on the long side, compressed as JPEG, and stored as base64 in the meal document's `imageData` field (under 150 KB), with optional `imageUrl` support and a local placeholder fallback.
* **Customer Notifications**: While the Android app is running, it listens to the customer's own Firestore orders and displays local notifications when an order changes status.

---

## 🏪 Vendor Command Center

A complete operational dashboard for restaurants.

### Order Management System

Real-time order lifecycle management:

```text
Pending
   ↓
Accepted
   ↓
Preparing
   ↓
Ready
   ↓
Delivered
```

Every transition is synchronized instantly across customer and vendor devices.

---

### Menu Intelligence Management

Vendors can enrich food listings with structured metadata:

* Cuisine Type
* Protein Level
* Spice Level
* Dietary Tags
* Fasting Compatibility
* Custom Labels

This structure enables advanced search, filtering, and future AI recommendations.

---

### Role-Aware Navigation

Users are automatically routed to the appropriate experience:

* Customer Portal
* Vendor Dashboard
* Admin Console

without requiring separate applications.

---

## 🛡️ Administrative Control Center

### Platform Analytics Dashboard

Administrators gain visibility into:

* Total sales
* Active users
* Vendor activity
* Order volume
* Platform health
* System performance

---

### Vendor Verification Workflow

Structured onboarding review system:

* Vendors submit shop name, location, phone, and payout account details (no document uploads)
* Admins verify vendors in person and approve, reject, or suspend stores from the admin website
* Real-time status updates unlock vendor menu and order tools in the Android app

---

### Support & Dispute Resolution

Centralized support infrastructure:

* Customer tickets
* Vendor disputes
* Live messaging
* Resolution tracking

---

# 🏗️ Architecture

The project follows **Clean Architecture** principles with strict separation of concerns.

```text
Presentation Layer
        │
        ▼
Domain Layer
        │
        ▼
Data Layer
```

### Architectural Patterns

* Clean Architecture
* MVVM
* Repository Pattern
* Use Case Pattern
* State Machines
* Reactive Streams

---

# ⚙️ Technology Stack

## Android

| Technology                  | Purpose                 |
| --------------------------- | ----------------------- |
| Kotlin                      | Core Language           |
| Jetpack Compose             | Modern UI               |
| Coroutines                  | Asynchronous Operations |
| Flow                        | Reactive Streams        |
| Firebase Cloud Messaging    | Push Notifications      |
| Navigation Compose          | Navigation              |
| Manual Dependency Injection | Service Management      |

---

## Backend & Infrastructure

| Technology               | Purpose                |
| ------------------------ | ---------------------- |
| Firebase Auth            | Authentication         |
| Firestore                | Realtime Database      |
| Next.js Admin Web        | Vendor & Order Console |

---

# 📂 Project Structure

```text
app/src/main/java/com/example/food

├── core/
│   ├── common
│   ├── resources
│   └── theme
│
├── data/
│   ├── repositories
│   ├── models
│   └── services
│
├── domain/
│   ├── usecases
│   ├── statemachines
│   └── businesslogic
│
├── ui/
│   ├── screens
│   ├── navigation
│   ├── viewmodels
│   └── components
│
└── MainActivity.kt
```

---

# 🔄 Real-Time Synchronization

The platform leverages Firestore snapshot listeners combined with Kotlin Flows:

```kotlin
callbackFlow { }
```

This enables:

* Instant order updates
* Live ticket conversations
* Real-time vendor notifications
* Synchronized customer experiences

without requiring manual refreshes.

---

# 🧠 AI-Ready Food Intelligence

Every meal is represented using structured culinary metadata.

```kotlin
CuisineType
ProteinLevel
SpiceLevel
Tags[]
```

This design enables future implementation of:

* Vector Search
* Semantic Recommendations
* Personalized Diet Planning
* Predictive Ordering
* AI Food Discovery

without major database redesigns.

---

# 🔒 State-Driven Reliability

Critical business processes use exhaustive state machines.

Examples include:

* Order Lifecycle
* Payment Status
* Ticket Resolution
* Notification Routing

This approach minimizes invalid states and significantly reduces production failures.

---

# 🚀 Getting Started

## Android Setup

```bash
git clone <repository-url>
```

1. Open in Android Studio
2. Add `app/google-services.json` (see [docs/DEPLOY.md](docs/DEPLOY.md))
3. Enable Firebase Authentication (Email/Password) and Cloud Firestore (Spark plan, no Cloud Storage required)
4. Deploy `firestore.rules` and `firestore.indexes.json`
5. Run on Android API 24+

---

## Backend Setup

```bash
cd backend

pip install -r requirements.txt
```

Configure:

```env
CHAPA_SECRET_KEY=
FIREBASE_CREDENTIALS=
```

Run:

```bash
uvicorn app.main:app --reload
```

---

# 🎯 Future Roadmap

### Version 2

* AI meal recommendations
* Customer preference modeling
* Restaurant ranking intelligence

### Version 3

* Driver & logistics module
* Live delivery tracking
* Route optimization

### Version 4

* AI chatbot ordering assistant
* Voice-powered food search
* Advanced analytics platform

---     


### Exhaustive State Machines
Order lifecycles and notification types are strictly governed by exhaustive `when` expressions, ensuring that edge-case states cannot cause UI crashes or silent failures.

---

 
