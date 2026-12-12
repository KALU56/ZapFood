# ZapFood: Complete Project and Code Handbook

**Repository:** `KALU56/ZapFood`  
**Prepared:** 2026-12-11  
**Purpose:** A standalone technical handbook. A reader should be able to understand, run, modify, test, and review this project using this file without the repository's README or other chat context.

> This handbook describes the code as it exists in the repository. It distinguishes implemented behavior, partial behavior, placeholders, and known limitations.

## 1. What ZapFood Is

ZapFood is a multi-platform food ordering and restaurant operations system for the Ethiopian market. It has:

1. An **Android/Kotlin application** for customers, vendors, drivers, and in-app admin screens.
2. A **Next.js/TypeScript admin web application** for platform administrators.
3. A **FastAPI/Python backend** for Chapa payments, Firebase-backed AI/recommendation services, analytics, and delivery assignment.
4. **Firebase Authentication, Cloud Firestore, Firebase Storage, and Firebase Cloud Messaging** as shared cloud services.

The Android app is the main product implementation. The web console is a separate administration frontend. The FastAPI backend is not the owner of all business operations; Android and web clients write directly to Firestore for many features.

### Intended Roles

| Role | Android experience | Web experience | Backend permissions |
|---|---|---|---|
| `CUSTOMER` | Discovery, cart, checkout, orders, support, addresses | No normal portal | Payment initialization and public AI routes |
| `VENDOR` | Vendor dashboard, orders, menu, analytics, QR, store | No normal portal | Vendor ID required for auto-assignment |
| `DRIVER` | Requests, active delivery, history | No normal portal | Firebase role is required for protected delivery operations |
| `ADMIN` | In-app admin screens | Main Next.js admin console | Role is loaded from `users/{uid}` for protected routes |

Role routing is primarily based on `users/{uid}.role`, with additional UI checks and Firestore rules.

---

## 2. Repository Layout

```text
ZapFood/
├── app/                         Android application
│   ├── src/main/java/com/example/food/
│   │   ├── core/                Cross-cutting errors, QR, security, utilities
│   │   ├── data/                Firebase/API/repository/data model implementations
│   │   ├── domain/              Use cases, managers, gateways, pure business logic
│   │   └── ui/                  Compose screens, navigation, components, view models
│   ├── src/main/AndroidManifest.xml
│   ├── google-services.json     Firebase Android configuration
│   └── build.gradle.kts
├── backend/
│   ├── app/                     FastAPI application
│   │   ├── ai/                  Gemini/prompt/recommendation integration
│   │   ├── auth/                Firebase ID-token and role dependencies
│   │   ├── models/              Pydantic request/response models
│   │   ├── repositories/        Firestore repositories
│   │   ├── routes/              HTTP endpoints
│   │   ├── services/            Payments, delivery, scoring, AI, Firebase
│   │   └── tests/               Backend unit tests
│   ├── ai/                      Standalone AI scoring modules
│   ├── requirements.txt
│   └── .env.example
├── admin-web/
│   ├── src/app/                 Next.js App Router pages
│   ├── src/components/          Shared web components
│   ├── src/hooks/               Auth and theme providers
│   ├── src/services/            Firestore operations
│   ├── src/types/               Admin and domain TypeScript types
│   └── package.json
├── firestore.rules.delivery-proposal
├── build.gradle.kts
├── settings.gradle.kts
└── gradle/libs.versions.toml
```

No deployed root `firestore.rules` or `storage.rules` file exists. `firestore.rules.delivery-proposal` is a rules proposal for delivery features, not evidence that the deployed Firebase project uses it.

---

## 3. Android Application

### 3.1 Build and Runtime

The Android module uses:

- Kotlin
- Jetpack Compose
- Navigation Compose
- ViewModel and Kotlin StateFlow/SharedFlow
- Coroutines
- Room dependencies and KSP
- Firebase Authentication, Firestore, Storage, and Messaging
- OkHttp/Gson
- AndroidX Browser Custom Tabs
- ZXing QR generation/scanning
- Google Play location services
- DataStore preferences
- Coil image loading
- Java 11 bytecode compatibility

Minimum SDK is 24 and compile/target SDK is 36. The module application ID is `com.example.food`, version `1.0`/versionCode `1`.

Release lint/builds do not stop on lint errors. Release minification is disabled.

### 3.2 App Entry Point

`MainActivity` is the Android entry point.

It performs the following:

1. Creates notification channels.
2. Syncs the current FCM token.
3. Requests `POST_NOTIFICATIONS` on Android 13+.
4. Handles notification intent extras and the `zapfood://payment/return` deep link.
5. Applies the DataStore-selected theme.
6. Mounts `AppNavigation`.
7. Displays the global broadcast banner.

`onNewIntent` processes deep links or notification taps when the activity is already running. Notification taps set a pending notifications route. Payment return sets `pendingPaymentReturn`, which the payment UI/ViewModel uses for verification.

The Android manifest requests internet, notification, and fine/coarse location permissions. It declares a location foreground service and an FCM messaging service.

### 3.3 Navigation and Role Routing

`Screen.kt` is the complete route catalog. `AppNavigation.kt` defines the `NavHost`, shared bottom navigation, and reactive role redirects.

Behavior:

- The initial route is `splash_screen`.
- A logged-in vendor is redirected to `vendor_dashboard` if found on a customer route or splash.
- A logged-in driver is redirected to `driver_dashboard`.
- A logged-in admin is redirected to `admin_dashboard_screen`.
- Customer bottom navigation is Home, Menu, Cart, and Profile.
- Vendor bottom navigation is Dashboard, Orders, Menu, Analytics, and Store.
- Android admin bottom navigation is Dashboard, Vendor Management, Orders, Analytics, and Control Center.

Notification navigation is role-guarded through `DeliveryNotificationBuilder.canRoleOpenRoute`.

The Android route catalog includes authentication, onboarding, preferences, customer discovery, cart, checkout, order tracking, support, addresses, notifications, smart-table, vendor, admin, and driver flows.

### 3.4 Android Package-by-Package Reference

#### `core/`

**`core/error/`**
- `ErrorHandler` converts Firebase and network exceptions into readable strings.
- `ValidationMapper` maps validation codes to UI-friendly messages.

**`core/qr/`**
- `QRGeneratorService` creates QR payloads.
- `QRValidationHandler` validates QR contents.
- `SecureQRPayload` provides a protected pickup or table payload model.
- `VendorMenuQRPayload` models vendor menu QR data.

**`core/security/`**
- `SecurityManager` generates and decodes a simulated local token format. These tokens are not Firebase ID tokens or production JWT authorization credentials.

**`core/util/`**
- Analytics tracking, notification channel creation/rendering, local notification building, generic validation, and permission checks are here.

#### `data/model/`

The Android data layer defines the domain objects exchanged with Compose and Firestore:

- `User`, `Customer`, `Admin`, `Vendor`, `VendorApplication`, `Driver`-related types
- `Meal`, `MealPlan`, `MealEnums`, `UserFoodPreference`
- `Address`
- `Cart` is represented through view-model state and order models
- `Order`, `OrderStatusHistory`, `OrderTimeline`, `SmartTableSession`
- `Payment`
- `AIModels`, `AiRecommendationModels`
- `NotificationModels`
- `RewardModels`
- `SupportModels`

Important enums include user roles, meal categories, cuisine/protein/spice levels, order status and type, payment status and method, and support status.

#### `data/api/`

- `PaymentBackendApi` sends payment initialization and verification calls to FastAPI using OkHttp.
- `AiRecommendationApi` communicates with recommendation endpoints.
- `DeliveryBackendApi` communicates with delivery APIs.

Payment and delivery API responses are wrapped in Kotlin `Result` or model results so network failures do not crash the UI.

#### `data/auth/`

`FirebasePhoneAuthService` wraps Firebase Phone Authentication, verification code sending, and credential creation.

#### `data/datastore/`

- `OnboardingDataStore` stores onboarding completion state.
- `SettingsRepository` persists theme and notification/settings preferences.
- `TableSessionDataStore` persists smart-table state.

#### `data/gateway/`

- `ChapaPaymentGateway` is the production adapter to the FastAPI backend.
- `MockPaymentGateway` simulates random success/failure, delay, and verification. It is used by the older `PaymentUseCase`, not the Chapa `PaymentViewModel`.
- `FcmPushManager` delegates push operations.

The mock and production implementations expose the same `PaymentGateway` interface. Because the Android app has two payment paths, it is important to keep the Chapa path as the one used by checkout.

#### `data/remote/`

- `AppFirebaseMessagingService` receives FCM messages and creates local notifications.
- `FCMTokenManager` writes the token back to the user/device state.
- `NotificationService` wraps notification delivery operations.

#### `data/repository/`

Repositories isolate Firestore operations and expose Resources or Flows.

Major repositories:

| Repository | Responsibility |
|---|---|
| `AuthRepository` | Firebase auth, user profile, reset/session data |
| `UserRepository` / `UserProfileRepository` | Current users and profiles |
| `MealRepository` / `MealMetadataRepository` | Meal/menu reads and metadata |
| `MealPlanRepository` | Meal plans |
| `CartRepository` or cart state | Cart operations are distributed across view models/managers |
| `OrderRepository` | Orders and status/payment updates |
| `PaymentRepository` | Payment records and status |
| `AddressRepository` | Saved address CRUD |
| `RecommendationRepository` / `SavedRecommendationRepository` | Recommendation results |
| `InteractionRepository` / `UserPreferenceRepository` | Preference and analytics signals |
| `VendorRepository` / `VendorRealtimeRepository` | Vendor content and real-time updates |
| `FirebaseDeliveryRepository` / `FirebaseDriverRepository` | Delivery requests and fleet operations |
| `SupportRepository` | Tickets and conversations |
| `NotificationRepository` | User notifications |
| `RewardRepository` | Reward points |
| `AdminRepository` | Android admin metrics and controls |

Repositories normally use `FirebaseFirestore`, tasks awaited with `.await()`, `callbackFlow`, or snapshot listeners.

#### `domain/`

**`domain/usecase/`** contains application workflows: authentication, admin operations, analytics, Ethiopian behavior intelligence, AI recommendations, meal plans, orders, payments, profile, rewards, support, notification use cases, and vendor content operations.

**`domain/manager/`** contains critical coordinators:

- Cart pricing
- Checkout pricing
- Delivery
- Menu real-time update
- Notification state/sync
- Order release and state synchronization
- Payment verification
- QR pickup verification
- Recommendations cache
- Table sessions
- Unified orders
- Vendor content sync
- Vendor menu observation
- Vendor onboarding
- Vendor order gatekeeping
- Vendor QR

**`domain/delivery/`** contains delivery notification payload building, notification dispatch, and ETA calculation.

**`domain/gateway/`** defines the payment and push interfaces.

**`domain/model/`** contains additional AI-facing and cross-feature models.

**`domain/util/`** contains pickup token creation and vendor data normalization/seeding/relation resolution.

#### `ui/`

**Navigation and components**

- `ui/navigation` maps routes and role-aware navigation.
- `ui/components` contains reusable navigation bars, text fields, buttons, preference chips, QR display, profile image, snackbars, vendor guards/moderation, and onboarding components.

**Authentication screens**

`SplashScreen`, `WelcomeScreen`, `OnboardingScreen`, `LoginScreen`, `SignUpScreen`, `PhoneLoginScreen`, `OTPVerificationScreen`, `ForgotPasswordScreen`, `ResetPasswordScreen`, and preference onboarding.

Authentication behavior:

- Email/password and Firebase account registration are implemented.
- Phone login uses Firebase phone authentication.
- The auth use case also stores simulated access/refresh token strings. This does not replace Firebase authentication.
- Password reset behavior is split across the app and Firestore/reset-token models; it should be reviewed before production deployment.
- Vendor signup routes to vendor registration.

**Customer screens**

- Home: discovery and recommendation entry points.
- Menu: browse and AI/custom-plan entry points.
- Product details: meal detail.
- Search and global search.
- Cart and checkout.
- Order success and order history.
- Order tracking and pickup QR.
- Smart-table scan/session.
- Meal-plan details/custom plan.
- Address management.
- Profile/preferences/settings/notifications.
- Feedback/support.

**Vendor screens**

- Vendor discovery and storefront
- Registration
- Dashboard
- Orders/order detail
- Menu management
- Analytics
- Store
- Pickup QR scanner
- Menu QR
- Vendor feedback

**Driver screens**

- Verification state
- Dashboard
- Available requests
- Active delivery
- History

**Admin Android screens**

- Dashboard
- User management
- Vendor management and verification detail
- Driver management
- Order monitoring
- Analytics
- Support dashboard
- Control center

**View models**

Android ViewModels live mainly in `ui/viewmodel/`. They convert repository and use-case flows into Compose `StateFlow`s. The root `AppNavigation` instantiates shared view models and passes them to screens, while some independent views instantiate feature-specific view models locally.

---

## 4. Android Feature Workflows

### 4.1 Authentication

`AuthRepository.registerUser`:

1. Calls Firebase email/password creation.
2. Copies the Firebase UID into a `User`.
3. Writes `users/{uid}` to Firestore.
4. Returns `Resource.Success`.

`AuthUseCase` builds user-facing sessions and the simulated token fields. `UserViewModel`/navigation react to Firestore user state to route roles.

Security note: Firestore Auth is the real security mechanism. The simulated token generator in `SecurityManager` and `AuthUseCase` should not be described as production bearer security.

### 4.2 Customer Discovery and Recommendations

The app combines:

- Firestore meal/vendor data
- Local recommendation view models
- `ContextAwareRecommendationEngine`
- `EthiopianBehaviorIntelligence`
- `EthiopianFoodKnowledge`
- Android API calls to the FastAPI AI endpoints

Behavior signals include views, orders, favorites, fasting, meal time, spice, category, vendor affinity, and search history. `UserInteractionTracker` and analytics classes collect or prepare events.

The recommendation engine is not a trained ML model by default. It is primarily weighted heuristics. The backend also contains a scikit-learn similarity engine and optional Gemini generation, but Gemini fallback is heuristic if the key or API call fails.

### 4.3 Cart, Checkout, and Order

Checkout uses:

- `CartViewModel` for cart state
- `CheckoutViewModel` for order type, address, payment method, and placement state
- `CheckoutPricingManager` for subtotal, delivery, packaging, reward discount, and total
- `UnifiedOrderManager` and `OrderStateSynchronizer` for order state

There are two checkout screen implementations: `ui/screens/checkout/CheckoutScreen.kt` and `ui/screens/cart/CheckoutScreen.kt`. The navigation currently imports the package names explicitly; the active route should be confirmed during UI review because both are present.

Supported order concepts include:

- `PICKUP`
- `DELIVERY`
- `DINE_IN` or smart-table concepts
- Cash and card/payment models

The cart or checkout code does not make all assumptions consistently: Cash and Card methods differ in whether payment gateway verification is required, and one older code path uses a mock payment implementation.

### 4.4 Chapa Payment Flow

The intended production implementation is `ChapaPaymentGateway` → `PaymentBackendApi` → FastAPI → Chapa.

1. `PaymentViewModel.initiatePayment(orderId, userId, amount, method)` calls the backend.
2. The backend validates order ownership and duplicate paid state.
3. Firestore payment and order records are created/updated.
4. FastAPI calls Chapa initialize.
5. Android receives `checkoutUrl` and transaction reference.
6. Android opens the URL in a Chrome Custom Tab.
7. The app receives `zapfood://payment/return`.
8. `PaymentViewModel.verifyPayment()` calls the backend, retrying processing responses.
9. On success, Android synchronizes the order and opens success flow.

The Android `PaymentUseCase` is older and uses `MockPaymentGateway` by default. It can mark mock payments successful and update Firestore, so production code should ensure `PaymentViewModel`/Chapa gateway is the one executing.

Refund in `ChapaPaymentGateway` is unsupported from Android; the UI should direct users to server/support.

### 4.5 QR and Smart Dining

Two QR concepts exist:

1. **Vendor/menu QR**: a vendor QR opens a vendor-specific menu.
2. **Pickup QR**: an order is encoded with a pickup token and scanned at pickup.

`QRGeneratorService`, `VendorQRGeneratorService`, `QRValidationHandler`, `QRPickupManager`, and `QRVerificationService` implement payload generation and validation. QR countdown and some data may be mock or display-only in individual screens.

Smart table flow:

1. Customer scans table QR.
2. A smart-table session is created or restored.
3. Checkout initializes with the session.
4. The order is marked or associated for dine-in behavior.

The exact table QR backend contract is not centralized in a deployable API and uses Android models and Firestore state.

### 4.6 Notifications

FCM token sync, notification channels, local notification rendering, notification repository sync, unread count, and click routing are implemented.

Broadcasts from the web use a Firestore `broadcasts` collection and are consumed by the Android `BroadcastBanner`.

Notifications route customers/admins/vendors/drivers according to their roles and notification type.

### 4.7 Delivery

Delivery features include:

- Driver presence online/available state
- Driver location sharing foreground service
- Delivery requests
- Nearest or longest-waiting driver ranking
- Offer timeout
- Accept/decline/pickup/delivered progression
- ETA calculation
- Vendor and customer notifications
- Private customer contact subcollection

The backend auto-assignment service is the authoritative timeout/offer mechanism. It verifies the vendor owns the order and is protected by Firebase ID-token role verification.

Candidate ranking:

- Fresh location within `MAX_LOCATION_AGE_SECONDS` (default 120 seconds) is ranked by Haversine distance.
- If no fresh location exists, online/available approved drivers are ranked by oldest presence first.
- Declined drivers are excluded.
- Drivers with a current order are excluded.

Offer timeout defaults to 45 seconds, maximum attempts 5, overall deadline 300 seconds, and scanner interval 10 seconds.

### 4.8 Vendor Operations

Vendor features include menu item CRUD, dashboard metrics, order status progression, analytics, pickup QR scanning, and storefront discovery. Firestore is the primary persistence layer.

Vendor registration includes business details and document fields. Document viewer currently has mock download behavior rather than real download for at least one UI path.

### 4.9 Support

Customer support and vendor/admin support use Firestore-backed ticket/reply models. Android `SupportUseCase` has mock notification hooks. Web support observes and updates all tickets, and sends responses.

---

## 5. Android Screen-to-Code Map

| Area | Main screens | Primary logic |
|---|---|---|
| Auth | Splash, Welcome, Login, Sign Up, Phone/OTP, Reset | `AuthViewModel`, `AuthUseCase`, `AuthRepository` |
| Discovery | Home, Menu, Search, Vendor Discovery | Meal/view/recommendation ViewModels and repositories |
| Preferences | Onboarding, Smart Preference, Custom Plan | preference and behavior repositories/use cases |
| Commerce | Cart, Checkout, Order Success | cart/checkout/order/payment view models/managers |
| Orders | History, Tracking, Pickup QR, Smart Table | order/delivery/table repositories and managers |
| Profile | Profile, Profile Edit, Advanced Edit, Address | profile/address/preference repositories |
| Vendor | Dashboard, Orders, Menu, Analytics, Store, QR | vendor repositories/state managers/use cases |
| Driver | Dashboard, Requests, Active, History | delivery and driver repositories/service |
| Admin | Dashboard, Users, Vendors, Orders, Analytics, Control | Android `AdminRepository`/ViewModels |
| Support | Customer tickets, Feedback, Admin support | support repository/use case |
| Settings | App/notification settings | DataStore/settings repository/ViewModels |

---

## 6. FastAPI Backend

### 6.1 Startup

`backend/app/main.py`:

- Calls Firebase initialization.
- Loads settings.
- Mounts payment, recommendation, similarity, combo, AI, analytics, and delivery routers.
- Enables CORS.
- Starts the delivery timeout scanner as an asyncio background task.
- Exposes `/docs` and `/redoc` only when `BACKEND_DEBUG=true`.
- Root `/` returns service metadata rather than redirecting to docs; `/api/health` is the health endpoint.

CORS allows localhost and wildcard origins. Wildcard CORS should be restricted in production.

### 6.2 Firebase Initialization

`app/services/firebase_client.py`:

- Initializes Firebase Admin with `FIREBASE_CREDENTIALS_PATH`, environment credentials, or application default credentials.
- Exposes synchronous Firestore helpers and async Firestore wrappers.
- Supports transaction execution.
- Creates UTC millisecond timestamps.

Firebase initialization failure is not always fatal at startup; routes may continue while reporting not connected.

### 6.3 Backend Authentication

`app/auth/__init__.py`:

- Reads `Authorization: Bearer <Firebase ID token>`.
- Calls Firebase Admin `verify_id_token`.
- Reads `users/{uid}` for the role.
- Requires a Firebase user UID.
- Defines vendor and role dependencies.

Payment and public recommendation routes are not consistently protected by these dependencies. The payment route validates order ownership inside `PaymentService`.

### 6.4 Backend Configuration

Environment settings:

| Variable | Default | Meaning |
|---|---|---|
| `BACKEND_BASE_URL` | `http://localhost:8000` | Public backend URL used for callbacks |
| `BACKEND_DEBUG` | `true` | Enables docs and debug details |
| `FIREBASE_CREDENTIALS_PATH` | `./firebase-service-account.json` | Firebase Admin credential JSON |
| `GOOGLE_CLOUD_PROJECT` | None | Optional project setting |
| `CHAPA_SECRET_KEY` | None | Chapa server secret |
| `CHAPA_PUBLIC_KEY` | None | Public key, if needed |
| `CHAPA_WEBHOOK_SECRET` | None | Webhook signature secret |
| `CHAPA_BASE_URL` | `https://api.chapa.co/v1` | Chapa API |
| `GEMINI_API_KEY` | None | Optional Gemini key |
| `GEMINI_MODEL_NAME` | `gemini-2.0-flash` | Gemini model |
| `DEFAULT_CURRENCY` | `ETB` | Currency |
| `OFFER_TIMEOUT_SECONDS` | `45` | Delivery offer timeout |
| `MAX_ASSIGNMENT_ATTEMPTS` | `5` | Maximum offered drivers |
| `MAX_LOCATION_AGE_SECONDS` | `120` | Fresh location threshold |
| `ASSIGNMENT_DEADLINE_SECONDS` | `300` | Overall assignment deadline |
| `ASSIGNMENT_SCAN_INTERVAL_SECONDS` | `10` | Timeout scanner interval |

There is a configured JWT secret field and JWT package dependency, but most protected backend routes use Firebase ID tokens rather than the local JWT implementation.

---

## 7. Backend API Reference

### System

| Method | Path | Description |
|---|---|---|
| GET | `/` | Service metadata |
| GET | `/api/health` | Firebase/Chapa/config health |

### Payments

| Method | Path | Description |
|---|---|---|
| POST | `/api/payments/initialize` | Initialize Chapa transaction |
| GET | `/api/payments/verify/{tx_ref}` | Verify by transaction reference |
| POST | `/api/payments/webhook` | Process signed Chapa webhook |
| GET | `/api/payments/webhook/stats` | In-memory dedup statistics |
| GET | `/api/payments/return` | Redirect to `zapfood://payment/return` |

`InitializePaymentRequest` contains `order_id` and `user_id`. The backend reads the actual order amount from Firestore and rejects orders owned by other users.

Payment status lifecycle:

```text
INITIATED -> PROCESSING -> SUCCESS
                         -> FAILED
                         -> CANCELLED
                         -> REFUNDED
```

Webhook protection is intended to include:

- HMAC signature validation
- In-memory dedup cache
- Firestore finalized-payment check
- Chapa re-verification
- Amount validation
- Atomic Payment/Order synchronization

The signature implementation depends on the configured webhook secret and should be reviewed against the exact Chapa webhook headers used in production.

### Recommendations

| Method | Path | Description |
|---|---|---|
| POST | `/api/recommendations/personalized` | Weighted personalized scoring |
| POST | `/api/recommendations/homefeed` | Same engine as personalized feed |
| POST | `/api/recommendations/trending` | Popularity-heavy weights |
| POST | `/api/recommendations/fasting` | Fasting-only candidates |

These endpoints accept candidate meals and user preference objects in the Pydantic models.

### Similarity and Combos

| Method | Path | Description |
|---|---|---|
| GET | `/api/meals/{meal_id}/similar` | Similar meals, GET form |
| POST | `/api/meals/{meal_id}/similar` | Similar meals with request data |
| POST | `/api/because-you-liked/{meal_id}` | Similar-to-liked recommendation |
| POST | `/api/recommended/{meal_id}` | Recommended combo for one meal |
| POST | `/api/cart-suggestions` | Combo suggestions from cart |

Check route prefixes in `main.py`: similarity, combo, and recommendation routers are mounted under `/api`. Similarity and combo route behavior may vary from the standalone AI router.

### Analytics

| Method | Path | Description |
|---|---|---|
| POST | `/api/analytics/track` | Record a behavior event |
| GET | `/api/recommendations/ai/{user_id}` | AI recommendation retrieval |

The response is not guaranteed to have the AI analytics format used by `/ai/*` routes.

### AI Routes

| Method | Path | Description |
|---|---|---|
| POST | `/recommendations` | Personalized AI recommendations |
| GET | `/meals/{meal_id}/similar` | Similar meal list |
| GET | `/combos/{meal_id}` | Meal combos |
| GET | `/trending` | Trending meal list |
| GET | `/fasting` | Fasting meals |
| GET | `/breakfast` | Breakfast meals |
| GET | `/vendors/recommended/{user_id}` | Stub personalized vendor feed |
| POST | `/analytics/event` | Write `ai_analytics` event |
| POST | `/chat` | AI dietitian chat |

The AI router is included without `/api` prefix. Thus it is directly rooted at `/recommendations`, `/meals/...`, `/chat`, and similar paths.

`chat` builds context from user preference and up to 20 available meals, sends it to Gemini, and validates JSON. If Gemini fails or no key is configured, it uses a local heuristic fallback.

### Delivery

| Method | Path | Description |
|---|---|---|
| POST | `/api/delivery/{order_id}/auto-assign` | Start or advance driver assignment |

The route requires:

- Firebase Bearer token
- `VENDOR` role
- The order's `vendorId` matches the token UID
- A `delivery_requests/{order_id}` document already exists

The service is idempotent for active offers and terminal states. It creates a transaction-safe offer, respects declined-driver history and attempt/deadline limits, then updates request and order state.

---

## 8. Backend Scoring and AI Design

The recommendation system has multiple implementations:

1. `backend/ai/recommendation_engine.py`
2. `backend/app/services/recommendation_engine.py`
3. `backend/app/services/ml_similarity_engine.py`
4. `backend/app/services/combo/` rule and scoring services
5. `backend/app/ai/` Gemini prompt and recommendation service

### Weighted Factors

The standalone engine uses preference, similarity, history, fasting, meal time, popularity, and vendor factors. Weights are mutable and endpoints temporarily alter them for trending/fasting. This is in-process state, so concurrent trending requests could interact with the shared engine in a badly behaved way unless requests are serialized or the engine is redesigned.

### Similarity

The ML engine uses TF-IDF-style text features or scikit-learn similarity depending on repository data and implementation. The Android app may call it indirectly through FastAPI.

### Ethiopian Knowledge

Knowledge modules encode fasting compatibility, Ethiopian dish categories, meal-time patterns, spice levels, and mock popularity values. These are heuristic rules, not a complete NLP or nutrition database.

### Combo Builder

The combo modules enforce rules, calculate match scores, build recommendations, and load a knowledge base. A combo recommendation is not necessarily an inventory-validated cart reservation.

---

## 9. Admin Web Application

### 9.1 Technology

- Next.js 15 App Router
- React 19
- TypeScript
- Tailwind CSS
- Firebase Web SDK
- Cloud Firestore real-time listeners
- Lucide React icons

The web app does not use the FastAPI backend; it reads/writes the shared Firebase project directly.

### 9.2 Root Providers

`app/layout.tsx` wraps every page with:

- `ThemeProvider`
- `AuthProvider`

`useAuth`:

- Reads Firebase Auth state.
- Loads `users/{uid}`.
- Allows only `role === "ADMIN"`.
- Rejects inactive admins.
- Stores user and error state.
- Provides `signIn`, `signOut`, and `clearError`.

`useAdminGuard` redirects unauthenticated users to `/login`.

### 9.3 Web Pages

| Page | Route | Purpose |
|---|---|---|
| Home redirect | `/` | Sends authenticated user to dashboard; otherwise login |
| Login | `/login` | Firebase email/password admin sign-in |
| Dashboard | `/dashboard` | Live metrics, recent orders, revenue, warnings, broadcast |
| Users | `/users` | Search and activate/deactivate accounts |
| Vendors | `/vendors` | Approve/reject/suspend/request info/flag vendors |
| Orders | `/orders` | Filter and inspect orders |
| Payments | `/payments` | View payment records |
| Support | `/support` | Ticket and feedback management |
| Analytics | `/analytics` | Static chart data plus live Firestore metrics |
| Broadcasts | `/broadcasts` | Create and inspect announcements |
| Controls | `/controls` | Maintenance/configuration/moderation/backups |

All protected page files use `ProtectedRoute` or `useAdminGuard`.

### 9.4 Web Admin Service

`adminService.ts` uses Firestore collections:

- `orders`
- `users`
- `vendors`
- `payments`
- `broadcasts`
- `settings/system_config`
- `settings/backup_info`
- `admin_logs`
- `abuse_reports`
- `notifications`

Important operations:

- Dashboard listeners compute live metrics.
- Revenue is the sum of delivered order totals.
- Commission and pending payout are derived from `settings/system_config.commissionRate`.
- Live orders exclude delivered/cancelled.
- System warnings count pending/suspended vendors and cancelled orders.
- Top meals and category distributions are computed from order item arrays.
- User status updates `isActive`.
- Vendor status updates both vendor and user records.
- Broadcast creates a document with UUID.
- Backup action only records backup metadata and an admin log; it does not copy/export database data.
- Notification read updates `isRead`, `status`, and `readAt`.

### 9.5 Web Support Service

`supportService.ts` watches:

- `support_tickets`
- `ticket_responses`
- `feedback`

It supports status updates and admin replies.

### 9.6 Web Components

- `Layout` provides the page shell.
- `Sidebar` contains navigation.
- `ProtectedRoute` blocks children until an admin is verified.
- `DataTable` generic table.
- `StatusBadge` normalizes status presentation.
- `NotificationBell` observes admin notifications.
- `ThemeToggle` switches local dark/light theme.

---

## 10. Firebase Data Model

The project does not include a complete schema migration. The collections are inferred from Android/web/backend code.

| Collection | Main fields inferred |
|---|---|
| `users/{uid}` | `userId`, `displayName`, `email`, `phoneNumber`, `role`, `isActive`, `rewardPoints`, `address` |
| `sessions/{sessionId}` | `sessionId`, `userId`, auth session timestamps |
| `reset_tokens/{token}` | reset token and expiry/user fields |
| `orders/{orderId}` | customer/vendor IDs, items, amounts, status, payment status, address, timestamps |
| `payments/{paymentId}` | order/user, amount, currency, method, status, transactionRef, checkoutUrl |
| `meals/{mealId}` | name, description, price, category, cuisine, protein, spice, tags, fasting, vendor |
| `mealPlans/{planId}` | plan data and meal selections |
| `vendors/{uid}` | business/profile/document/status fields |
| `drivers/{uid}` | profile, verification status, vehicle, rating, totalDeliveries |
| `driver_presence/{uid}` | online, available, currentOrderId, updatedAt |
| `driver_locations/{uid}` | location/coordinates, orderId, updatedAt |
| `delivery_requests/{orderId}` | vendor, status, offered/declined/assigned driver, deadline fields |
| `delivery_requests/{orderId}/private/{docId}` | private customer contact details |
| `notifications/{notificationId}` | recipient, title, message, type, route, read status |
| `broadcasts/{broadcastId}` | message, sender, timestamp, active |
| `support_tickets/{ticketId}` | category, status, customer/vendor, messages |
| `ticket_responses/{responseId}` | response text, author, timestamp |
| `feedback/{feedbackId}` | rating/comments/order context |
| `cart` or client state | Mostly local/view-model state, not consistently a Firestore collection |
| `user_behavior` / `user_behavior` events | behavior event fields |
| `ai_analytics` | user, event, meal, context, timestamp |
| `settings/system_config` | commissionRate, maintenanceMode |
| `settings/backup_info` | lastBackupTime/By |
| `admin_logs` | adminId, action, details, timestamp |
| `abuse_reports` | report status |

Field naming is not perfectly consistent. For example, order status appears under `orderStatus`, `status`, and helper histories; verification appears under `verificationStatus`, `verified`, `active`, and `isActive`.

This naming inconsistency is a maintenance risk and should be normalized before a large schema migration.

---

## 11. Security and Access

### Real Security Mechanisms

- Firebase Authentication for users
- Backend verification of Firebase ID tokens
- Vendor role dependency in auto-assignment
- Client-side admin role and active-state checks
- Delivery/firestore proposal rules
- Backend order ownership validation
- Payment amount read from Firestore rather than user input
- Webhook signature validation design

### Security Risks or Gaps

1. The CORS wildcard is a production concern.
2. Root Firebase rules are not included in the repository.
3. Android app exposes a Google/Firebase config file, which is expected but must still be paired with correct rules.
4. Simulated tokens are not cryptographic JWTs.
5. Mock payment gateway can create successful-looking transactions in the older use case.
6. Debug `/docs` is enabled by default because `backend_debug=true`.
7. The code contains default placeholder API values and optional credentials.
8. Broadcast, backup, and admin control actions depend on client-side rules and authentication; an authoritative backend admin API is not present.
9. Vendor document download is mock in one component.
10. The `firestore.rules.delivery-proposal` file is not the same as a confirmed deployed ruleset.

---

## 12. Setup and Run

### 12.1 Android

Requirements:

- Android Studio
- JDK 11-compatible toolchain
- Android SDK 36
- Device/emulator API 24+
- Firebase Android configuration

Place or confirm:

```text
app/google-services.json
```

Enable:

- Firebase Email/Password authentication
- Firebase Phone authentication if phone login is used
- Cloud Firestore
- Firebase Storage
- Firebase Cloud Messaging

Run in Android Studio or:

```bash
./gradlew :app:assembleDebug
```

Run unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

Install a debug APK:

```bash
./gradlew :app:installDebug
```

The manifest deep link host expects `zapfood://payment/return`.

### 12.2 Backend

Requirements:

- Python 3.11/3.12 recommended
- Firebase service account
- Chapa credentials for live payment testing
- Optional Gemini key

```bash
cd backend
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
```

Fill `.env` with real values. Do not commit credentials or service-account JSON.

Run:

```bash
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

Health check:

```bash
curl http://localhost:8000/api/health
```

Run tests:

```bash
cd backend
pytest
```

Tests cover Chapa client initialization and delivery assignment. They use mocks/fakes for external services.

### 12.3 Admin Web

```bash
cd admin-web
npm install
cp .env.example .env.local
npm run dev
```

Set every `NEXT_PUBLIC_FIREBASE_*` variable for the shared Firebase project.

Build:

```bash
npm run build
npm start
```

The web app requires an existing Firebase user document with:

```json
{
  "role": "ADMIN",
  "isActive": true
}
```

No local mock authentication fallback exists.

---

## 13. Testing and Verification

### Existing Android Tests

- Example instrumented test
- Unit-test source files
- Robolectric/core test dependencies

Run:

```bash
./gradlew :app:testDebugUnitTest
```

The repository has some compiled test reports/build artifacts, but source test coverage is not broad.

### Existing Backend Tests

- `test_chapa_client.py`
- `test_delivery_assignment.py`

The delivery tests cover ranking, timeout progression, attempt/deadline limits, idempotency, terminal state protection, manual-offer behavior, and auth/ownership rules.

Run:

```bash
cd backend
pytest
```

### Web Tests

No dedicated test files or test script are declared in `admin-web/package.json`.

Validation should include:

1. `npm run build`
2. Admin sign-in and role rejection
3. Live listeners for dashboard/users/vendors/orders
4. Broadcast creation
5. Vendor status changes
6. Ticket response updates
7. Maintenance/config changes

---

## 14. Implemented vs Partial vs Mock

| Area | Status | Notes |
|---|---|---|
| Firebase email auth | Implemented | Android and web |
| Phone auth | Implemented | Firebase phone verification code |
| Role navigation | Implemented | Android and web use role checks |
| Meal/menu CRUD | Implemented in UI/repos | Requires Firebase data/rules |
| Cart/checkout | Implemented | Some duplicate checkout screens |
| Real Chapa payment | Implemented | Requires backend and live credentials |
| Mock payment | Partial/demo | Older `PaymentUseCase` only |
| Refund | Server-side unsupported | Android gateway returns failure |
| QR generation | Implemented | Payload generation |
| QR scanner | Implemented | Production validation depends on payload/repositories |
| Pickup QR countdown | Partial | Some five-minute values are mock/display |
| Smart table | Implemented as app flow | Firebase contract must be confirmed |
| FCM | Implemented | Requires server/configuration |
| Broadcast | Implemented | Firestore broadcast collection |
| Delivery assignment | Implemented | Protected FastAPI and tests |
| Driver location tracking | Implemented | Foreground service/location permissions |
| Recommendation heuristics | Implemented | Not a trained model |
| Gemini chat | Optional/partial | Heuristic fallback on failure |
| scikit-learn similarity | Implemented | Data quality/deployment dependent |
| Vendor document viewer | Partial/mock | Mock download toast in one component |
| Admin web | Implemented | Depends directly on Firestore |
| Android admin screens | Implemented | Duplicate with web admin |
| Backups | Partial | Records metadata, not actual data export |
| Analytics dashboard | Implemented/partial | Android analytics include mock system health/user range fields |
| Password reset | Partial | Token model differs from Firebase reset flow |
| Search | Implemented/partial | Global and screen search include placeholder items in some paths |
| Vendor distance | Partial | At least one discovery value is simulated |
| Admin abuse reports | Partial | Counts pending reports; action UI may be simulated |
| Root Firebase rules | Missing/deployment unknown | Proposal exists only |

---

## 15. Known Code Risks and Maintenance Priorities

1. **Consolidate payment code.** Use `ChapaPaymentGateway`/`PaymentViewModel` in production and remove or clearly isolate `MockPaymentGateway`.
2. **Deploy an authoritative security ruleset.** Only a delivery proposal exists.
3. **Normalize Firestore field names.** Unify order status, payment status, vendor status, and timestamps.
4. **Consolidate duplicate checkout screens.** Keep one active Compose implementation.
5. **Protect mutable AI engine state.** Trending/fasting weight changes on shared engine instances can race.
6. **Remove/default secret placeholders.** Ensure production `.env` and credentials are not committed.
7. **Restrict CORS.** Replace wildcard origin behavior.
8. **Review debug documentation exposure.** `/docs` is enabled through default debug setting.
9. **Implement real backup.** The web "backup" action currently records metadata only.
10. **Verify webhook HMAC behavior.** Test exact Chapa header and body signature.
11. **Replace simulated admin, analytics, distance, and document fields** only after deciding whether they are intentional demo behavior.
12. **Complete root API authentication consistency.** Public routes are useful for demos but may need auth depending on product policy.
13. **Normalize Android API base URLs.** Review emulator/production endpoint configuration.
14. **Add end-to-end tests.** Cover payment callback, role routing, order lifecycle, and delivery state transitions.
15. **Add web tests.** The Next.js project currently has no test runner script.

---

## 16. Recommended Reading Order for a New Developer or AI

For the fastest complete understanding:

1. Read this file.
2. Read `app/src/main/java/com/example/food/MainActivity.kt`.
3. Read `app/src/main/java/com/example/food/ui/navigation/Screen.kt`.
4. Read `AppNavigation.kt`.
5. Read `data/model/` and `domain/manager/`.
6. Read authentication, cart, checkout, order, and payment view models.
7. Read `backend/app/main.py`.
8. Read backend route and service files.
9. Read `admin-web/src/hooks/useAuth.tsx`.
10. Read `admin-web/src/services/adminService.ts`.
11. Review `firestore.rules.delivery-proposal`.
12. Run health, unit, build, and Android tests.

For a feature change:

- Android UI change: start in `ui/screens/<feature>`, then its ViewModel, use case, repository, and model.
- Web change: start in `src/app/<route>/page.tsx`, then `services` and `types`.
- API change: start in `backend/app/routes`, then Pydantic models, repository, and service.
- Cross-platform change: update Firestore field models in Android, web, and backend together.
- Payment change: read Android `PaymentViewModel`, backend `PaymentService`, backend `ChapaClient`, and webhook/security code together.
- Delivery change: read Android repositories/screens and backend `AssignmentService` plus rules together.

---

## 17. Source of Truth Summary

Use this hierarchy when behavior appears inconsistent:

1. Firebase data and deployed security rules control real cloud authorization.
2. `MainActivity` and `AppNavigation` control Android shell navigation and role entry.
3. ViewModels and managers control Android UI state.
4. Repositories control Firestore data access.
5. FastAPI services control server-mediated payments and auto-assignment.
6. Next.js services control web admin direct-Firestore operations.
7. README claims are secondary to source code.
8. Mock/random/simulated implementations are demos unless explicitly replaced.

With this file and repository access, another developer or AI should be able to identify:

- what each major platform does,
- where data is stored,
- how roles are enforced,
- how payments work,
- how delivery works,
- what is implemented,
- what is mock or partial,
- how to run and test each surface,
- and where future work is safest to begin.

## 18. Screen-by-Screen Android Execution Guide

This section describes what happens inside each Android route, in execution order. It complements the source inventory: start in the named screen file, then follow the named ViewModel, repository, manager, or callback. Screen callbacks are navigation instructions only; they do not themselves prove data was saved or an operation succeeded.

### 18.1 Application shell and role flow

#### `SplashScreen`

**Source:** `ui/screens/auth/SplashScreen.kt`  
**Entry:** `MainActivity` mounts `AppNavigation`; `SplashScreen` is the start route.

1. Display the ZapFood name on the themed background for two seconds.
2. Read onboarding completion from `OnboardingDataStore`.
3. If onboarding was not completed, open `OnboardingScreen`.
4. If onboarding was completed and Firebase has a current user, open `HomeScreen`.
5. Otherwise open `WelcomeScreen`.

The splash has no account restore/loading UI beyond the delay and does not itself load the Firestore role. `AppNavigation` later reacts when `UserViewModel.user` loads and replaces customer/splash destinations for vendor, driver, or admin roles.

**Notable status:** the logo is presently stylized text; no real image asset is shown.

#### `OnboardingScreen`

**Source:** `ui/screens/onboarding/OnboardingScreen.kt`  
**Entry:** selected by splash when onboarding is incomplete.

The screen presents the discovery/order/recommendation-style onboarding carousel and stores slide state. Continue/finish invokes `OnboardingViewModel`; `OnboardingDataStore` marks onboarding complete. If Firebase already has a session, the callback opens `HomeScreen`; otherwise it opens `WelcomeScreen`. The screen also contains visual animation code; no backend request is required for completion.

#### `WelcomeScreen`

**Source:** `ui/screens/auth/WelcomeScreen.kt`  
**Entry:** no account, onboarding complete.

It offers Login, Sign Up, and possibly phone login entry actions. It performs no authentication itself. The selected callback navigates to `LoginScreen`, `SignUpScreen`, or `PhoneLoginScreen`.

### 18.2 Authentication screens

#### `LoginScreen`

**Source:** `ui/screens/auth/LoginScreen.kt`  
**ViewModel:** `AuthViewModel`

Initial state clears validation errors and collects email/password validation and auth state.

- Email and password changes update local fields and call ViewModel validators.
- Log In calls `AuthViewModel.login(email, password)`.
- Loading disables the primary action and displays the button progress state.
- Success routes to Home; `AppNavigation` then performs reactive role routing.
- Error opens an `AppSnackbarHost` snackbar.
- Forgot Password opens password reset.
- Google sign-in calls `signInWithGoogle(context)`.
- Phone login opens `PhoneLoginScreen`.
- Sign Up opens `SignUpScreen`.

The Google button currently uses an account icon placeholder. Firebase and Credential Manager behavior in `AuthViewModel` is authoritative.

#### `SignUpScreen`

**Source:** `ui/screens/auth/SignUpScreen.kt`  
**ViewModel:** `AuthViewModel`

The screen collects full name, email, password, confirmation, and role selection. It validates password, email, and name through ViewModel/error mapping.

1. User enters fields and selects a role.
2. `AuthViewModel.signUp(...)` or the equivalent auth use case creates Firebase Auth credentials.
3. The UID is used to create `users/{uid}` through `AuthRepository`.
4. Loading/error/success states are rendered.
5. Vendor signup opens `VendorRegistrationScreen`.
6. Customer signup opens `HomeScreen`.
7. Login opens `LoginScreen`.

No email-verification step is guaranteed by this UI.

#### `PhoneLoginScreen`

**Source:** `ui/screens/auth/PhoneLoginScreen.kt`  
**ViewModels/services:** `AuthViewModel`, `FirebasePhoneAuthService`

The screen normalizes a phone number, requests Firebase verification, and navigates to `OTPVerificationScreen(phone, isLinking)`.

- Normal mode is customer account login.
- `isLinking=true` indicates linking a phone number to the current account.
- The UI can remain loading or show verification/request errors.
- Back returns to the previous auth screen.

#### `OTPVerificationScreen`

**Source:** `ui/screens/auth/OTPVerificationScreen.kt`

The screen collects the six-digit code and submits it as a Firebase phone credential. A valid credential continues through `AuthViewModel` and then Home. Linking mode uses the existing account. Failure remains in the OTP state and shows an error. Resend behavior is subject to Firebase resend cooldown and implementation in `AuthViewModel/FirebasePhoneAuthService`.

#### `ForgotPasswordScreen`

**Source:** `ui/screens/auth/ForgotPasswordScreen.kt`

The user enters email and submits through `AuthViewModel`/`AuthUseCase`. Success may show a confirmation; failure shows the readable error. The screen opens `ResetPasswordScreen` only if the app's reset-token flow supplies a route token. Verify the live provider path because reset behavior differs between Firebase reset APIs and the local `reset_tokens` model.

#### `ResetPasswordScreen`

**Source:** `ui/screens/auth/ResetPasswordScreen.kt`

The route receives a token argument. The user enters and confirms a new password. Password validation is followed by reset/replacement logic. On success, it navigates to login and clears the old reset route. This is not an independent server API; it relies on Android AuthRepository/reset-token code and may require integration review.

#### `PreferencesOnboardingScreen`

**Source:** `ui/screens/auth/PreferencesOnboardingScreen.kt` and `ui/screens/profile/PreferenceOnboardingScreen.kt`

There are two preference implementations. The auth navigation route is wired as `PreferencesOnboardingScreen`, but `AppNavigation` passes a callback and does not clearly persist every goal/diet argument itself. The profile alternate screen presents selectable preferences and a Skip-for-now action. Product or UI code should follow `UserPreferenceUseCase/UserPreferenceRepository` for actual persistence.

### 18.3 Customer home and discovery

#### `HomeScreen`

**Source:** `ui/screens/home/HomeScreen.kt`

Initial actions:

1. Check whether Ethiopian behavior logic says today is a fasting day.
2. Fetch discover meal plans.
3. Fetch all available meals.
4. For a loaded user, load home recommendations, check for an active smart-table booking, and start notification observation.

The screen displays user name/photo, notification count, search, Discovery Center, a fasting prompt, meal plans, meals, categories, and feature cards. Fasting prompt actions apply fasting category filtering or dismiss the prompt. Search opens global search. Notifications open notifications. Vendor discovery opens vendor discovery. Table QR and vendor-menu QR open their respective scanners. Meal cards open meal detail; meal-plan cards open meal-plan details.

Loading uses `Resource.Loading`; success uses meal/plan data; failure is not always shown as a dedicated full-page state. Filters are applied locally by meal/filter state. MP-code and smart-table feature dialogs/components may trigger separate local flows.

#### `MenuScreen`

**Source:** `ui/screens/menu/MenuScreen.kt`

The screen is a category/browse hub and entry into:

- SmartPreference
- CustomPlanCreator
- Home browse
- Meal details
- Vendor store

It gathers meals/categories and pushes the selected meal/vendor IDs to navigation callbacks. It does not place an order itself. Empty/loading states depend on `MealViewModel` and `Resource`.

#### `GlobalSearchScreen` (`SearchScreen`)

**Source:** `ui/screens/search/GlobalSearchScreen.kt`

Initial state uses `SearchViewModel` with `RecentSearchRepository(context)`.

- FOOD mode searches meals/snacks.
- RESTAURANT mode searches restaurants/vendors.
- Typing updates search state.
- Suggestions and recent searches come from the ViewModel/repository.
- Selecting a meal opens Product Details.
- Selecting a vendor opens Vendor Storefront.
- Back pops navigation.

Search mode and data loading may be partial if the ViewModel contains placeholder values or no Firestore query. Recent searches are local DataStore/Room-style repository state rather than backend global search.

#### `SearchScreen`

**Source:** `ui/screens/search/SearchScreen.kt`

This is a separate older search UI. It contains placeholder search items and may not be the route used by `AppNavigation` because `AppNavigation` routes to `GlobalSearchScreen`. Treat it as an alternate/legacy implementation until navigation is unified.

#### `VendorDiscoveryScreen`

**Source:** `ui/screens/vendor/VendorDiscoveryScreen.kt`

Loads or observes vendor cards, search text, and category/cuisine filters. Typing filters/searches vendors. Selecting a vendor opens `VendorStorefrontScreen`. Distance and availability can be simulated in this UI. Back pops the route.

### 18.4 Meal and meal-plan details

#### `ProductDetailsScreen`

**Source:** `ui/screens/details/ProductDetailsScreen.kt`

Receives `productId`.

1. Find the meal in the current ViewModel/list or fall back to a mock meal when no list item is available.
2. Display name, description, image, price, tags, nutrition/metadata where supplied.
3. Add to cart calls `CartViewModel.addMeal(...)`.
4. Quantity or options are controlled by local state/cart state.
5. Back pops navigation.

The mock fallback includes `mock-vendor`; it should not be used as evidence that a real meal exists.

#### `MealPlanDetailsScreen`

**Source:** `ui/screens/details/MealPlanDetailsScreen.kt`

Receives `planId`, fetches or reads plan state, shows plan meals/details/pricing, and lets the user add the plan or its components to cart. Reward state can affect local pricing. Back pops. Success depends on `MealPlanRepository` and `MealPlanViewModel`; cart insertion is local/domain state.

#### `CustomPlanCreatorScreen`

**Source:** `ui/screens/menu/CustomPlanCreatorScreen.kt`

Collects plan name, selected meals/items, budget/preferences or schedule fields. On submission, calls `MealPlanViewModel`; success navigates to Cart. It removes the creator route from the back stack when routed by `onPlanCreated`.

#### `SmartPreferenceScreen`

**Source:** `ui/screens/menu/SmartPreferenceScreen.kt`

Loads recommendation/user preference state, lets the user choose favorite categories, fasting mode, spice, budget, or free-text preference. Save calls `RecommendationViewModel`/`UserPreferenceUseCase`, shows loading/error state, and pops back on success. It does not guarantee a server model retraining; it usually persists preference fields and updates local recommendation inputs.

### 18.5 Cart, checkout, payment, and success

#### `CartScreen`

**Source:** `ui/screens/cart/CartScreen.kt`

Initial state:

- An empty cart shows the empty state.
- Non-empty state shows meal-plan cards and meal cards.
- Every cart meals change triggers `loadCartSuggestions(userId, cartMeals)`.

Actions:

- Increase meal/plan quantity calls `CartViewModel.addMeal/addMealPlan`.
- Decrease quantity calls the corresponding decrease method.
- Remove calls remove.
- Combo recommendations add a synthetic/dummy meal because only recommendation ID/name/price may be available.
- Proceed to Checkout navigates to `CheckoutScreen`.

Subtotal is rendered with cart state. Delivery/packaging are deliberately not final on this screen.

**Risk:** combo suggestions can create placeholder meal data with an unspecified vendor ID and zero price; verify whether it should fetch the real meal before release.

#### `CheckoutScreen` (`ui/screens/checkout`)

**Source:** `ui/screens/checkout/CheckoutScreen.kt`

This is the active navigation implementation. Initial setup:

1. Collect user, cart, checkout, smart-table, payment, reward, and location state.
2. Initialize location and checkout session.
3. If location data exists, copy address/city/coordinates into delivery details.
4. Calculate subtotal, delivery, packaging, reward discount, and total.
5. Fetch reward balance for the user.

The user chooses:

- delivery, pickup, or dine-in/table order type
- saved/current address
- payment/cash/card
- reward points
- delivery note/time fields where supplied

Place Order calls `CheckoutViewModel.placeOrder(...)` or equivalent. The order is created through `OrderRepository`; on success the payment path may initialize Chapa.

**Chapa flow:**

1. `PaymentViewModel.initiatePayment(orderId, userId, amount, method)`.
2. Loading state.
3. `CheckoutReady` contains URL/TX ref/payment ID.
4. Open URL in Android Custom Tabs.
5. Chapa return triggers `pendingPaymentReturn`.
6. `verifyPayment(txRef)` retries processing responses.
7. Success synchronizes payment and order status and navigates to `OrderSuccessScreen`.
8. Failure stays in error state or allows retry.

The local checkout screen contains location permission and smart-table initialization. It should not be confused with the separate `ui/screens/cart/CheckoutScreen.kt` implementation.

#### `CheckoutScreen` (`ui/screens/cart`)

**Source:** `ui/screens/cart/CheckoutScreen.kt`

This is a separate older/alternate checkout implementation. It contains form/pricing/payment UI and may use a direct or simulated flow depending on callbacks. `AppNavigation` imports the checkout package implementation, not this alternate by default. It should be reconciled before adding payment logic to both.

#### `QRPaymentScreen`

**Source:** `ui/screens/payment/QRPaymentScreen.kt`

The screen receives `orderId`, shows a mock fixed ETB 150 total in one code path, and simulates a payment delay with a progress state. It is not the production Chapa redirect implementation and must not be treated as live checkout. Success calls `onPaymentSuccess`, which pops back.

#### `OrderSuccessScreen`

**Source:** `ui/screens/cart/OrderSuccessScreen.kt`

Receives `orderId`.

- Go to Home clears the stack at Home.
- View Orders opens order history.
- Track Order opens order tracking for the same ID.

It is presentation after successful order/payment callback and does not independently verify the order.

### 18.6 Orders, tracking, pickup, and smart table

#### `OrderHistoryScreen`

**Source:** `ui/screens/orders/OrderHistoryScreen.kt`

Initial load calls `OrderViewModel.fetchUserOrders(userId)`.

States:

- Loading: spinner.
- Error: readable error.
- Success and empty: empty message.
- Success with orders: list of cards.

Each card shows order number, date, items, status, and actions. Actions:

- Cancel calls `cancelOrder`; callback result is not fully handled.
- Retry payment calls `PaymentViewModel.retryPayment`.
- Feedback opens feedback for order ID.
- Tracking opens `OrderTrackingScreen`.

The screen locally deduplicates notifications for `ACCEPTED` and `PREPARING` orders with a static in-memory set. This set is process-local and can repeat after app restart.

#### `OrderTrackingScreen`

**Source:** `ui/screens/orders/OrderTrackingScreen.kt`

Receives `orderId`. It loads/observes order status and optional delivery assignment. It displays timeline, status, ETA/delivery section, and QR/pickup/table actions.

- Show QR opens pickup QR.
- Table scan opens smart-table scanning.
- Back pops.

Live updates depend on `OrderViewModel`/delivery repositories and Firestore observers.

#### `PickupQRCodeScreen`

**Source:** `ui/screens/orders/PickupQRCodeScreen.kt`

Receives `orderId`, creates/displays the pickup QR and countdown. The countdown is a mock five-minute duration in source; vendor QR validation is where real pickup behavior occurs. Back pops.

#### `SmartTableScannerScreen`

**Source:** `ui/screens/orders/SmartTableScannerScreen.kt`

Starts the camera/QR scan, parses table QR, calls `SmartTableViewModel` to start the session, and on success removes scanner from back stack and opens `SmartTableSessionScreen`. Back cancels.

#### `SmartTableSessionScreen`

**Source:** `ui/screens/orders/SmartTableSessionScreen.kt`

Reads current smart-table session, displays table/vendor/session details and menu action, and allows leave/end session behavior implemented by `SmartTableViewModel/TableSessionDataStore`. Menu opens `VendorStorefrontScreen(vendorId)`. Back/end session behavior depends on ViewModel implementation.

#### `FeedbackScreen`

**Source:** `ui/screens/feedback/FeedbackScreen.kt`

Receives optional `orderId`. The user chooses a star rating and text feedback, then submits through support/repository/view model code. Star choices are simulated locally, but submission should write to the feedback repository/Firestore. Back pops.

### 18.7 Profile, address, settings, notifications, and support

#### `ProfileScreen`

**Source:** `ui/screens/profile/ProfileScreen.kt`

Displays the loaded Firebase/Firestore user, reward balance, role-specific entries, and logout.

Actions include edit profile, order history, addresses, settings, admin/vendor navigation, support, phone linking, and vendor registration. Role determines available buttons. Logout clears auth/session state and routes to Welcome.

#### `AdvancedProfileEditScreen`

**Source:** `ui/screens/profile/AdvancedProfileEditScreen.kt`

Collects name, phone, photo/bio and preference fields. Submit writes `UserProfileViewModel/ProfileUseCase` data to Firestore. Back pops without a save action. Validation/loading/error behavior belongs to the profile ViewModel/use case.

#### `ProfileEditScreen`

**Source:** `ui/screens/profile/ProfileEditScreen.kt`

This is a simpler alternate profile editor using display name and dietary text. It may not be the active route because `AppNavigation` mounts `AdvancedProfileEditScreen`.

#### `PreferenceOnboardingScreen`

**Source:** `ui/screens/profile/PreferenceOnboardingScreen.kt`

Displays goal/diet preference choices and Skip. Completion writes preference state where connected and routes onward through callback.

#### `AddressScreen`

**Source:** `ui/screens/address/AddressScreen.kt`

Observes addresses for the user and displays loading/error/list/empty states. Add opens `AddressFormScreen` with no ID. Edit opens the same screen with `addressId`. Back pops. Delete/set-default actions depend on `AddressViewModel/AddressRepository`.

#### `AddressFormScreen`

**Source:** `ui/screens/address/AddressFormScreen.kt`

In add mode: validates address label, city, subcity, woreda, kebele, street, landmark, and phone, then creates an address.

In edit mode: receives `addressId`, loads/uses existing address state, updates instead of creating. Save success pops or refreshes; validation remains inline. Back discards unsaved fields.

#### `SettingsScreen`

**Source:** `ui/screens/settings/SettingsScreen.kt`

Collects theme, notifications, and account settings from `SettingsViewModel/SettingsRepository`. Notification settings opens the dedicated screen. Account logout routes to Welcome. Back pops. Storage is DataStore-backed for supported settings.

#### `NotificationSettingsScreen`

**Source:** `ui/screens/settings/NotificationSettingsScreen.kt`

Displays and toggles individual notification categories/permissions. It writes settings through `SettingsViewModel`; Android OS notification permission still requires the system permission flow.

#### `NotificationScreen`

**Source:** `ui/screens/notifications/NotificationScreen.kt`

Observes notifications for the current user, renders unread/read items, and allows opening or clearing/dismissing where implemented. Opening a notification navigates to the supplied route and can mark it read. Back pops.

#### `SupportTicketScreen`

**Source:** `ui/screens/support/SupportTicketScreen.kt`

Lists or creates support tickets, collects category/status/message fields, shows ticket conversation, and sends replies. Reply is written through `SupportRepository/SupportUseCase`; notification hooks in use cases may be mock. Back pops.

### 18.8 Vendor screens

Every vendor route is guarded or followed by `VendorStateGuard`:

- active -> operating screen
- pending -> verification state
- onboarding -> registration
- rejected/suspended/restricted -> verification state

#### `VendorDashboardScreen`

**Source:** `ui/screens/vendor/VendorDashboardScreen.kt`

Starts observing vendor/orders through `VendorStateManager` and `OrderViewModel`. Displays vendor status, today's/orders/revenue metrics, recent orders, and actions. Revenue is based on delivered/paid order amounts without a mock multiplier. Scan opens pickup scanner; Add Meal opens menu; feedback and menu QR open only if the vendor ID exists.

#### `VendorOrdersScreen`

**Source:** `ui/screens/vendor/VendorOrdersScreen.kt`

Fetches vendor orders and splits them into New, Preparing, Ready, Pickup, Completed, and Cancelled tabs. An incoming `highlightOrderId` selects the matching status tab. Update Status calls `OrderViewModel.updateStatus`. Payment status does not gate the visible order list. Highlight uses a two-pixel vendor accent border.

**Main lifecycle:** PENDING/BOOKED/SENT_TO_VENDOR/ACCEPTED -> PREPARING -> READY -> ON_THE_WAY/ARRIVED -> DELIVERED/COMPLETED, or CANCELLED.

#### `VendorMenuManagementScreen`

**Source:** `ui/screens/vendor/VendorMenuManagementScreen.kt`

Fetches vendor meals, displays list, and supports add/edit/delete menu forms. The form validates name, price, category, description, and metadata. Successful writes use `MealViewModel/MealRepository` and refresh the meal list. Back pops. Vendor menu data is the shared catalog used by customer discovery.

#### `VendorAnalyticsScreen`

**Source:** `ui/screens/vendor/VendorAnalyticsScreen.kt`

Uses vendor order state and calculates/summarizes revenue, order counts, item popularity, or status distribution. Loading/empty states come from order data. It does not currently call a dedicated server analytics endpoint.

#### `VendorStoreScreen`

**Source:** `ui/screens/vendor/VendorStoreScreen.kt`

Displays and edits vendor store availability/profile/store settings through `VendorStateManager`, vendor repositories, or forms. Logout calls `AuthViewModel.logout` and clears navigation to Login.

#### `VendorStorefrontScreen`

**Source:** `ui/screens/vendor/VendorStorefrontScreen.kt`

Receives `vendorId`. Loads vendor profile and menu. Displays banner, address, open state, menu search, meal cards, and category filtering. Meal click opens Product Details. Store isOpen is currently hardcoded true in one path. Search is local/in-UI. Back pops.

#### `VendorDiscoveryScreen`

Already described for customer discovery.

#### `VendorRegistrationScreen`

**Source:** `ui/screens/vendor/VendorRegistrationScreen.kt`

Receives user ID and collects business name, category/cuisine, address/location, phone/email, bank/account fields, delivery radius, and documents/license. It validates required fields and calls `VendorRepository/VendorStateManager/VendorOnboardingManager`. Success may only show no callback from dashboard onboarding because `onRegistrationSuccess = {}` is passed there; the separate Profile route does navigate to Profile.

#### `VendorVerificationStateScreen`

**Source:** `ui/screens/vendor/VendorVerificationStateScreen.kt`

Shows onboarding/pending/rejected/suspended/verification state derived from `VendorUIState`. Back pops and Contact Support opens support tickets. Restricted states do not expose a normal vendor operation dashboard.

#### `VendorFeedbackScreen`

**Source:** `ui/screens/vendor/VendorFeedbackScreen.kt`

Receives vendor ID, loads/listens to feedback, and renders rating/comments. It may aggregate counts locally. Back pops.

#### `VendorMenuQRScreen`

**Source:** `ui/screens/vendor/VendorMenuQRScreen.kt`

Receives vendor ID and displays/exports the vendor menu QR generated from a vendor menu payload. Back pops. QR result is intended for customer `VendorMenuQRScanner`.

#### `VendorPickupScannerScreen`

**Source:** `ui/screens/vendor/VendorPickupScannerScreen.kt`

Vendor opens scanner, scans pickup QR, delegates validation to QR verification/manager, and updates or confirms order state. Invalid/expired QR shows an error. Back pops.

#### `VendorMenuQRScannerScreen`

**Source:** `ui/screens/menu/VendorMenuQRScannerScreen.kt`

Customer scans a vendor menu QR, validates vendor ID, and navigates to `VendorMenuFromQR`. The vendor name is obtained from `VendorStateManager.vendor` where available; fallback is `"Vendor"`.

#### `VendorMenuFromQRScreen`

**Source:** `ui/screens/menu/VendorMenuFromQRScreen.kt`

`AppNavigation` fetches meals by vendor ID. The screen shows vendor name/loading/meal list and meal click opens Product Details. If no meals are returned, an empty state or placeholder appears. Image placeholder is explicit.

### 18.9 Smart-table flows

#### `SmartTableScannerScreen`

See order/smart-table section.

#### `SmartTableSessionScreen`

See order/smart-table section.

### 18.10 Driver screens

#### `DriverDashboardScreen`

**Source:** `ui/screens/driver/DriverDashboardScreen.kt`

1. Load or create `drivers/{uid}`.
2. Call `DeliveryViewModel.initDriver`.
3. If role is not DRIVER, report access sync error.
4. If verification is not APPROVED/ACTIVE, show `DriverVerificationStateScreen`.
5. If approved, show online/offline switch and three tabs:
   - Requests
   - Active
   - History

If `currentOrderId` exists, Active tab is forced. Online toggle updates presence. Logout explicitly sets presence online/available false, then routes according to callback.

#### `RequestsScreen`

**Source:** `ui/screens/driver/requests/RequestsScreen.kt`

Loads open/offered delivery requests using `DeliveryViewModel`. Each request allows accept/decline or details based on status. Acceptance updates delivery request/order/presence; on navigation callback opens Active.

#### `ActiveDeliveryScreen`

**Source:** `ui/screens/driver/active/ActiveDeliveryScreen.kt`

Displays the assigned active request, pickup/delivery locations, customer/vendor information available to the role, status controls, and location sharing. The driver progresses accepted -> picked up -> delivered and updates presence/location where permitted.

#### `HistoryScreen`

**Source:** `ui/screens/driver/history/HistoryScreen.kt`

Lists delivered or completed deliveries from `DeliveryViewModel/DeliveryRepository`. Loading/empty/error states are rendered. It does not expose unrelated open requests.

#### `DriverVerificationStateScreen`

**Source:** `ui/screens/driver/DriverVerificationStateScreen.kt`

Uses status PENDING/REJECTED/SUSPENDED or unknown and shows the required verification state. Approved status is normally returned to the dashboard. Logout remains available.

### 18.11 Android admin screens

#### `AdminDashboardScreen`

**Source:** `ui/screens/admin/AdminDashboardScreen.kt`

Loads admin metrics/recent orders/users/vendors through `AdminViewModel/AdminRepository`. Cards navigate to user, vendor, driver, order, or notification screens. Data is Firestore-derived or repository-calculated.

#### `UserManagementScreen`

**Source:** `ui/screens/admin/UserManagementScreen.kt`

Searches and lists users. Selecting activate/deactivate updates `isActive`. Search is by name/email UI state. It also displays user role/status and confirms changes through ViewModel/repository.

#### `VendorManagementScreen`

**Source:** `ui/screens/admin/VendorManagementScreen.kt`

Lists vendor applications. Actions can approve, reject, suspend, request information, or flag. Each action updates vendor verification/status and user active state according to `AdminRepository`; UI refreshes from listeners or fetched data.

#### `VendorVerificationDetailScreen`

**Source:** `ui/screens/admin/VendorVerificationDetailScreen.kt`

Displays vendor documents/profile and verification details. Approve/reject/suspend controls call admin repository actions. Document viewing may use mock download behavior.

#### `DriverManagementScreen`

**Source:** `ui/screens/admin/DriverManagementScreen.kt`

Lists/filters driver profiles and their verification state. Admin can approve/reject/suspend or synchronize access as implemented in `AdminViewModel/AdminRepository`. A driver must have a matching user role and driver profile for full access.

#### `AdminOrderMonitoringScreen`

**Source:** `ui/screens/admin/AdminOrderMonitoringScreen.kt`

Shows all orders and status filters, recent timeline/status details, and live updates. Admin actions, if available, are constrained to repository-supported status/payment operations.

#### `AdminAnalyticsScreen`

**Source:** `ui/screens/admin/AdminAnalyticsScreen.kt`

Loads aggregated metrics and renders charts/cards. Range/user/system-health fields can be placeholders rather than live data. It should be cross-checked with `AdminRepository` and `AnalyticsUseCase`.

#### `AdminSupportDashboardScreen`

**Source:** `ui/screens/admin/AdminSupportDashboardScreen.kt`

Loads support tickets and feedback. It filters statuses, opens ticket conversations, and sends an admin reply. Replies use `SupportRepository/SupportUseCase`.

#### `AdminControlCenterScreen`

**Source:** `ui/screens/admin/AdminControlCenterScreen.kt`

Displays admin profile and operations:

- Admin activity logs dialog
- Abuse report dialog
- Data backup metadata trigger
- Commission rate dialog
- Vendor payouts review
- Promotions
- Notification broadcast
- Geofencing rules
- Support navigation
- Maintenance-mode toggle
- Logout

The backup action records backup status/log metadata; it does not perform a verified database export. Abuse and payout/geofencing screens may contain simulated interactive lists rather than completed server workflows.

### 18.12 Route-to-implementation status matrix

| Navigation route | Registered implementation | Actual flow |
|---|---|---|
| `Splash`, `Onboarding`, `Welcome` | `SplashScreen`, `OnboardingScreen`, `WelcomeScreen` | splash -> onboarding/session/role routing |
| `Login`, `SignUp`, phone/OTP | Auth package | Firebase account -> Firestore user -> role route |
| `ForgotPassword`, `ResetPassword` | Auth package | reset request/token path -> login |
| `Home`, `Menu`, `Search` | customer package | load Firestore/catalog/recommendation -> details/cart |
| `Cart`, `Checkout`, `OrderSuccess` | cart/checkout package | cart -> order -> payment -> success |
| `OrderHistory`, `OrderTracking`, pickup QR | orders package | observe Firestore order/delivery -> feedback/tracking |
| `SmartTableScan`, `SmartTableSession` | orders package | scan -> session -> vendor store/menu |
| `Profile`, profile/address/settings | profile/address/settings package | load/update user and DataStore/Firestore |
| `Notifications`, support, feedback | notification/support/feedback package | live Firestore -> read/reply/submit |
| `Vendor*` | vendor package | vendor guard -> dashboard/order/menu/store/QR |
| `Driver*` | driver package | create/load profile -> verify -> requests/active/history |
| `Admin*` | admin package | repository/Firestore metrics -> management/action dialogs |

This matrix does not establish Firestore authorization. A route can exist in Compose and still be denied by deployed Firebase rules or role data.

### 18.13 Android screen state and error semantics

For every Android screen, distinguish the following:

1. **No route access check:** most Compose routes are reachable by navigation, but role-sensitive screens also depend on role data and `VendorStateGuard`.
2. **Loading:** normally `Resource.Loading`, a circular progress indicator, or a ViewModel StateFlow.
3. **Success:** a mapped `Success<T>.data`, Firestore snapshot, or local StateFlow.
4. **Error:** `Resource.Error(message)`, ViewModel error message, Snackbar, or local validation field.
5. **Empty:** usually an explicit “no data”/empty item UI.
6. **Partial:** some screen fields are calculated from available data and may contain defaults or mock values.

The user should also distinguish UI success from persistence success:

- Navigating to a success screen can mean the ViewModel emitted success, not that Chapa or an external service confirmed the transaction.
- `onPaymentSuccess`/success callbacks are execution callbacks, not independent verification.
- A Firestore write returning successfully is stronger evidence for the local operation than a toast or navigation callback.
- An FCM notification, QR value, or push route can exist without a live backend delivery service.

## 19. Next.js Admin Web Page Execution Guide

The web console has no separate backend session service. `AuthProvider` obtains Firebase Auth state, reads `users/{uid}`, and exposes the profile only if role is `ADMIN` and `isActive` is true. Each protected page adds a guard or `ProtectedRoute`.

### 19.1 `/login`

**Source:** `admin-web/src/app/login/page.tsx`

The page first listens through AuthProvider state. The admin enters email and password.

1. `signIn(email, password)` calls `signInWithEmailAndPassword`.
2. `fetchUserProfile(uid)` reads `users/{uid}`.
3. Non-admin accounts are signed out and receive “Access denied”.
4. Deactivated admins are signed out and receive a deactivation message.
5. Valid active admins set user in the provider and redirect to `/dashboard`.

Loading and Firebase configuration errors are shown locally. Firebase configuration absence comes from `isFirebaseConfigured()`.

### 19.2 `/dashboard`

**Source:** `admin-web/src/app/dashboard/page.tsx`

On mount, `observeDashboardData` creates live Firestore listeners for:

- `orders`
- `users`
- `vendors`
- `settings/system_config`

It merges them and recomputes revenue, delivered orders, active users, pending/suspended vendors, live/cancelled orders, commission, payout, top meals, categories, fasting ratio, revenue by weekday, and hourly distribution.

The page shows loading skeletons until all core listeners supply data. It shows connection/listener errors when one fails. Recent orders are a table of the ten newest orders.

Actions:

- Send Broadcast opens a form; submit writes a `broadcasts/{uuid}` document and an `admin_logs` entry.
- Approvals links to `/vendors`.
- User links to `/users`.
- Management cards link to their pages.

### 19.3 `/users`

**Source:** `admin-web/src/app/users/page.tsx`

The page loads all `users` documents or begins from a listener/service fetch. Search filters name, email, and phone. Role filters customer/vendor/admin/driver. Selecting/deactivating a user calls `updateUserStatus(userId, isActive)`.

The action updates the Firestore profile only. It does not Firebase-disable the user's account or revoke existing Firebase Auth tokens. Reviewers must treat this as app/profile status, not complete account deletion or token revocation.

### 19.4 `/vendors`

**Source:** `admin-web/src/app/vendors/page.tsx`

The page combines `users` documents and `vendors` documents.

- User role and vendor profile become `VendorApplication`.
- Search/status filters narrow the result.
- Approve writes `APPROVED`, `verified=true`, active flags true, and sets user `isActive=true`.
- Reject writes `REJECTED`, inactive flags, and sets user `isActive=false`.
- Suspend writes `SUSPENDED`, verified true, inactive flags.
- Request info writes `PENDING_REVIEW`, inactive.
- Flag writes `VERIFYING`, inactive.

The two Firestore operations are separate: vendor document write and user document update. A partial failure can leave the records inconsistent.

### 19.5 `/orders`

**Source:** `admin-web/src/app/orders/page.tsx`

The page observes or fetches `orders`, normalizes missing fields, and applies status filters: ALL and order statuses.

The table shows ID, customer, vendor, item count/summary, amount, status, payment status, type, and date. Selecting/details behavior depends on the page implementation. A status-filtered page is not an order editing workflow unless the same page contains an action write.

### 19.6 `/payments`

**Source:** `admin-web/src/app/payments/page.tsx`

The page reads `payments`, fills missing fields from defaults, sorts newest first, and displays amount/currency, method, status, order/user ID, and date. It is observational. It should be compared with Firestore payment records and FastAPI Chapa verification, not Chapa itself.

### 19.7 `/support`

**Source:** `admin-web/src/app/support/page.tsx`

The page subscribes to support tickets, feedback, and ticket responses.

- Status filters Tickets/Feedback and status categories.
- Opening a ticket loads responses.
- Updating ticket status calls `updateTicketStatus`.
- Sending a response writes a response document and updates the ticket conversation.
- Feedback is displayed as a separate list.

The page does not call an email/SMS server by itself.

### 19.8 `/analytics`

**Source:** `admin-web/src/app/analytics/page.tsx`

The page combines live admin metrics with static chart/date data in `PEAK_HOURS` and presentation components. Live values come from dashboard/admin service state or local aggregation. Peak-hour values, new-user placeholders, or fixed chart labels should not be treated as independently computed infrastructure metrics.

### 19.9 `/broadcasts`

**Source:** `admin-web/src/app/broadcasts/page.tsx`

The page shows recent broadcasts and has a message form.

1. Validate non-empty text.
2. Create a UUID.
3. Write `broadcasts/{id}` with message, timestamp, senderId, and active true.
4. Write or log admin activity.
5. A live broadcast listener refreshes the list.

The Android global `BroadcastBanner`/notification consumer determines display in the app. Web writing broadcasts alone does not guarantee push delivery.

### 19.10 `/controls`

**Source:** `admin-web/src/app/controls/page.tsx`

The page loads system config and backup info. It provides dialogs/forms for:

- Commission rate
- Maintenance mode
- Broadcast
- Admin logs
- Abuse reports
- Payout review
- Promotional configuration
- Geofencing rules
- Backup status

`updateSystemConfig` writes `settings/system_config`.

`triggerBackup` writes `settings/backup_info.lastBackupTime/lastBackupBy` and an admin log; it does not make an external database backup. Abuse reports, payout, and geofencing operations depend on the content of each dialog and may be UI-only or partially implemented.

### 19.11 Web shared components

- `Layout` combines sidebar, title/subtitle, action slot, and page content.
- `Sidebar` selects navigation items and logout.
- `ProtectedRoute` stops unverified content.
- `NotificationBell` observes the user's notifications.
- `DataTable` handles generic column/data presentation.
- `StatusBadge` maps status strings to visual tones.
- `ThemeToggle` persists web theme in browser/local storage.
- `ThemeProvider` applies theme to the document/body.

## 20. Backend Request/Response Execution Guide

This section defines actual request flow rather than route existence only.

### 20.1 Health

`GET /api/health`

1. Load settings.
2. Check `is_firebase_connected()`.
3. Check Chapa key configuration.
4. Return service health, version, currency, and debug mode.

It is a status report, not a full provider/database transaction test.

### 20.2 Payment initialization

`POST /api/payments/initialize`

1. Pydantic validates `order_id` and `user_id`.
2. Load order from Firestore.
3. Reject missing order or mismatched owner.
4. Reject duplicate successful payment.
5. If an existing PROCESSING payment has URL/ref, return it.
6. Otherwise create payment `INITIATED`.
7. Load user email/name/phone.
8. Call Chapa initialize.
9. On provider failure mark payment FAILED.
10. On success mark payment PROCESSING and order payment status PROCESSING.
11. Return checkout URL, tx ref, and payment ID.

The Android app still must open and verify the result.

### 20.3 Payment verification

`GET /api/payments/verify/{tx_ref}`

1. Call Chapa verify.
2. Map provider result.
3. Update payment status.
4. Update order payment status.
5. Return `VerifyPaymentResponse`.

The Android ViewModel retries processing state up to five times at two-second intervals.

### 20.4 Webhook

`POST /api/payments/webhook`

1. Read raw body.
2. Read `Chapa-Signature`.
3. Reject invalid signature.
4. Parse JSON.
5. Extract tx_ref/ref/status.
6. Reject missing tx_ref.
7. Run dedup and provider re-verification logic.
8. Validate amount against order.
9. Synchronize payment and order atomically/transactionally.
10. Mark dedup/processed state.
11. Return processed/skipped/error envelope.

Provider and deployed secret behavior must be tested against real Chapa headers.

### 20.5 Recommendation routes

`POST /api/recommendations/personalized`

1. Validate candidate meals and user preference.
2. Use the standalone scoring engine.
3. Calculate weighted preference/similarity/history/fasting/time/popularity/vendor factors.
4. Sort scores descending.
5. Return processing time.

Trending temporarily raises popularity weight. Fasting filters candidates and forces fasting mode. Concurrent mutation of shared weight state is a code risk.

### 20.6 Similarity/combo routes

1. Load meal/candidate list.
2. Calculate or retrieve similarity.
3. Return recommendation response or combo list.
4. Cart-suggestion route receives meal/cart context and applies combo rules/scoring.

The standalone `/api` routes and `/ai` routes are separate implementations. A mobile route must be confirmed to call the intended one.

### 20.7 AI chat

`POST /chat`

1. Load user preference and up to 20 available meals.
2. Build a Gemini prompt with Ethiopian dietitian role and available meal IDs.
3. Ask Gemini for JSON containing reply text and meal IDs.
4. On success, filter/map IDs to valid scored meal responses.
5. On Gemini/key failure, choose fasting/spicy/breakfast/general local heuristic fallback.
6. Return reply and suggested meals.

This can make food recommendations, but no authoritative medical/nutrition guarantee should be inferred.

### 20.8 Delivery auto-assignment

`POST /api/delivery/{order_id}/auto-assign`

1. Validate Firebase Bearer token.
2. Load role from `users/{uid}`.
3. Require VENDOR.
4. Load order and verify order vendor equals UID.
5. Load delivery request.
6. Check terminal/already-active state.
7. Filter declined and unavailable/ineligible drivers.
8. Rank fresh locations nearest or presence fallback longest-waiting.
9. Offer to candidate transactionally.
10. Set timeout/deadline metadata.
11. Notify vendor/driver where supported.

The background scanner repeats expired offered requests, advances to the next candidate, or ends assignment open/deadline if limits are reached.

## 21. Complete User-Journey Screen Flows

This section answers the final operational question: **what screen happens first, what action happens next, and what screen/flow follows it**. It is written from the actual `AppNavigation`, callbacks, and UI actions currently in the code.

### 21.1 First-time customer journey

**Screen flow:**

```text
SplashScreen
  -> OnboardingScreen
  -> WelcomeScreen
  -> SignUpScreen or LoginScreen or PhoneLoginScreen
  -> HomeScreen
```

Detailed steps:

1. App launches at `SplashScreen`.
2. Splash waits two seconds.
3. It reads onboarding completion.
4. If onboarding is incomplete, open `OnboardingScreen`.
5. In onboarding, completion stores completion state.
6. If no Firebase session exists, open `WelcomeScreen`.
7. From Welcome, the customer can open:
   - `LoginScreen`
   - `SignUpScreen`
   - `PhoneLoginScreen`
8. Email signup creates Firebase Auth and `users/{uid}`, then customer opens `HomeScreen`.
9. Vendor signup instead opens `VendorRegistrationScreen`.
10. Phone login sends OTP and opens `OTPVerificationScreen`; valid OTP opens `HomeScreen`.
11. Successful login opens `HomeScreen`.
12. `AppNavigation` checks the loaded role and redirects a vendor to Vendor Dashboard or a driver/admin to the matching dashboard.

**Customer bottom navigation from this point:**

```text
Home -> Menu -> Cart -> Profile
```

### 21.2 Returning-customer login flow

**Screen flow:**

```text
SplashScreen
  -> LoginScreen / WelcomeScreen
  -> HomeScreen
  -> role-specific dashboard if role is not CUSTOMER
```

Detailed steps:

1. Splash reads onboarding and Firebase session.
2. With onboarding complete and an authenticated Firebase user, Splash opens Home.
3. `UserViewModel` loads `users/{uid}`.
4. CUSTOMER stays on customer screens.
5. VENDOR redirects to `VendorDashboard`.
6. DRIVER redirects to `DriverDashboard`.
7. ADMIN redirects to `AdminDashboard`.
8. Login error stays on Login and shows an error snackbar.
9. Forgot password opens `ForgotPasswordScreen`.
10. Reset link/token opens `ResetPasswordScreen`, then Login.

### 21.3 Customer home discovery flow

**Screen flow:**

```text
HomeScreen
  -> SearchScreen
      -> ProductDetailsScreen
          -> CartScreen
              -> CheckoutScreen
                  -> OrderSuccessScreen
  or
  -> VendorDiscoveryScreen
      -> VendorStorefrontScreen
          -> ProductDetailsScreen
              -> CartScreen
  or
  -> SmartPreferenceScreen
  or
  -> SmartTableScannerScreen
      -> SmartTableSessionScreen
          -> VendorStorefrontScreen
```

Detailed steps:

1. Home loads discover meal plans and meals.
2. Home loads recommendations for the user.
3. Home checks an active smart-table booking.
4. Home starts notification observation.
5. Search opens `GlobalSearchScreen`.
6. A meal result opens `ProductDetailsScreen`.
7. A restaurant result opens `VendorStorefrontScreen`.
8. Vendor store meal opens `ProductDetailsScreen`.
9. Add to cart updates `CartViewModel`.
10. Cart bottom navigation opens `CartScreen`.
11. Cart calculates subtotal and loads combo suggestions.
12. Proceed opens `CheckoutScreen`.

### 21.4 Customer meal browsing and search flow

**Screen flow:**

```text
MenuScreen
  -> ProductDetailsScreen
      -> CartScreen
  or
  -> SmartPreferenceScreen
  or
  -> CustomPlanCreatorScreen
      -> CartScreen
  or
  -> HomeScreen
  or
  -> VendorStorefrontScreen
```

Detailed steps:

1. Open Menu from bottom navigation.
2. Select a meal/category or browse.
3. For a meal, open Product Details.
4. Add meal to cart.
5. Open Cart.
6. Alternatively open Smart Preference.
7. Save preferences and pop back to Menu/Home.
8. Alternatively open Custom Plan Creator.
9. Create a meal plan.
10. `onPlanCreated` navigates to Cart.
11. A vendor selection opens the vendor storefront.

### 21.5 Customer cart and recommendation flow

**Screen flow:**

```text
CartScreen
  -> update quantity/remove/add item
  -> load combo suggestions
  -> CheckoutScreen
```

Detailed steps:

1. Cart loads meal-plan and meal quantities.
2. Empty cart stops at the empty state.
3. Quantity increase calls add.
4. Quantity decrease calls decrease.
5. Remove calls remove.
6. Changing meals triggers cart combo suggestions.
7. Adding a suggested combo creates a local meal placeholder from the combo ID/name.
8. Cart shows subtotal.
9. Proceed opens Checkout.

### 21.6 Cash checkout flow

**Screen flow:**

```text
CartScreen
  -> CheckoutScreen
  -> select address/order type/payment
  -> place order
  -> OrderSuccessScreen
  -> OrderHistoryScreen or OrderTrackingScreen
```

Detailed steps:

1. Checkout collects user/cart/reward/location state.
2. Location permission may populate address/city/coordinates.
3. Customer chooses delivery, pickup, or smart-table/dine-in path.
4. Customer selects address/delivery details or pickup/table details.
5. Customer chooses cash/payment method.
6. Reward points are applied through checkout pricing.
7. Place Order creates the order in Firestore through order/repository logic.
8. The order success callback opens `OrderSuccessScreen`.
9. Go to Home opens Home.
10. View Orders opens `OrderHistoryScreen`.
11. Track Order opens `OrderTrackingScreen(orderId)`.

### 21.7 Chapa card checkout flow

**Screen flow:**

```text
CartScreen
  -> CheckoutScreen
  -> initiate Chapa payment
  -> Android Custom Tab
  -> zapfood://payment/return
  -> verify payment
  -> OrderSuccessScreen or checkout error
```

Detailed steps:

1. Place Order creates the order.
2. `PaymentViewModel.initiatePayment(...)` sets Loading.
3. `ChapaPaymentGateway` calls `PaymentBackendApi`.
4. FastAPI validates ownership and order amount.
5. FastAPI creates/updates the Firestore payment record.
6. FastAPI initializes Chapa.
7. Android receives checkout URL, tx ref, and payment ID.
8. Android opens Chrome Custom Tab.
9. Chapa return redirects to `zapfood://payment/return`.
10. `MainActivity` sets `pendingPaymentReturn=true`.
11. Payment UI calls `verifyPayment(txRef)`.
12. FastAPI verifies with Chapa.
13. Processing can retry five times with a two-second delay.
14. Success synchronizes order payment status and opens `OrderSuccessScreen`.
15. Failure or cancellation shows a payment error/retry path.

**Not the active mock path:** `MockPaymentGateway` is not the intended Chapa flow. An alternate `PaymentUseCase` may still call it.

### 21.8 Customer order history flow

**Screen flow:**

```text
ProfileScreen or OrderSuccessScreen
  -> OrderHistoryScreen
  -> cancel / retry payment / feedback / tracking
```

Detailed steps:

1. Open Order History.
2. `OrderViewModel.fetchUserOrders(userId)` starts loading.
3. Loading shows a progress indicator.
4. Error shows an error message.
5. Empty shows `No orders found`.
6. Each order card shows status/items/date.
7. Cancel calls `cancelOrder`.
8. Retry Payment calls `PaymentViewModel.retryPayment`.
9. Leave Feedback opens `FeedbackScreen(orderId)`.
10. Tracking opens `OrderTrackingScreen(orderId)`.

### 21.9 Customer live order tracking flow

**Screen flow:**

```text
OrderHistoryScreen
  -> OrderTrackingScreen
  -> DeliveryTrackingSection
  -> PickupQRCodeScreen or SmartTableScannerScreen
```

Detailed steps:

1. Select Tracking for an order.
2. Observe order status and history.
3. Pending/accepted/preparing/ready states update locally.
4. Delivery assignment adds driver/delivery status when present.
5. Show QR opens `PickupQRCodeScreen`.
6. Table scan opens `SmartTableScannerScreen`.
7. A pickup QR is displayed with a countdown.
8. Vendor scan and verification occur in vendor pickup scanner flow.

### 21.10 Customer feedback flow

**Screen flow:**

```text
OrderHistoryScreen
  -> FeedbackScreen
  -> star rating + comment
  -> submit
  -> previous screen
```

Detailed steps:

1. Open Feedback for an order.
2. Select one to five stars locally.
3. Enter comment.
4. Submit through Feedback/Support repository.
5. Success/confirmation is followed by back navigation.
6. Failure remains on form with an error state.

### 21.11 Customer address flow

**Screen flow:**

```text
ProfileScreen
  -> AddressScreen
  -> AddressFormScreen(add)
  or
  -> AddressFormScreen(edit/addressId)
  -> AddressScreen
```

Detailed steps:

1. Open Addresses.
2. Add opens empty `AddressFormScreen`.
3. Edit opens form with `addressId`.
4. Enter label/city/subcity/woreda/kebele/street/landmark/phone.
5. Add creates a Firestore address.
6. Edit updates it.
7. Back discards unsaved form.
8. Address list refreshes through ViewModel/repository.

### 21.12 Customer profile/settings flow

**Screen flow:**

```text
ProfileScreen
  -> AdvancedProfileEditScreen
  or
  -> AddressScreen
  or
  -> OrderHistoryScreen
  or
  -> SettingsScreen
      -> NotificationSettingsScreen
  or
  -> SupportTicketScreen
```

Detailed steps:

1. Open Profile.
2. Edit opens advanced profile form.
3. Save writes profile.
4. Orders opens history.
5. Addresses opens address management.
6. Settings opens app settings.
7. Notification Settings toggles app notification preferences.
8. Support opens support tickets.
9. Logout routes to Welcome and clears role navigation context.

### 21.13 Customer smart-table journey

**Screen flow:**

```text
HomeScreen
  -> SmartTableScannerScreen
  -> parse table QR
  -> SmartTableSessionScreen
  -> menu/vendor storefront
  -> cart
  -> checkout
```

Detailed steps:

1. Open Smart Table Scan.
2. Scan table QR.
3. `SmartTableViewModel` validates/starts/restores session.
4. Success removes scanner and opens `SmartTableSession`.
5. Session shows table/vendor state.
6. Open vendor menu/storefront.
7. Add meals to cart.
8. Open checkout.
9. Checkout initializes with smart-table session where supported.
10. Place or pay for dine-in order.

### 21.14 Customer vendor-menu QR journey

**Screen flow:**

```text
HomeScreen
  -> VendorMenuQRScannerScreen
  -> VendorMenuFromQRScreen
  -> ProductDetailsScreen
  -> CartScreen
  -> CheckoutScreen
```

Detailed steps:

1. Open Vendor QR Scanner.
2. Scan vendor/menu QR.
3. Resolve vendor ID and name.
4. Fetch vendor meals.
5. Open a meal detail.
6. Add meal to cart.
7. Proceed to checkout.

### 21.15 Customer notifications and support flow

**Screen flow:**

```text
HomeScreen
  -> NotificationScreen
  -> supplied route or pop

ProfileScreen
  -> SupportTicketScreen
  -> create/reply ticket
```

Detailed steps:

1. Notification bell opens NotificationScreen.
2. Notification list comes from Firestore/user observer.
3. Opening item navigates to the supplied route.
4. Reading can update read status.
5. Profile Support opens SupportTicketScreen.
6. Create or select a ticket.
7. Send reply through support repository.
8. Back pops.

### 21.16 Vendor onboarding and verification flow

**Screen flow:**

```text
SignUpScreen(vendor)
  -> VendorRegistrationScreen
  -> VendorVerificationStateScreen(PENDING)
  -> VendorDashboardScreen if APPROVED/ACTIVE
```

Detailed steps:

1. Sign up with vendor role.
2. Open vendor registration.
3. Complete business/category/address/phone/bank/delivery/document fields.
4. Register writes vendor/user status.
5. Vendor Dashboard observes vendor state.
6. PENDING/VERIFYING shows verification state.
7. Admin approval updates vendor verification and user active state.
8. APPROVED/ACTIVE opens real vendor dashboard.
9. REJECTED/SUSPENDED remains restricted.

### 21.17 Vendor main operating flow

**Screen flow:**

```text
Splash/Login
  -> VendorDashboard
  -> VendorOrders
      -> update status
  or
  -> VendorMenu
      -> add/edit/delete meal
  or
  -> VendorAnalytics
  or
  -> VendorStore
  or
  -> VendorPickupScan
  or
  -> VendorMenuQR
```

Detailed steps:

1. Vendor role routes to Dashboard.
2. Dashboard starts observing vendor state and orders.
3. Orders open tabbed order management.
4. New -> Preparing.
5. Preparing -> Ready.
6. Ready -> pickup/delivery progression.
7. Menu opens add/edit/delete catalog.
8. Analytics reads order metrics.
9. Store opens store controls/profile.
10. Pickup scan validates QR.
11. Menu QR opens/generated QR screen.

### 21.18 Vendor order acceptance and fulfillment flow

**Screen flow:**

```text
VendorOrdersScreen(New)
  -> PENDING/ACCEPTED
  -> update PREPARING
  -> update READY
  -> pickup or delivery assignment
  -> ON_THE_WAY
  -> DELIVERED
```

Detailed steps:

1. New order appears.
2. Vendor accepts/prepares by changing status.
3. Preparing tab shows preparing order.
4. Ready tab shows ready order.
5. Vendor can scan pickup or use backend assignment for delivery.
6. For delivery, request starts with `/api/delivery/{orderId}/auto-assign`.
7. Driver offer/accept/pickup progression updates delivery and order.
8. Vendor receives/observes status updates.
9. Completed delivery appears in Completed tab.

### 21.19 Vendor menu management flow

**Screen flow:**

```text
VendorDashboard
  -> VendorMenu
  -> add/edit/delete
  -> meal catalog refresh
  -> customer discovery/storefront
```

Detailed steps:

1. Open Menu.
2. Add opens meal form.
3. Enter name/price/category/description/tags/spice/diet metadata.
4. Save writes meal.
5. Edit updates existing meal.
6. Delete removes/hides meal through repository behavior.
7. Meal catalog refreshes.
8. Customers discover meal in Home/Menu/storefront.

### 21.20 Vendor pickup-QR flow

**Screen flow:**

```text
VendorDashboard
  -> VendorPickupScannerScreen
  -> scan Pickup QR
  -> validate order
  -> mark/confirm pickup
  -> Completed/READY update
```

Detailed steps:

1. Open Pickup Scan.
2. Scan customer QR.
3. QR validator verifies payload/order.
4. Invalid/expired payload remains an error.
5. Valid pickup verifies and updates order/pickup state.
6. Customer tracking reflects status where repository/observer updates succeed.

### 21.21 Vendor feedback flow

**Screen flow:**

```text
VendorDashboard
  -> VendorFeedbackScreen
  -> feedback list/ratings
```

Detailed steps:

1. Dashboard calculates current vendor ID.
2. Feedback action opens vendor feedback route.
3. Load vendor feedback.
4. Aggregate/display rating/comments.
5. Back pops.

### 21.22 Delivery assignment flow

**Screen flow:**

```text
VendorOrders / vendor delivery controls
  -> create delivery request
  -> POST auto-assign
  -> OFFERED
  -> DriverRequests
  -> ACCEPTED
  -> PICKED_UP
  -> DELIVERED
```

Detailed steps:

1. Vendor marks an order ready and creates/requests delivery.
2. Vendor calls auto-assignment.
3. Backend ranks eligible online/available approved drivers.
4. Offered request appears to one driver.
5. Timeout or decline advances to next.
6. Driver accepts and request becomes ACCEPTED.
7. Order assigns the driver.
8. Driver activates location sharing.
9. Driver marks picked up.
10. Driver marks delivered.
11. Presence becomes available and history receives the delivery.

### 21.23 Driver onboarding and verification flow

**Screen flow:**

```text
Login/signup/role update
  -> DriverDashboardScreen
  -> load/create drivers/{uid}
  -> DriverVerificationStateScreen
  -> Admin approves
  -> DriverDashboard approved tabs
```

Detailed steps:

1. User enters with DRIVER role.
2. `AppNavigation` redirects to Driver Dashboard.
3. Dashboard loads `drivers/{uid}`.
4. If missing, creates a PENDING driver profile.
5. PENDING/REJECTED/SUSPENDED shows verification state.
6. Admin updates the verification profile.
7. APPROVED/ACTIVE unlocks requests/active/history.

### 21.24 Driver workday flow

**Screen flow:**

```text
DriverDashboard
  -> turn Online
  -> RequestsScreen
  -> accept offered request
  -> ActiveDeliveryScreen
  -> mark Picked Up
  -> navigate
  -> mark Delivered
  -> HistoryScreen
```

Detailed steps:

1. Approved driver opens dashboard.
2. Driver toggles Online.
3. Presence is written to Firestore.
4. Requests screen loads open/offered requests.
5. Driver accepts or rejects/declines.
6. Accept sets active request and order assignment.
7. Active tab opens automatically.
8. Location sharing starts/updates while available.
9. Mark Picked Up changes request to PICKED_UP.
10. Mark Delivered changes to DELIVERED.
11. Presence clears currentOrderId.
12. Delivery appears in History.

### 21.25 Driver request acceptance flow

**Screen flow:**

```text
RequestsScreen
  -> request details
  -> Accept
  -> order/request transaction
  -> ActiveDeliveryScreen
```

Detailed steps:

1. Request must be OPEN or offered to driver.
2. Accept writes request status ACCEPTED and driver ID.
3. Order writes delivery assignment.
4. Presence sets currentOrderId.
5. UI switches to Active tab.
6. If Firestore rules reject a write, view model reports failure.

### 21.26 Driver active delivery flow

**Screen flow:**

```text
ActiveDeliveryScreen
  -> pickup
  -> mark PICKED_UP
  -> route navigation
  -> mark DELIVERED
  -> clear active assignment
  -> history
```

Detailed steps:

1. Read active request and delivery locations.
2. Start location updates.
3. Mark Picked Up.
4. Display destination/customer/vendor details permitted by rules.
5. Mark Delivered.
6. Increment completed delivery data where repository permits.
7. Clear `currentOrderId`.
8. Return to Requests or History.

### 21.27 Android admin journey

**Screen flow:**

```text
Login/role redirect
  -> AdminDashboard
  -> Users
  or
  -> Vendors
  or
  -> Drivers
  or
  -> Orders
  or
  -> Analytics
  or
  -> ControlCenter
  or
  -> Support
```

Detailed steps:

1. Firebase user role ADMIN redirects Android app to Admin Dashboard.
2. Dashboard loads metrics.
3. User management activates/deactivates profiles.
4. Vendor management approves/rejects/suspends.
5. Driver management approves/syncs access.
6. Order monitoring observes orders.
7. Analytics aggregates reports.
8. Control Center changes system config/logs/broadcast/maintenance.
9. Support dashboard manages tickets/replies.

### 21.28 Admin web login-to-control flow

**Screen flow:**

```text
/login
  -> Firebase sign-in
  -> read users/{uid}
  -> /dashboard
  -> /users
  or /vendors
  or /orders
  or /payments
  or /support
  or /analytics
  or /broadcasts
  or /controls
```

Detailed steps:

1. Login calls Firebase.
2. Provider reads user role.
3. Non-admin/deactivated account is signed out.
4. Admin opens Dashboard.
5. Dashboard attaches Firestore listeners.
6. Navigation uses Sidebar.
7. Every page reads/writes shared Firestore collections.
8. Broadcast writes shared broadcast record.
9. Control config writes system settings.
10. Logout clears Firebase web session and route goes to login.

### 21.29 Admin web vendor approval flow

**Screen flow:**

```text
/vendors
  -> select vendor
  -> APPROVE / REJECT / SUSPEND / REQUEST_INFO / FLAG
  -> update vendors/{uid}
  -> update users/{uid}.isActive
  -> Android AppNavigation/VendorStateGuard reacts
```

Detailed steps:

1. Load vendor users and profiles.
2. View documents/status.
3. Approve writes vendor active fields and user active.
4. Reject or suspend makes vendor inactive.
5. Request info sends status back to pending review.
6. Android vendor state guard updates its visible screen.

### 21.30 Admin web support flow

**Screen flow:**

```text
/support
  -> select ticket
  -> read responses
  -> update status
  -> send reply
  -> live ticket updates
```

Detailed steps:

1. Observe support tickets.
2. Filter status/category.
3. Select ticket.
4. Observe ticket responses.
5. Update status.
6. Send response.
7. Android/customer/vendor support observers refresh where wired.

### 21.31 Admin web broadcast flow

**Screen flow:**

```text
/broadcasts or /dashboard or /controls
  -> compose message
  -> write broadcasts/{uuid}
  -> Android BroadcastBanner observes
```

Detailed steps:

1. Open broadcast page or dashboard control.
2. Enter message.
3. Add admin identity.
4. Write active broadcast document.
5. Log admin activity.
6. Android app banner receives the shared broadcast.
7. Push delivery is not guaranteed unless FCM infrastructure also sends notifications.

### 21.32 Admin web backup flow

**Screen flow:**

```text
/controls
  -> click Data Backup
  -> write settings/backup_info
  -> write admin_logs
  -> update last backup UI
```

There is no actual database export, Cloud Storage upload, or restore action in this implementation.

### 21.33 Notification and broadcast cross-platform flow

**Screen flow:**

```text
Web broadcast/admin action
  -> Firestore broadcast or notification
  -> Android FCM/listener
  -> NotificationScreen or BroadcastBanner
  -> role-guarded route
```

Detailed steps:

1. An app/admin operation creates a notification/broadcast.
2. Android FCM token may receive push.
3. On app foreground, listeners/banners read state.
4. Notification click sets pending route/ID.
5. `MainActivity` stores route.
6. `AppNavigation` role-checks route.
7. It navigates to Notifications or approved role destination.

### 21.34 Payment plus order end-to-end flow

**Screen and system flow:**

```text
ProductDetails / VendorStorefront
  -> Cart
  -> Checkout
  -> FastAPI payment initialize
  -> Chapa
  -> payment return
  -> FastAPI verify
  -> Firestore payment/order update
  -> OrderSuccess
  -> OrderHistory / OrderTracking
```

Detailed steps:

1. A meal enters cart.
2. Customer checkout creates order.
3. FastAPI reads order amount and owner.
4. Chapa transaction is initialized.
5. User returns.
6. Payment and order statuses update.
7. Success UI opens.
8. Vendor sees the order.
9. Vendor advances preparation.
10. Delivery or pickup begins.
11. Customer tracks and gives feedback.

### 21.35 Complete role entry matrix

| Starting condition | First screen | Next screen | Later primary flow |
|---|---|---|---|
| No onboarding/session | Splash | Onboarding | Welcome -> auth -> Home |
| Customer login | Splash/Home | Home | search/store/cart/checkout |
| Vendor login | Splash | Vendor Dashboard | vendor guard -> orders/menu/store/analytics |
| Driver login | Splash | Driver Dashboard | verification -> requests/active/history |
| Admin Android login | Splash | Admin Dashboard | management/control/support |
| Admin web login | `/login` | `/dashboard` | management/config/support |
| Notification tap | App launcher/deep link | Notifications or role route | related status screen |
| Chapa payment return | Deep link | payment verify | success/error state |
| Table QR | Home table scan | Table scanner/session | vendor/store/cart/checkout |
| Vendor menu QR | Home QR scanner | vendor menu | meal detail/cart |
| Pickup QR | Order tracking | pickup QR | vendor scanner -> pickup complete |

## 22. Final Operational Flow Checklist

Before the project is accepted as complete, verify each journey manually:

1. Customer signup, login, and role redirect.
2. Home and search to cart.
3. Cash checkout to order success.
4. Chapa checkout to verify and success.
5. Customer order history and tracking.
6. Vendor signup and approval.
7. Vendor order progression.
8. Vendor menu updates visible to customer.
9. Vendor QR pickup validation.
10. Vendor menu QR open to customer.
11. Delivery auto-assignment and timeout.
12. Driver verification and active delivery.
13. Driver pickup/delivery status updates.
14. Android admin role screens.
15. Web admin login and role rejection.
16. Web vendor approval and Android vendor guard reaction.
17. Web broadcast and Android banner.
18. Web backup behavior is recognized as metadata-only.
19. Mock QR, mock distance, mock payment, and mock/partial fields are not shown as production features.
20. Deployed Firestore rules match the intended role matrix.

## Appendix A. Exhaustive Source Inventory

### A.0 Scope, reading rules, and source map

This appendix inventories every file matching the requested extensions in `app/src/main/java/com/example/food` (`.kt`), `backend/app` and `backend/ai` (`.py`, including tests), and `admin-web/src` (`.ts`/`.tsx`). Generated/build outputs, dependency trees, caches, IDE metadata, APK/JAR/class/dex files, and source outside those roots are excluded. Counts refer to this repository snapshot; line references drift after edits.

| Inventory section | Source root | Files | Coverage |
|---|---|---:|---|
| A.2 Android | `app/src/main/java/com/example/food/` | 258 | Kotlin core, data, domain, UI, navigation, and ViewModels |
| A.3 Backend | `backend/app/` + `backend/ai/` | 60 | FastAPI routes, models, services, repositories, AI, tests |
| A.4 Admin web | `admin-web/src/` | 27 | Next.js pages, components, hooks, Firebase services/config, types |
| **Total** | requested roots | **345** | **All matching source files** |

#### Package-level source map

| Area | Source subtree | Files |
|---|---|---:|
| Android | `core/error/` | 2 |
| Android | `core/qr/` | 4 |
| Android | `core/security/` | 1 |
| Android | `core/util/` | 8 |
| Android | `data/api/` | 3 |
| Android | `data/auth/` | 1 |
| Android | `data/datastore/` | 3 |
| Android | `data/gateway/` | 3 |
| Android | `data/location/` | 1 |
| Android | `data/model/` | 24 |
| Android | `data/remote/` | 3 |
| Android | `data/repository/` | 25 |
| Android | `domain/delivery/` | 3 |
| Android | `domain/gateway/` | 2 |
| Android | `domain/manager/` | 21 |
| Android | `domain/mapper/` | 1 |
| Android | `domain/model/` | 1 |
| Android | `domain/repository/` | 2 |
| Android | `domain/usecase/` | 19 |
| Android | `domain/util/` | 5 |
| Android | `root/` | 1 |
| Android | `ui/components/` | 17 |
| Android | `ui/navigation/` | 3 |
| Android | `ui/screens/address/` | 2 |
| Android | `ui/screens/admin/` | 9 |
| Android | `ui/screens/auth/` | 11 |
| Android | `ui/screens/cart/` | 3 |
| Android | `ui/screens/checkout/` | 1 |
| Android | `ui/screens/details/` | 2 |
| Android | `ui/screens/driver/` | 5 |
| Android | `ui/screens/feedback/` | 1 |
| Android | `ui/screens/home/` | 1 |
| Android | `ui/screens/menu/` | 5 |
| Android | `ui/screens/notifications/` | 1 |
| Android | `ui/screens/onboarding/` | 1 |
| Android | `ui/screens/orders/` | 6 |
| Android | `ui/screens/payment/` | 1 |
| Android | `ui/screens/profile/` | 4 |
| Android | `ui/screens/search/` | 2 |
| Android | `ui/screens/settings/` | 2 |
| Android | `ui/screens/support/` | 1 |
| Android | `ui/screens/vendor/` | 13 |
| Android | `ui/theme/` | 4 |
| Android | `ui/viewmodel/` | 30 |
| Backend app | `./` | 3 |
| Backend app | `ai/` | 3 |
| Backend app | `auth/` | 1 |
| Backend app | `models/` | 6 |
| Backend app | `repositories/` | 6 |
| Backend app | `routes/` | 9 |
| Backend app | `services/` | 9 |
| Backend app | `services/combo/` | 5 |
| Backend app | `services/scoring/` | 7 |
| Backend app | `tests/` | 3 |
| Backend app | `utils/` | 1 |
| Standalone backend AI | `./` | 7 |
| Admin web | `app/` | 2 |
| Admin web | `app/analytics/` | 1 |
| Admin web | `app/broadcasts/` | 1 |
| Admin web | `app/controls/` | 1 |
| Admin web | `app/dashboard/` | 1 |
| Admin web | `app/login/` | 1 |
| Admin web | `app/orders/` | 1 |
| Admin web | `app/payments/` | 1 |
| Admin web | `app/support/` | 1 |
| Admin web | `app/users/` | 1 |
| Admin web | `app/vendors/` | 1 |
| Admin web | `components/` | 7 |
| Admin web | `config/` | 1 |
| Admin web | `hooks/` | 2 |
| Admin web | `lib/` | 1 |
| Admin web | `services/` | 3 |
| Admin web | `types/` | 1 |

**Per-file record guide.** Purpose is based on path and actual declarations. Declaration names and line references identify the callable/type surface. Input/output/state notes point to actual signatures and fields; cited source is authoritative for exact types, defaults, and nullability. Effect/control evidence lists direct Firestore/API/navigation/Flow/auth/test markers, not a verbatim account of every statement. In-file mock/TODO markers are cited; their absence does not prove production readiness. “Unknown” means this source tree does not determine the deployed/runtime behavior.

### Appendix contents

- [A.0 Scope and source map](#a0-scope-reading-rules-and-source-map)
- [A.1 Cross-file call chains and boundaries](#a1-cross-file-call-chains-and-boundaries)
- [A.2 Android Kotlin file inventory](#a2-android-kotlin-file-inventory)
- [A.3 Backend Python file inventory](#a3-backend-python-file-inventory)
- [A.4 Admin web TypeScript/TSX file inventory](#a4-admin-web-typescriptts-file-inventory)
- [A.5 Inventory completeness and limits](#a5-inventory-completeness-and-limits)

### A.1 Cross-file call chains and boundaries

**Android boot/role routing:** `MainActivity` → Compose root / `AppNavigation` → route catalog in `Screen` → auth/user/role ViewModels and repositories → role destination. `AppNavigation` shares some ViewModels; individual screens can own others. Navigation is client UI routing, not backend authorization.

**Android Chapa checkout:** checkout/cart screen → `CheckoutViewModel` → `PaymentViewModel` → `ChapaPaymentGateway` → `PaymentBackendApi` → FastAPI `/api/payments/*` → `PaymentService` + `ChapaClient` and Firebase → checkout URL/deep-link return → verification → order/payment refresh. Older `PaymentUseCase`/`MockPaymentGateway` is a distinct implementation path.

**Backend payment:** `main.py` mounts the payment router → request validation/route delegate → `PaymentService` order/payment checks → `ChapaClient` provider calls → Firebase/repository writes. Webhook handling runs security/dedup/re-verification before finalization. Exact provider headers and live credentials remain deployment-dependent.

**Delivery assignment:** Android vendor UI/ViewModel/repository → `DeliveryBackendApi` → `/api/delivery/{order_id}/auto-assign` → Firebase Bearer and vendor/order checks → assignment route/service → delivery repository/transaction → offer/request/order state; background scanner revisits timed-out offers. The rules proposal does not establish deployed Firestore authorization.

**Android data flow:** screen → feature ViewModel → use case/manager (when used) → repository → Firestore/API → mapping → Flow/StateFlow/Compose. Not every feature uses every layer; entries give direct evidence. Firestore field names differ in places.

**Recommendation paths:** discovery/search → ViewModel → local heuristic/knowledge and/or `AiRecommendationApi` → FastAPI recommendation/AI routes → Pydantic models/scoring/repository/optional Gemini → results. Local heuristics, remote scoring, ML similarity, and Gemini are separate implementations; no single trained model is implied.

**Admin web:** root layout → Firebase auth provider/listener and `users/{uid}` role/status lookup → route guard → page → `adminService`/`supportService` Firestore listener or write. Client checks do not replace deployed Firestore rules, which are not supplied as confirmed production rules. Web backup records metadata/logs, not an export; broadcasts are shared with Android.

### A.2 Android Kotlin file inventory

#### Android `Root/`

##### `app/src/main/java/com/example/food/MainActivity.kt` (155 lines)

- **Purpose:** Android activity entry point: app startup, activity intents, permissions, and notifications.
- **Key declarations:** MainActivity [class, L32]; clearPaymentReturn() [L50]; clearNotificationRoute() [L54]; clearNotificationId() [L58]; onCreate() [L63]; onNewIntent() [L102]; handleIntent() [L108]; askNotificationPermission() [L136]
- **Inputs, outputs, and state:** Properties: TAG [L35], pendingPaymentReturn: Boolean [L41], pendingNotificationRoute: String? [L44], pendingNotificationId: String? [L47], settingsRepo [L79], appTheme [L80], isDark [L81], navController [L88], type [L112], notificationId [L113], uri [L126], requestPermissionLauncher [L146]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L80: `val appTheme by settingsRepo.theme.collectAsState(initial = AppTheme.DARK)`; L109: `if (intent == null) return`; L115: `if (type != null) {`; L127: `if (uri != null) {`; L129: `if (uri.scheme == "zapfood" && uri.host == "payment") {`; L130: `Log.i(TAG, "Payment return deep link detected — flagging for auto-verify")`; L137: `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {`; L138: `if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=`; L141: `requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)`; L149: `if (isGranted) {`; L151: `} else {`
- **Dependencies:** Project imports: 14:import com.example.food.core.util.NotificationChannelManager; 15:import com.example.food.data.remote.FCMTokenManager; 16:import com.example.food.ui.navigation.AppNavigation; 17:import com.example.food.ui.navigation.Screen; 18:import com.example.food.ui.theme.FoodTheme; 28:import com.example.food.data.datastore.AppTheme; 29:import com.example.food.data.datastore.SettingsRepository; 30:import com.example.food.ui.theme.ThemeManager. Platform imports: 7:import androidx.activity.compose.setContent; 8:import androidx.compose.foundation.layout.*; 9:import androidx.compose.material3.MaterialTheme; 10:import androidx.compose.material3.Surface; 11:import androidx.compose.ui.Modifier; 12:import androidx.compose.ui.Alignment; 13:import androidx.navigation.compose.rememberNavController.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L70: `FCMTokenManager().syncToken()`; L73: `askNotificationPermission()`; L130: `Log.i(TAG, "Payment return deep link detected — flagging for auto-verify")`; L136: `private fun askNotificationPermission() {`; L138: `if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `core/error/`

##### `app/src/main/java/com/example/food/core/error/ErrorHandler.kt` (59 lines)

- **Purpose:** Error translation and validation feedback.
- **Key declarations:** ErrorHandler [object, L13]; getReadableMessage() [L15]; mapAuthErrorCode() [L36]; mapFirestoreErrorCode() [L49]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L16: `return when (e) {`; L18: `is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. Please try again."`; L28: `is UnknownHostException, is ConnectException -> "Internet connection lost. Please check your network and try again."`; L29: `is SocketTimeoutException -> "The connection timed out. Please try again later."`; L32: `else -> e.localizedMessage ?: "An unexpected error occurred. Please try again."`; L37: `return when (errorCode) {`; L41: `"ERROR_WRONG_PASSWORD" -> "Incorrect password. Please try again."`; L43: `"ERROR_TOO_MANY_REQUESTS" -> "Too many failed attempts. Please try again later."`; L45: `else -> "Authentication failed. Please try again."`; L50: `return when (code) {`; L55: `FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "The request took too long. Please try again."`; L56: `else -> "A database error occurred. Please try again."`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import com.google.firebase.auth.FirebaseAuthException; 4:import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException; 5:import com.google.firebase.auth.FirebaseAuthInvalidUserException; 6:import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException; 7:import com.google.firebase.auth.FirebaseAuthUserCollisionException; 8:import com.google.firebase.firestore.FirebaseFirestoreException.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password. Please try again."`; L19: `is FirebaseAuthInvalidUserException -> "No account found with this email. Please sign up."`; L38: `"ERROR_WEAK_PASSWORD" -> "Your password is too weak. Please use a stronger password."`; L41: `"ERROR_WRONG_PASSWORD" -> "Incorrect password. Please try again."`; L51: `FirebaseFirestoreException.Code.PERMISSION_DENIED -> "You do not have permission to perform this action."`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/error/ValidationMapper.kt` (31 lines)

- **Purpose:** Error translation and validation feedback.
- **Key declarations:** ValidationMapper [object, L3]; getPasswordErrorMessage() [L4]; getEmailErrorMessage() [L9]; getDisplayNameErrorMessage() [L17]; getVendorLicenseErrorMessage() [L23]; getGenericRequiredFieldError() [L28]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L5: `if (password.length < 6) return "Password is too short. Minimum 6 characters required."`; L6: `return null`; L10: `if (email.isBlank()) return "Email address cannot be empty."`; L11: `if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {`; L12: `return "Please enter a valid email address."`; L14: `return null`; L18: `if (name.isBlank()) return "Please enter your full name."`; L19: `if (name.length < 2) return "Name must be at least 2 characters long."`; L20: `return null`; L24: `if (uriString.isNullOrBlank()) return "Please upload your vendor license."`; L25: `return null`; L29: `return "Please provide your $fieldName."`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L4: `fun getPasswordErrorMessage(password: String): String? {`; L5: `if (password.length < 6) return "Password is too short. Minimum 6 characters required."`; L10: `if (email.isBlank()) return "Email address cannot be empty."`; L11: `if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {`; L18: `if (name.isBlank()) return "Please enter your full name."`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `core/qr/`

##### `app/src/main/java/com/example/food/core/qr/QRGeneratorService.kt` (49 lines)

- **Purpose:** QR payload generation and validation.
- **Key declarations:** QRGeneratorService [object, L10]; generateQRCode() [L18]
- **Inputs, outputs, and state:** Properties: hints [L20], bitMatrix [L26], width [L34], height [L35], bitmap [L36]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L19: `return try {`; L38: `for (x in 0 until width) {`; L39: `for (y in 0 until height) {`; L40: `bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)`; L44: `} catch (e: Exception) {`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L40: `bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)`; L44: `} catch (e: Exception) {`; L46: `null`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/qr/QRValidationHandler.kt` (45 lines)

- **Purpose:** QR payload generation and validation.
- **Key declarations:** QRValidationHandler [object, L6]; ValidationResult [class, L8]; Success [class, L9]; Error [class, L10]; validateScannedQR() [L16]
- **Inputs, outputs, and state:** Properties: payload: SecureQRPayload) : ValidationResult() [L9], message: String) : ValidationResult() [L10], payload [L20]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L21: `?: return ValidationResult.Error("Invalid QR Format. Please ask the customer to refresh their code.")`; L24: `if (payload.orderId != currentOrder.orderId) {`; L25: `return ValidationResult.Error("Order ID Mismatch. This QR belongs to another order.")`; L29: `if (System.currentTimeMillis() > payload.expiresAt) {`; L30: `return ValidationResult.Error("QR Code Expired. Please ask the customer to refresh their code.")`; L34: `if (payload.vendorId != currentOrder.vendorId) {`; L35: `return ValidationResult.Error("Vendor ID Mismatch. This order is not assigned to you.")`; L39: `if (payload.pickupToken != currentOrder.pickupToken) {`; L40: `return ValidationResult.Error("Security Token Mismatch. Please refresh the order state.")`; L43: `return ValidationResult.Success(payload)`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Order; 4:import com.example.food.core.util.Resource. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L24: `if (payload.orderId != currentOrder.orderId) {`; L29: `if (System.currentTimeMillis() > payload.expiresAt) {`; L30: `return ValidationResult.Error("QR Code Expired. Please ask the customer to refresh their code.")`; L39: `if (payload.pickupToken != currentOrder.pickupToken) {`; L40: `return ValidationResult.Error("Security Token Mismatch. Please refresh the order state.")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/qr/SecureQRPayload.kt` (41 lines)

- **Purpose:** QR payload generation and validation.
- **Key declarations:** SecureQRPayload [class, L6]; toJson() [L14]; fromJson() [L17]; SecureQRPayloadBuilder [object, L27]; buildFromOrder() [L28]
- **Inputs, outputs, and state:** Properties: orderId: String, [L7], customerId: String, [L8], vendorId: String, [L9], pickupToken: String, [L10], timestamp: Long [L11], expiresAt: Long [L12]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L18: `return try {`; L20: `} catch (e: Exception) {`; L34: `return SecureQRPayload(`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L10: `val pickupToken: String,`; L20: `} catch (e: Exception) {`; L21: `null`; L32: `pickupToken: String`; L38: `pickupToken = pickupToken`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/qr/VendorMenuQRPayload.kt` (25 lines)

- **Purpose:** QR payload generation and validation.
- **Key declarations:** VendorMenuQRPayload [class, L9]; toJson() [L14]; fromJson() [L17]
- **Inputs, outputs, and state:** Properties: vendorId: String, [L10], businessName: String, [L11], generatedAt: Long [L12]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L18: `return try {`; L20: `} catch (e: Exception) {`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `} catch (e: Exception) {`; L21: `null`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `core/security/`

##### `app/src/main/java/com/example/food/core/security/SecurityManager.kt` (77 lines)

- **Purpose:** Local security/token helpers; not automatically a server credential.
- **Key declarations:** SecurityManager [class, L9]; hashPassword() [L13]; verifyPassword() [L20]; generateSimulatedToken() [L27]; decodeSimulatedToken() [L33]; isTokenExpired() [L49]; saveTokens() [L55]; getSessionId() [L65]; getTokens() [L67]; clearTokens() [L74]
- **Inputs, outputs, and state:** Properties: prefs [L11], bytes [L14], md [L15], digest [L16], expiry [L28], payload [L29], decoded [L35], parts [L36], payload [L50], expiry [L51], access [L68], refresh [L69]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L17: `return digest.fold("") { str, it -> str + "%02x".format(it) }`; L21: `return hashPassword(password) == hash`; L30: `return Base64.encodeToString(payload.toByteArray(), Base64.DEFAULT)`; L34: `return try {`; L37: `if (parts.size == 3) {`; L43: `} else null`; L44: `} catch (e: Exception) {`; L50: `val payload = decodeSimulatedToken(token) ?: return true`; L52: `return System.currentTimeMillis() > expiry`; L60: `if (sessionId != null) putString("session_id", sessionId)`; L68: `val access = prefs.getString("access_token", null) ?: return null`; L69: `val refresh = prefs.getString("refresh_token", null) ?: return null`
- **Dependencies:** Project imports: 5:import com.example.food.data.model.AuthToken. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L13: `fun hashPassword(password: String): String {`; L14: `val bytes = password.toByteArray()`; L20: `fun verifyPassword(password: String, hash: String): Boolean {`; L21: `return hashPassword(password) == hash`; L27: `fun generateSimulatedToken(userId: String, role: String, expiryMinutes: Int): String {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `core/util/`

##### `app/src/main/java/com/example/food/core/util/AnalyticsTracker.kt` (46 lines)

- **Purpose:** Shared analytics, validation, notification, and permission helpers.
- **Key declarations:** AnalyticsTracker [object, L13]; logEvent() [L18]; logMealView() [L35]; logRecommendationClick() [L39]; logRecommendationIgnore() [L43]
- **Inputs, outputs, and state:** Properties: repository [L14], scope [L15], sessionId [L16], event [L19]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L16: `private val sessionId = UUID.randomUUID().toString()`; L30: `scope.launch {`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.AnalyticsEvent; 4:import com.example.food.data.model.InteractionType; 5:import com.example.food.data.model.Meal; 6:import com.example.food.data.repository.InteractionRepository. Platform imports: 7:import kotlinx.coroutines.CoroutineScope; 8:import kotlinx.coroutines.Dispatchers; 9:import kotlinx.coroutines.SupervisorJob; 10:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L16: `private val sessionId = UUID.randomUUID().toString()`; L18: `fun logEvent(userId: String, interactionType: InteractionType, meal: Meal? = null, metadata: Map<String, String> = emptyMap()) {`; L26: `mealTags = meal?.tags ?: emptyList(),`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/util/CoreUtils.kt` (12 lines)

- **Purpose:** Shared analytics, validation, notification, and permission helpers.
- **Key declarations:** Resource [class, L3]; Success [class, L7]; Error [class, L8]; Loading [class, L9]
- **Inputs, outputs, and state:** Properties: data: T? [L4], message: String? [L5]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L4: `val data: T? = null,`; L5: `val message: String? = null`; L8: `class Error<T>(message: String, data: T? = null) : Resource<T>(data, message)`; L9: `class Loading<T>(data: T? = null) : Resource<T>(data)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/util/LocalNotificationHelper.kt` (60 lines)

- **Purpose:** Shared analytics, validation, notification, and permission helpers.
- **Key declarations:** LocalNotificationHelper [object, L17]; showOrderNotification() [L19]
- **Inputs, outputs, and state:** Properties: notificationManager [L20], notification [L23], intent [L36], pendingIntent [L41], notificationBuilder [L48]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L31: `kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.IO) {`
- **Dependencies:** Project imports: 8:import com.example.food.MainActivity; 9:import com.example.food.R. Platform imports: 10:import kotlinx.coroutines.GlobalScope; 11:import kotlinx.coroutines.launch; 12:import kotlinx.coroutines.Dispatchers.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L54: `.setAutoCancel(true)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/util/NotificationChannelManager.kt` (82 lines)

- **Purpose:** Shared analytics, validation, notification, and permission helpers.
- **Key declarations:** NotificationChannelManager [object, L11]; createNotificationChannels() [L23]
- **Inputs, outputs, and state:** Properties: CHANNEL_ORDERS_ID [L12], CHANNEL_SUPPORT_ID [L13], CHANNEL_SYSTEM_ID [L14], CHANNEL_PROMO_ID [L15], CHANNEL_VENDOR_ID [L16], CHANNEL_CHEF_ID [L17], CHANNEL_DELIVERY_ID [L18], notificationManager [L25], channels [L27]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L24: `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {`; L68: `description = "Notifications for private chef sessions"`; L75: `description = "Notifications for delivery events and tracking"`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L24: `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/util/NotificationRenderer.kt` (164 lines)

- **Purpose:** Shared analytics, validation, notification, and permission helpers.
- **Key declarations:** NotificationRenderer [class, L21]; render() [L46]; renderSummary() [L127]
- **Inputs, outputs, and state:** Properties: context: Context) [L21], settingsRepository [L23], GROUP_ORDERS [L26], GROUP_SUPPORT [L27], GROUP_SYSTEM [L28], GROUP_PROMO [L29], GROUP_VENDOR [L30], GROUP_CHEF [L31], GROUP_DELIVERY [L32], SUMMARY_ID_ORDERS [L34], SUMMARY_ID_SUPPORT [L35], SUMMARY_ID_SYSTEM [L36]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L54: `when (type) {`; L61: `else -> settingsRepository.notificationsSystem.first()`; L65: `if (!isEnabled) {`; L67: `return`; L70: `val channelId = when (type) {`; L77: `else -> NotificationChannelManager.CHANNEL_SYSTEM_ID`; L80: `val groupKey = when (type) {`; L87: `else -> GROUP_SYSTEM`; L133: `val summaryId = when (type) {`; L140: `else -> SUMMARY_ID_SYSTEM`; L143: `val summaryTitle = when (type) {`; L150: `else -> "System Announcements"`
- **Dependencies:** Project imports: 10:import com.example.food.MainActivity; 11:import com.example.food.R; 13:import com.example.food.data.datastore.SettingsRepository. Platform imports: 13:import com.example.food.data.datastore.SettingsRepository; 14:import kotlinx.coroutines.flow.first; 15:import kotlinx.coroutines.runBlocking.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L50: `payload: Map<String, String> = emptyMap()`; L54: `when (type) {`; L61: `else -> settingsRepository.notificationsSystem.first()`; L65: `if (!isEnabled) {`; L77: `else -> NotificationChannelManager.CHANNEL_SYSTEM_ID`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/util/ValidationUtils.kt` (64 lines)

- **Purpose:** Shared analytics, validation, notification, and permission helpers.
- **Key declarations:** ValidationUtils [object, L5]; validateEmail() [L6]; validatePassword() [L17]; validateFullName() [L34]; validatePhone() [L42]; sanitizeInput() [L56]; isValidEmail() [L60]; isValidPassword() [L61]; isValidPhone() [L62]; isValidFullName() [L63]
- **Inputs, outputs, and state:** Properties: trimmed [L7], pw [L18], trimmed [L35], trimmed [L43], regex [L48], sanitized [L49]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L8: `if (trimmed.isEmpty()) {`; L9: `return "Email is required"`; L11: `if (!Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {`; L12: `return "Email is invalid"`; L14: `return null`; L19: `if (pw.isEmpty()) {`; L20: `return "Password is required"`; L22: `if (pw.length < 6) {`; L23: `return "Password must be at least 6 characters"`; L25: `if (!pw.any { it.isLetter() }) {`; L26: `return "Password must contain at least 1 letter"`; L28: `if (!pw.any { it.isDigit() }) {`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L17: `fun validatePassword(password: String?): String? {`; L18: `val pw = password.orEmpty()`; L20: `return "Password is required"`; L23: `return "Password must be at least 6 characters"`; L26: `return "Password must contain at least 1 letter"`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/util/Validator.kt` (19 lines)

- **Purpose:** Shared analytics, validation, notification, and permission helpers.
- **Key declarations:** Validator [object, L3]; validateEmail() [L4]; validatePassword() [L8]; sanitizeInput() [L12]; validatePhone() [L16]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L5: `return ValidationUtils.isValidEmail(email)`; L9: `return ValidationUtils.isValidPassword(password)`; L13: `return ValidationUtils.sanitizeInput(input)`; L17: `return ValidationUtils.isValidPhone(phone)`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L4: `fun validateEmail(email: String): Boolean {`; L8: `fun validatePassword(password: String): Boolean {`; L9: `return ValidationUtils.isValidPassword(password)`; L12: `fun sanitizeInput(input: String): String {`; L13: `return ValidationUtils.sanitizeInput(input)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/core/util/permissions/PermissionManager.kt` (48 lines)

- **Purpose:** Shared analytics, validation, notification, and permission helpers.
- **Key declarations:** PermissionManager [object, L11]; hasLocationPermission() [L13]; requestLocationPermission() [L20]; hasNotificationPermission() [L28]; requestNotificationPermission() [L39]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L14: `return ContextCompat.checkSelfPermission(`; L29: `return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {`; L34: `} else {`; L40: `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L11: `object PermissionManager {`; L13: `fun hasLocationPermission(context: Context): Boolean {`; L14: `return ContextCompat.checkSelfPermission(`; L16: `Manifest.permission.ACCESS_FINE_LOCATION`; L17: `) == PackageManager.PERMISSION_GRANTED`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `data/api/`

##### `app/src/main/java/com/example/food/data/api/AiRecommendationApi.kt` (137 lines)

- **Purpose:** Android HTTP backend adapter.
- **Key declarations:** AiRecommendationApi [class, L15]; getAIRecommendations() [L32]; getSimilarMeals() [L37]; getCombos() [L42]; trackEvent() [L47]; saveUserPreferences() [L69]; postRequest() [L91]; getRequest() [L115]
- **Inputs, outputs, and state:** Properties: baseUrl: String [L16], JSON_MEDIA_TYPE [L19], gson [L22], client [L23], body [L50], httpRequest [L51], response [L56], body [L72], request [L73], response [L78], body [L94], request [L95]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L49: `try {`; L57: `if (response.isSuccessful) {`; L59: `} else {`; L62: `} catch (e: Exception) {`; L71: `try {`; L79: `if (response.isSuccessful) {`; L81: `} else {`; L84: `} catch (e: Exception) {`; L93: `try {`; L103: `if (response.isSuccessful) {`; L105: `} else {`; L120: `.get()`
- **Dependencies:** Project imports: 3:import com.example.food.domain.model.AIAnalyticsEventRequest; 4:import com.example.food.domain.model.AIRecommendationResponse. Platform imports: 6:import kotlinx.coroutines.Dispatchers; 7:import kotlinx.coroutines.withContext; 8:import okhttp3.MediaType.Companion.toMediaType; 9:import okhttp3.OkHttpClient; 10:import okhttp3.Request; 11:import okhttp3.RequestBody.Companion.toRequestBody.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L24: `.connectTimeout(30, TimeUnit.SECONDS)`; L25: `.readTimeout(30, TimeUnit.SECONDS)`; L26: `.writeTimeout(30, TimeUnit.SECONDS)`; L27: `.retryOnConnectionFailure(true)`; L57: `if (response.isSuccessful) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/api/DeliveryBackendApi.kt` (84 lines)

- **Purpose:** Android HTTP backend adapter.
- **Key declarations:** DeliveryBackendApi [class, L21]; AutoAssignResult [class, L36]; autoAssignDriver() [L42]
- **Inputs, outputs, and state:** Properties: baseUrl: String [L22], auth: FirebaseAuth [L23], JSON_MEDIA_TYPE [L26], gson [L29], client [L30], status: String [L37], offeredToDriverId: String? [L38], action: String [L39], currentUser [L44], idToken [L46], emptyBody [L49], request [L50]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L43: `try {`; L45: `?: return@withContext Result.failure(IllegalStateException("Not signed in"))`; L46: `val idToken = currentUser.getIdToken(false).await().token`; L47: `?: return@withContext Result.failure(IllegalStateException("Missing auth token"))`; L58: `if (!response.isSuccessful) {`; L59: `val detail = try {`; L60: `gson.fromJson(raw, JsonObject::class.java)?.get("detail")?.asString`; L61: `} catch (_: Exception) {`; L64: `return@withContext Result.failure(`; L74: `status = json?.get("status")?.asString ?: "",`; L75: `offeredToDriverId = json?.get("offeredToDriverId")?.takeIf { !it.isJsonNull }?.asString,`; L76: `action = json?.get("action")?.asString ?: ""`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import com.google.firebase.auth.FirebaseAuth; 6:import kotlinx.coroutines.Dispatchers; 7:import kotlinx.coroutines.tasks.await; 8:import kotlinx.coroutines.withContext; 9:import okhttp3.MediaType.Companion.toMediaType; 10:import okhttp3.OkHttpClient; 11:import okhttp3.Request.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L23: `private val auth: FirebaseAuth = FirebaseAuth.getInstance()`; L44: `val currentUser = auth.currentUser`; L46: `val idToken = currentUser.getIdToken(false).await().token`; L47: `?: return@withContext Result.failure(IllegalStateException("Missing auth token"))`; L52: `.addHeader("Authorization", "Bearer $idToken")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/api/PaymentBackendApi.kt` (134 lines)

- **Purpose:** Android HTTP backend adapter.
- **Key declarations:** PaymentBackendApi [class, L21]; InitPaymentData [class, L40]; VerifyPaymentData [class, L46]; HealthData [class, L55]; initializePayment() [L66]; verifyPayment() [L85]; healthCheck() [L101]; parseResponse() [L118]; PaymentApiException [class, L134]
- **Inputs, outputs, and state:** Properties: baseUrl: String [L22], DEFAULT_BASE_URL [L25], JSON_MEDIA_TYPE [L26], gson [L29], client [L31], checkoutUrl: String [L41], txRef: String [L42], paymentId: String [L43], status: String [L47], txRef: String [L48], amount: Double [L49], currency: String [L50]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L70: `try {`; L78: `} catch (e: IOException) {`; L80: `} catch (e: Exception) {`; L87: `try {`; L90: `.get()`; L94: `} catch (e: IOException) {`; L96: `} catch (e: Exception) {`; L102: `try {`; L105: `.get()`; L120: `val success = root.get("success")?.asBoolean ?: false`; L121: `val message = root.get("message")?.asString ?: "Unknown error"`; L125: `val dataElement = root.get("data")`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 6:import kotlinx.coroutines.Dispatchers; 7:import kotlinx.coroutines.withContext; 8:import okhttp3.MediaType.Companion.toMediaType; 9:import okhttp3.OkHttpClient; 10:import okhttp3.Request; 11:import okhttp3.RequestBody.Companion.toRequestBody.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L32: `.connectTimeout(30, TimeUnit.SECONDS)`; L46: `data class VerifyPaymentData(`; L85: `suspend fun verifyPayment(txRef: String): Result<VerifyPaymentData> =`; L89: `.url("$baseUrl/api/payments/verify/$txRef")`; L93: `parseResponse(response.body?.string() ?: "", VerifyPaymentData::class.java)`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `data/auth/`

##### `app/src/main/java/com/example/food/data/auth/FirebasePhoneAuthService.kt` (71 lines)

- **Purpose:** Firebase auth adapter.
- **Key declarations:** FirebasePhoneAuthService [class, L8]; sendVerificationCode() [L11]; onVerificationCompleted() [L22]; onVerificationFailed() [L26]; onCodeSent() [L30]; resendVerificationCode() [L41]; onVerificationCompleted() [L53]; onVerificationFailed() [L57]; onCodeSent() [L61]
- **Inputs, outputs, and state:** Properties: activity: Activity) [L8], auth [L9], options [L17], options [L47]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L9: `private val auth = FirebaseAuth.getInstance()`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 4:import com.google.firebase.FirebaseException; 5:import com.google.firebase.auth.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L14: `onVerificationCompleted: (PhoneAuthCredential) -> Unit,`; L22: `override fun onVerificationCompleted(credential: PhoneAuthCredential) {`; L23: `onVerificationCompleted(credential)`; L38: `PhoneAuthProvider.verifyPhoneNumber(options)`; L53: `override fun onVerificationCompleted(credential: PhoneAuthCredential) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `data/datastore/`

##### `app/src/main/java/com/example/food/data/datastore/OnboardingDataStore.kt` (43 lines)

- **Purpose:** Local persisted settings/session state.
- **Key declarations:** OnboardingDataStore [class, L17]; saveOnboardingState() [L24]; readOnboardingState() [L30]
- **Inputs, outputs, and state:** Properties: Context [L15], dataStore [L18], ONBOARDING_COMPLETED_KEY [L21]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L31: `return dataStore.data`; L32: `.catch { exception ->`; L33: `if (exception is IOException) {`; L35: `} else {`; L36: `throw exception`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 4:import androidx.datastore.core.DataStore; 5:import androidx.datastore.preferences.core.Preferences; 6:import androidx.datastore.preferences.core.booleanPreferencesKey; 7:import androidx.datastore.preferences.core.edit; 8:import androidx.datastore.preferences.core.emptyPreferences; 9:import androidx.datastore.preferences.preferencesDataStore; 10:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L32: `.catch { exception ->`; L33: `if (exception is IOException) {`; L34: `emit(emptyPreferences())`; L35: `} else {`; L36: `throw exception`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/datastore/SettingsRepository.kt` (142 lines)

- **Purpose:** Local persisted settings/session state.
- **Key declarations:** AppTheme [class, L17]; AppLanguage [class, L18]; SettingsRepository [class, L24]; setTheme() [L80]; setNotificationsOrder() [L84]; setNotificationsPromo() [L89]; setNotificationsSystem() [L94]; setNotificationsVendor() [L99]; setNotificationsChef() [L104]; setNotificationsSupport() [L109]; setLanguage() [L114]; syncToFirestore() [L118]
- **Inputs, outputs, and state:** Properties: Context [L15], displayName: String, val code: String) [L18], context: Context) [L24], firestore [L26], auth [L27], KEY_THEME [L30], KEY_NOTIFICATIONS_ORDER [L31], KEY_NOTIFICATIONS_PROMO [L32], KEY_NOTIFICATIONS_SYSTEM [L33], KEY_NOTIFICATIONS_VENDOR [L34], KEY_NOTIFICATIONS_CHEF [L35], KEY_NOTIFICATIONS_SUPPORT [L36], theme: Flow<AppTheme> [L40], notificationsOrder: Flow<Boolean> [L48], notificationsPromo: Flow<Boolean> [L52], notificationsSystem: Flow<Boolean> [L56], notificationsVendor: Flow<Boolean> [L60], notificationsChef: Flow<Boolean> [L64], notificationsSupport: Flow<Boolean> [L68], language: Flow<AppLanguage> [L72]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L41: `when (prefs[KEY_THEME]) {`; L44: `else -> AppTheme.DARK`; L73: `when (prefs[KEY_LANGUAGE]) {`; L76: `else -> AppLanguage.ENGLISH`; L119: `val userId = auth.currentUser?.uid ?: return`; L131: `try {`; L132: `firestore.collection("users").document(userId)`; L133: `.update("notificationSettings", notificationSettings)`; L134: `.await()`; L137: `firestore.collection("users").document(userId)`; L138: `.set(mapOf("notificationSettings" to notificationSettings), com.google.firebase.firestore.SetOptions.merge())`; L139: `.await()`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 4:import androidx.datastore.preferences.core.booleanPreferencesKey; 5:import androidx.datastore.preferences.core.edit; 6:import androidx.datastore.preferences.core.stringPreferencesKey; 7:import androidx.datastore.preferences.preferencesDataStore; 8:import com.google.firebase.auth.FirebaseAuth; 9:import com.google.firebase.firestore.FirebaseFirestore; 10:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L27: `private val auth = FirebaseAuth.getInstance()`; L41: `when (prefs[KEY_THEME]) {`; L44: `else -> AppTheme.DARK`; L119: `val userId = auth.currentUser?.uid ?: return`; L135: `} catch (e: Exception) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/datastore/TableSessionDataStore.kt` (66 lines)

- **Purpose:** Local persisted settings/session state.
- **Key declarations:** PersistentTableSession [class, L10]; TableSessionDataStore [class, L18]; saveSession() [L30]; clearSession() [L41]; getSession() [L47]
- **Inputs, outputs, and state:** Properties: vendorId: String, [L11], tableId: String, [L12], tableNumber: String, [L13], branchId: String, [L14], userId: String [L15], context: Context) [L18], dataStore [L19], VENDOR_ID [L22], TABLE_ID [L23], TABLE_NUMBER [L24], BRANCH_ID [L25], USER_ID [L26]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L48: `return dataStore.data`; L49: `.catch { exception ->`; L50: `if (exception is IOException) emit(emptyPreferences())`; L51: `else throw exception`; L55: `if (isActive) {`; L63: `} else null`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 4:import androidx.datastore.preferences.core.*; 5:import kotlinx.coroutines.flow.Flow; 6:import kotlinx.coroutines.flow.catch; 7:import kotlinx.coroutines.flow.map.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L49: `.catch { exception ->`; L50: `if (exception is IOException) emit(emptyPreferences())`; L51: `else throw exception`; L55: `if (isActive) {`; L63: `} else null`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `data/gateway/`

##### `app/src/main/java/com/example/food/data/gateway/ChapaPaymentGateway.kt` (131 lines)

- **Purpose:** Production/mock/push gateway adapter.
- **Key declarations:** is [interface, L17]; ChapaPaymentGateway [class, L21]; processPayment() [L41]; doesn [interface, L45]; initializePayment() [L59]; verifyPayment() [L93]; refundPayment() [L117]; ChapaInitResponse [class, L125]
- **Inputs, outputs, and state:** Properties: api: PaymentBackendApi [L22], TAG [L26], result [L65], result [L96], success: Boolean, [L126], checkoutUrl: String [L127], txRef: String [L128], paymentId: String [L129], errorMessage: String [L130]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L47: `return GatewayResponse.Failure(`; L67: `return result.fold(`; L98: `return result.fold(`; L101: `when (data.status.uppercase()) {`; L104: `else -> GatewayResponse.Failure("Payment ${data.status}")`; L118: `return GatewayResponse.Failure("Refunds are handled server-side. Contact support.")`
- **Dependencies:** Project imports: 4:import com.example.food.data.api.PaymentBackendApi; 5:import com.example.food.data.model.PaymentMethod; 6:import com.example.food.domain.gateway.GatewayResponse; 7:import com.example.food.domain.gateway.PaymentGateway. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L93: `override suspend fun verifyPayment(transactionRef: String): GatewayResponse {`; L94: `Log.i(TAG, "Verifying payment: txRef=$transactionRef")`; L96: `val result = api.verifyPayment(transactionRef)`; L100: `Log.i(TAG, "Verify result: status=${data.status}, amount=${data.amount}")`; L108: `Log.e(TAG, "Verify failed: ${error.message}")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/gateway/FcmPushManager.kt` (73 lines)

- **Purpose:** Production/mock/push gateway adapter.
- **Key declarations:** FcmPushManager [class, L19]; registerDevice() [L24]; unregisterDevice() [L35]; sendPush() [L44]; showLocalNotification() [L50]; isPushEnabled() [L65]
- **Inputs, outputs, and state:** Properties: context: Context, [L20], tokenManager: FCMTokenManager [L21], token [L26], type [L51], notificationManager [L66]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L25: `return try {`; L26: `val token = FirebaseMessaging.getInstance().token.await()`; L29: `} catch (e: Exception) {`; L36: `try {`; L38: `FirebaseMessaging.getInstance().deleteToken().await()`; L39: `} catch (e: Exception) {`; L47: `Log.i("FcmPushManager", "Push delivery for ${notification.id} should be triggered via backend.")`; L51: `val type = when {`; L54: `else -> "SYSTEM"`; L67: `return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {`; L69: `} else {`
- **Dependencies:** Project imports: 7:import com.example.food.R; 8:import com.example.food.core.util.NotificationChannelManager; 9:import com.example.food.core.util.NotificationRenderer; 10:import com.example.food.data.model.Notification; 11:import com.example.food.data.remote.FCMTokenManager; 12:import com.example.food.domain.gateway.PushManager. Platform imports: 13:import com.google.firebase.messaging.FirebaseMessaging; 14:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L21: `private val tokenManager: FCMTokenManager = FCMTokenManager()`; L26: `val token = FirebaseMessaging.getInstance().token.await()`; L27: `tokenManager.updateToken(token)`; L28: `token`; L37: `tokenManager.clearToken()`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/gateway/MockPaymentGateway.kt` (31 lines)

- **Purpose:** Production/mock/push gateway adapter.
- **Key declarations:** MockPaymentGateway [class, L9]; processPayment() [L11]; verifyPayment() [L22]; refundPayment() [L27]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L15: `return if (Math.random() < 0.8) {`; L16: `GatewayResponse.Success("TRANS_${UUID.randomUUID().toString().take(8).uppercase()}")`; L17: `} else {`; L24: `return GatewayResponse.Success(transactionRef)`; L29: `return GatewayResponse.Success("REFUND_${transactionRef}")`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.PaymentMethod; 4:import com.example.food.domain.gateway.GatewayResponse; 5:import com.example.food.domain.gateway.PaymentGateway. Platform imports: 6:import kotlinx.coroutines.delay.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L9: `class MockPaymentGateway : PaymentGateway {`; L15: `return if (Math.random() < 0.8) {`; L16: `GatewayResponse.Success("TRANS_${UUID.randomUUID().toString().take(8).uppercase()}")`; L18: `GatewayResponse.Failure("Insufficient funds or gateway timeout")`; L22: `override suspend fun verifyPayment(transactionRef: String): GatewayResponse {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `data/location/`

##### `app/src/main/java/com/example/food/data/location/LocationSharingService.kt` (159 lines)

- **Purpose:** Android location/foreground-service implementation.
- **Key declarations:** LocationSharingService [class, L20]; shouldThrottleOrSkip() [L38]; onCreate() [L56]; onStartCommand() [L63]; startLocationUpdates() [L95]; onLocationResult() [L102]; createNotificationChannel() [L131]; onDestroy() [L145]; onBind() [L158]
- **Inputs, outputs, and state:** Properties: fusedLocationClient: FusedLocationProviderClient [L21], locationCallback: LocationCallback [L22], serviceScope [L23], driverRepository [L24], driverUid: String? [L26], orderId: String? [L27], lastWrittenTime [L29], lastWrittenLocation: Location? [L30], EXTRA_DRIVER_UID [L33], EXTRA_ORDER_ID [L34], CHANNEL_ID [L35], NOTIFICATION_ID [L36]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L45: `if (newLocation.accuracy > 100f) return true // Drop poor accuracy`; L47: `if (now - lastTime < minTimeMs) return true // Throttled by time`; L48: `if (lastLocation != null) {`; L50: `if (distance < minDistanceMeters) return true // Throttled by displacement`; L52: `return false`; L67: `if (driverUid.isNullOrEmpty() || orderId.isNullOrEmpty()) {`; L69: `return START_NOT_STICKY`; L74: `.setContentText("Sharing location for delivery #$orderId")`; L79: `try {`; L81: `} catch (e: Exception) {`; L82: `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is android.app.ForegroundServiceStartNotAllowedException) {`; L86: `return START_NOT_STICKY`
- **Dependencies:** Project imports: 12:import com.example.food.data.repository.FirebaseDriverRepository. Platform imports: 12:import com.example.food.data.repository.FirebaseDriverRepository; 14:import com.google.firebase.firestore.GeoPoint; 15:import kotlinx.coroutines.CoroutineScope; 16:import kotlinx.coroutines.Dispatchers; 17:import kotlinx.coroutines.SupervisorJob; 18:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L26: `private var driverUid: String? = null`; L33: `const val EXTRA_DRIVER_UID = "extra_driver_uid"`; L62: `@SuppressLint("MissingPermission")`; L64: `driverUid = intent?.getStringExtra(EXTRA_DRIVER_UID)`; L94: `@SuppressLint("MissingPermission")`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `data/model/`

##### `app/src/main/java/com/example/food/data/model/AIModels.kt` (16 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** ScoredRecommendation [class, L3]; SmartRecommendationResponse [class, L10]
- **Inputs, outputs, and state:** Properties: mealId: String, [L4], mealName: String, [L5], score: Int, [L6], reason: String [L7], smartPicks: List<ScoredRecommendation>, [L11], fastingMeals: List<ScoredRecommendation>, [L12], popularInAddis: List<ScoredRecommendation>, [L13], reasoning: String, [L14], nutritionSummary: String [L15]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/data/model/Address.kt` (19 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** Address [class, L5]
- **Inputs, outputs, and state:** Properties: id: String [L6], addressId: String [L7], label: String [L8], city: String [L9], subcity: String [L10], woreda: String [L11], kebele: String [L12], street: String [L13], landmark: String [L14], phoneNumber: String [L15], isDefault: Boolean [L16], latitude: Double? [L17]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L6: `@get:Exclude val id: String = java.util.UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import com.google.firebase.firestore.Exclude.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L6: `@get:Exclude val id: String = java.util.UUID.randomUUID().toString(),`; L17: `val latitude: Double? = null,`; L18: `val longitude: Double? = null`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/Admin.kt` (10 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** Admin [class, L5]
- **Inputs, outputs, and state:** Properties: id: String [L6], userId: String, // Reference to User.id [L7], permissions: List<String> [L8], adminLevel: Int [L9]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L6: `val id: String = java.util.UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L5: `data class Admin(`; L6: `val id: String = java.util.UUID.randomUUID().toString(),`; L8: `val permissions: List<String> = emptyList(),`; L9: `val adminLevel: Int = 1`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/AdminModels.kt` (59 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** AdminDashboardData [class, L5]; SystemHealth [class, L26]; AdminReport [class, L33]; ReportType [class, L44]; SystemBroadcast [class, L48]; SystemConfig [class, L56]
- **Inputs, outputs, and state:** Properties: totalRevenue: Double [L6], totalOrders: Int [L7], activeUsers: Int [L8], pendingVendors: Int [L9], activeVendors: Int [L10], suspendedVendors: Int [L11], liveOrders: Int [L12], failedOrders: Int [L13], todayOrders: Int [L14], commission: Double [L15], pendingPayout: Double [L16], systemWarnings: Int [L17]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L34: `val id: String = java.util.UUID.randomUUID().toString(),`; L49: `val id: String = java.util.UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `val recentOrders: List<Order> = emptyList(),`; L19: `val revenueByDay: Map<String, Double> = emptyMap(), // Date string to revenue`; L20: `val topSellingMeals: List<Pair<String, Int>> = emptyList(), // Meal name to count`; L34: `val id: String = java.util.UUID.randomUUID().toString(),`; L49: `val id: String = java.util.UUID.randomUUID().toString(),`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/AnalyticsEvent.kt` (33 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** InteractionType [class, L5]; AnalyticsEvent [class, L19]
- **Inputs, outputs, and state:** Properties: id: String [L20], userId: String, [L21], mealId: String? [L22], vendorId: String? [L23], interactionType: InteractionType, [L24], timestamp: Long [L25], sessionId: String, [L26], deviceType: String [L27], mealCategory: String? [L28], mealTags: List<String> [L29], fastingRelevant: Boolean? [L30], mealTime: String? [L31]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L20: `val id: String = UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `val id: String = UUID.randomUUID().toString(),`; L22: `val mealId: String? = null,`; L23: `val vendorId: String? = null,`; L28: `val mealCategory: String? = null,`; L29: `val mealTags: List<String> = emptyList(),`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/AuthModels.kt` (25 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** AuthToken [class, L5]; AuthSession [class, L11]; ResetToken [class, L20]
- **Inputs, outputs, and state:** Properties: accessToken: String, [L6], refreshToken: String, [L7], expiryTimestamp: Long [L8], sessionId: String [L12], userId: String, [L13], deviceName: String [L14], loginTimestamp: Long [L15], expiryTimestamp: Long, [L16], isActive: Boolean [L17], token: String [L21], userId: String, [L22], expiryTimestamp: Long [L23]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L12: `val sessionId: String = UUID.randomUUID().toString(),`; L21: `val token: String = UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L5: `data class AuthToken(`; L6: `val accessToken: String,`; L7: `val refreshToken: String,`; L20: `data class ResetToken(`; L21: `val token: String = UUID.randomUUID().toString(),`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/Customer.kt` (12 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** Customer [class, L5]
- **Inputs, outputs, and state:** Properties: id: String [L6], userId: String, // Reference to User.id [L7], dietaryPreferences: List<String> [L8], healthGoals: List<String> [L9], addresses: List<String> [L10], favoriteVendors: List<String> [L11]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L6: `val id: String = java.util.UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L6: `val id: String = java.util.UUID.randomUUID().toString(),`; L8: `val dietaryPreferences: List<String> = emptyList(),`; L9: `val healthGoals: List<String> = emptyList(),`; L10: `val addresses: List<String> = emptyList(),`; L11: `val favoriteVendors: List<String> = emptyList()`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/DeliveryModels.kt` (89 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** DeliveryConstants [object, L6]; isDriverAvailable() [L16]; Driver [class, L19]; DriverPresence [class, L35]; DriverLocation [class, L45]; DeliveryRequest [class, L52]; DeliveryContact [class, L72]; DeliveryAssignment [class, L78]
- **Inputs, outputs, and state:** Properties: COLLECTION_DRIVERS [L7], COLLECTION_DRIVER_PRESENCE [L8], COLLECTION_DRIVER_LOCATIONS [L9], COLLECTION_DELIVERY_REQUESTS [L10], SUBCOLLECTION_PRIVATE [L12], DOCUMENT_CONTACT [L13], uid: String [L20], name: String [L21], phone: String [L22], vehicleType: String [L23], plateNumber: String? [L24], verificationStatus: String [L25]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import com.google.firebase.Timestamp; 4:import com.google.firebase.firestore.GeoPoint.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `val uid: String = "",`; L29: `val verifiedAt: Timestamp? = null,`; L30: `val verifiedBy: String? = null,`; L36: `val uid: String = "",`; L46: `val uid: String = "",`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/Meal.kt` (71 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** Meal [class, L5]; isValid() [L41]; isFastingMeal() [L48]; isMeatMeal() [L49]; isVeganMeal() [L50]; MealFilters [class, L53]
- **Inputs, outputs, and state:** Properties: id: String [L6], vendorId: String [L7], businessName: String [L8], name: String [L9], description: String [L10], category: String [L11], imageUrl: String [L12], price: Double [L13], isAvailable: Boolean [L15], createdAt: Long [L16], cuisineType: CuisineType [L19], spiceLevel: SpiceLevel [L20]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L6: `val id: String = java.util.UUID.randomUUID().toString(),`; L42: `if (name.isBlank() || price < 0) return false`; L43: `if (vendorId.isBlank()) return false`; L44: `if (tags.any { it.isBlank() }) return false // Empty tag prevention`; L45: `return true`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L6: `val id: String = java.util.UUID.randomUUID().toString(),`; L30: `val mealTime: List<MealTime> = emptyList(),`; L42: `if (name.isBlank() || price < 0) return false`; L43: `if (vendorId.isBlank()) return false`; L44: `if (tags.any { it.isBlank() }) return false // Empty tag prevention`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/MealEnums.kt` (66 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** SpiceLevel [class, L3]; ProteinLevel [class, L11]; CarbLevel [class, L17]; OilLevel [class, L23]; MealTime [class, L29]; CuisineType [class, L36]; EthiopianFoodCategory [class, L42]; FoodType [class, L57]; DietType [class, L62]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/data/model/MealPlan.kt` (29 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** Day [class, L5]; PlanSourceType [class, L9]; MealPlan [class, L14]
- **Inputs, outputs, and state:** Properties: id: String [L15], name: String [L16], description: String [L17], imageUrl: String [L18], ownerId: String [L19], vendorId: String [L20], businessName: String [L21], sourceType: PlanSourceType [L22], meals: Map<Day, List<String>> [L23], price: Double [L24], mpcode: String [L25], isPublic: Boolean [L26]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L15: `val id: String = UUID.randomUUID().toString(),`; L20: `val vendorId: String = "", // For vendor-created plans`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `val id: String = UUID.randomUUID().toString(),`; L19: `val ownerId: String = "",`; L23: `val meals: Map<Day, List<String>> = emptyMap(), // Map of Day to List of Meal IDs`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/NotificationModels.kt` (67 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** NotificationType [class, L11]; NotificationStatus [class, L27]; Notification [class, L42]
- **Inputs, outputs, and state:** Properties: id: String [L43], userId: String [L44], title: String [L45], message: String [L46], type: NotificationType [L47], status: NotificationStatus [L48], createdAt: Long [L49], isRead: Boolean [L50], relatedOrderId: String? [L51], readAt: Long? [L52], route: String? [L53], isOrderNotification: Boolean [L58]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L43: `val id: String = UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L43: `val id: String = UUID.randomUUID().toString(),`; L47: `val type: NotificationType = NotificationType.ADMIN_ANNOUNCEMENT,`; L51: `val relatedOrderId: String? = null,`; L52: `val readAt: Long? = null,`; L65: `NotificationType.ORDER_CANCELLED`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/OnboardingItem.kt` (8 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** OnboardingItem [class, L3]
- **Inputs, outputs, and state:** Properties: title: String, [L4], description: String, [L5], type: String, // "discover", "order", "personalized" [L6], tags: List<String> [L7]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/data/model/Order.kt` (138 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** OrderStatus [class, L5]; DeliveryStatus [class, L28]; canTransitionTo() [L39]; OrderType [class, L57]; OrderItem [class, L63]; DeliveryDetails [class, L72]; TakeawayDetails [class, L82]; DineInDetails [class, L88]; Order [class, L98]
- **Inputs, outputs, and state:** Properties: mealId: String [L64], name: String [L65], price: Double [L66], quantity: Int [L67], category: String [L68], fastingFriendly: Boolean [L69], address: String [L73], city: String [L74], latitude: Double? [L75], longitude: Double? [L76], instructions: String? [L77], estimatedArrival: Long? [L78]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L40: `if (this == next) return true`; L41: `return when (this) {`; L89: `val arrivalTime: Long? = null, // Legacy, will use expectedArrivalTime for new flow`; L99: `val orderId: String = UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L37: `EXPIRED;`; L43: `OFFERED -> next == ACCEPTED || next == OPEN || next == EXPIRED || next == CANCELLED`; L44: `EXPIRED -> next == OPEN`; L99: `val orderId: String = UUID.randomUUID().toString(),`; L125: `val pickupToken: String = "",`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/OrderStatusHistory.kt` (15 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** OrderStatusHistory [class, L8]
- **Inputs, outputs, and state:** Properties: id: String [L9], status: OrderStatus [L10], timestamp: Long [L11], actor: String [L12], actorName: String [L13], notes: String [L14]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L9: `val id: String = UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L9: `val id: String = UUID.randomUUID().toString(),`; L12: `val actor: String = "SYSTEM", // "USER", "VENDOR", "ADMIN", "SYSTEM"`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/OrderTimeline.kt` (15 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** OrderTimeline [class, L7]
- **Inputs, outputs, and state:** Properties: orderId: String, [L8], history: List<OrderStatusHistory> [L9], currentStatus: OrderStatus [L10], estimatedDeliveryTime: Long? [L11], orderType: OrderType [L12], pickupQRCode: String [L13], pickupToken: String [L14]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L9: `val history: List<OrderStatusHistory> = emptyList(),`; L11: `val estimatedDeliveryTime: Long? = null,`; L14: `val pickupToken: String = ""`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/Payment.kt` (32 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** PaymentStatus [class, L5]; PaymentMethod [class, L13]; Payment [class, L19]
- **Inputs, outputs, and state:** Properties: paymentId: String [L20], orderId: String [L21], userId: String [L22], amount: Long [L23], currency: String [L24], method: PaymentMethod [L25], status: PaymentStatus [L26], transactionRef: String? [L27], chapaRef: String? [L28], checkoutUrl: String? [L29], createdAt: Long [L30], updatedAt: Long [L31]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L20: `val paymentId: String = UUID.randomUUID().toString(),`; L23: `val amount: Long = 0, // In smallest currency unit (santim for ETB)`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L9: `FAILED,`; L20: `val paymentId: String = UUID.randomUUID().toString(),`; L27: `val transactionRef: String? = null,`; L28: `val chapaRef: String? = null, // Chapa's internal reference ID`; L29: `val checkoutUrl: String? = null, // Chapa hosted checkout page URL`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/RewardModels.kt` (42 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** MPCode [class, L5]; MPCodeUsage [class, L14]; Reward [class, L21]; RewardTransactionType [class, L27]; RewardSource [class, L31]; RewardTransaction [class, L35]
- **Inputs, outputs, and state:** Properties: code: String [L6], mealPlanId: String [L7], ownerId: String [L8], usageCount: Int [L9], isActive: Boolean [L10], createdAt: Long [L11], id: String [L15], code: String [L16], usedByUserId: String [L17], timestamp: Long [L18], userId: String [L22], pointsBalance: Int [L23]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L15: `val id: String = UUID.randomUUID().toString(),`; L36: `val id: String = UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L8: `val ownerId: String = "",`; L15: `val id: String = UUID.randomUUID().toString(),`; L36: `val id: String = UUID.randomUUID().toString(),`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/SmartTableSession.kt` (23 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** SmartTableSession [class, L13]
- **Inputs, outputs, and state:** Properties: sessionId: String [L14], userId: String [L15], vendorId: String [L16], tableId: String [L17], tableNumber: String [L18], branchId: String [L19], startTime: Long [L20], isActive: Boolean [L21], orders: List<String> [L22]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L14: `val sessionId: String = UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L14: `val sessionId: String = UUID.randomUUID().toString(),`; L22: `val orders: List<String> = emptyList() // List of Order IDs in this session`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/SupportModels.kt` (44 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** TicketCategory [class, L5]; TicketStatus [class, L9]; SupportTicket [class, L13]; TicketResponse [class, L25]; Feedback [class, L34]
- **Inputs, outputs, and state:** Properties: ticketId: String [L14], userId: String [L15], userName: String [L16], relatedOrderId: String? [L17], category: TicketCategory [L18], message: String [L19], status: TicketStatus [L20], createdAt: Long [L21], updatedAt: Long [L22], responseId: String [L26], ticketId: String [L27], senderId: String [L28]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L14: `val ticketId: String = UUID.randomUUID().toString(),`; L26: `val responseId: String = UUID.randomUUID().toString(),`; L35: `val feedbackId: String = UUID.randomUUID().toString(),`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L14: `val ticketId: String = UUID.randomUUID().toString(),`; L17: `val relatedOrderId: String? = null,`; L26: `val responseId: String = UUID.randomUUID().toString(),`; L35: `val feedbackId: String = UUID.randomUUID().toString(),`; L38: `val orderId: String? = null,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/User.kt` (31 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** UserRole [class, L5]; User [class, L9]
- **Inputs, outputs, and state:** Properties: id: String [L10], userId: String [L11], displayName: String? [L12], email: String [L13], phoneNumber: String [L14], photoUrl: String? [L15], role: UserRole [L16], rewardPoints: Int [L17], createdAt: Long [L18], lastLogin: Long [L19], passwordHash: String [L20], activeSessionIds: List<String> [L21]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L10: `@get:Exclude val id: String = java.util.UUID.randomUUID().toString(), // Local-only, excluded from Firestore`; L11: `val userId: String = "", // Firebase UID — used for all Firestore identity`; L14: `val phoneNumber: String = "", // Required for Chapa payments (format: 09xxxxxxxx)`; L29: `val preferences: List<String> = emptyList(), // For Customer`; L30: `val dietaryNeeds: List<String> = emptyList() // For Customer`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import com.google.firebase.firestore.Exclude.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L5: `enum class UserRole {`; L10: `@get:Exclude val id: String = java.util.UUID.randomUUID().toString(), // Local-only, excluded from Firestore`; L16: `val role: UserRole = UserRole.CUSTOMER,`; L20: `val passwordHash: String = "",`; L23: `val fcmToken: String? = null,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/UserFoodPreference.kt` (14 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** UserFoodPreference [class, L3]
- **Inputs, outputs, and state:** Properties: userId: String [L4], fastingMode: Boolean [L5], spicePreference: SpiceLevel [L6], dietaryType: String [L7], budgetPreference: String [L8], favoriteFoods: List<String> [L9], preferredMealTime: String [L10], favoriteVendors: List<String> [L11], favoriteCategories: List<String> [L12], lastUpdated: Long [L13]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L9: `val favoriteFoods: List<String> = emptyList(),`; L11: `val favoriteVendors: List<String> = emptyList(),`; L12: `val favoriteCategories: List<String> = emptyList(),`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/Vendor.kt` (79 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** VendorType [class, L5]; ServiceTag [class, L16]; VerificationStatus [class, L23]; OperatingHours [class, L35]; Vendor [class, L41]; VendorVerificationInfo [class, L71]
- **Inputs, outputs, and state:** Properties: displayName: String) [L5], displayName: String, val icon: String) [L16], open: String [L36], close: String [L37], isClosed: Boolean [L38], id: String [L42], userId: String [L43], businessName: String [L44], businessTypes: List<VendorType> [L45], description: String [L46], cuisineTypes: List<String> [L47], operatingHours: Map<String, OperatingHours> [L48]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L42: `val id: String = UUID.randomUUID().toString(),`; L53: `val coverImageUrl: String? = null, // Header image for discovery`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L25: `VERIFYING,`; L42: `val id: String = UUID.randomUUID().toString(),`; L47: `val cuisineTypes: List<String> = emptyList(),`; L66: `val verificationInfo: VendorVerificationInfo? = null,`; L74: `val sanitationCertificateUrl: String? = null,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/model/VendorApplication.kt` (6 lines)

- **Purpose:** Domain/data model declarations; no server validation implied.
- **Key declarations:** VendorApplication [class, L3]
- **Inputs, outputs, and state:** Properties: user: User, [L4], vendor: Vendor? [L5]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L5: `val vendor: Vendor? = null`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `data/remote/`

##### `app/src/main/java/com/example/food/data/remote/AppFirebaseMessagingService.kt` (47 lines)

- **Purpose:** Firebase Messaging integration.
- **Key declarations:** AppFirebaseMessagingService [class, L11]; onNewToken() [L13]; onMessageReceived() [L19]
- **Inputs, outputs, and state:** Properties: title [L38], body [L39], type [L40]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L11: `class AppFirebaseMessagingService : FirebaseMessagingService() {`; L32: `return // Skip data payload if notification was handled`; L36: `if (remoteMessage.data.isNotEmpty()) {`; L42: `if (body.isNotEmpty()) {`
- **Dependencies:** Project imports: 4:import com.example.food.core.util.NotificationRenderer. Platform imports: 5:import com.google.firebase.messaging.FirebaseMessagingService; 6:import com.google.firebase.messaging.RemoteMessage.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L13: `override fun onNewToken(token: String) {`; L14: `super.onNewToken(token)`; L15: `Log.d("FCMService", "New token generated: $token")`; L16: `FCMTokenManager().updateToken(token)`; L32: `return // Skip data payload if notification was handled`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/remote/FCMTokenManager.kt` (70 lines)

- **Purpose:** Firebase Messaging integration.
- **Key declarations:** FCMTokenManager [class, L15]; syncToken() [L24]; updateToken() [L50]; clearToken() [L62]
- **Inputs, outputs, and state:** Properties: userRepository: UserRepository [L16], auth: FirebaseAuth [L17], scope [L19], token [L31], userId [L32], success [L36], userId [L51], userId [L63]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L17: `private val auth: FirebaseAuth = FirebaseAuth.getInstance()`; L25: `FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->`; L26: `if (!task.isSuccessful) {`; L28: `return@addOnCompleteListener`; L34: `if (userId != null && token != null) {`; L35: `scope.launch {`; L37: `if (success) {`; L39: `} else {`; L52: `if (userId != null) {`; L53: `scope.launch {`; L64: `if (userId != null) {`; L65: `scope.launch {`
- **Dependencies:** Project imports: 4:import com.example.food.data.repository.UserRepository. Platform imports: 5:import com.google.firebase.auth.FirebaseAuth; 6:import com.google.firebase.messaging.FirebaseMessaging; 7:import kotlinx.coroutines.CoroutineScope; 8:import kotlinx.coroutines.Dispatchers; 9:import kotlinx.coroutines.launch; 10:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `class FCMTokenManager(`; L24: `fun syncToken() {`; L25: `FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->`; L27: `Log.w("FCMTokenManager", "Fetching FCM registration token failed", task.exception)`; L31: `val token = task.result`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/remote/NotificationService.kt` (146 lines)

- **Purpose:** Firebase Messaging integration.
- **Key declarations:** NotificationService [class, L25]; notify() [L33]; notifyOrderUpdate() [L69]; notifyAnnouncement() [L87]; notifySupportUpdate() [L103]; buildOrderContent() [L119]
- **Inputs, outputs, and state:** Properties: notificationRepository: INotificationRepository [L26], pushManager: PushManager? [L27], notification [L40], saveResult [L49], shortId [L123]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L27: `private val pushManager: PushManager? = null  // Will be injected when FCM is set up`; L50: `if (saveResult is Resource.Error) return saveResult`; L54: `try {`; L56: `} catch (e: Exception) {`; L63: `return Resource.Success(Unit)`; L75: `return notify(`; L92: `return notify(`; L108: `return notify(`; L113: `relatedOrderId = ticketId  // Reuse field for ticket reference`; L124: `return when (type) {`; L138: `"Order Ready! 🍽️" to "Your order #$shortId is ready for pickup/delivery."`; L143: `else -> "Order Update" to "Update for order #$shortId."`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Notification; 5:import com.example.food.data.model.NotificationType; 6:import com.example.food.data.repository.NotificationRepository; 7:import com.example.food.domain.gateway.PushManager; 8:import com.example.food.domain.repository.INotificationRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L27: `private val pushManager: PushManager? = null  // Will be injected when FCM is set up`; L50: `if (saveResult is Resource.Error) return saveResult`; L56: `} catch (e: Exception) {`; L96: `type = NotificationType.ADMIN_ANNOUNCEMENT`; L140: `NotificationType.ORDER_CANCELLED ->`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `data/repository/`

##### `app/src/main/java/com/example/food/data/repository/AddressRepository.kt` (46 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** AddressRepository [class, L7]; getAddressesCollection() [L10]; getAddresses() [L13]; addAddress() [L17]; deleteAddress() [L30]; setDefaultAddress() [L34]; clearDefaultAddress() [L39]
- **Inputs, outputs, and state:** Properties: firestore [L8], collection [L18], docRef [L19], finalAddress [L21], collection [L40], defaultAddresses [L41]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L8: `private val firestore = FirebaseFirestore.getInstance()`; L11: `firestore.collection("users").document(userId).collection("addresses")`; L14: `return getAddressesCollection(userId).get().await().toObjects(Address::class.java)`; L19: `val docRef = if (address.addressId.isEmpty()) collection.document() else collection.document(address.addressId)`; L23: `if (finalAddress.isDefault) {`; L27: `docRef.set(finalAddress).await()`; L31: `getAddressesCollection(userId).document(addressId).delete().await()`; L36: `getAddressesCollection(userId).document(addressId).update("isDefault", true).await()`; L41: `val defaultAddresses = collection.whereEqualTo("isDefault", true).get().await()`; L42: `for (doc in defaultAddresses.documents) {`; L43: `doc.reference.update("isDefault", false).await()`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Address. Platform imports: 4:import com.google.firebase.firestore.FirebaseFirestore; 5:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L19: `val docRef = if (address.addressId.isEmpty()) collection.document() else collection.document(address.addressId)`; L23: `if (finalAddress.isDefault) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/AdminRepository.kt` (445 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** AdminRepository [class, L14]; getAllUsers() [L20]; getAllVendorProfiles() [L30]; updateUserStatus() [L40]; updateVendorStatus() [L49]; observeAnalytics() [L96]; emitDashboardData() [L104]; getAnalytics() [L238]; getOrdersByFilters() [L307]; sendBroadcast() [L321]; observeSystemConfig() [L331]; updateSystemConfig() [L345]; logAdminActivity() [L354]; observeAdminLogs() [L368]; observeAbuseReportsCount() [L379]; triggerBackup() [L388]; observeLastBackupTime() [L402]; getAllDrivers() [L411]; updateDriverStatus() [L421]
- **Inputs, outputs, and state:** Properties: firestore [L15], usersCollection [L16], ordersCollection [L17], paymentsCollection [L18], snapshot [L22], users [L23], snapshot [L32], vendors [L33], updateMap [L51], userIsActive [L87], latestOrders: List<Order>? [L99], latestUsers: List<User>? [L100]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L16: `private val usersCollection = firestore.collection("users")`; L17: `private val ordersCollection = firestore.collection("orders")`; L18: `private val paymentsCollection = firestore.collection("payments")`; L22: `val snapshot = usersCollection.get().await()`; L32: `val snapshot = firestore.collection("vendors").get().await()`; L42: `usersCollection.document(userId).update("isActive", isActive).await()`; L83: `firestore.collection("vendors").document(userId)`; L84: `.update(updateMap).await()`; L200: `return@addSnapshotListener`; L209: `return@addSnapshotListener`; L218: `return@addSnapshotListener`; L336: `return@addSnapshotListener`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.domain.usecase.VendorAction. Platform imports: 6:import com.google.firebase.firestore.FirebaseFirestore; 7:import com.google.firebase.firestore.Query; 8:import kotlinx.coroutines.channels.awaitClose; 9:import kotlinx.coroutines.flow.Flow; 10:import kotlinx.coroutines.flow.callbackFlow; 11:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L77: `"verificationStatus" to "VERIFYING",`; L144: `val fastingRatio = if (allItems.isNotEmpty()) (fastingCount.toDouble() / allItems.size) * 100.0 else 0.0`; L258: `val fastingRatio = if (allItems.isNotEmpty()) (fastingCount.toDouble() / allItems.size) * 100.0 else 0.0`; L435: `"role",`; L436: `UserRole.DRIVER.name`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/AuthRepository.kt` (143 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** AuthRepository [class, L11]; registerUser() [L15]; saveSession() [L34]; removeSession() [L43]; removeAllUserSessions() [L52]; saveResetToken() [L70]; getResetToken() [L79]; updateUserPassword() [L88]; findUserByEmail() [L97]; findUserByPhone() [L111]; loginWithPhone() [L125]; createUserProfile() [L135]
- **Inputs, outputs, and state:** Properties: firestore [L12], auth [L13], authResult [L18], firebaseUid [L19], userToSave [L23], sessions [L54], batch [L59], doc [L81], snapshot [L99], snapshot [L113], authResult [L127], user [L128]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L18: `val authResult = auth.createUserWithEmailAndPassword(user.email, password).await()`; L27: `firestore.collection("users").document(firebaseUid).set(userToSave).await()`; L36: `firestore.collection("sessions").document(session.sessionId).set(session).await()`; L45: `firestore.collection("sessions").document(sessionId).delete().await()`; L54: `val sessions = firestore.collection("sessions")`; L56: `.get()`; L57: `.await()`; L61: `batch.delete(doc.reference)`; L63: `batch.commit().await()`; L72: `firestore.collection("reset_tokens").document(resetToken.token).set(resetToken).await()`; L81: `val doc = firestore.collection("reset_tokens").document(token).get().await()`; L90: `firestore.collection("users").document(userId).update("passwordHash", passwordHash).await()`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.core.error.ErrorHandler; 5:import com.example.food.data.model.*. Platform imports: 6:import com.google.firebase.auth.FirebaseAuth; 7:import com.google.firebase.auth.PhoneAuthCredential; 8:import com.google.firebase.firestore.FirebaseFirestore; 9:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `open suspend fun registerUser(user: User, password: String): Resource<User> {`; L18: `val authResult = auth.createUserWithEmailAndPassword(user.email, password).await()`; L88: `open suspend fun updateUserPassword(userId: String, passwordHash: String): Resource<Unit> {`; L90: `firestore.collection("users").document(userId).update("passwordHash", passwordHash).await()`; L125: `open suspend fun loginWithPhone(credential: PhoneAuthCredential): Resource<com.google.firebase.auth.FirebaseUser> {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/DeliveryRepoInterface.kt` (20 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** DeliveryRepository [interface, L10]; createRequest() [L11]; cancelRequest() [L12]; offerToDriver() [L13]; observeOpenRequests() [L14]; observeRequest() [L15]; acceptRequest() [L16]; declineRequest() [L17]; markPickedUp() [L18]; markDelivered() [L19]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.DeliveryRequest; 5:import com.example.food.data.model.Driver; 6:import com.example.food.data.model.Order. Platform imports: 7:import com.google.firebase.Timestamp; 8:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L12: `suspend fun cancelRequest(orderId: String): Resource<Unit>`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/DriverRepoInterface.kt` (16 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** DriverRepository [interface, L9]; createDriver() [L10]; observeDriver() [L11]; setOnline() [L12]; updateLocation() [L13]; observePresence() [L14]; observeOnlineDrivers() [L15]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Driver; 5:import com.example.food.data.model.DriverPresence. Platform imports: 6:import com.google.firebase.firestore.GeoPoint; 7:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L11: `fun observeDriver(uid: String): Flow<Resource<Driver?>>`; L12: `suspend fun setOnline(uid: String, isOnline: Boolean): Resource<Unit>`; L13: `suspend fun updateLocation(uid: String, orderId: String?, location: GeoPoint?): Resource<Unit>`; L14: `fun observePresence(uid: String): Flow<Resource<DriverPresence?>>`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/FirebaseDeliveryRepository.kt` (382 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** DeliveryException [class, L16]; RequestNotFound [object, L17]; AlreadyTaken [object, L18]; DriverBusy [object, L19]; DriverNotReady [object, L20]; Expired [object, L21]; FirebaseDeliveryRepository [class, L24]; createRequest() [L30]; cancelRequest() [L54]; offerToDriver() [L66]; observeOpenRequests() [L84]; observeRequest() [L115]; acceptRequest() [L130]; declineRequest() [L200]; markPickedUp() [L222]; markDelivered() [L273]; getCustomerContact() [L346]; observeDriverHistory() [L361]
- **Inputs, outputs, and state:** Properties: deliveryNotificationService: DeliveryNotificationService [L25], db [L27], orderRepository [L28], req [L32], listener [L86], now [L92], list [L93], listener [L117], req [L124], reqRef [L132], presRef [L133], orderRef [L134]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L44: `db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)`; L45: `.document(order.orderId)`; L46: `.set(req)`; L47: `.await()`; L56: `db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)`; L57: `.document(orderId)`; L58: `.update("status", "CANCELLED")`; L59: `.await()`; L68: `db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)`; L90: `return@addSnapshotListener`; L122: `return@addSnapshotListener`; L369: `return@addSnapshotListener`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.domain.delivery.DeliveryEventType; 6:import com.example.food.domain.delivery.DeliveryNotificationService; 7:import com.example.food.domain.delivery.DeliveryTargetRole. Platform imports: 8:import com.google.firebase.Timestamp; 9:import com.google.firebase.firestore.FieldValue; 10:import com.google.firebase.firestore.FirebaseFirestore; 11:import kotlinx.coroutines.channels.awaitClose; 12:import kotlinx.coroutines.flow.Flow; 13:import kotlinx.coroutines.flow.callbackFlow; 14:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L184: `targetRole = DeliveryTargetRole.VENDOR`; L191: `targetRole = DeliveryTargetRole.CUSTOMER`; L264: `targetRole = DeliveryTargetRole.CUSTOMER`; L330: `targetRole = DeliveryTargetRole.CUSTOMER`; L337: `targetRole = DeliveryTargetRole.VENDOR`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/FirebaseDriverRepository.kt` (119 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** FirebaseDriverRepository [class, L13]; createDriver() [L16]; observeDriver() [L28]; setOnline() [L43]; updateLocation() [L73]; observePresence() [L89]; observeOnlineDrivers() [L104]
- **Inputs, outputs, and state:** Properties: db [L14], listener [L30], driver [L37], presenceRef [L45], driverRef [L46], presenceSnapshot [L48], driverSnapshot [L49], currentOrderId [L50], driver [L51], existingPresence [L52], data [L53], docRef [L75]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L18: `db.collection(DeliveryConstants.COLLECTION_DRIVERS)`; L19: `.document(driver.uid)`; L20: `.set(driver)`; L21: `.await()`; L30: `val listener = db.collection(DeliveryConstants.COLLECTION_DRIVERS)`; L31: `.document(uid)`; L32: `.addSnapshotListener { snapshot, error ->`; L35: `return@addSnapshotListener`; L45: `val presenceRef = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE).document(uid)`; L46: `val driverRef = db.collection(DeliveryConstants.COLLECTION_DRIVERS).document(uid)`; L96: `return@addSnapshotListener`; L112: `return@addSnapshotListener`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*. Platform imports: 5:import com.google.firebase.Timestamp; 6:import com.google.firebase.firestore.FirebaseFirestore; 7:import com.google.firebase.firestore.GeoPoint; 8:import kotlinx.coroutines.channels.awaitClose; 9:import kotlinx.coroutines.flow.Flow; 10:import kotlinx.coroutines.flow.callbackFlow; 11:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L19: `.document(driver.uid)`; L28: `override fun observeDriver(uid: String): Flow<Resource<Driver?>> = callbackFlow {`; L31: `.document(uid)`; L43: `override suspend fun setOnline(uid: String, isOnline: Boolean): Resource<Unit> {`; L45: `val presenceRef = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE).document(uid)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/InteractionRepository.kt` (69 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** InteractionRepository [class, L6]; trackMealClick() [L9]; trackFavorite() [L23]; trackPurchase() [L35]; trackRating() [L49]; trackBehaviorEvent() [L62]
- **Inputs, outputs, and state:** Properties: firestore: FirebaseFirestore [L7], event [L10], event [L24], event [L36], event [L50]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L16: `try {`; L17: `firestore.collection("interactions").add(event).await()`; L18: `} catch (e: Exception) {`; L27: `"type" to if (isFavorite) "FAVORITE_ADD" else "FAVORITE_REMOVE",`; L30: `try {`; L31: `firestore.collection("interactions").add(event).await()`; L32: `} catch (e: Exception) {}`; L44: `try {`; L45: `firestore.collection("interactions").add(event).await()`; L46: `} catch (e: Exception) {}`; L58: `firestore.collection("interactions").add(event).await()`; L64: `firestore.collection("user_behavior").document(event.id).set(event).await()`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import com.google.firebase.firestore.FirebaseFirestore; 4:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `} catch (e: Exception) {`; L27: `"type" to if (isFavorite) "FAVORITE_ADD" else "FAVORITE_REMOVE",`; L32: `} catch (e: Exception) {}`; L46: `} catch (e: Exception) {}`; L59: `} catch (e: Exception) {}`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/MealMetadataRepository.kt` (37 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** MealMetadataRepository [class, L7]; incrementPopularity() [L13]; normalizeTags() [L29]
- **Inputs, outputs, and state:** Properties: firestore: FirebaseFirestore [L8], docRef [L15], snapshot [L17], currentScore [L18], docRef [L31]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L8: `private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()`; L14: `try {`; L15: `val docRef = firestore.collection("meals").document(mealId)`; L17: `val snapshot = transaction.get(docRef)`; L19: `transaction.update(docRef, "popularityScore", currentScore + incrementValue)`; L20: `}.await()`; L21: `} catch (e: Exception) {`; L30: `try {`; L31: `val docRef = firestore.collection("meals").document(meal.id)`; L32: `docRef.update("tags", tags).await()`; L33: `} catch (e: Exception) {`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Meal. Platform imports: 4:import com.google.firebase.firestore.FirebaseFirestore; 5:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L21: `} catch (e: Exception) {`; L33: `} catch (e: Exception) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/MealPlanRepository.kt` (107 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** MealPlanRepository [class, L13]; saveMealPlan() [L17]; getMealPlanById() [L26]; getMealPlansForUser() [L35]; getVendorPlans() [L53]; deleteMealPlan() [L71]; seedPlans() [L80]
- **Inputs, outputs, and state:** Properties: firestore [L14], plansCollection [L15], doc [L28], listener [L38], plans [L46], listener [L56], plans [L64], plan [L85]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L15: `private val plansCollection = firestore.collection("meal_plans")`; L18: `return try {`; L19: `plansCollection.document(plan.id).set(plan).await()`; L21: `} catch (e: Exception) {`; L27: `return try {`; L28: `val doc = plansCollection.document(id).get().await()`; L40: `.addSnapshotListener { snapshot, error ->`; L43: `return@addSnapshotListener`; L58: `.addSnapshotListener { snapshot, error ->`; L61: `return@addSnapshotListener`; L73: `plansCollection.document(id).delete().await()`; L100: `plansCollection.document(plan.id).set(plan).await()`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Day; 5:import com.example.food.data.model.MealPlan; 6:import com.example.food.data.model.PlanSourceType. Platform imports: 7:import com.google.firebase.firestore.FirebaseFirestore; 8:import kotlinx.coroutines.channels.awaitClose; 9:import kotlinx.coroutines.flow.Flow; 10:import kotlinx.coroutines.flow.callbackFlow; 11:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L21: `} catch (e: Exception) {`; L30: `} catch (e: Exception) {`; L39: `.whereEqualTo("ownerId", userId)`; L86: `id = java.util.UUID.randomUUID().toString(),`; L89: `ownerId = vendorId,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/MealRepository.kt` (184 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** MealRepository [class, L13]; getMeals() [L17]; saveMeal() [L19]; getMealById() [L31]; getFilteredMeals() [L40]; searchMealsByTag() [L94]; getMealsByTags() [L96]; getFastingMeals() [L102]; getBreakfastMeals() [L104]; getHighProteinMeals() [L106]; getMealsByCategory() [L108]; getTraditionalMeals() [L111]; getHealthyMeals() [L113]; getMealsByVendor() [L115]; deleteMeal() [L117]; seedMeals() [L126]; seedMealsForVendor() [L158]
- **Inputs, outputs, and state:** Properties: firestore [L14], mealsCollection [L15], doc [L33], query: Query [L43], listener [L72], meals [L78], seedData [L129], vendorId [L140], meal [L141], seedData [L159], meal [L167]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L15: `private val mealsCollection = firestore.collection("meals")`; L20: `if (!meal.isValid()) {`; L21: `return Resource.Error("Invalid meal data: please check the name, price, vendor, and tags.")`; L23: `return try {`; L24: `mealsCollection.document(meal.id).set(meal).await()`; L26: `} catch (e: Exception) {`; L33: `val doc = mealsCollection.document(id).get().await()`; L72: `val listener = query.addSnapshotListener { snapshot, error ->`; L75: `return@addSnapshotListener`; L119: `mealsCollection.document(id).delete().await()`; L151: `mealsCollection.document(meal.id).set(meal).await()`; L177: `mealsCollection.document(meal.id).set(meal).await()`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Meal; 5:import com.example.food.data.model.MealFilters. Platform imports: 6:import com.google.firebase.firestore.FirebaseFirestore; 7:import com.google.firebase.firestore.Query; 8:import kotlinx.coroutines.channels.awaitClose; 9:import kotlinx.coroutines.flow.Flow; 10:import kotlinx.coroutines.flow.callbackFlow; 11:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `if (!meal.isValid()) {`; L26: `} catch (e: Exception) {`; L35: `} catch (e: Exception) {`; L142: `id = java.util.UUID.randomUUID().toString(),`; L168: `id = java.util.UUID.randomUUID().toString(),`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/NotificationRepository.kt` (210 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** NotificationRepository [class, L22]; getUserNotifications() [L29]; getUnreadNotifications() [L61]; getUnreadCount() [L80]; saveNotification() [L97]; markAsRead() [L106]; markAllAsRead() [L122]; updateStatus() [L148]; deleteNotification() [L167]; clearAllNotifications() [L176]; observeLatestBroadcast() [L194]
- **Inputs, outputs, and state:** Properties: firestore [L24], notificationsCollection [L25], query [L37], listener [L48], notifications [L53], listener [L64], notifications [L72], listener [L82], unreadDocs [L124], batch [L130], updates [L153], allDocs [L178]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L25: `private val notificationsCollection = firestore.collection("notifications")`; L48: `val listener = query.addSnapshotListener { snapshot, error ->`; L51: `return@addSnapshotListener`; L67: `.addSnapshotListener { snapshot, error ->`; L70: `return@addSnapshotListener`; L85: `.addSnapshotListener { snapshot, error ->`; L88: `return@addSnapshotListener`; L99: `notificationsCollection.document(notification.id).set(notification).await()`; L108: `notificationsCollection.document(notificationId)`; L109: `.update(`; L115: `).await()`; L200: `return@addSnapshotListener`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Notification; 5:import com.example.food.data.model.NotificationStatus; 6:import com.example.food.domain.repository.INotificationRepository. Platform imports: 7:import com.google.firebase.firestore.FirebaseFirestore; 8:import com.google.firebase.firestore.Query; 9:import kotlinx.coroutines.channels.awaitClose; 10:import kotlinx.coroutines.flow.Flow; 11:import kotlinx.coroutines.flow.callbackFlow; 12:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L41: `if (lastTimestamp != null) {`; L49: `if (error != null) {`; L50: `trySend(Resource.Error(error.localizedMessage ?: "Failed to fetch notifications"))`; L53: `val notifications = snapshot?.documents?.mapNotNull { doc ->`; L68: `if (error != null) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/OrderRepository.kt` (308 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** OrderRepository [class, L19]; saveOrder() [L23]; getOrderById() [L37]; observeOrderTimeline() [L46]; getOrdersForUser() [L73]; getOrdersForVendor() [L98]; updateOrderStatus() [L127]; updateDeliveryStatus() [L169]; updatePaymentStatus() [L181]; updateQRPickupFields() [L193]; verifyQRPickup() [L214]; checkInToTable() [L238]; closeDineInTable() [L269]; getActiveDineInBooking() [L293]
- **Inputs, outputs, and state:** Properties: firestore [L20], ordersCollection [L21], doc [L39], listener [L48], order [L54], timeline [L57], listener [L75], orders [L82], sortedOrders [L92], query [L102], listener [L104], rawOrders [L109]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L21: `private val ordersCollection = firestore.collection("orders")`; L28: `ordersCollection.document(order.orderId).set(order).await()`; L39: `val doc = ordersCollection.document(orderId).get().await()`; L48: `val listener = ordersCollection.document(orderId)`; L49: `.addSnapshotListener { snapshot, error ->`; L52: `return@addSnapshotListener`; L77: `.addSnapshotListener { snapshot, error ->`; L80: `return@addSnapshotListener`; L104: `val listener = query.addSnapshotListener { snapshot, error ->`; L107: `return@addSnapshotListener`; L135: `val docRef = ordersCollection.document(orderId)`; L138: `val snapshot = transaction.get(docRef)`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Order; 5:import com.example.food.data.model.OrderStatus; 6:import com.example.food.data.model.OrderType; 14:import com.example.food.data.model.DeliveryStatus; 15:import com.example.food.data.model.OrderStatusHistory; 16:import com.example.food.data.model.OrderTimeline. Platform imports: 7:import com.google.firebase.firestore.FirebaseFirestore; 8:import com.google.firebase.firestore.Query; 9:import kotlinx.coroutines.channels.awaitClose; 10:import kotlinx.coroutines.flow.Flow; 11:import kotlinx.coroutines.flow.callbackFlow; 12:import kotlinx.coroutines.tasks.await; 17:import com.google.firebase.firestore.FieldValue.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L63: `pickupToken = order.pickupToken`; L195: `token: String,`; L202: `"pickupToken" to token,`; L214: `suspend fun verifyQRPickup(orderId: String): Resource<Unit> {`; L235: `Resource.Error(e.localizedMessage ?: "Failed to verify QR pickup")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/PaymentRepository.kt` (47 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** PaymentRepository [class, L8]; createPayment() [L12]; updatePaymentStatus() [L21]; getPaymentByOrderId() [L36]
- **Inputs, outputs, and state:** Properties: firestore [L9], paymentsCollection [L10], updates [L23], snapshot [L38]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L9: `private val firestore = FirebaseFirestore.getInstance()`; L10: `private val paymentsCollection = firestore.collection("payments")`; L13: `return try {`; L14: `paymentsCollection.document(payment.paymentId).set(payment).await()`; L16: `} catch (e: Exception) {`; L22: `return try {`; L29: `paymentsCollection.document(paymentId).update(updates).await()`; L31: `} catch (e: Exception) {`; L37: `return try {`; L40: `.get()`; L41: `.await()`; L43: `} catch (e: Exception) {`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Payment; 4:import com.example.food.data.model.PaymentStatus. Platform imports: 5:import com.google.firebase.firestore.FirebaseFirestore; 6:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L16: `} catch (e: Exception) {`; L21: `suspend fun updatePaymentStatus(paymentId: String, status: PaymentStatus, transactionRef: String? = null): Result<Unit> {`; L31: `} catch (e: Exception) {`; L42: `snapshot.documents.firstOrNull()?.toObject(Payment::class.java)`; L43: `} catch (e: Exception) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/RecentSearchRepository.kt` (44 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** RecentSearchRepository [class, L12]; addSearch() [L22]; clearHistory() [L39]
- **Inputs, outputs, and state:** Properties: Context [L10], context: Context) [L12], RECENT_SEARCHES_KEY [L13], recentSearches: Flow<List<String>> [L15], searchesString [L17], currentSearches [L25], updatedList [L34]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L18: `if (searchesString.isEmpty()) emptyList()`; L19: `else searchesString.split(",").filter { it.isNotBlank() }`; L23: `if (query.isBlank()) return`; L31: `currentSearches.add(0, query)`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 4:import androidx.datastore.preferences.core.edit; 5:import androidx.datastore.preferences.core.stringPreferencesKey; 6:import androidx.datastore.preferences.preferencesDataStore; 7:import kotlinx.coroutines.flow.Flow; 8:import kotlinx.coroutines.flow.map.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `if (searchesString.isEmpty()) emptyList()`; L19: `else searchesString.split(",").filter { it.isNotBlank() }`; L23: `if (query.isBlank()) return`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/RecommendationRepository.kt` (93 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** RecommendationRepository [class, L9]; getAIRecommendations() [L19]; getSimilarMeals() [L28]; getCartSuggestions() [L36]; trackAnalyticsEvent() [L48]; saveUserPreferences() [L63]; isCacheValid() [L67]; getDayOfWeek() [L71]; getTimeOfDay() [L84]
- **Inputs, outputs, and state:** Properties: api: AiRecommendationApi [L10], cachedPersonalized: List<ScoredMealResponse>? [L13], cachedTrending: List<ScoredMealResponse>? [L14], cachedFasting: List<ScoredMealResponse>? [L15], cacheTimestamp: Long [L16], CACHE_DURATION_MS [L17], result [L29], targetMealId [L40], result [L41], request [L54], hour [L85]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L20: `if (cachedPersonalized != null && isCacheValid()) {`; L24: `return api.getAIRecommendations(userId)`; L30: `if (result.isSuccess) {`; L31: `return Result.success(result.getOrNull()?.smartPicks ?: emptyList())`; L33: `return Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))`; L38: `if (cartMealIds.isEmpty()) return Result.success(emptyList())`; L42: `if (result.isSuccess) {`; L43: `return Result.success(result.getOrNull()?.smartPicks ?: emptyList())`; L45: `return Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))`; L64: `return api.saveUserPreferences(preferences)`; L72: `return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {`; L85: `val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)`
- **Dependencies:** Project imports: 3:import com.example.food.data.api.AiRecommendationApi; 4:import com.example.food.domain.model.AIAnalyticsEventRequest; 5:import com.example.food.domain.model.ScoredMealResponse; 6:import com.example.food.domain.model.AIRecommendationResponse. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `if (cachedPersonalized != null && isCacheValid()) {`; L30: `if (result.isSuccess) {`; L33: `return Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))`; L38: `if (cartMealIds.isEmpty()) return Result.success(emptyList())`; L42: `if (result.isSuccess) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/RewardRepository.kt` (89 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** MPCodeRepository [class, L8]; saveCode() [L13]; getCode() [L22]; trackUsage() [L31]; RewardRepository [class, L48]; getBalance() [L53]; processTransaction() [L62]
- **Inputs, outputs, and state:** Properties: firestore [L9], codesCollection [L10], usageCollection [L11], doc [L24], codeRef [L34], currentCode [L35], firestore [L49], rewardsCollection [L50], transactionsCollection [L51], doc [L55], rewardRef [L65], currentReward [L66]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L10: `private val codesCollection = firestore.collection("mp_codes")`; L11: `private val usageCollection = firestore.collection("mp_code_usages")`; L15: `codesCollection.document(mpCode.code).set(mpCode).await()`; L24: `val doc = codesCollection.document(code).get().await()`; L34: `val codeRef = codesCollection.document(usage.code)`; L35: `val currentCode = transaction.get(codeRef).toObject(MPCode::class.java)`; L38: `transaction.update(codeRef, "usageCount", currentCode.usageCount + 1)`; L39: `transaction.set(usageCollection.document(usage.id), usage)`; L40: `}.await()`; L50: `private val rewardsCollection = firestore.collection("rewards")`; L51: `private val transactionsCollection = firestore.collection("reward_transactions")`; L55: `val doc = rewardsCollection.document(userId).get().await()`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*. Platform imports: 5:import com.google.firebase.firestore.FirebaseFirestore; 6:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L17: `} catch (e: Exception) {`; L26: `} catch (e: Exception) {`; L36: `?: throw Exception("Code not found")`; L42: `} catch (e: Exception) {`; L57: `} catch (e: Exception) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/SavedRecommendationRepository.kt` (55 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** SavedRecommendationRepository [class, L10]; observeSavedMealIds() [L13]; saveMeal() [L34]; unsaveMeal() [L45]
- **Inputs, outputs, and state:** Properties: firestore: FirebaseFirestore [L11], listener [L15], ids [L24]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L15: `val listener = firestore.collection("users").document(userId)`; L16: `.collection("savedPicks")`; L17: `.addSnapshotListener { snapshot, error ->`; L18: `if (error != null) {`; L19: `trySend(Resource.Error(error.localizedMessage ?: "Failed to listen for saved picks"))`; L20: `return@addSnapshotListener`; L36: `firestore.collection("users").document(userId)`; L37: `.collection("savedPicks").document(mealId)`; L38: `.set(mapOf("savedAt" to System.currentTimeMillis())).await()`; L47: `firestore.collection("users").document(userId)`; L48: `.collection("savedPicks").document(mealId)`; L49: `.delete().await()`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource. Platform imports: 4:import com.google.firebase.firestore.FirebaseFirestore; 5:import kotlinx.coroutines.channels.awaitClose; 6:import kotlinx.coroutines.flow.Flow; 7:import kotlinx.coroutines.flow.callbackFlow; 8:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `if (error != null) {`; L23: `if (snapshot != null) {`; L27: `trySend(Resource.Success(emptyList()))`; L40: `} catch (e: Exception) {`; L51: `} catch (e: Exception) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/SupportRepository.kt` (143 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** SupportRepository [class, L11]; saveTicket() [L18]; getUserTickets() [L27]; getAllTickets() [L43]; updateTicketStatus() [L58]; saveResponse() [L73]; getTicketResponses() [L88]; saveFeedback() [L104]; getAllFeedback() [L113]; getVendorFeedback() [L128]
- **Inputs, outputs, and state:** Properties: firestore [L12], ticketsCollection [L14], responsesCollection [L15], feedbackCollection [L16], listener [L29], tickets [L36], listener [L45], tickets [L51], listener [L90], responses [L97], listener [L115], feedbackList [L121]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L14: `private val ticketsCollection = firestore.collection("support_tickets")`; L15: `private val responsesCollection = firestore.collection("ticket_responses")`; L16: `private val feedbackCollection = firestore.collection("feedback")`; L20: `ticketsCollection.document(ticket.ticketId).set(ticket).await()`; L31: `.addSnapshotListener { snapshot, error ->`; L34: `return@addSnapshotListener`; L46: `.addSnapshotListener { snapshot, error ->`; L49: `return@addSnapshotListener`; L60: `ticketsCollection.document(ticketId)`; L95: `return@addSnapshotListener`; L119: `return@addSnapshotListener`; L135: `return@addSnapshotListener`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.domain.repository.ISupportRepository. Platform imports: 6:import com.google.firebase.firestore.FirebaseFirestore; 7:import kotlinx.coroutines.channels.awaitClose; 8:import kotlinx.coroutines.flow.Flow; 9:import kotlinx.coroutines.flow.callbackFlow; 10:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L22: `} catch (e: Exception) {`; L32: `if (error != null) {`; L47: `if (error != null) {`; L68: `} catch (e: Exception) {`; L83: `} catch (e: Exception) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/UserPreferenceRepository.kt` (80 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** UserPreferenceRepository [class, L11]; observePreferences() [L14]; updatePreferences() [L44]; getPreferences() [L58]
- **Inputs, outputs, and state:** Properties: firestore: FirebaseFirestore [L12], listener [L21], prefs [L29], snapshot [L63], prefs [L67]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L15: `if (userId.isBlank()) {`; L18: `return@callbackFlow`; L21: `val listener = firestore.collection("users").document(userId).collection("preferences").document("profile")`; L22: `.addSnapshotListener { snapshot, error ->`; L23: `if (error != null) {`; L24: `trySend(Resource.Error(error.localizedMessage ?: "Failed to listen for preferences"))`; L25: `return@addSnapshotListener`; L49: `firestore.collection("users").document(preferences.userId)`; L50: `.collection("preferences").document("profile")`; L51: `.set(preferences).await()`; L63: `val snapshot = firestore.collection("users").document(userId)`; L64: `.collection("preferences").document("profile").get().await()`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.UserFoodPreference. Platform imports: 5:import com.google.firebase.firestore.FirebaseFirestore; 6:import kotlinx.coroutines.channels.awaitClose; 7:import kotlinx.coroutines.flow.Flow; 8:import kotlinx.coroutines.flow.callbackFlow; 9:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `if (userId.isBlank()) {`; L23: `if (error != null) {`; L28: `if (snapshot != null && snapshot.exists()) {`; L30: `if (prefs != null) {`; L45: `if (preferences.userId.isBlank()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/UserProfileRepository.kt` (77 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** UserProfileRepository [class, L12]; updateProfile() [L16]; uploadProfilePicture() [L24]; updatePhotoUrl() [L68]; UploadStatus [class, L73]; Progress [class, L74]; Success [class, L75]; Error [class, L76]
- **Inputs, outputs, and state:** Properties: firestore [L13], usersCollection [L14], inputStream [L28], originalBitmap [L29], scaledBitmap [L41], outputStream [L46], byteArray [L48], base64String [L53], percentage: Int) : UploadStatus() [L74], downloadUrl: String) : UploadStatus() [L75], message: String) : UploadStatus() [L76]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L13: `private val firestore = FirebaseFirestore.getInstance()`; L14: `private val usersCollection = firestore.collection("users")`; L17: `usersCollection.document(user.userId).set(user).await()`; L25: `try {`; L32: `if (originalBitmap == null) {`; L35: `return@callbackFlow`; L60: `} catch (e: Exception) {`; L69: `usersCollection.document(userId).update("photoUrl", photoUrl).await()`
- **Dependencies:** Project imports: 4:import com.example.food.data.model.User. Platform imports: 5:import com.google.firebase.firestore.FirebaseFirestore; 7:import kotlinx.coroutines.channels.awaitClose; 8:import kotlinx.coroutines.flow.Flow; 9:import kotlinx.coroutines.flow.callbackFlow; 10:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L32: `if (originalBitmap == null) {`; L60: `} catch (e: Exception) {`; L61: `trySend(UploadStatus.Error("Encoding failed: ${e.localizedMessage}"))`; L65: `awaitClose { /* No task to cancel */ }`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/UserRepository.kt` (91 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** UserRepository [class, L13]; getUserProfile() [L17]; updateFcmToken() [L64]; deleteAccount() [L75]
- **Inputs, outputs, and state:** Properties: firestore [L14], auth [L15], snapshotListener: ListenerRegistration? [L18], authListener [L21], firebaseUser [L22], userId [L23], userDocRef [L30], user [L36], newUser [L40], user [L77], userId [L78]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L28: `if (userId != null) {`; L30: `val userDocRef = firestore.collection("users").document(userId)`; L32: `snapshotListener = userDocRef.addSnapshotListener { snapshot, error ->`; L33: `if (error != null) return@addSnapshotListener`; L35: `if (snapshot != null && snapshot.exists()) {`; L38: `} else {`; L47: `userDocRef.set(newUser)`; L66: `firestore.collection("users").document(userId)`; L67: `.update("fcmToken", token)`; L68: `.await()`; L81: `firestore.collection("users").document(userId).delete().await()`; L84: `user.delete().await()`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.User; 4:import com.example.food.data.model.UserRole. Platform imports: 5:import com.google.firebase.auth.FirebaseAuth; 6:import com.google.firebase.firestore.FirebaseFirestore; 7:import com.google.firebase.firestore.ListenerRegistration; 8:import kotlinx.coroutines.channels.awaitClose; 9:import kotlinx.coroutines.flow.Flow; 10:import kotlinx.coroutines.flow.callbackFlow; 11:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `protected open val auth by lazy { FirebaseAuth.getInstance() }`; L21: `val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->`; L45: `role = UserRole.CUSTOMER // Default role`; L64: `suspend fun updateFcmToken(userId: String, token: String?): Boolean {`; L67: `.update("fcmToken", token)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/VendorRealtimeRepository.kt` (49 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** VendorRealtimeRepository [class, L14]; observeVendorState() [L18]; completeOnboarding() [L36]
- **Inputs, outputs, and state:** Properties: firestore [L15], vendorsCollection [L16], listener [L19], vendor [L26]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L15: `private val firestore = FirebaseFirestore.getInstance()`; L16: `private val vendorsCollection = firestore.collection("vendors")`; L20: `.document(userId)`; L21: `.addSnapshotListener { snapshot, error ->`; L22: `if (error != null) {`; L24: `return@addSnapshotListener`; L26: `val vendor = try {`; L28: `} catch (e: Exception) {`; L37: `return try {`; L38: `vendorsCollection.document(vendorId).update(`; L43: `).await()`; L45: `} catch (e: Exception) {`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Vendor; 4:import com.example.food.data.model.VerificationStatus. Platform imports: 5:import com.google.firebase.firestore.FirebaseFirestore; 6:import kotlinx.coroutines.channels.awaitClose; 7:import kotlinx.coroutines.flow.Flow; 8:import kotlinx.coroutines.flow.callbackFlow; 9:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L22: `if (error != null) {`; L23: `trySend(null)`; L28: `} catch (e: Exception) {`; L29: `null`; L45: `} catch (e: Exception) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/VendorRepository.kt` (134 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** VendorRepository [class, L17]; registerVendor() [L21]; getVendorByUserId() [L32]; listenToVendorByUserId() [L43]; getVendorById() [L62]; getVendors() [L74]; getTopRatedVendors() [L122]; getPopularVendors() [L123]; getNewVendors() [L124]; updateVerificationStatus() [L126]
- **Inputs, outputs, and state:** Properties: firestore [L18], vendorsCollection [L19], query [L34], listener [L44], vendor [L52], query: Query [L83], listener [L99], vendors [L105]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L19: `private val vendorsCollection = firestore.collection("vendors")`; L22: `return try {`; L24: `vendorsCollection.document(vendor.userId).set(vendor).await()`; L26: `} catch (e: Exception) {`; L33: `return try {`; L34: `val query = vendorsCollection.whereEqualTo("userId", userId).get().await()`; L46: `.addSnapshotListener { snapshot, error ->`; L50: `return@addSnapshotListener`; L64: `vendorsCollection.document(vendorId).get().await().toObject(Vendor::class.java)`; L99: `val listener = query.addSnapshotListener { snapshot, error ->`; L102: `return@addSnapshotListener`; L128: `vendorsCollection.document(vendorId).update("verificationStatus", status).await()`
- **Dependencies:** Project imports: 4:import com.example.food.core.util.Resource; 5:import com.example.food.data.model.Vendor; 6:import com.example.food.data.model.VendorType; 7:import com.example.food.data.model.ServiceTag. Platform imports: 8:import com.google.firebase.firestore.FirebaseFirestore; 9:import com.google.firebase.firestore.Query; 10:import kotlinx.coroutines.channels.awaitClose; 11:import kotlinx.coroutines.flow.Flow; 12:import kotlinx.coroutines.flow.callbackFlow; 13:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L26: `} catch (e: Exception) {`; L36: `} catch (e: Exception) {`; L47: `if (error != null) {`; L55: `} catch (e: Exception) { null }`; L65: `} catch (e: Exception) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/data/repository/VendorStatusListener.kt` (12 lines)

- **Purpose:** Data access implementation or repository contract.
- **Key declarations:** VendorStatusListener [class, L6]; listenToStatusChanges() [L9]
- **Inputs, outputs, and state:** Properties: vendorRepository: VendorRepository [L7]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L10: `return vendorRepository.listenToVendorByUserId(userId)`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Vendor. Platform imports: 4:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### Android `domain/delivery/`

##### `app/src/main/java/com/example/food/domain/delivery/DeliveryNotificationBuilder.kt` (204 lines)

- **Purpose:** Delivery notification/ETA behavior.
- **Key declarations:** DeliveryEventType [class, L6]; DeliveryTargetRole [class, L21]; DeliveryNotificationPayload [class, L30]; DeliveryNotificationBuilder [object, L47]; buildDeterministicId() [L59]; canRoleOpenRoute() [L69]; buildPayload() [L87]
- **Inputs, outputs, and state:** Properties: id: String, [L31], targetUserId: String, [L32], title: String, [L33], body: String, [L34], route: String, [L35], relatedOrderId: String, [L36], titleKey: String [L37], bodyKey: String [L38], args: Map<String, String> [L39], ROUTE_DRIVER_REQUESTS [L49], ROUTE_DRIVER_DASHBOARD [L50], ROUTE_VENDOR_ORDERS [L51]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L62: `return "${eventType.name}_${cleanOrderId}_$cleanUserId"`; L70: `if (route.isNullOrBlank() || roleName.isNullOrBlank()) return false`; L71: `return when {`; L79: `else -> true`; L99: `val (titleKey, bodyKey, args) = when (eventType) {`; L142: `val (title, body, route) = when (eventType) {`; L150: `"A delivery request for order #$shortId was offered to you.",`; L155: `"The delivery request for order #$shortId was cancelled.",`; L165: `"Your driver is on the way to the restaurant for order #$shortId",`; L174: `val deliveredRoute = if (targetRole == DeliveryTargetRole.VENDOR) {`; L176: `} else {`; L192: `return DeliveryNotificationPayload(`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L21: `enum class DeliveryTargetRole {`; L69: `fun canRoleOpenRoute(route: String?, roleName: String?): Boolean {`; L70: `if (route.isNullOrBlank() || roleName.isNullOrBlank()) return false`; L73: `roleName == DeliveryTargetRole.DRIVER.name`; L75: `roleName == DeliveryTargetRole.VENDOR.name`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/delivery/DeliveryNotificationService.kt` (66 lines)

- **Purpose:** Delivery notification/ETA behavior.
- **Key declarations:** DeliveryNotificationService [class, L12]; sendEventNotification() [L20]
- **Inputs, outputs, and state:** Properties: notificationRepository: INotificationRepository [L13], payload [L30], notificationType [L39], notification [L47]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L28: `if (targetUserId.isBlank() || orderId.isBlank()) return`; L39: `val notificationType = when (eventType) {`; L44: `else -> NotificationType.ORDER_STATUS_UPDATE`; L60: `try {`; L62: `} catch (_: Exception) {`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Notification; 4:import com.example.food.data.model.NotificationStatus; 5:import com.example.food.data.model.NotificationType; 6:import com.example.food.data.repository.NotificationRepository; 7:import com.example.food.domain.repository.INotificationRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L26: `targetRole: DeliveryTargetRole? = null`; L28: `if (targetUserId.isBlank() || orderId.isBlank()) return`; L36: `targetRole = targetRole`; L39: `val notificationType = when (eventType) {`; L43: `DeliveryEventType.REQUEST_CANCELLED -> NotificationType.ORDER_CANCELLED`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/delivery/EtaCalculator.kt` (206 lines)

- **Purpose:** Delivery notification/ETA behavior.
- **Key declarations:** EtaCalculator [object, L24]; EtaRange [class, L41]; estimateBeforePickup() [L56]; estimateRemaining() [L86]; haversineKm() [L108]; travelMinutes() [L126]; format() [L137]; formatShort() [L144]; toRange() [L153]; computeAndPersistEta() [L165]
- **Inputs, outputs, and state:** Properties: ROAD_FACTOR: Double [L27], AVERAGE_SPEED_KMH: Double [L28], PICKUP_BUFFER_MIN: Int [L29], DEFAULT_PREP_MIN: Int [L30], EARTH_RADIUS_KM: Double [L32], minMinutes: Int, val maxMinutes: Int) [L41], km [L67], travel [L68], prep [L69], total [L70], km [L96], travel [L97]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L30: `const val DEFAULT_PREP_MIN: Int = 15         // used when vendor/meal has no prep time`; L63: `if (pickupLat == null || pickupLon == null ||`; L65: `) return null`; L72: `return toRange(total)`; L92: `if (driverLat == null || driverLon == null ||`; L94: `) return null`; L99: `return toRange(travel)`; L119: `return 2.0 * EARTH_RADIUS_KM * asin(sqrt(a))`; L155: `return EtaRange(minMinutes = rounded, maxMinutes = rounded + 10)`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L57: `prepMin: Int? = null,`; L63: `if (pickupLat == null || pickupLon == null ||`; L64: `dropoffLat == null || dropoffLon == null`; L65: `) return null`; L92: `if (driverLat == null || driverLon == null ||`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `domain/gateway/`

##### `app/src/main/java/com/example/food/domain/gateway/PaymentGateway.kt` (15 lines)

- **Purpose:** Domain-facing external-effect interface.
- **Key declarations:** PaymentGateway [interface, L5]; processPayment() [L6]; verifyPayment() [L7]; refundPayment() [L8]; GatewayResponse [class, L11]; Success [class, L12]; Failure [class, L13]; Processing [object, L14]
- **Inputs, outputs, and state:** Properties: transactionRef: String) : GatewayResponse() [L12], message: String) : GatewayResponse() [L13]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** Project imports: 3:import com.example.food.data.model.PaymentMethod. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L7: `suspend fun verifyPayment(transactionRef: String): GatewayResponse`; L13: `data class Failure(val message: String) : GatewayResponse()`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/gateway/PushManager.kt` (46 lines)

- **Purpose:** Domain-facing external-effect interface.
- **Key declarations:** decouples [interface, L8]; PushManager [interface, L17]; registerDevice() [L23]; unregisterDevice() [L28]; sendPush() [L34]; showLocalNotification() [L40]; isPushEnabled() [L45]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Notification. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### Android `domain/manager/`

##### `app/src/main/java/com/example/food/domain/manager/CartPriceCalculator.kt` (38 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** CartPriceCalculator [class, L6]; calculateCartSummary() [L7]; CartSummary [class, L31]
- **Inputs, outputs, and state:** Properties: itemsMap [L12], subtotal [L13], deliveryFee [L14], packagingFee [L15], discount [L16], tax [L17], total [L18], subtotal: Double, [L32], deliveryFee: Double, [L33], packagingFee: Double, [L34], discount: Double, [L35], tax: Double, [L36]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L20: `return CartSummary(`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Meal; 4:import com.example.food.data.model.OrderType. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/domain/manager/CheckoutPricingManager.kt` (35 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** CheckoutPricingManager [class, L5]; getPricingSummary() [L6]; CheckoutSummary [class, L28]
- **Inputs, outputs, and state:** Properties: deliveryFee [L11], packagingFee [L12], discount [L13], tax [L14], total [L15], subtotal: Double, [L29], deliveryFee: Double, [L30], packagingFee: Double, [L31], discount: Double, [L32], tax: Double, [L33], total: Double [L34]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L17: `return CheckoutSummary(`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.OrderType. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/domain/manager/DeliveryManager.kt` (197 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** DeliveryManager [class, L15]; createRequest() [L28]; offerToDriver() [L91]; openToAll() [L113]; cancelRequest() [L128]; notifyNoDriverAnswered() [L181]; cancelRequestForOrder() [L190]
- **Inputs, outputs, and state:** Properties: deliveryNotificationService: DeliveryNotificationService [L16], db [L18], requestsCollection [L19], vendorsCollection [L20], ordersCollection [L21], presenceCollection [L22], OFFER_TIMEOUT_SECONDS [L25], vendorDoc [L30], lat [L31], lon [L32], vendorAddress [L33], reqRef [L46]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L19: `private val requestsCollection = db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)`; L20: `private val vendorsCollection = db.collection("vendors")`; L21: `private val ordersCollection = db.collection("orders")`; L22: `private val presenceCollection = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)`; L30: `val vendorDoc = vendorsCollection.document(vendorId).get().await()`; L46: `val reqRef = requestsCollection.document(order.orderId)`; L47: `val contactRef = reqRef.collection(DeliveryConstants.SUBCOLLECTION_PRIVATE).document(DeliveryConstants.DOCUMENT_CONTACT)`; L50: `val existingSnap = tx.get(reqRef)`; L80: `tx.set(reqRef, requestData)`; L81: `tx.set(contactRef, contactData)`; L83: `}.await()`; L94: `requestsCollection.document(orderId).update(`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.domain.delivery.DeliveryEventType; 6:import com.example.food.domain.delivery.DeliveryNotificationService; 7:import com.example.food.domain.delivery.DeliveryTargetRole. Platform imports: 8:import com.google.firebase.Timestamp; 9:import com.google.firebase.firestore.FieldValue; 10:import com.google.firebase.firestore.FirebaseFirestore; 11:import com.google.firebase.firestore.GeoPoint; 12:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L25: `const val OFFER_TIMEOUT_SECONDS = 120L`; L53: `if (status != null && status != "CANCELLED" && status != "EXPIRED") {`; L105: `targetRole = DeliveryTargetRole.DRIVER`; L171: `targetRole = DeliveryTargetRole.DRIVER`; L186: `targetRole = DeliveryTargetRole.VENDOR`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/MenuRealtimeUpdater.kt` (48 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** MenuRealtimeUpdater [class, L10]; startTrackingCartAvailability() [L17]; stopTracking() [L44]
- **Inputs, outputs, and state:** Properties: cartViewModel: CartViewModel, [L11], syncEngine: VendorContentSyncEngine [L12], scope [L14], mealObservations [L15], cartMealIds [L19], removedMealIds [L22], meal [L30], job [L32]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L31: `if (meal.id !in mealObservations) {`; L34: `if (updatedMeal == null || !updatedMeal.isAvailable) {`
- **Dependencies:** Project imports: 3:import com.example.food.ui.viewmodel.CartViewModel. Platform imports: 4:import kotlinx.coroutines.CoroutineScope; 5:import kotlinx.coroutines.Dispatchers; 6:import kotlinx.coroutines.Job; 7:import kotlinx.coroutines.flow.launchIn; 8:import kotlinx.coroutines.flow.onEach.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L24: `mealObservations[id]?.cancel()`; L31: `if (meal.id !in mealObservations) {`; L34: `if (updatedMeal == null || !updatedMeal.isAvailable) {`; L45: `mealObservations.values.forEach { it.cancel() }`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/NotificationStateManager.kt` (55 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** NotificationStateManager [class, L10]; updateNotifications() [L19]; markAsReadOptimistic() [L24]; markAllAsReadOptimistic() [L40]
- **Inputs, outputs, and state:** Properties: syncService: NotificationSyncService [L11], _notifications [L13], notifications: StateFlow<List<Notification>> [L14], _unreadCount [L16], unreadCount: StateFlow<Int> [L17]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L20: `_notifications.value = newNotifications`; L21: `_unreadCount.value = newNotifications.count { !it.isRead }`; L27: `if (notification.id == notificationId) {`; L33: `} else notification`; L43: `if (!notification.isRead) {`; L49: `} else notification`; L52: `_unreadCount.value = 0`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Notification; 4:import com.example.food.data.model.NotificationStatus. Platform imports: 5:import kotlinx.coroutines.flow.MutableStateFlow; 6:import kotlinx.coroutines.flow.StateFlow; 7:import kotlinx.coroutines.flow.asStateFlow; 8:import kotlinx.coroutines.flow.update.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L13: `private val _notifications = MutableStateFlow<List<Notification>>(emptyList())`; L27: `if (notification.id == notificationId) {`; L33: `} else notification`; L43: `if (!notification.isRead) {`; L49: `} else notification`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/NotificationSyncService.kt` (32 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** NotificationSyncService [class, L10]; syncReadState() [L15]; syncAllReadStates() [L24]
- **Inputs, outputs, and state:** Properties: repository: NotificationRepository [L11], scope [L13], result [L17], result [L26]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L16: `scope.launch {`; L18: `if (result is Resource.Error) {`; L25: `scope.launch {`; L27: `if (result is Resource.Error) {`
- **Dependencies:** Project imports: 4:import com.example.food.core.util.Resource; 5:import com.example.food.data.repository.NotificationRepository. Platform imports: 6:import kotlinx.coroutines.CoroutineScope; 7:import kotlinx.coroutines.Dispatchers; 8:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `if (result is Resource.Error) {`; L19: `Log.e("NotificationSyncService", "Failed to mark notification as read: ${result.message}")`; L27: `if (result is Resource.Error) {`; L28: `Log.e("NotificationSyncService", "Failed to mark all notifications as read: ${result.message}")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/OrderReleaseManager.kt` (40 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** OrderReleaseManager [class, L11]; releaseOrderToVendor() [L15]
- **Inputs, outputs, and state:** Properties: firestore [L12], notificationRepository [L13], orderRef [L16], orderSnapshot [L21], vendorId [L22], vendorSnapshot [L25], vendorUserId [L26], notification [L28]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L12: `private val firestore = FirebaseFirestore.getInstance()`; L16: `val orderRef = firestore.collection("orders").document(orderId)`; L18: `transaction.update(orderRef, "orderStatus", OrderStatus.SENT_TO_VENDOR.name)`; L19: `}.await()`; L21: `val orderSnapshot = orderRef.get().await()`; L24: `if (vendorId.isNotEmpty()) {`; L25: `val vendorSnapshot = firestore.collection("vendors").document(vendorId).get().await()`; L27: `if (vendorUserId.isNotEmpty()) {`; L31: `message = "You have a new paid order waiting for preparation.",`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Notification; 4:import com.example.food.data.model.NotificationStatus; 5:import com.example.food.data.model.NotificationType; 6:import com.example.food.data.model.OrderStatus; 7:import com.example.food.data.repository.NotificationRepository. Platform imports: 8:import com.google.firebase.firestore.FirebaseFirestore; 9:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L24: `if (vendorId.isNotEmpty()) {`; L27: `if (vendorUserId.isNotEmpty()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/OrderStateSynchronizer.kt` (96 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** OrderStateSynchronizer [class, L19]; onPaymentStatusChanged() [L27]; onOrderStatusChanged() [L72]; isConsistent() [L87]
- **Inputs, outputs, and state:** Properties: orderRepository: OrderRepository [L20], targetStatus [L35]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L32: `return when (newPaymentStatus) {`; L34: `if (currentOrder.orderStatus == OrderStatus.PENDING) {`; L35: `val targetStatus = if (currentOrder.orderType == com.example.food.data.model.OrderType.DINE_IN) {`; L37: `} else {`; L47: `} else {`; L53: `if (currentOrder.orderStatus == OrderStatus.PENDING) {`; L60: `} else {`; L64: `else -> Resource.Success(Unit)`; L76: `return if (newOrderStatus == OrderStatus.CANCELLED) {`; L78: `} else {`; L89: `if ((order.orderStatus == OrderStatus.DELIVERED || order.orderStatus == OrderStatus.COMPLETED) &&`; L90: `order.paymentStatus != PaymentStatus.SUCCESS) return false`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Order; 5:import com.example.food.data.model.OrderStatus; 6:import com.example.food.data.model.PaymentStatus; 7:import com.example.food.data.repository.OrderRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L34: `if (currentOrder.orderStatus == OrderStatus.PENDING) {`; L35: `val targetStatus = if (currentOrder.orderType == com.example.food.data.model.OrderType.DINE_IN) {`; L53: `if (currentOrder.orderStatus == OrderStatus.PENDING) {`; L76: `return if (newOrderStatus == OrderStatus.CANCELLED) {`; L89: `if ((order.orderStatus == OrderStatus.DELIVERED || order.orderStatus == OrderStatus.COMPLETED) &&`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/PaymentVerificationService.kt` (35 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** PaymentVerificationService [class, L8]; verifyAndTransitionOrder() [L11]
- **Inputs, outputs, and state:** Properties: firestore [L9], orderRef [L13], orderSnapshot [L14]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L12: `return try {`; L13: `val orderRef = firestore.collection("orders").document(orderId)`; L14: `val orderSnapshot = orderRef.get().await()`; L15: `if (!orderSnapshot.exists()) {`; L16: `return Resource.Error("Order not found")`; L19: `if (checkPaymentSuccess) {`; L21: `transaction.update(orderRef, "orderStatus", OrderStatus.PAID.name)`; L22: `}.await()`; L25: `} else {`; L27: `transaction.update(orderRef, "orderStatus", OrderStatus.CANCELLED.name)`; L28: `}.await()`; L31: `} catch (e: Exception) {`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.OrderStatus. Platform imports: 5:import com.google.firebase.firestore.FirebaseFirestore; 6:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L11: `suspend fun verifyAndTransitionOrder(orderId: String, checkPaymentSuccess: Boolean): Resource<Unit> {`; L15: `if (!orderSnapshot.exists()) {`; L19: `if (checkPaymentSuccess) {`; L31: `} catch (e: Exception) {`; L32: `Resource.Error(e.localizedMessage ?: "Failed to verify and transition order")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/PricingEngine.kt` (39 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** PricingEngine [object, L5]; calculateSubtotal() [L15]; calculateDeliveryFee() [L19]; calculatePackagingFee() [L23]; calculateDiscount() [L27]; calculateTax() [L31]; calculateTotal() [L35]
- **Inputs, outputs, and state:** Properties: VAT_RATE [L7], BASE_DELIVERY_FEE [L8], BASE_DINE_IN_FEE [L9], BASE_PACKAGING_FEE [L10], POINTS_TO_DISCOUNT_RATIO [L13], calculatedTax [L36]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L16: `return items.sumOf { it.first * it.second }`; L20: `return if (orderType == OrderType.DELIVERY) BASE_DELIVERY_FEE else 0.0`; L24: `return if (orderType == OrderType.TAKEAWAY) BASE_PACKAGING_FEE else 0.0`; L28: `return (pointsToRedeem / 10) * 100.0`; L32: `return subtotal * VAT_RATE`; L37: `return (subtotal + deliveryFee + packagingFee + calculatedTax - discount).coerceAtLeast(0.0)`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.OrderType. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `return if (orderType == OrderType.DELIVERY) BASE_DELIVERY_FEE else 0.0`; L24: `return if (orderType == OrderType.TAKEAWAY) BASE_PACKAGING_FEE else 0.0`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/QRPickupManager.kt` (47 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** QRPickupManager [class, L15]; assignQRToOrder() [L21]
- **Inputs, outputs, and state:** Properties: orderRepository: OrderRepository [L16], token [L31], qrCodePayload [L32], expiresAt [L38]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L22: `if (order.orderType != OrderType.TAKEAWAY) {`; L23: `return Resource.Error("QR codes are only generated for Takeaway orders.")`; L26: `if (order.pickupQRCode.isNotBlank()) {`; L28: `return Resource.Success(Unit)`; L40: `return orderRepository.updateQRPickupFields(`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Order; 5:import com.example.food.data.model.OrderType; 6:import com.example.food.data.repository.OrderRepository; 7:import com.example.food.domain.util.PickupTokenGenerator. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L31: `val token = PickupTokenGenerator.generateToken()`; L32: `val qrCodePayload = PickupTokenGenerator.generateQRPayload(`; L36: `token = token`; L38: `val expiresAt = PickupTokenGenerator.calculateExpiration()`; L42: `token = token,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/QRVerificationService.kt` (46 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** QRVerificationService [class, L13]; verifyToken() [L20]
- **Inputs, outputs, and state:** Properties: orderRepository: OrderRepository [L14], isMatch [L37]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L21: `if (order.orderType != OrderType.TAKEAWAY) {`; L22: `return Resource.Error("Only takeaway orders require QR verification.")`; L24: `if (order.pickupVerified) {`; L25: `return Resource.Error("This order has already been verified and picked up.")`; L28: `if (order.paymentStatus != com.example.food.data.model.PaymentStatus.SUCCESS && order.paymentMethod != com.example.food.data.model.PaymentMethod.CASH) {`; L29: `return Resource.Error("Caution: Payment not yet confirmed by Chapa.")`; L32: `if (System.currentTimeMillis() > order.qrExpiresAt) {`; L33: `return Resource.Error("This pickup QR code has expired.")`; L40: `if (!isMatch) {`; L41: `return Resource.Error("Invalid token or QR code.")`; L44: `return orderRepository.verifyQRPickup(order.orderId)`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Order; 5:import com.example.food.data.model.OrderType; 6:import com.example.food.data.repository.OrderRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `suspend fun verifyToken(order: Order, inputToken: String): Resource<Unit> {`; L37: `val isMatch = inputToken.equals(order.pickupToken, ignoreCase = true) ||`; L38: `inputToken == order.pickupQRCode`; L41: `return Resource.Error("Invalid token or QR code.")`; L44: `return orderRepository.verifyQRPickup(order.orderId)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/RecommendationCacheManager.kt` (30 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** RecommendationCacheManager [class, L8]; cacheMeals() [L12]; getCachedMeals() [L17]; clearCache() [L27]
- **Inputs, outputs, and state:** Properties: sharedPreferences [L9], gson [L10], json [L13], json [L18], type [L20]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L18: `val json = sharedPreferences.getString(key, null) ?: return null`; L19: `return try {`; L22: `} catch (e: Exception) {`
- **Dependencies:** Project imports: 4:import com.example.food.data.model.Meal. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `val json = sharedPreferences.getString(key, null) ?: return null`; L20: `val type = object : TypeToken<List<Meal>>() {}.type`; L22: `} catch (e: Exception) {`; L23: `null`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/TableSessionManager.kt` (69 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** TableSessionManager [class, L13]; startSession() [L39]; endSession() [L63]
- **Inputs, outputs, and state:** Properties: orderRepository: OrderRepository [L15], dataStore [L17], scope [L18], _activeSession [L19], activeSession: StateFlow<SmartTableSession?> [L20], session [L40]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L24: `scope.launch {`; L25: `dataStore.getSession().collect { persistent ->`; L26: `if (persistent != null) {`; L27: `_activeSession.value = SmartTableSession(`; L47: `_activeSession.value = session`; L50: `scope.launch {`; L64: `_activeSession.value = null`; L65: `scope.launch {`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.SmartTableSession; 5:import com.example.food.data.repository.OrderRepository. Platform imports: 6:import kotlinx.coroutines.*; 7:import kotlinx.coroutines.flow.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L19: `private val _activeSession = MutableStateFlow<SmartTableSession?>(null)`; L26: `if (persistent != null) {`; L64: `_activeSession.value = null`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/UnifiedOrderManager.kt` (153 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** UnifiedOrderManager [class, L27]; placeOrder() [L40]; transitionOrderStatus() [L66]; syncPaymentStatus() [L91]; notifyCustomer() [L126]; getOrder() [L143]; isOrderConsistent() [L149]
- **Inputs, outputs, and state:** Properties: orderRepository: OrderRepository, [L28], synchronizer: OrderStateSynchronizer [L29], qrPickupManager [L31], notificationService [L32], validation [L42], result [L53], updateResult [L74], paymentResult [L96], order [L100], syncResult [L104], order [L150]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L43: `if (validation is OrderTypeResolver.ValidationResult.Invalid) {`; L44: `return Resource.Error(validation.reason)`; L48: `if (order.items.isEmpty()) {`; L49: `return Resource.Error("Order must contain at least one item.")`; L53: `return when (val result = orderRepository.saveOrder(order)) {`; L81: `if (updateResult is Resource.Error) return updateResult`; L84: `return synchronizer.onOrderStatusChanged(orderId, newStatus)`; L97: `if (paymentResult is Resource.Error) return paymentResult`; L101: `?: return Resource.Error("Order not found: $orderId")`; L107: `if (newPaymentStatus == PaymentStatus.SUCCESS) {`; L108: `when (order.orderType) {`; L119: `else -> {}`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Order; 5:import com.example.food.data.model.OrderStatus; 6:import com.example.food.data.model.OrderType; 7:import com.example.food.data.model.PaymentStatus; 8:import com.example.food.data.repository.OrderRepository; 9:import com.example.food.domain.util.OrderTypeResolver; 10:import com.example.food.data.remote.NotificationService; 11:import com.example.food.data.model.NotificationType. Platform imports: 12:import kotlinx.coroutines.GlobalScope; 13:import kotlinx.coroutines.launch; 14:import kotlinx.coroutines.Dispatchers.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L43: `if (validation is OrderTypeResolver.ValidationResult.Invalid) {`; L48: `if (order.items.isEmpty()) {`; L81: `if (updateResult is Resource.Error) return updateResult`; L97: `if (paymentResult is Resource.Error) return paymentResult`; L107: `if (newPaymentStatus == PaymentStatus.SUCCESS) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/UnreadNotificationCounter.kt` (21 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** UnreadNotificationCounter [class, L8]; countUnread() [L9]; observeUnreadCount() [L13]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L10: `return notifications.count { !it.isRead }`; L14: `return stream.map { resource ->`; L15: `when (resource) {`; L17: `else -> 0`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Notification. Platform imports: 5:import kotlinx.coroutines.flow.Flow; 6:import kotlinx.coroutines.flow.map.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `when (resource) {`; L16: `is Resource.Success -> countUnread(resource.data ?: emptyList())`; L17: `else -> 0`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/VendorContentSyncEngine.kt` (40 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** VendorContentSyncEngine [class, L10]; observeVendorStatus() [L13]; observeMealAvailability() [L27]
- **Inputs, outputs, and state:** Properties: firestore [L11], listener [L14], vendor [L21], listener [L28], meal [L35]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L11: `private val firestore = FirebaseFirestore.getInstance()`; L14: `val listener = firestore.collection("vendors")`; L15: `.document(vendorId)`; L16: `.addSnapshotListener { snapshot, error ->`; L17: `if (error != null) {`; L19: `return@addSnapshotListener`; L28: `val listener = firestore.collection("meals")`; L29: `.document(mealId)`; L30: `.addSnapshotListener { snapshot, error ->`; L31: `if (error != null) {`; L33: `return@addSnapshotListener`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Meal; 4:import com.example.food.data.model.Vendor. Platform imports: 5:import com.google.firebase.firestore.FirebaseFirestore; 6:import kotlinx.coroutines.channels.awaitClose; 7:import kotlinx.coroutines.flow.Flow; 8:import kotlinx.coroutines.flow.callbackFlow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L17: `if (error != null) {`; L31: `if (error != null) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/VendorMenuObserver.kt` (53 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** VendorMenuObserver [class, L10]; startObservingVendors() [L17]; stopObserving() [L49]
- **Inputs, outputs, and state:** Properties: cartViewModel: CartViewModel, [L11], syncEngine: VendorContentSyncEngine [L12], scope [L14], vendorObservations [L15], vendorIds [L19], removedVendorIds [L22], job [L31], mealsToRemove [L34]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L30: `if (vendorId !in vendorObservations) {`; L33: `if (vendor != null && !vendor.isActive) {`
- **Dependencies:** Project imports: 3:import com.example.food.ui.viewmodel.CartViewModel. Platform imports: 4:import kotlinx.coroutines.CoroutineScope; 5:import kotlinx.coroutines.Dispatchers; 6:import kotlinx.coroutines.Job; 7:import kotlinx.coroutines.flow.launchIn; 8:import kotlinx.coroutines.flow.onEach.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L24: `vendorObservations[id]?.cancel()`; L30: `if (vendorId !in vendorObservations) {`; L33: `if (vendor != null && !vendor.isActive) {`; L50: `vendorObservations.values.forEach { it.cancel() }`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/VendorOnboardingManager.kt` (25 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** VendorOnboardingManager [class, L6]; submitOnboarding() [L12]; checkOnboardingStatus() [L21]
- **Inputs, outputs, and state:** Properties: vendorRepository: VendorRepository [L7], onboardingVendor [L14], vendor [L22]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L15: `return vendorRepository.registerVendor(onboardingVendor)`; L23: `return vendor?.profileCompleted ?: false`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Vendor; 4:import com.example.food.data.repository.VendorRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/domain/manager/VendorOrderGatekeeper.kt` (45 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** VendorOrderGatekeeper [class, L7]; filterVendorOrdersQuery() [L11]; filterVendorOrders() [L29]
- **Inputs, outputs, and state:** Properties: allowedStatuses [L30]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L12: `return query.whereIn("orderStatus", listOf(`; L43: `return orders.filter { it.orderStatus in allowedStatuses }`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Order; 4:import com.example.food.data.model.OrderStatus. Platform imports: 5:import com.google.firebase.firestore.Query.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L41: `OrderStatus.CANCELLED`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/manager/VendorQRGeneratorService.kt` (39 lines)

- **Purpose:** Coordinator for the named workflow.
- **Key declarations:** VendorQRGeneratorService [class, L12]; generateMenuQR() [L19]; generateMenuQRContent() [L32]
- **Inputs, outputs, and state:** Properties: qrGeneratorService: QRGeneratorService [L13], payload [L20], qrContent [L24], payload [L33]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L25: `return qrGeneratorService.generateQRCode(qrContent, 512)`; L37: `return payload.toJson()`
- **Dependencies:** Project imports: 4:import com.example.food.core.qr.QRGeneratorService; 5:import com.example.food.core.qr.VendorMenuQRPayload; 6:import com.example.food.data.model.Vendor. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### Android `domain/mapper/`

##### `app/src/main/java/com/example/food/domain/mapper/MealVendorMapper.kt` (20 lines)

- **Purpose:** Representation mapping.
- **Key declarations:** MealVendorMapper [object, L6]; mapToBusinessIdentity() [L7]; mapWithFallback() [L14]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L8: `return meal.copy(`; L15: `return meal.copy(`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Meal; 4:import com.example.food.data.model.Vendor. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### Android `domain/model/`

##### `app/src/main/java/com/example/food/domain/model/AiRecommendationModels.kt` (23 lines)

- **Purpose:** Domain data declarations.
- **Key declarations:** ScoredMealResponse [class, L3]; AIRecommendationResponse [class, L10]; AIAnalyticsEventRequest [class, L18]
- **Inputs, outputs, and state:** Properties: mealId: String, [L4], mealName: String, [L5], score: Double, [L6], reason: String [L7], smartPicks: List<ScoredMealResponse> [L11], fastingMeals: List<ScoredMealResponse> [L12], popularInAddis: List<ScoredMealResponse> [L13], reasoning: String [L14], nutritionSummary: String [L15], userId: String, [L19], eventType: String, [L20], mealId: String? [L21]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L11: `val smartPicks: List<ScoredMealResponse> = emptyList(),`; L12: `val fastingMeals: List<ScoredMealResponse> = emptyList(),`; L13: `val popularInAddis: List<ScoredMealResponse> = emptyList(),`; L21: `val mealId: String? = null,`; L22: `val recommendationContext: String? = null`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `domain/repository/`

##### `app/src/main/java/com/example/food/domain/repository/INotificationRepository.kt` (73 lines)

- **Purpose:** Domain repository contract.
- **Key declarations:** INotificationRepository [interface, L16]; getUserNotifications() [L23]; getUnreadNotifications() [L32]; getUnreadCount() [L37]; saveNotification() [L42]; markAsRead() [L47]; markAllAsRead() [L52]; updateStatus() [L57]; deleteNotification() [L62]; clearAllNotifications() [L67]; observeLatestBroadcast() [L72]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Notification; 5:import com.example.food.data.model.NotificationStatus. Platform imports: 6:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L25: `limit: Int = 20,`; L26: `lastTimestamp: Long? = null`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/repository/ISupportRepository.kt` (22 lines)

- **Purpose:** Domain repository contract.
- **Key declarations:** ISupportRepository [interface, L10]; saveTicket() [L11]; getUserTickets() [L12]; getAllTickets() [L13]; updateTicketStatus() [L14]; saveResponse() [L16]; getTicketResponses() [L17]; saveFeedback() [L19]; getAllFeedback() [L20]; getVendorFeedback() [L21]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Feedback; 5:import com.example.food.data.model.SupportTicket; 6:import com.example.food.data.model.TicketResponse; 7:import com.example.food.data.model.TicketStatus. Platform imports: 8:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### Android `domain/usecase/`

##### `app/src/main/java/com/example/food/domain/usecase/AdminUseCase.kt` (109 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** AdminUseCase [class, L8]; observeDashboardData() [L13]; getUsers() [L17]; getVendorApplications() [L35]; toggleUserStatus() [L54]; manageVendor() [L58]; getDashboardData() [L62]; sendBroadcast() [L66]; observeSystemConfig() [L70]; updateSystemConfig() [L74]; logAdminActivity() [L78]; observeAdminLogs() [L82]; observeAbuseReportsCount() [L86]; triggerBackup() [L90]; observeLastBackupTime() [L94]; getDrivers() [L98]; manageDriver() [L102]; VendorAction [class, L107]
- **Inputs, outputs, and state:** Properties: adminRepository: AdminRepository [L9], result [L18], filtered [L20], usersResult [L36], profilesResult [L37], users [L40], profiles [L41], applications [L43]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L14: `return adminRepository.observeAnalytics()`; L19: `if (result is Resource.Success) {`; L21: `if (searchQuery.isNotBlank()) {`; L27: `if (roleFilter != null) {`; L30: `return Resource.Success(filtered)`; L32: `return result`; L39: `if (usersResult is Resource.Success && profilesResult is Resource.Success) {`; L49: `return Resource.Success(applications)`; L51: `return Resource.Error(usersResult.message ?: profilesResult.message ?: "Failed to fetch vendor applications")`; L55: `return adminRepository.updateUserStatus(user.userId, !user.isActive)`; L59: `return adminRepository.updateVendorStatus(userId, action)`; L63: `return adminRepository.getAnalytics()`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.data.repository.AdminRepository. Platform imports: 6:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L17: `suspend fun getUsers(searchQuery: String = "", roleFilter: UserRole? = null): Resource<List<User>> {`; L19: `if (result is Resource.Success) {`; L27: `if (roleFilter != null) {`; L28: `filtered = filtered.filter { it.role == roleFilter }`; L36: `val usersResult = getUsers(roleFilter = UserRole.VENDOR)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/AnalyticsPreparationUseCase.kt` (57 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** AnalyticsPreparationUseCase [class, L8]; processOrderAnalytics() [L17]; extractOrderPatterns() [L46]
- **Inputs, outputs, and state:** Properties: interactionRepository: InteractionRepository [L9], metadataRepository: MealMetadataRepository [L10], timeOfDay [L18], calendar [L47], isWeekend [L48], newPatterns [L51], key [L52]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L18: `val timeOfDay = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {`; L22: `else -> "Late Night"`; L48: `val isWeekend = calendar.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.SATURDAY ||`; L49: `calendar.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.SUNDAY`; L52: `val key = if (isWeekend) "weekend" else "weekday"`; L55: `return newPatterns`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Meal; 4:import com.example.food.data.model.Order; 5:import com.example.food.data.repository.InteractionRepository; 6:import com.example.food.data.repository.MealMetadataRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `val timeOfDay = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {`; L22: `else -> "Late Night"`; L52: `val key = if (isWeekend) "weekend" else "weekday"`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/AnalyticsUseCase.kt` (54 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** AnalyticsUseCase [class, L8]; generateReport() [L11]; getSystemHealth() [L46]
- **Inputs, outputs, and state:** Properties: adminRepository: AdminRepository [L9], dashboardResult [L12], data [L15], now [L16], calendar [L17], startDate [L19]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L13: `if (dashboardResult is Resource.Error) return Resource.Error(dashboardResult.message!!)`; L19: `val startDate = when (type) {`; L21: `calendar.set(Calendar.HOUR_OF_DAY, 0)`; L25: `calendar.add(Calendar.DAY_OF_YEAR, -7)`; L29: `calendar.add(Calendar.MONTH, -1)`; L34: `return Resource.Success(`; L41: `newUserCount = data.activeUsers // Placeholder for new users in range`; L48: `return SystemHealth(`; L49: `apiResponseTime = (100..500).random().toLong(),`; L50: `errorRate = (0..200).random() / 100.0,`; L51: `failedPaymentsCount = (0..5).random()`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.data.repository.AdminRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** Explicit markers: 41: newUserCount = data.activeUsers // Placeholder for new users in range.
- **Edge/security notes:** Concrete edge/security evidence: L9: `private val adminRepository: AdminRepository = AdminRepository()`; L13: `if (dashboardResult is Resource.Error) return Resource.Error(dashboardResult.message!!)`; L49: `apiResponseTime = (100..500).random().toLong(),`; L50: `errorRate = (0..200).random() / 100.0,`; L51: `failedPaymentsCount = (0..5).random()`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/AuthUseCase.kt` (364 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** AuthUseCase [class, L16]; register() [L23]; login() [L59]; isAuthorized() [L101]; refreshAccessToken() [L114]; canCreateMeal() [L152]; canPlaceOrder() [L153]; canApproveVendor() [L154]; canManageSystem() [L155]; requestPasswordReset() [L157]; resetPassword() [L179]; changePassword() [L204]; loginWithPhone() [L246]; linkPhoneToAccount() [L306]; validateEthiopianPhone() [L337]; logout() [L344]; logoutAllDevices() [L355]
- **Inputs, outputs, and state:** Properties: authRepository: AuthRepository [L18], userRepository: UserRepository [L19], securityManager [L21], sanitizedName [L26], sanitizedEmail [L27], nameError [L29], emailError [L34], passwordError [L39], passwordHash [L45], id [L46], newUser [L47], sanitizedEmail [L62], authResult [L69], doc [L76], doc [L209], firebaseUser [L228], firebaseUser [L309], doc [L323]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L30: `if (nameError != null) {`; L32: `return@flow`; L35: `if (emailError != null) {`; L37: `return@flow`; L40: `if (passwordError != null) {`; L42: `return@flow`; L71: `.await()`; L77: `.collection("users").document(firebaseUid).get().await()`; L210: `.collection("users").document(userId).get().await()`; L230: `firebaseUser.updatePassword(newPassword).await()`; L313: `val authResult = firebaseUser.linkWithCredential(credential).await()`; L324: `.collection("users").document(firebaseUser.uid).get().await()`
- **Dependencies:** Project imports: 4:import com.example.food.core.security.SecurityManager; 5:import com.example.food.core.util.Resource; 6:import com.example.food.core.util.Validator; 7:import com.example.food.core.util.ValidationUtils; 8:import com.example.food.data.model.*; 9:import com.example.food.data.repository.AuthRepository; 10:import com.example.food.data.repository.UserRepository. Platform imports: 11:import kotlinx.coroutines.flow.Flow; 12:import kotlinx.coroutines.flow.flow; 13:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L23: `suspend fun register(fullName: String, email: String, password: String, role: UserRole): Flow<Resource<User>> = flow {`; L39: `val passwordError = ValidationUtils.validatePassword(password)`; L45: `val passwordHash = securityManager.hashPassword(password)`; L53: `passwordHash = passwordHash`; L215: `if (!securityManager.verifyPassword(oldPassword, user.passwordHash)) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/ContextAwareRecommendationEngine.kt` (134 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** RecommendationResult [class, L6]; ContextAwareRecommendationEngine [class, L12]; scoreAndRankMeals() [L15]; getMealTimeRelevance() [L96]; getTimeOfDayLabel() [L117]; isBudgetMatch() [L126]
- **Inputs, outputs, and state:** Properties: meal: Meal, [L7], finalScore: Double, [L8], explanation: String [L9], interactionTracker: UserInteractionTracker [L13], calendar [L20], hour [L21], score [L24], explanations [L25], mealTimeRelevance [L44], budgetMatch [L57], interactionScore [L64], explanation [L86]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L21: `val hour = calendar.get(Calendar.HOUR_OF_DAY)`; L23: `return meals.map { meal ->`; L28: `if (isFastingDay) {`; L31: `explanations.add("Strict Fasting Day Pick 🌱")`; L39: `explanations.add("Matches Fasting Lifestyle")`; L47: `explanations.add(getTimeOfDayLabel(hour))`; L53: `explanations.add("Suits your ${preferences.spicePreference.name.lowercase()} spice taste 🌶️")`; L60: `explanations.add("Fits your budget preference 💰")`; L67: `explanations.add("Highly relevant based on your interactions ✨")`; L73: `explanations.add("From your favorite category")`; L79: `explanations.add("Trending in Addis Ababa 🔥")`; L81: `explanations.add("Popular near you 📍")`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.*. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L28: `if (isFastingDay) {`; L29: `if (meal.fastingFriendly || meal.veganFriendly || meal.isFastingMeal() || meal.isVeganMeal()) {`; L32: `} else if (meal.isMeatMeal()) {`; L37: `if (preferences.fastingMode && (meal.fastingFriendly || meal.isFastingMeal())) {`; L45: `if (mealTimeRelevance > 0) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/EthiopianBehaviorIntelligence.kt` (44 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** EthiopianBehaviorIntelligence [object, L7]; isFastingDay() [L9]; calculateUpdatedPreferences() [L16]
- **Inputs, outputs, and state:** Properties: calendar [L10], dayOfWeek [L11], newFavoriteFoods [L22], newFavoriteVendors [L27], newFavoriteCategories [L32]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L11: `val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)`; L13: `return dayOfWeek == Calendar.WEDNESDAY || dayOfWeek == Calendar.FRIDAY`; L24: `newFavoriteFoods.add(item.mealId)`; L28: `if (newOrder.vendorId.isNotEmpty()) {`; L29: `newFavoriteVendors.add(newOrder.vendorId)`; L34: `newFavoriteCategories.add(item.category)`; L37: `return currentPrefs.copy(`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Order; 4:import com.example.food.data.model.UserFoodPreference. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L28: `if (newOrder.vendorId.isNotEmpty()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/EthiopianFoodKnowledge.kt` (162 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** MealMetadataSuggestion [class, L5]; EthiopianFoodKnowledge [object, L20]; suggestMetadataForMeal() [L28]
- **Inputs, outputs, and state:** Properties: category: EthiopianFoodCategory, [L6], fastingFriendly: Boolean, [L7], veganFriendly: Boolean, [L8], foodType: FoodType, [L9], dietType: DietType, [L10], proteinLevel: ProteinLevel, [L11], spiceLevel: SpiceLevel, [L12], carbLevel: CarbLevel, [L13], oilLevel: OilLevel, [L14], tags: List<String>, [L15], ingredients: List<String>, [L16], mealRegion: String [L17]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L46: `when {`; L71: `category = if (lowerName.contains("doro")) EthiopianFoodCategory.MEAT_FOODS else EthiopianFoodCategory.TRADITIONAL`; L75: `if (lowerName.contains("doro")) {`; L78: `tags.add("meat")`; L87: `if (lowerName.contains("firfir")) ingredients = listOf("injera", "berbere", "onion")`; L116: `if (lowerName.contains("beyaynetu")) {`; L122: `} else {`; L132: `if (lowerName.contains("fasting") || lowerName.contains("tsom")) {`; L137: `tags.add("fasting")`; L139: `if (lowerName.contains("meat") || lowerName.contains("siga")) {`; L144: `tags.add("meat")`; L147: `return MealMetadataSuggestion(`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.*. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L71: `category = if (lowerName.contains("doro")) EthiopianFoodCategory.MEAT_FOODS else EthiopianFoodCategory.TRADITIONAL`; L75: `if (lowerName.contains("doro")) {`; L87: `if (lowerName.contains("firfir")) ingredients = listOf("injera", "berbere", "onion")`; L116: `if (lowerName.contains("beyaynetu")) {`; L132: `if (lowerName.contains("fasting") || lowerName.contains("tsom")) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/GetAIRecommendationsUseCase.kt` (12 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** GetAIRecommendationsUseCase [class, L6]; invoke() [L9]
- **Inputs, outputs, and state:** Properties: repository: RecommendationRepository [L7]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L10: `return repository.getAIRecommendations(userId)`
- **Dependencies:** Project imports: 3:import com.example.food.data.repository.RecommendationRepository; 4:import com.example.food.domain.model.AIRecommendationResponse. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/domain/usecase/MPCodeUseCase.kt` (76 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** MPCodeUseCase [class, L10]; generateCode() [L15]; importPlan() [L38]; generateUniqueShortCode() [L73]
- **Inputs, outputs, and state:** Properties: codeRepository: MPCodeRepository [L11], mealPlanRepository: MealPlanRepository [L12], rewardRepository: RewardRepository [L13], plan [L17], code [L26], mpCode [L27], result [L30], mpCode [L40], originalPlan [L47], clonedPlan [L50], saveResult [L58]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L17: `val plan = mealPlanRepository.getMealPlanById(planId) ?: return Resource.Error("Plan not found")`; L20: `if (plan.ownerId != user.userId) return Resource.Error("Unauthorized")`; L23: `if (plan.mpcode.isNotEmpty()) return Resource.Success(plan.mpcode)`; L31: `if (result is Resource.Success) {`; L33: `return Resource.Success(code)`; L35: `return Resource.Error("Failed to generate code")`; L40: `val mpCode = codeRepository.getCode(code) ?: return Resource.Error("Invalid code")`; L41: `if (!mpCode.isActive) return Resource.Error("Code is no longer active")`; L44: `if (mpCode.ownerId == user.userId) return Resource.Error("You cannot use your own code")`; L47: `val originalPlan = mealPlanRepository.getMealPlanById(mpCode.mealPlanId) ?: return Resource.Error("Plan no longer exists")`; L59: `if (saveResult is Resource.Success<*>) {`; L68: `return Resource.Success(clonedPlan)`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.data.repository.MPCodeRepository; 6:import com.example.food.data.repository.MealPlanRepository; 7:import com.example.food.data.repository.RewardRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `if (plan.ownerId != user.userId) return Resource.Error("Unauthorized")`; L27: `val mpCode = MPCode(code = code, mealPlanId = planId, ownerId = user.userId)`; L44: `if (mpCode.ownerId == user.userId) return Resource.Error("You cannot use your own code")`; L52: `ownerId = user.userId,`; L63: `userId = mpCode.ownerId,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/MealPlanUseCase.kt` (106 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** MealPlanUseCase [class, L10]; getMealPlanById() [L14]; createMealPlan() [L19]; addMealToDay() [L49]; removeMealFromDay() [L63]; cloneMealPlan() [L80]; getMyPlans() [L95]; getDiscoverPlans() [L99]; seedPlans() [L103]
- **Inputs, outputs, and state:** Properties: mealPlanRepository: MealPlanRepository [L11], mealRepository: MealRepository [L12], plan [L15], totalMealsCount [L23], meal [L29], planToSave [L36], meal [L50], currentDayMeals [L53], updatedMeals [L56], updatedPlan [L59], currentDayMeals [L64], updatedMeals [L67]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L16: `return if (plan != null) Resource.Success(plan) else Resource.Error("Meal plan not found")`; L21: `if (plan.name.isBlank()) return Resource.Error("Meal plan name required")`; L24: `if (totalMealsCount == 0) return Resource.Error("Meal plan must have at least 1 meal")`; L27: `for (mealIds in plan.meals.values) {`; L28: `for (mealId in mealIds) {`; L30: `if (meal == null) return Resource.Error("Meal not found: $mealId")`; L31: `if (!meal.isAvailable) return Resource.Error("Meal currently unavailable: ${meal.name}")`; L38: `sourceType = if (user.role == UserRole.VENDOR) PlanSourceType.VENDOR else PlanSourceType.CUSTOMER,`; L39: `vendorId = if (user.role == UserRole.VENDOR) user.userId else "",`; L40: `businessName = if (user.role == UserRole.VENDOR) (user.displayName ?: "") else "",`; L45: `return mealPlanRepository.saveMealPlan(planToSave)`; L54: `currentDayMeals.add(mealId)`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.data.repository.MealPlanRepository; 6:import com.example.food.data.repository.MealRepository. Platform imports: 7:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L37: `ownerId = user.userId,`; L38: `sourceType = if (user.role == UserRole.VENDOR) PlanSourceType.VENDOR else PlanSourceType.CUSTOMER,`; L39: `vendorId = if (user.role == UserRole.VENDOR) user.userId else "",`; L40: `businessName = if (user.role == UserRole.VENDOR) (user.displayName ?: "") else "",`; L83: `ownerId = user.userId,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/MealUseCase.kt` (75 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** MealUseCase [class, L11]; createMeal() [L16]; getFilteredMeals() [L45]; getMealDetails() [L49]; seedMeals() [L53]; seedMealsForVendor() [L57]; deleteMeal() [L63]; updateMeal() [L67]; getMealsByVendor() [L71]
- **Inputs, outputs, and state:** Properties: mealRepository: MealRepository [L12], vendorRepository: VendorRepository [L13], vendorRelationResolver: VendorRelationResolver [L14], vendor [L18], businessName [L19], status [L20], mealToSave [L35], vendor [L58], businessName [L59]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L23: `if (user.role == UserRole.VENDOR && status != VerificationStatus.APPROVED && status != VerificationStatus.ACTIVE) {`; L24: `return Resource.Error("Your account is not approved to create meals yet. Status: $status")`; L26: `if (user.role != UserRole.VENDOR && user.role != UserRole.ADMIN) {`; L27: `return Resource.Error("Unauthorized: Only vendors can create meals")`; L31: `if (meal.name.isBlank()) return Resource.Error("Meal name cannot be empty")`; L32: `if (meal.price <= 0) return Resource.Error("Price must be greater than zero")`; L35: `val mealToSave = if (vendor != null) {`; L37: `} else {`; L42: `return mealRepository.saveMeal(mealToSave)`; L46: `return mealRepository.getFilteredMeals(filters)`; L50: `return mealRepository.getMealById(id)`; L54: `return mealRepository.seedMeals(vendorIds)`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.data.repository.MealRepository; 6:import com.example.food.data.repository.VendorRepository; 7:import com.example.food.domain.util.VendorRelationResolver; 8:import com.example.food.domain.mapper.MealVendorMapper. Platform imports: 9:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L23: `if (user.role == UserRole.VENDOR && status != VerificationStatus.APPROVED && status != VerificationStatus.ACTIVE) {`; L26: `if (user.role != UserRole.VENDOR && user.role != UserRole.ADMIN) {`; L27: `return Resource.Error("Unauthorized: Only vendors can create meals")`; L31: `if (meal.name.isBlank()) return Resource.Error("Meal name cannot be empty")`; L32: `if (meal.price <= 0) return Resource.Error("Price must be greater than zero")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/NotificationUseCase.kt` (183 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** NotificationUseCase [class, L19]; observeNotifications() [L28]; observeUnread() [L39]; observeUnreadCount() [L46]; sendNotification() [L55]; sendOrderNotification() [L80]; markAsRead() [L100]; markAllAsRead() [L107]; archiveNotification() [L114]; deleteNotification() [L123]; clearAll() [L130]; getOrderNotificationContent() [L139]; observeLatestBroadcast() [L180]
- **Inputs, outputs, and state:** Properties: notificationRepository: INotificationRepository [L20], notification [L66], shortId [L143]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L33: `return notificationRepository.getUserNotifications(userId, limit, lastTimestamp)`; L40: `return notificationRepository.getUnreadNotifications(userId)`; L47: `return notificationRepository.getUnreadCount(userId)`; L62: `if (userId.isBlank()) return Resource.Error("User ID cannot be empty")`; L63: `if (title.isBlank()) return Resource.Error("Notification title cannot be empty")`; L64: `if (message.isBlank()) return Resource.Error("Notification message cannot be empty")`; L74: `return notificationRepository.saveNotification(notification)`; L86: `return sendNotification(`; L101: `return notificationRepository.markAsRead(notificationId)`; L108: `return notificationRepository.markAllAsRead(userId)`; L115: `return notificationRepository.updateStatus(notificationId, NotificationStatus.ARCHIVED)`; L124: `return notificationRepository.deleteNotification(notificationId)`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Notification; 5:import com.example.food.data.model.NotificationStatus; 6:import com.example.food.data.model.NotificationType; 7:import com.example.food.data.repository.NotificationRepository; 8:import com.example.food.domain.repository.INotificationRepository. Platform imports: 9:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L33: `return notificationRepository.getUserNotifications(userId, limit, lastTimestamp)`; L62: `if (userId.isBlank()) return Resource.Error("User ID cannot be empty")`; L63: `if (title.isBlank()) return Resource.Error("Notification title cannot be empty")`; L64: `if (message.isBlank()) return Resource.Error("Notification message cannot be empty")`; L160: `NotificationType.ORDER_CANCELLED ->`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/OrderUseCase.kt` (197 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** OrderUseCase [class, L15]; placeOrder() [L27]; canTransition() [L89]; updateOrderStatus() [L109]; getMyOrders() [L182]; getIncomingOrders() [L186]; verifyPickup() [L190]
- **Inputs, outputs, and state:** Properties: orderRepository: OrderRepository [L16], mealRepository: MealRepository [L17], paymentUseCase: PaymentUseCase [L18], notificationService: NotificationService [L19], userPreferenceUseCase: UserPreferenceUseCase [L20], analyticsPreparationUseCase: AnalyticsPreparationUseCase [L21], qrVerificationService: com.example.food.domain.manager.QRVerificationServ [L22], idCounts [L35], orderItems [L36], subtotal [L37], vendorId: String? [L38], businessName: String? [L39]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L28: `if (user.role != UserRole.CUSTOMER) {`; L29: `return Resource.Error("Only customers can place orders")`; L32: `if (mealIds.isEmpty()) return Resource.Error("Cannot place an empty order")`; L41: `for ((id, quantity) in idCounts) {`; L42: `val meal = mealRepository.getMealById(id) ?: return Resource.Error("Meal not found: $id")`; L43: `if (!meal.isAvailable) return Resource.Error("Meal unavailable: ${meal.name}")`; L46: `if (vendorId == null) {`; L49: `} else if (vendorId != meal.vendorId) {`; L50: `return Resource.Error("Orders must contain meals from a single vendor")`; L53: `orderItems.add(OrderItem(meal.id, meal.name, meal.price, quantity, meal.category, meal.fastingFriendly))`; L75: `if (result is Resource.Success) {`; L81: `return Resource.Success(order)`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.data.repository.OrderRepository; 6:import com.example.food.data.repository.MealRepository; 7:import com.example.food.data.remote.NotificationService. Platform imports: 9:import kotlinx.coroutines.CoroutineScope; 10:import kotlinx.coroutines.Dispatchers; 11:import kotlinx.coroutines.launch; 12:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L28: `if (user.role != UserRole.CUSTOMER) {`; L113: `when (user.role) {`; L114: `UserRole.VENDOR -> {`; L190: `suspend fun verifyPickup(vendorId: String, orderId: String, token: String): Resource<Unit> {`; L195: `return qrVerificationService.verifyToken(order, token)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/PaymentUseCase.kt` (91 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** PaymentUseCase [class, L15]; initiatePayment() [L21]; refundPayment() [L74]
- **Inputs, outputs, and state:** Properties: paymentRepository: PaymentRepository [L16], orderRepository: OrderRepository [L17], paymentGateway: PaymentGateway [L18], order [L25], existingPayment [L37], payment [L44], response [L54], payment [L75], response [L80]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L26: `if (order == null) {`; L28: `return@flow`; L31: `if (order.customerId != userId) {`; L33: `return@flow`; L38: `if (existingPayment?.status == PaymentStatus.SUCCESS) {`; L40: `return@flow`; L57: `when (response) {`; L76: `if (payment == null || payment.status != PaymentStatus.SUCCESS || payment.transactionRef == null) {`; L77: `return Resource.Error("No successful payment found to refund")`; L81: `return when (response) {`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.gateway.MockPaymentGateway; 5:import com.example.food.data.model.Payment; 6:import com.example.food.data.model.PaymentMethod; 7:import com.example.food.data.model.PaymentStatus; 8:import com.example.food.data.repository.OrderRepository; 9:import com.example.food.data.repository.PaymentRepository; 10:import com.example.food.domain.gateway.GatewayResponse; 11:import com.example.food.domain.gateway.PaymentGateway. Platform imports: 12:import kotlinx.coroutines.flow.Flow; 13:import kotlinx.coroutines.flow.flow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `private val paymentGateway: PaymentGateway = MockPaymentGateway()`; L26: `if (order == null) {`; L31: `if (order.customerId != userId) {`; L32: `emit(Resource.Error("Unauthorized: You do not own this order"))`; L38: `if (existingPayment?.status == PaymentStatus.SUCCESS) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/ProfileUseCase.kt` (76 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** ProfileUseCase [class, L13]; updateProfile() [L18]; updateCustomerPreferences() [L34]; updateVendorBusinessInfo() [L52]
- **Inputs, outputs, and state:** Properties: userRepository: UserRepository [L14], firestore [L16], sanitizedDisplayName [L24], currentUserDoc [L57], currentUser [L58]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L26: `try {`; L27: `firestore.collection("users").document(user.userId).set(user.copy(displayName = sanitizedDisplayName)).await()`; L29: `} catch (e: Exception) {`; L37: `try {`; L40: `firestore.collection("users").document(userId).update(`; L45: `).await()`; L47: `} catch (e: Exception) {`; L55: `try {`; L57: `val currentUserDoc = firestore.collection("users").document(userId).get().await()`; L60: `if (currentUser == null || (currentUser.role != UserRole.VENDOR && currentUser.role != UserRole.ADMIN)) {`; L65: `firestore.collection("users").document(userId).update(`; L70: `).await()`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.core.util.Validator; 5:import com.example.food.data.model.User; 6:import com.example.food.data.model.UserRole; 7:import com.example.food.data.repository.UserRepository. Platform imports: 8:import com.google.firebase.firestore.FirebaseFirestore; 9:import kotlinx.coroutines.flow.Flow; 10:import kotlinx.coroutines.flow.flow; 11:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L29: `} catch (e: Exception) {`; L47: `} catch (e: Exception) {`; L60: `if (currentUser == null || (currentUser.role != UserRole.VENDOR && currentUser.role != UserRole.ADMIN)) {`; L61: `emit(Resource.Error("Unauthorized: Vendor or Admin role required"))`; L72: `} catch (e: Exception) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/RewardUseCase.kt` (30 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** RewardUseCase [class, L7]; getBalance() [L10]; calculateDiscount() [L15]; redeemPoints() [L20]
- **Inputs, outputs, and state:** Properties: rewardRepository: RewardRepository [L8], reward [L11]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L12: `return Resource.Success(reward.pointsBalance)`; L17: `return (pointsToRedeem / 10) * 100.0`; L21: `if (points <= 0) return Resource.Error("Invalid points")`; L23: `return rewardRepository.processTransaction(RewardTransaction(`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.data.repository.RewardRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L21: `if (points <= 0) return Resource.Error("Invalid points")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/SupportUseCase.kt` (116 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** SupportUseCase [class, L9]; createTicket() [L12]; getMyTickets() [L37]; getAllTickets() [L41]; updateStatus() [L45]; respondToTicket() [L64]; getResponses() [L80]; submitFeedback() [L84]; getFeedbackList() [L108]; getVendorFeedback() [L113]
- **Inputs, outputs, and state:** Properties: supportRepository: ISupportRepository [L10], ticket [L20], result [L29], result [L54], response [L71], feedback [L95]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L18: `if (message.isBlank()) return Resource.Error("Message cannot be empty")`; L30: `if (result is Resource.Success) {`; L34: `return result`; L38: `return supportRepository.getUserTickets(userId)`; L42: `return supportRepository.getAllTickets()`; L50: `if (user.role != UserRole.ADMIN) {`; L51: `return Resource.Error("Unauthorized: Only admins can update ticket statuses")`; L55: `if (result is Resource.Success) {`; L57: `if (newStatus == TicketStatus.RESOLVED) {`; L61: `return result`; L69: `if (message.isBlank()) return Resource.Error("Response cannot be empty")`; L77: `return supportRepository.saveResponse(response)`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.*; 5:import com.example.food.domain.repository.ISupportRepository; 6:import com.example.food.data.repository.SupportRepository. Platform imports: 7:import kotlinx.coroutines.flow.Flow.
- **Implemented vs placeholder/mock:** Explicit markers: 31: // Mock notification hook; 56: // Mock notification hook.
- **Edge/security notes:** Concrete edge/security evidence: L18: `if (message.isBlank()) return Resource.Error("Message cannot be empty")`; L30: `if (result is Resource.Success) {`; L32: `println("NOTIFICATION: Ticket created by ${user.displayName}. Admins notified.")`; L50: `if (user.role != UserRole.ADMIN) {`; L51: `return Resource.Error("Unauthorized: Only admins can update ticket statuses")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/UserInteractionTracker.kt` (61 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** UserInteractionTracker [class, L9]; trackClick() [L16]; trackFavorite() [L26]; getMealInteractionScore() [L37]; incrementCount() [L46]; decrementCount() [L51]; getCount() [L58]
- **Inputs, outputs, and state:** Properties: repository: InteractionRepository [L11], sharedPrefs [L13], scope [L14], clickCount [L38], favCount [L39], categoryClick [L40], vendorClick [L41], current [L47], current [L52]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L17: `scope.launch {`; L27: `scope.launch {`; L30: `if (isFavorite) {`; L32: `} else {`; L43: `return (clickCount * 1.5) + (favCount * 5.0) + (categoryClick * 0.5) + (vendorClick * 1.0)`; L53: `if (current > 0) {`; L59: `return sharedPrefs.getInt(key, 0)`
- **Dependencies:** Project imports: 4:import com.example.food.data.repository.InteractionRepository. Platform imports: 5:import kotlinx.coroutines.CoroutineScope; 6:import kotlinx.coroutines.Dispatchers; 7:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L30: `if (isFavorite) {`; L32: `} else {`; L53: `if (current > 0) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/usecase/UserPreferenceUseCase.kt` (25 lines)

- **Purpose:** Application/business workflow implementation.
- **Key declarations:** UserPreferenceUseCase [class, L8]; observePreferences() [L11]; saveExplicitPreferences() [L13]; updateProfileAfterOrder() [L17]
- **Inputs, outputs, and state:** Properties: repository: UserPreferenceRepository [L9], prefsResult [L18], currentPrefs [L20], updatedPrefs [L21]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L14: `return repository.updatePreferences(prefs)`; L19: `if (prefsResult is Resource.Success) {`; L20: `val currentPrefs = prefsResult.data ?: return`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.Resource; 4:import com.example.food.data.model.Order; 5:import com.example.food.data.model.UserFoodPreference; 6:import com.example.food.data.repository.UserPreferenceRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L19: `if (prefsResult is Resource.Success) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `domain/util/`

##### `app/src/main/java/com/example/food/domain/util/OrderTypeResolver.kt` (78 lines)

- **Purpose:** Domain transformation/resolution/normalization helper.
- **Key declarations:** OrderTypeResolver [object, L13]; ValidationResult [class, L15]; Valid [object, L16]; Invalid [class, L17]; validate() [L24]; labelFor() [L62]; requiresDeliveryFee() [L71]; requiresPickupSchedule() [L76]
- **Inputs, outputs, and state:** Properties: reason: String) : ValidationResult() [L17], info [L27], info [L37], info [L47]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L25: `return when (order.orderType) {`; L28: `when {`; L33: `else -> ValidationResult.Valid`; L38: `when {`; L43: `else -> ValidationResult.Valid`; L48: `when {`; L53: `else -> ValidationResult.Valid`; L62: `fun labelFor(type: OrderType): String = when (type) {`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Order; 4:import com.example.food.data.model.OrderType. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L24: `fun validate(order: Order): ValidationResult {`; L25: `return when (order.orderType) {`; L29: `info == null ->`; L39: `info == null ->`; L49: `info == null ->`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/util/PickupTokenGenerator.kt` (39 lines)

- **Purpose:** Domain transformation/resolution/normalization helper.
- **Key declarations:** PickupTokenGenerator [object, L5]; generateToken() [L13]; generateQRPayload() [L23]; calculateExpiration() [L36]
- **Inputs, outputs, and state:** Properties: random [L7], CHAR_POOL: List<Char> [L8]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L7: `private val random = SecureRandom()`; L14: `return (1..6)`; L15: `.map { random.nextInt(CHAR_POOL.size) }`; L24: `return com.example.food.core.qr.SecureQRPayload(`; L37: `return System.currentTimeMillis() + (5 * 60 * 1000) // 5 minutes`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L5: `object PickupTokenGenerator {`; L7: `private val random = SecureRandom()`; L13: `fun generateToken(): String {`; L23: `fun generateQRPayload(orderId: String, customerId: String, vendorId: String, token: String): String {`; L28: `pickupToken = token,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/util/VendorDataNormalizer.kt` (22 lines)

- **Purpose:** Domain transformation/resolution/normalization helper.
- **Key declarations:** VendorDataNormalizer [object, L7]; normalize() [L8]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L9: `return vendor.copy(`; L10: `businessName = if (vendor.businessName.isBlank()) {`; L12: `} else {`; L15: `verificationStatus = if (vendor.profileCompleted && vendor.verificationStatus == VerificationStatus.PENDING_REVIEW) {`; L17: `} else {`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.User; 4:import com.example.food.data.model.Vendor; 5:import com.example.food.data.model.VerificationStatus. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L10: `businessName = if (vendor.businessName.isBlank()) {`; L12: `} else {`; L15: `verificationStatus = if (vendor.profileCompleted && vendor.verificationStatus == VerificationStatus.PENDING_REVIEW) {`; L17: `} else {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/util/VendorDataSeeder.kt` (107 lines)

- **Purpose:** Domain transformation/resolution/normalization helper.
- **Key declarations:** VendorDataSeeder [class, L9]; seedEthiopianVendors() [L12]; createVendor() [L83]
- **Inputs, outputs, and state:** Properties: vendorRepository: VendorRepository [L10], vendors [L13], id [L91]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L91: `val id = UUID.randomUUID().toString()`; L92: `return Vendor(`; L101: `logoUrl = "https://ui-avatars.com/api/?name=${name.replace(" ", "+")}&background=random",`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Vendor; 4:import com.example.food.data.model.VendorType; 5:import com.example.food.data.model.VerificationStatus; 6:import com.example.food.data.repository.VendorRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L91: `val id = UUID.randomUUID().toString()`; L101: `logoUrl = "https://ui-avatars.com/api/?name=${name.replace(" ", "+")}&background=random",`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/domain/util/VendorRelationResolver.kt` (17 lines)

- **Purpose:** Domain transformation/resolution/normalization helper.
- **Key declarations:** VendorRelationResolver [class, L6]; resolveVendor() [L9]; getActiveBusinessName() [L13]
- **Inputs, outputs, and state:** Properties: vendorRepository: VendorRepository [L7], vendor [L14]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L10: `return vendorRepository.getVendorByUserId(userId)`; L15: `return vendor?.businessName ?: fallbackName ?: "Unknown Vendor"`
- **Dependencies:** Project imports: 3:import com.example.food.data.model.Vendor; 4:import com.example.food.data.repository.VendorRepository. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L13: `suspend fun getActiveBusinessName(userId: String, fallbackName: String? = null): String {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/components/`

##### `app/src/main/java/com/example/food/ui/components/AdminBottomNavBar.kt` (61 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** AdminBottomNavBar() [L15]
- **Inputs, outputs, and state:** Properties: items [L16], isSelected [L29]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L25: `containerColor = Color(0xFF0A0A0A), // Extremely dark for admin`; L32: `onClick = {`; L33: `if (!isSelected) {`; L34: `onNavigate(screen.route)`; L39: `imageVector = when (screen) {`; L45: `else -> Icons.Default.Circle`
- **Dependencies:** Project imports: 12:import com.example.food.ui.navigation.Screen. Platform imports: 3:import androidx.compose.material.icons.Icons; 4:import androidx.compose.material.icons.filled.*; 5:import androidx.compose.material3.Icon; 6:import androidx.compose.material3.NavigationBar; 7:import androidx.compose.material3.NavigationBarItem; 8:import androidx.compose.material3.NavigationBarItemDefaults; 9:import androidx.compose.material3.Text.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `fun AdminBottomNavBar(currentRoute: String?, onNavigate: (String) -> Unit) {`; L17: `Screen.AdminDashboard to "Dashboard",`; L18: `Screen.AdminVendorManagement to "Vendors",`; L19: `Screen.AdminOrderMonitoring to "Orders",`; L33: `if (!isSelected) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/BottomNavBar.kt` (54 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** BottomNavItem [class, L22]; Home [object, L23]; Menu [object, L24]; Cart [object, L25]; Profile [object, L26]; BottomNavBar() [L30]
- **Inputs, outputs, and state:** Properties: title: String, val icon: ImageVector, val route: String) [L22], items [L31]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L43: `onClick  = { if (currentRoute != item.route) onNavigate(item.route) },`
- **Dependencies:** Project imports: 16:import com.example.food.ui.navigation.Screen. Platform imports: 3:import androidx.compose.material.icons.Icons; 4:import androidx.compose.material.icons.filled.Explore; 5:import androidx.compose.material.icons.filled.Home; 6:import androidx.compose.material.icons.filled.Person; 7:import androidx.compose.material.icons.filled.ShoppingCart; 8:import androidx.compose.material3.Icon; 9:import androidx.compose.material3.MaterialTheme.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L43: `onClick  = { if (currentRoute != item.route) onNavigate(item.route) },`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/BroadcastBanner.kt` (115 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** BroadcastBanner() [L26]
- **Inputs, outputs, and state:** Properties: broadcast [L30], dismissedBroadcastId [L33], activeBroadcast [L39], showBanner [L40]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L35: `LaunchedEffect(Unit) {`; L48: `if (activeBroadcast != null) {`; L55: `containerColor = Color(0xFFE65100) // Deep Orange for warning/announcement`; L98: `onClick = { dismissedBroadcastId = activeBroadcast.id },`
- **Dependencies:** Project imports: 23:import com.example.food.ui.viewmodel.NotificationViewModel. Platform imports: 3:import androidx.compose.animation.*; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.clickable; 6:import androidx.compose.foundation.layout.*; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.Campaign.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L40: `val showBanner = activeBroadcast != null && activeBroadcast.active && activeBroadcast.id != dismissedBroadcastId`; L48: `if (activeBroadcast != null) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/CustomTextField.kt` (68 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** CustomTextField() [L20]
- **Inputs, outputs, and state:** Properties: isError [L33]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L36: `onValueChange = onValueChange,`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.foundation.layout.fillMaxWidth; 4:import androidx.compose.foundation.shape.RoundedCornerShape; 5:import androidx.compose.foundation.text.KeyboardOptions; 6:import androidx.compose.material3.ExperimentalMaterial3Api; 7:import androidx.compose.material3.Icon; 8:import androidx.compose.material3.MaterialTheme; 9:import androidx.compose.material3.OutlinedTextField.
- **Implemented vs placeholder/mock:** Explicit markers: 23: placeholder: String,; 40: placeholder = { Text(text = placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) },.
- **Edge/security notes:** Concrete edge/security evidence: L25: `leadingIcon: ImageVector? = null,`; L26: `trailingIcon: @Composable (() -> Unit)? = null,`; L31: `errorText: String? = null`; L33: `val isError = !errorText.isNullOrEmpty()`; L42: `{ Icon(imageVector = it, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/MPCodeDialog.kt` (73 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** MPCodeDialog() [L15]
- **Inputs, outputs, and state:** Properties: code [L21]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L38: `onValueChange = { code = it },`; L41: `if (errorMessage != null) {`; L49: `if (isLoading) {`; L60: `onClick = { onConfirm(code) },`; L66: `TextButton(onClick = onDismiss, enabled = !isLoading) {`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.foundation.shape.RoundedCornerShape; 5:import androidx.compose.material3.*; 6:import androidx.compose.runtime.*; 7:import androidx.compose.ui.Alignment; 8:import androidx.compose.ui.Modifier; 9:import androidx.compose.ui.graphics.Color.
- **Implemented vs placeholder/mock:** Explicit markers: 39: placeholder = "e.g. 1A2B3C".
- **Edge/security notes:** Concrete edge/security evidence: L19: `errorMessage: String? = null`; L41: `if (errorMessage != null) {`; L49: `if (isLoading) {`; L67: `Text(text = "Cancel", color = Color.Gray)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/OrderTypeSelector.kt` (156 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** OrderTypeSelector() [L21]; OrderTypeCard() [L105]
- **Inputs, outputs, and state:** Properties: containerColor [L115], contentColor [L116], borderColor [L117]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L46: `onClick = { if (enabled) onTypeSelected(OrderType.DELIVERY) },`; L57: `onClick = { if (enabled) onTypeSelected(OrderType.TAKEAWAY) },`; L68: `onClick = { if (enabled) onTypeSelected(OrderType.DINE_IN) },`; L74: `if (selectedType == OrderType.DELIVERY && !deliveryEtaText.isNullOrBlank()) {`; L115: `val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface`; L116: `val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface`; L117: `val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant`; L122: `.alpha(if (enabled || isSelected) 1f else 0.5f)`; L138: `tint = if (isSelected) MaterialTheme.colorScheme.primary else contentColor,`
- **Dependencies:** Project imports: 18:import com.example.food.data.model.OrderType. Platform imports: 3:import androidx.compose.foundation.BorderStroke; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.ui.draw.alpha; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L46: `onClick = { if (enabled) onTypeSelected(OrderType.DELIVERY) },`; L57: `onClick = { if (enabled) onTypeSelected(OrderType.TAKEAWAY) },`; L68: `onClick = { if (enabled) onTypeSelected(OrderType.DINE_IN) },`; L74: `if (selectedType == OrderType.DELIVERY && !deliveryEtaText.isNullOrBlank()) {`; L115: `val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/PreferenceChip.kt` (42 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** PreferenceChip() [L19]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L27: `.background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)`; L30: `color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,`; L38: `color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.border; 5:import androidx.compose.foundation.clickable; 6:import androidx.compose.foundation.layout.Box; 7:import androidx.compose.foundation.layout.padding; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material3.MaterialTheme.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L27: `.background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)`; L30: `color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,`; L38: `color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/PrimaryButton.kt` (50 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** PrimaryButton() [L14]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L24: `onClick = { if (!isLoading) onClick() },`; L33: `disabledContainerColor = if (isLoading) backgroundColor else backgroundColor.copy(alpha = 0.5f)`; L36: `if (isLoading) {`; L45: `text = if (isLoading) "Please wait..." else text,`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.foundation.shape.RoundedCornerShape; 5:import androidx.compose.material3.*; 6:import androidx.compose.runtime.Composable; 7:import androidx.compose.ui.Modifier; 8:import androidx.compose.ui.graphics.Color; 9:import androidx.compose.ui.text.font.FontWeight.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L24: `onClick = { if (!isLoading) onClick() },`; L33: `disabledContainerColor = if (isLoading) backgroundColor else backgroundColor.copy(alpha = 0.5f)`; L36: `if (isLoading) {`; L45: `text = if (isLoading) "Please wait..." else text,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/ProfileImage.kt` (97 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** ProfileImage() [L33]; InitialsFallback() [L85]
- **Inputs, outputs, and state:** Properties: borderMod [L40], bitmap [L48], base64Part [L50], bytes [L51]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L40: `val borderMod = if (borderWidth > 0.dp)`; L42: `else`; L45: `when {`; L49: `try {`; L53: `} catch (e: Exception) {`; L57: `if (bitmap != null) {`; L64: `} else {`; L77: `else -> {`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 5:import androidx.compose.foundation.Image; 6:import androidx.compose.foundation.background; 7:import androidx.compose.foundation.border; 8:import androidx.compose.foundation.layout.Box; 9:import androidx.compose.foundation.layout.fillMaxSize; 10:import androidx.compose.foundation.shape.CircleShape; 11:import androidx.compose.material3.Text.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L40: `val borderMod = if (borderWidth > 0.dp)`; L46: `photoUrl != null && photoUrl.startsWith("data:image") -> {`; L53: `} catch (e: Exception) {`; L54: `null`; L57: `if (bitmap != null) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/QRCodeDisplay.kt` (78 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** QRCodeDisplay() [L29]; generateQRCode() [L62]
- **Inputs, outputs, and state:** Properties: bitmap [L34], writer [L64], bitMatrix [L65], width [L66], height [L67], bitmap [L68]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L36: `LaunchedEffect(payload) {`; L37: `if (payload.isNotBlank()) {`; L55: `contentDescription = "QR Code for $payload",`; L63: `return try {`; L69: `for (x in 0 until width) {`; L70: `for (y in 0 until height) {`; L71: `bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)`; L75: `} catch (e: Exception) {`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 5:import androidx.compose.foundation.Image; 6:import androidx.compose.foundation.background; 7:import androidx.compose.foundation.layout.Box; 8:import androidx.compose.foundation.layout.padding; 9:import androidx.compose.foundation.layout.size; 10:import androidx.compose.foundation.shape.RoundedCornerShape; 11:import androidx.compose.runtime.Composable.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L34: `var bitmap by remember { mutableStateOf<Bitmap?>(null) }`; L37: `if (payload.isNotBlank()) {`; L71: `bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)`; L75: `} catch (e: Exception) {`; L76: `null`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/SnackbarManager.kt` (78 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** CustomSnackbar() [L18]; ErrorSnackbar() [L53]; SuccessSnackbar() [L58]; AppSnackbarHost() [L67]
- **Inputs, outputs, and state:** Properties: backgroundColor [L22], icon [L23]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L22: `val backgroundColor = if (isError) Color(0xFFD32F2F) else Color(0xFF388E3C)`; L23: `val icon = if (isError) Icons.Default.Error else Icons.Default.CheckCircle`; L38: `contentDescription = if (isError) "Error" else "Success",`; L69: `if (data.visuals.actionLabel == "ERROR") {`; L71: `} else if (data.visuals.actionLabel == "SUCCESS") {`; L73: `} else {`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.shape.RoundedCornerShape; 6:import androidx.compose.material.icons.Icons; 7:import androidx.compose.material.icons.filled.CheckCircle; 8:import androidx.compose.material.icons.filled.Error; 9:import androidx.compose.material3.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L22: `val backgroundColor = if (isError) Color(0xFFD32F2F) else Color(0xFF388E3C)`; L23: `val icon = if (isError) Icons.Default.Error else Icons.Default.CheckCircle`; L38: `contentDescription = if (isError) "Error" else "Success",`; L69: `if (data.visuals.actionLabel == "ERROR") {`; L71: `} else if (data.visuals.actionLabel == "SUCCESS") {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/TopNavBar.kt` (46 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** TopNavBar() [L17]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L31: `if (onBackClick != null) {`; L32: `IconButton(onClick = onBackClick) {`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.material.icons.Icons; 4:import androidx.compose.material.icons.automirrored.filled.ArrowBack; 5:import androidx.compose.material3.CenterAlignedTopAppBar; 6:import androidx.compose.material3.ExperimentalMaterial3Api; 7:import androidx.compose.material3.Icon; 8:import androidx.compose.material3.IconButton; 9:import androidx.compose.material3.MaterialTheme.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L19: `onBackClick: (() -> Unit)? = null,`; L31: `if (onBackClick != null) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/VendorBottomNavBar.kt` (62 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** VendorNavItem [class, L21]; Dashboard [object, L22]; Orders [object, L23]; Scanner [object, L24]; Analytics [object, L25]; Store [object, L26]; VendorBottomNavBar() [L30]
- **Inputs, outputs, and state:** Properties: title: String, val icon: ImageVector, val route: String) [L21], items [L34], orange [L41]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L51: `onClick = { if (currentRoute != item.route) onNavigate(item.route) },`
- **Dependencies:** Project imports: 18:import com.example.food.ui.navigation.Screen. Platform imports: 3:import androidx.compose.material.icons.Icons; 4:import androidx.compose.material.icons.filled.Analytics; 5:import androidx.compose.material.icons.filled.Dashboard; 6:import androidx.compose.material.icons.filled.ListAlt; 7:import androidx.compose.material.icons.filled.QrCodeScanner; 8:import androidx.compose.material.icons.filled.Store; 9:import androidx.compose.material3.Icon.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L51: `onClick = { if (currentRoute != item.route) onNavigate(item.route) },`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/VendorDocumentViewer.kt` (125 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** VendorDocumentViewer() [L29]
- **Inputs, outputs, and state:** Properties: context [L34], scale [L35], offset [L36], transformState [L38]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L67: `IconButton(onClick = {`; L72: `IconButton(onClick = onDismiss) {`; L103: `if (scale > 1f) {`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.gestures.rememberTransformableState; 6:import androidx.compose.foundation.gestures.transformable; 7:import androidx.compose.foundation.layout.*; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons; 10:import androidx.compose.material.icons.filled.Close.
- **Implemented vs placeholder/mock:** Explicit markers: 68: Toast.makeText(context, "Mock Document Download Started!", Toast.LENGTH_SHORT).show().
- **Edge/security notes:** Concrete edge/security evidence: L68: `Toast.makeText(context, "Mock Document Download Started!", Toast.LENGTH_SHORT).show()`; L103: `if (scale > 1f) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/VendorModerationPanel.kt` (115 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** VendorModerationPanel() [L19]; ModerationButton() [L91]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L51: `onClick = { onActionClick(VendorAction.APPROVE) }`; L57: `onClick = { onActionClick(VendorAction.REJECT) }`; L63: `onClick = { onActionClick(VendorAction.SUSPEND) }`; L77: `onClick = { onActionClick(VendorAction.REQUEST_INFO) }`; L83: `onClick = { onActionClick(VendorAction.FLAG) }`; L98: `onClick = onClick,`
- **Dependencies:** Project imports: 16:import com.example.food.domain.usecase.VendorAction. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.foundation.shape.RoundedCornerShape; 5:import androidx.compose.material.icons.Icons; 6:import androidx.compose.material.icons.filled.*; 7:import androidx.compose.material3.*; 8:import androidx.compose.runtime.Composable; 9:import androidx.compose.ui.Alignment.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L55: `icon = Icons.Default.Cancel,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/VendorStateGuard.kt` (20 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** VendorStateGuard() [L7]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L14: `when (state) {`; L18: `else -> onRestricted(state)`
- **Dependencies:** Project imports: 4:import com.example.food.ui.viewmodel.VendorUIState. Platform imports: 3:import androidx.compose.runtime.Composable.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L14: `when (state) {`; L16: `is VendorUIState.PendingReview, is VendorUIState.Verifying -> onPending()`; L18: `else -> onRestricted(state)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/components/onboarding/DiscoveryComponents.kt` (87 lines)

- **Purpose:** Reusable Compose component.
- **Key declarations:** ContextualTooltip() [L19]; FeatureDiscoveryHint() [L67]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L54: `IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.animation.*; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.filled.Close; 9:import androidx.compose.material3.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### Android `ui/navigation/`

##### `app/src/main/java/com/example/food/ui/navigation/AppNavigation.kt` (1039 lines)

- **Purpose:** Route catalog or role-aware navigation.
- **Key declarations:** AppNavigation() [L82]; create() [L253]; create() [L853]
- **Inputs, outputs, and state:** Properties: navBackStackEntry [L97], currentRoute [L98], user [L100], userRole [L101], customerBottomBarRoutes [L103], vendorBottomBarRoutes [L109], adminBottomBarRoutes [L116], route [L126], loadedUser [L127], canOpen [L128], loadedUser [L144], isOnCustomerScreen [L145]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L126: `val route = MainActivity.pendingNotificationRoute ?: return@LaunchedEffect`; L127: `val loadedUser = user ?: return@LaunchedEffect`; L133: `navController.navigate(route) {`; L144: `val loadedUser = user ?: return@LaunchedEffect`; L149: `navController.navigate(Screen.VendorDashboard.route) {`; L154: `navController.navigate(Screen.DriverDashboard.route) {`; L159: `navController.navigate(Screen.AdminDashboard.route) {`; L175: `navController.navigate(route) {`; L191: `navController.navigate(route) {`; L207: `navController.navigate(route) {`; L232: `navController.navigate(Screen.Home.route) {`; L237: `navController.navigate(Screen.Welcome.route) {`
- **Dependencies:** Project imports: 9:import com.example.food.ui.screens.*; 10:import com.example.food.ui.screens.auth.LoginScreen; 11:import com.example.food.ui.screens.auth.SignUpScreen; 12:import com.example.food.ui.screens.auth.SplashScreen; 13:import com.example.food.ui.screens.auth.WelcomeScreen; 14:import com.example.food.ui.screens.auth.ForgotPasswordScreen; 15:import com.example.food.ui.screens.auth.ResetPasswordScreen; 16:import com.example.food.ui.screens.cart.CartScreen; 17:import com.example.food.ui.screens.details.ProductDetailsScreen; 18:import com.example.food.ui.screens.home.HomeScreen; 19:import com.example.food.ui.screens.menu.MenuScreen; 20:import com.example.food.ui.screens.auth.PhoneLoginScreen; 21:import com.example.food.ui.screens.auth.OTPVerificationScreen; 22:import com.example.food.ui.screens.auth.AuthViewModel; 23:import com.example.food.ui.screens.profile.ProfileScreen; 24:import com.example.food.ui.screens.profile.ProfileEditScreen; 25:import com.example.food.ui.screens.search.SearchScreen; 26:import com.example.food.ui.screens.notifications.NotificationScreen; 27:import com.example.food.ui.screens.address.AddressScreen; 28:import com.example.food.ui.screens.address.AddressFormScreen; 29:import com.example.food.ui.screens.orders.OrderHistoryScreen; 30:import com.example.food.ui.screens.orders.OrderTrackingScreen; 31:import com.example.food.ui.viewmodel.UserViewModel; 32:import com.example.food.ui.viewmodel.MealPlanViewModel; 33:import com.example.food.ui.viewmodel.CartViewModel; 34:import com.example.food.ui.viewmodel.SearchViewModel; 35:import com.example.food.ui.viewmodel.RecommendationViewModel; 36:import com.example.food.data.repository.RecentSearchRepository; 37:import com.example.food.ui.screens.search.GlobalSearchScreen; 39:import com.example.food.ui.screens.auth.PreferencesOnboardingScreen; 40:import com.example.food.ui.screens.menu.SmartPreferenceScreen; 41:import com.example.food.ui.screens.menu.CustomPlanCreatorScreen; 42:import com.example.food.ui.screens.checkout.CheckoutScreen; 43:import com.example.food.ui.screens.cart.OrderSuccessScreen; 44:import com.example.food.ui.screens.details.MealPlanDetailsScreen; 45:import com.example.food.ui.screens.vendor.VendorDashboardScreen; 46:import com.example.food.ui.screens.vendor.VendorOrdersScreen; 47:import com.example.food.ui.screens.vendor.VendorMenuManagementScreen; 48:import com.example.food.ui.screens.vendor.VendorAnalyticsScreen; 49:import com.example.food.ui.screens.vendor.VendorStoreScreen; 50:import com.example.food.ui.screens.vendor.VendorPickupScannerScreen; 51:import com.example.food.ui.screens.vendor.VendorMenuQRScreen; 52:import com.example.food.ui.screens.menu.VendorMenuQRScannerScreen; 53:import com.example.food.ui.screens.menu.VendorMenuFromQRScreen; 54:import com.example.food.ui.screens.support.SupportTicketScreen; 55:import com.example.food.ui.screens.admin.AdminSupportDashboardScreen; 56:import com.example.food.ui.screens.feedback.FeedbackScreen; 57:import com.example.food.ui.screens.onboarding.OnboardingScreen; 58:import com.example.food.ui.viewmodel.OnboardingViewModel; 59:import com.example.food.data.datastore.OnboardingDataStore; 60:import com.example.food.ui.screens.settings.SettingsScreen; 61:import com.example.food.ui.screens.settings.NotificationSettingsScreen; 62:import com.example.food.ui.viewmodel.SettingsViewModel; 73:import com.example.food.ui.components.BottomNavBar; 74:import com.example.food.ui.screens.vendor.VendorDiscoveryScreen; 75:import com.example.food.ui.components.AdminBottomNavBar; 76:import com.example.food.ui.screens.admin.AdminAnalyticsScreen; 77:import com.example.food.ui.screens.admin.AdminControlCenterScreen; 79:import com.example.food.MainActivity. Platform imports: 3:import androidx.compose.runtime.Composable; 4:import androidx.navigation.NavHostController; 5:import androidx.navigation.NavType; 6:import androidx.navigation.compose.NavHost; 7:import androidx.navigation.compose.composable; 8:import androidx.navigation.navArgument; 38:import androidx.lifecycle.viewmodel.compose.viewModel.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L290: `onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) },`; L295: `composable(route = Screen.ForgotPassword.route) {`; L296: `ForgotPasswordScreen(`; L301: `composable(route = Screen.ResetPassword.route) { backStackEntry ->`; L303: `ResetPasswordScreen(`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/navigation/Screen.kt` (117 lines)

- **Purpose:** Route catalog or role-aware navigation.
- **Key declarations:** Screen [class, L3]; Onboarding [object, L5]; Splash [object, L6]; Welcome [object, L7]; Login [object, L8]; SignUp [object, L9]; PreferencesOnboarding [object, L10]; ForgotPassword [object, L11]; ResetPassword [object, L12]; createRoute() [L13]; PhoneLogin [object, L15]; createRoute() [L16]; OTPVerification [object, L18]; createRoute() [L19]; VendorDashboard [object, L23]; VendorOrders [object, L24]; VendorMenu [object, L25]; VendorAnalytics [object, L26]; VendorStore [object, L27]; VendorPickupScan [object, L28]; VendorPickupScanner [object, L29]; VendorMenuQR [object, L30]; createRoute() [L31]; Home [object, L35]; Menu [object, L36]; Cart [object, L37]; Checkout [object, L38]; OrderSuccess [object, L39]; createRoute() [L40]; Profile [object, L42]; ProfileEdit [object, L43]; Search [object, L44]; Notifications [object, L45]; Addresses [object, L46]; AddressAdd [object, L47]; AddressEdit [object, L48]; createRoute() [L49]; OrderHistory [object, L51]; SmartPreference [object, L52]; CustomPlanCreator [object, L53]; OrderTracking [object, L54]; createRoute() [L55]; ProductDetails [object, L59]; createRoute() [L60]; MealPlanDetails [object, L62]; createRoute() [L63]; AdminDashboard [object, L67]; AdminUserManagement [object, L68]; AdminVendorManagement [object, L69]; AdminDriverManagement [object, L70]; AdminOrderMonitoring [object, L71]; AdminOrders [object, L72]; AdminAnalytics [object, L73]; AdminReports [object, L74]; AdminSettings [object, L75]; AdminControlCenter [object, L76]; SupportTickets [object, L79]; Feedback [object, L80]; createRoute() [L81]; AdminSupportDashboard [object, L83]; Settings [object, L86]; NotificationSettings [object, L87]; VendorRegistration [object, L88]; VendorDiscovery [object, L89]; VendorStorefront [object, L90]; createRoute() [L91]; VendorFeedback [object, L93]; createRoute() [L94]; PickupQRCode [object, L96]; createRoute() [L97]; QRPayment [object, L99]; createRoute() [L100]; SmartTableScan [object, L102]; SmartTableSession [object, L103]; VendorMenuQRScanner [object, L106]; VendorMenuFromQR [object, L107]; createRoute() [L108]; DriverDashboard [object, L112]; DriverRequests [object, L113]; VendorOrderDetail [object, L114]; createRoute() [L115]
- **Inputs, outputs, and state:** Properties: route: String) [L3]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L29: `object VendorPickupScanner  : Screen("vendor_pickup_scan") // alias for nav bar`; L72: `object AdminOrders           : Screen("admin_order_monitoring_screen") // alias for nav bar`; L74: `object AdminReports          : Screen("admin_analytics_screen")         // alias for nav bar`; L75: `object AdminSettings         : Screen("admin_control_center_screen")    // alias for nav bar`; L81: `fun createRoute(orderId: String?) = if (orderId != null) "feedback_screen/$orderId" else "feedback_screen/none"`
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L11: `object ForgotPassword : Screen("forgot_password_screen")`; L12: `object ResetPassword : Screen("reset_password_screen/{token}") {`; L13: `fun createRoute(token: String) = "reset_password_screen/$token"`; L67: `object AdminDashboard        : Screen("admin_dashboard_screen")`; L81: `fun createRoute(orderId: String?) = if (orderId != null) "feedback_screen/$orderId" else "feedback_screen/none"`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/navigation/VendorFlowRouter.kt` (20 lines)

- **Purpose:** Route catalog or role-aware navigation.
- **Key declarations:** VendorFlowRouter [object, L5]; determineDestination() [L9]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L10: `return when (state) {`; L15: `is VendorUIState.Rejected -> "vendor_verification_state_screen" // Placeholder for screen logic`; L17: `else -> Screen.Home.route`
- **Dependencies:** Project imports: 3:import com.example.food.ui.viewmodel.VendorUIState. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** Explicit markers: 15: is VendorUIState.Rejected -> "vendor_verification_state_screen" // Placeholder for screen logic.
- **Edge/security notes:** Concrete edge/security evidence: L10: `return when (state) {`; L13: `is VendorUIState.Verifying,`; L17: `else -> Screen.Home.route`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/address/`

##### `app/src/main/java/com/example/food/ui/screens/address/AddressFormScreen.kt` (188 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AddressFormScreen() [L26]
- **Inputs, outputs, and state:** Properties: user [L32], addresses [L33], isLoading [L34], existingAddress [L36], label [L38], city [L39], subcity [L40], woreda [L41], kebele [L42], street [L43], landmark [L44], phoneNumber [L45]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L56: `title = if (addressId == null) "Add Address" else "Edit Address",`; L69: `onValueChange = { label = it },`; L77: `onValueChange = { city = it },`; L87: `onValueChange = { subcity = it },`; L96: `onValueChange = { woreda = it },`; L108: `onValueChange = { kebele = it },`; L117: `onValueChange = { street = it },`; L127: `onValueChange = { landmark = it },`; L135: `onValueChange = { phoneNumber = it },`; L157: `text = if (addressId == null) "Save Address" else "Update Address",`; L158: `onClick = {`; L182: `if (isLoading) {`
- **Dependencies:** Project imports: 18:import com.example.food.data.model.Address; 19:import com.example.food.ui.components.CustomTextField; 20:import com.example.food.ui.components.PrimaryButton; 21:import com.example.food.ui.components.TopNavBar; 22:import com.example.food.ui.viewmodel.AddressViewModel; 23:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.rememberScrollState; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.foundation.verticalScroll; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.*.
- **Implemented vs placeholder/mock:** Explicit markers: 70: placeholder = "Address Label (e.g. Home, Work)",; 78: placeholder = "City",; 88: placeholder = "Subcity",; 97: placeholder = "Woreda",; 109: placeholder = "Kebele",.
- **Edge/security notes:** Concrete edge/security evidence: L56: `title = if (addressId == null) "Add Address" else "Edit Address",`; L157: `text = if (addressId == null) "Save Address" else "Update Address",`; L159: `user?.userId?.let { uid ->`; L174: `addressViewModel.addAddress(uid, address)`; L182: `if (isLoading) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/address/AddressScreen.kt` (177 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AddressScreen() [L29]; AddressItem() [L88]
- **Inputs, outputs, and state:** Properties: user [L36], addresses [L37], isLoading [L38]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L36: `val user by userViewModel.user.collectAsState()`; L37: `val addresses by addressViewModel.addresses.collectAsState()`; L40: `LaunchedEffect(user) {`; L48: `onClick = onNavigateToAddAddress,`; L63: `if (isLoading && addresses.isEmpty()) {`; L67: `} else if (addresses.isEmpty()) {`; L71: `} else {`; L123: `if (address.isDefault) {`; L151: `if (address.landmark.isNotEmpty()) {`; L166: `if (!address.isDefault) {`; L167: `TextButton(onClick = onSetDefault) {`; L171: `IconButton(onClick = onDelete) {`
- **Dependencies:** Project imports: 23:import com.example.food.data.model.Address; 24:import com.example.food.ui.components.TopNavBar; 25:import com.example.food.ui.viewmodel.AddressViewModel; 26:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.lazy.LazyColumn; 7:import androidx.compose.foundation.lazy.items; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L63: `if (isLoading && addresses.isEmpty()) {`; L67: `} else if (addresses.isEmpty()) {`; L123: `if (address.isDefault) {`; L151: `if (address.landmark.isNotEmpty()) {`; L166: `if (!address.isDefault) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/admin/`

##### `app/src/main/java/com/example/food/ui/screens/admin/AdminAnalyticsScreen.kt` (240 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AdminAnalyticsScreen() [L26]; RealLineChart() [L105]; RealBarChart() [L166]; MiniStatCard() [L202]; VendorPerformanceCard() [L219]
- **Inputs, outputs, and state:** Properties: dashboardState [L29], state [L35], data [L57], avgOrder [L72], maxCount [L89], catName [L91], width [L114], height [L115], maxRevenue [L116], minRevenue [L117], entries [L119], points [L120]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L29: `val dashboardState by viewModel.dashboardState.collectAsState()`; L35: `when (val state = dashboardState) {`; L72: `val avgOrder = if (data.totalOrders > 0) data.totalRevenue / data.totalOrders else 0.0`; L88: `if (data.categoryDistribution.isNotEmpty()) {`; L94: `} else {`; L121: `val x = if (entries.size > 1) (index.toFloat() / (entries.size - 1)) * width else width / 2f`; L126: `if (points.isNotEmpty()) {`; L129: `for (i in 1 until points.size) {`
- **Dependencies:** Project imports: 4:import com.example.food.core.util.Resource; 5:import com.example.food.ui.viewmodel.AdminViewModel; 19:import com.example.food.ui.components.TopNavBar. Platform imports: 3:import androidx.lifecycle.viewmodel.compose.viewModel; 6:import androidx.compose.foundation.background; 7:import androidx.compose.foundation.layout.*; 8:import androidx.compose.foundation.lazy.LazyColumn; 9:import androidx.compose.foundation.shape.RoundedCornerShape; 10:import androidx.compose.material3.*; 11:import androidx.compose.runtime.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L72: `val avgOrder = if (data.totalOrders > 0) data.totalRevenue / data.totalOrders else 0.0`; L88: `if (data.categoryDistribution.isNotEmpty()) {`; L89: `val maxCount = data.categoryDistribution.values.maxOrNull()?.coerceAtLeast(1) ?: 1`; L121: `val x = if (entries.size > 1) (index.toFloat() / (entries.size - 1)) * width else width / 2f`; L126: `if (points.isNotEmpty()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/admin/AdminControlCenterScreen.kt` (551 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AdminControlCenterScreen() [L27]; formatTimeAgo() [L479]; formatLogTime() [L495]; SettingsSection() [L501]; ControlCenterItem() [L517]
- **Inputs, outputs, and state:** Properties: user [L33], systemConfig [L34], adminLogs [L35], abuseCount [L36], lastBackupTime [L37], showCommissionDialog [L39], showLogsDialog [L40], showAbuseDialog [L41], showPayoutsDialog [L42], showPromotionsDialog [L43], showBroadcastDialog [L44], showGeofencingDialog [L45]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L105: `ControlCenterItem("Abuse Reports", Icons.Default.ReportProblem, if (abuseCount > 0) "$abuseCount unreviewed reports" else "All reports reviewed", textColor…`; L108: `val backupText = if (lastBackupTime > 0) "Last backup: ${formatTimeAgo(lastBackupTime)}" else "Never backed up"`; L147: `if (systemConfig.maintenanceMode) Icons.Default.Build else Icons.Default.CheckCircle,`; L148: `if (systemConfig.maintenanceMode) "Currently offline" else "System is online",`; L149: `textColor = if (systemConfig.maintenanceMode) Color.Red else Color.White`; L155: `"Maintenance mode is now ${if (!systemConfig.maintenanceMode) "ENABLED" else "DISABLED"}"`; L181: `if (showCommissionDialog) {`; L230: `if (showLogsDialog) {`; L237: `if (adminLogs.isEmpty()) {`; L239: `} else {`; L268: `if (showAbuseDialog) {`; L276: `if (abuseCount == 0) {`
- **Dependencies:** Project imports: 21:import com.example.food.ui.components.TopNavBar; 22:import com.example.food.ui.viewmodel.UserViewModel; 23:import com.example.food.core.util.Resource. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.lazy.LazyColumn; 7:import androidx.compose.foundation.shape.CircleShape; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L105: `ControlCenterItem("Abuse Reports", Icons.Default.ReportProblem, if (abuseCount > 0) "$abuseCount unreviewed reports" else "All reports reviewed", textColor…`; L108: `val backupText = if (lastBackupTime > 0) "Last backup: ${formatTimeAgo(lastBackupTime)}" else "Never backed up"`; L147: `if (systemConfig.maintenanceMode) Icons.Default.Build else Icons.Default.CheckCircle,`; L148: `if (systemConfig.maintenanceMode) "Currently offline" else "System is online",`; L149: `textColor = if (systemConfig.maintenanceMode) Color.Red else Color.White`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/admin/AdminDashboardScreen.kt` (298 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AdminDashboardScreen() [L28]; QuickActionChip() [L246]; DashboardSectionCard() [L266]; MetricItem() [L292]
- **Inputs, outputs, and state:** Properties: dashboardData [L38], health [L39], snackbarHostState [L40], scope [L41], showBroadcastDialog [L42], warnings [L85], data [L120], data [L151], data [L168], broadcastMessage [L196], message [L218]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L44: `LaunchedEffect(Unit) {`; L74: `.background(if (health.errorRate < 1.0) Color(0xFF4CAF50) else Color.Red)`; L78: `if (health.errorRate < 1.0) "All Systems Operational" else "System Warning",`; L84: `IconButton(onClick = onNavigateToNotifications) {`; L85: `val warnings = if (dashboardData is Resource.Success) dashboardData.data?.systemWarnings ?: 0 else 0`; L86: `if (warnings > 0) {`; L92: `} else {`; L117: `onClick = onNavigateToVendors`; L195: `if (showBroadcastDialog) {`; L220: `if (message.isNotBlank()) {`; L222: `if (result is Resource.Success) {`; L224: `} else if (result is Resource.Error) {`
- **Dependencies:** Project imports: 22:import com.example.food.core.util.Resource; 23:import com.example.food.data.model.*; 24:import com.example.food.ui.viewmodel.AdminViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.lazy.LazyColumn; 7:import androidx.compose.foundation.shape.CircleShape; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L45: `viewModel.fetchUsers(role = UserRole.VENDOR)`; L74: `.background(if (health.errorRate < 1.0) Color(0xFF4CAF50) else Color.Red)`; L78: `if (health.errorRate < 1.0) "All Systems Operational" else "System Warning",`; L85: `val warnings = if (dashboardData is Resource.Success) dashboardData.data?.systemWarnings ?: 0 else 0`; L86: `if (warnings > 0) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/admin/AdminOrderMonitoringScreen.kt` (189 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AdminOrderMonitoringScreen() [L27]; AdminOrderCard() [L89]; OrderStatusBadge() [L142]; OrderTypeBadge() [L170]
- **Inputs, outputs, and state:** Properties: dashboardData [L30], orders [L71], color [L143], color [L171]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L30: `val dashboardData by viewModel.dashboardState.collectAsState()`; L61: `when (dashboardData) {`; L72: `if (orders.isEmpty()) {`; L74: `} else {`; L143: `val color = when (status) {`; L171: `val color = when (type) {`
- **Dependencies:** Project imports: 21:import com.example.food.core.util.Resource; 22:import com.example.food.data.model.*; 23:import com.example.food.ui.components.TopNavBar; 24:import com.example.food.ui.viewmodel.AdminViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.History.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L71: `val orders = dashboardData.data?.recentOrders ?: emptyList()`; L72: `if (orders.isEmpty()) {`; L102: `Icon(imageVector = Icons.Default.Receipt, contentDescription = null, tint = Color(0xFFF16B24), modifier = Modifier.size(16.dp))`; L118: `Text(text = order.customerName.ifEmpty { order.customerId.take(8) }, color = Color.White, fontSize = 12.sp)`; L129: `Icon(imageVector = Icons.Default.History, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(12.dp))`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/admin/AdminSupportDashboardScreen.kt` (419 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AdminSupportDashboardScreen() [L29]; TicketsTab() [L85]; AdminTicketDetailsDialog() [L166]; FeedbackTab() [L310]; AdminFeedbackItem() [L338]; AdminTicketItem() [L374]
- **Inputs, outputs, and state:** Properties: user [L35], ticketsState [L36], platformFeedbackState [L37], selectedTab [L39], tabs [L40], selectedStatusFilter [L90], selectedTicket [L91], state [L113], tickets [L123], filteredTickets [L124], currentTicket [L150], responsesState [L173]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L76: `when (selectedTab) {`; L113: `when (val state = ticketsState) {`; L124: `val filteredTickets = if (selectedStatusFilter == null) tickets else tickets.filter { it.status == selectedStatusFilter }`; L126: `if (filteredTickets.isEmpty()) {`; L130: `} else {`; L149: `if (selectedTicket != null) {`; L224: `when (val state = responsesState) {`; L233: `if (responses.isEmpty()) {`; L235: `} else {`; L244: `horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start`; L248: `containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer`; L282: `val u = user ?: return@Button`
- **Dependencies:** Project imports: 16:import com.example.food.core.util.Resource; 17:import com.example.food.data.model.SupportTicket; 18:import com.example.food.data.model.TicketStatus; 19:import com.example.food.ui.viewmodel.SupportViewModel; 20:import com.example.food.ui.viewmodel.UserViewModel; 24:import com.example.food.ui.viewmodel.FeedbackViewModel; 25:import com.example.food.data.model.Feedback. Platform imports: 3:import androidx.compose.foundation.clickable; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.automirrored.filled.ArrowBack; 9:import androidx.compose.material3.*.
- **Implemented vs placeholder/mock:** Explicit markers: 276: placeholder = { Text("Type an answer...") },.
- **Edge/security notes:** Concrete edge/security evidence: L124: `val filteredTickets = if (selectedStatusFilter == null) tickets else tickets.filter { it.status == selectedStatusFilter }`; L126: `if (filteredTickets.isEmpty()) {`; L149: `if (selectedTicket != null) {`; L233: `if (responses.isEmpty()) {`; L244: `horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/admin/DriverManagementScreen.kt` (223 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** DriverManagementScreen() [L29]; DriverApprovalCard() [L117]
- **Inputs, outputs, and state:** Properties: driversState [L32], snackbarHostState [L33], coroutineScope [L34], drivers [L79], message [L91], status [L121], isApproved [L122], isSuspended [L123]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L69: `when (driversState) {`; L80: `if (drivers.isEmpty()) {`; L84: `} else {`; L91: `val message = when (result) {`; L92: `is Resource.Success -> if (action == VendorAction.APPROVE) {`; L94: `} else {`; L146: `color = when {`; L149: `else -> Color(0xFFFFA000).copy(alpha = 0.2f)`; L155: `color = when {`; L158: `else -> Color(0xFFFFA000)`; L172: `if (!isApproved) {`; L185: `if (!isSuspended && !isApproved) {`
- **Dependencies:** Project imports: 22:import com.example.food.core.util.Resource; 23:import com.example.food.data.model.*; 24:import com.example.food.domain.usecase.VendorAction; 25:import com.example.food.ui.viewmodel.AdminViewModel. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.foundation.lazy.LazyColumn; 5:import androidx.compose.foundation.lazy.items; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.filled.Check; 9:import androidx.compose.material.icons.filled.Close.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L80: `if (drivers.isEmpty()) {`; L90: `viewModel.updateDriverStatus(driver.uid, action) { result ->`; L92: `is Resource.Success -> if (action == VendorAction.APPROVE) {`; L137: `Icon(Icons.Default.LocalShipping, contentDescription = null, tint = Color(0xFFF16B24), modifier = Modifier.size(24.dp))`; L140: `Text(text = driver.name.ifEmpty { "Driver" }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/admin/UserManagementScreen.kt` (161 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** UserManagementScreen() [L30]; UserCard() [L118]
- **Inputs, outputs, and state:** Properties: usersState [L34], searchQuery [L35], selectedRole [L36], users [L104]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L34: `val usersState by viewModel.usersState.collectAsState()`; L38: `LaunchedEffect(Unit) {`; L55: `onValueChange = {`; L68: `onClick = {`; L76: `onClick = {`; L84: `onClick = {`; L94: `when (usersState) {`; L153: `if (!user.isActive) {`
- **Dependencies:** Project imports: 23:import com.example.food.core.util.Resource; 24:import com.example.food.data.model.*; 25:import com.example.food.ui.components.CustomTextField; 26:import com.example.food.ui.components.TopNavBar; 27:import com.example.food.ui.viewmodel.AdminViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.foundation.shape.CircleShape; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** Explicit markers: 59: placeholder = "Search by name or email...",.
- **Edge/security notes:** Concrete edge/security evidence: L36: `var selectedRole by remember { mutableStateOf<UserRole?>(null) }`; L57: `viewModel.fetchUsers(it, selectedRole)`; L67: `selected = selectedRole == null,`; L69: `selectedRole = null`; L75: `selected = selectedRole == UserRole.CUSTOMER,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/admin/VendorManagementScreen.kt` (237 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorManagementScreen() [L28]; VendorApprovalCard() [L110]; StatusChip() [L205]; EmptyState() [L227]
- **Inputs, outputs, and state:** Properties: applicationsState [L31], selectedApplication [L32], applications [L87], user [L115], vendor [L116], status [L117], color [L206]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L34: `LaunchedEffect(Unit) {`; L38: `if (selectedApplication != null) {`; L47: `} else {`; L77: `when (applicationsState) {`; L88: `if (applications.isEmpty()) {`; L90: `} else {`; L143: `if (vendor != null) {`; L163: `if (status == VerificationStatus.PENDING_REVIEW || status == VerificationStatus.PENDING || status == VerificationStatus.REJECTED) {`; L165: `onClick = { onAction(VendorAction.APPROVE) },`; L176: `if (status == VerificationStatus.PENDING_REVIEW || status == VerificationStatus.PENDING || status == VerificationStatus.VERIFYING) {`; L188: `if (status == VerificationStatus.ACTIVE || status == VerificationStatus.APPROVED || status == VerificationStatus.VERIFIED) {`; L206: `val color = when(status) {`
- **Dependencies:** Project imports: 21:import com.example.food.core.util.Resource; 22:import com.example.food.data.model.*; 23:import com.example.food.domain.usecase.VendorAction; 24:import com.example.food.ui.components.TopNavBar; 25:import com.example.food.ui.viewmodel.AdminViewModel. Platform imports: 3:import androidx.compose.foundation.clickable; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.Check.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L35: `viewModel.fetchUsers(role = UserRole.VENDOR)`; L38: `if (selectedApplication != null) {`; L44: `viewModel.fetchUsers(role = UserRole.VENDOR)`; L176: `if (status == VerificationStatus.PENDING_REVIEW || status == VerificationStatus.PENDING || status == VerificationStatus.VERIFYING) {`; L207: `VerificationStatus.PENDING_REVIEW, VerificationStatus.PENDING, VerificationStatus.VERIFYING -> Color(0xFFFF9800)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/admin/VendorVerificationDetailScreen.kt` (321 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorVerificationDetailScreen() [L31]; DocumentRowItem() [L267]; FinancialRowItem() [L304]
- **Inputs, outputs, and state:** Properties: context [L36], scope [L37], scrollState [L38], activeDocTitle [L40], activeDocUrl [L41], vendor [L43], user [L44], lat [L116], lng [L117], gmmIntentUri [L122], mapIntent [L123], info [L175]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L43: `val vendor = application.vendor ?: return`; L89: `onClick = {},`; L125: `try {`; L127: `} catch (e: Exception) {`; L179: `onClick = {`; L187: `onClick = {`; L195: `onClick = {`; L244: `onActionClick = { action ->`; L253: `if (activeDocTitle != null && activeDocUrl != null) {`
- **Dependencies:** Project imports: 22:import com.example.food.core.util.Resource; 23:import com.example.food.data.model.VendorApplication; 24:import com.example.food.ui.components.TopNavBar; 25:import com.example.food.ui.components.VendorDocumentViewer; 26:import com.example.food.ui.components.VendorModerationPanel; 27:import com.example.food.ui.viewmodel.AdminViewModel. Platform imports: 6:import androidx.compose.foundation.clickable; 7:import androidx.compose.foundation.layout.*; 8:import androidx.compose.foundation.rememberScrollState; 9:import androidx.compose.foundation.shape.RoundedCornerShape; 10:import androidx.compose.foundation.verticalScroll; 11:import androidx.compose.material.icons.Icons; 12:import androidx.compose.material.icons.filled.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L40: `var activeDocTitle by remember { mutableStateOf<String?>(null) }`; L41: `var activeDocUrl by remember { mutableStateOf<String?>(null) }`; L127: `} catch (e: Exception) {`; L253: `if (activeDocTitle != null && activeDocUrl != null) {`; L258: `activeDocTitle = null`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/auth/`

##### `app/src/main/java/com/example/food/ui/screens/auth/AuthState.kt` (8 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AuthState [interface, L3]; Idle [object, L4]; Loading [object, L5]; Success [class, L6]; Error [class, L7]
- **Inputs, outputs, and state:** Properties: userId: String, val displayName: String?) : AuthState [L6], message: String) : AuthState [L7]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. No Firebase/navigation/network/DataStore/Flow/Compose import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L3: `sealed interface AuthState {`; L4: `data object Idle : AuthState`; L5: `data object Loading : AuthState`; L6: `data class Success(val userId: String, val displayName: String?) : AuthState`; L7: `data class Error(val message: String) : AuthState`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/AuthViewModel.kt` (344 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AdvancedAuthState [class, L25]; Idle [object, L26]; Loading [object, L27]; Success [class, L28]; Error [class, L29]; RecoverySent [class, L30]; PhoneAuthState [class, L33]; Idle [object, L34]; Loading [object, L35]; CodeSent [class, L36]; Verified [object, L37]; Error [class, L38]; AuthViewModel [class, L41]; onEmailChanged() [L58]; onPasswordChanged() [L62]; onFullNameChanged() [L66]; onConfirmPasswordChanged() [L70]; clearValidationErrors() [L74]; login() [L87]; register() [L110]; requestPasswordReset() [L127]; resetPassword() [L139]; sendOtp() [L154]; resendOtp() [L174]; verifyOtp() [L192]; linkPhoneWithCredential() [L201]; verifyPhoneWithCredential() [L219]; formatEthiopianPhone() [L238]; signInWithGoogle() [L251]; logout() [L307]; logoutAllDevices() [L317]; isRateLimited() [L327]; resetState() [L340]
- **Inputs, outputs, and state:** Properties: userId: String, val role: UserRole) : AdvancedAuthState() [L28], message: String) : AdvancedAuthState() [L29], message: String) : AdvancedAuthState() [L30], verificationId: String, val resendToken: com.google.firebase.auth. [L36], message: String) : PhoneAuthState() [L38], authUseCase [L43], _emailError [L46], emailError: StateFlow<String?> [L47], _passwordError [L49], passwordError: StateFlow<String?> [L50], _fullNameError [L52], fullNameError: StateFlow<String?> [L53], _confirmPasswordError [L55], confirmPasswordError: StateFlow<String?> [L56], _authState [L81], authState: StateFlow<AdvancedAuthState> [L82], _phoneAuthState [L151], phoneAuthState: StateFlow<PhoneAuthState> [L152], phoneAuthService [L158], phoneAuthService [L178], authResult [L274], authResult [L289]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L71: `_confirmPasswordError.value = if (confirm != password) "Passwords do not match" else null`; L88: `if (isRateLimited()) return`; L92: `when (resource) {`; L113: `when (resource) {`; L130: `when (resource) {`; L142: `when (resource) {`; L194: `if (isLinking) {`; L196: `} else {`; L205: `when (resource) {`; L223: `when (resource) {`; L274: `val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()`; L289: `val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()`
- **Dependencies:** Project imports: 3:import com.example.food.data.remote.FCMTokenManager; 9:import com.example.food.core.util.Resource; 10:import com.example.food.core.error.ValidationMapper; 11:import com.example.food.data.model.*; 12:import com.example.food.domain.usecase.AuthUseCase. Platform imports: 15:import com.google.firebase.auth.GoogleAuthProvider; 16:import com.google.firebase.auth.FirebaseAuth; 19:import kotlinx.coroutines.flow.MutableStateFlow; 20:import kotlinx.coroutines.flow.StateFlow; 21:import kotlinx.coroutines.flow.asStateFlow; 22:import kotlinx.coroutines.launch; 23:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L49: `private val _passwordError = MutableStateFlow<String?>(null)`; L50: `val passwordError: StateFlow<String?> = _passwordError.asStateFlow()`; L55: `private val _confirmPasswordError = MutableStateFlow<String?>(null)`; L56: `val confirmPasswordError: StateFlow<String?> = _confirmPasswordError.asStateFlow()`; L62: `fun onPasswordChanged(password: String) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/ForgotPasswordScreen.kt` (97 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** ForgotPasswordScreen() [L21]
- **Inputs, outputs, and state:** Properties: email [L25], authState [L26]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L26: `val authState by authViewModel.authState.collectAsState()`; L59: `onValueChange = { email = it },`; L68: `onClick = { authViewModel.requestPasswordReset(email) },`; L75: `when (authState) {`; L93: `else -> {}`
- **Dependencies:** Project imports: 16:import com.example.food.ui.components.CustomTextField; 17:import com.example.food.ui.components.PrimaryButton; 18:import com.example.food.ui.components.TopNavBar. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.material.icons.Icons; 6:import androidx.compose.material.icons.filled.Email; 7:import androidx.compose.material3.*; 8:import androidx.compose.runtime.*; 9:import androidx.compose.ui.Alignment.
- **Implemented vs placeholder/mock:** Explicit markers: 60: placeholder = "Email Address",.
- **Edge/security notes:** Concrete edge/security evidence: L21: `fun ForgotPasswordScreen(`; L23: `authViewModel: AuthViewModel = viewModel()`; L33: `TopNavBar(title = "Forgot Password", onBackClick = onNavigateBack)`; L42: `text = "Recover your password",`; L68: `onClick = { authViewModel.requestPasswordReset(email) },`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/LoginScreen.kt` (221 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** LoginScreen() [L30]
- **Inputs, outputs, and state:** Properties: authState [L37], emailError [L38], passwordError [L39], snackbarHostState [L41], email [L60], password [L61], passwordVisible [L62], image [L121], context [L153]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L43: `LaunchedEffect(Unit) {`; L47: `LaunchedEffect(authState) {`; L48: `if (authState is AdvancedAuthState.Success) {`; L51: `} else if (authState is AdvancedAuthState.Error) {`; L98: `onValueChange = {`; L111: `onValueChange = {`; L117: `visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),`; L121: `val image = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff`; L122: `IconButton(onClick = { passwordVisible = !passwordVisible }) {`; L145: `onClick = { viewModel.login(email, password) },`; L155: `onClick = { viewModel.signInWithGoogle(context) },`; L164: `imageVector = Icons.Default.AccountCircle, // Placeholder for Google Icon`
- **Dependencies:** Project imports: 24:import com.example.food.ui.components.CustomTextField; 25:import com.example.food.ui.components.PrimaryButton; 26:import com.example.food.ui.components.TopNavBar; 27:import com.example.food.ui.components.AppSnackbarHost. Platform imports: 3:import androidx.compose.foundation.BorderStroke; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.clickable; 6:import androidx.compose.foundation.layout.*; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.foundation.text.KeyboardOptions; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** Explicit markers: 102: placeholder = "Email Address",; 115: placeholder = "Password",; 164: imageVector = Icons.Default.AccountCircle, // Placeholder for Google Icon.
- **Edge/security notes:** Concrete edge/security evidence: L33: `onNavigateToForgotPassword: () -> Unit,`; L39: `val passwordError by viewModel.passwordError.collectAsState()`; L61: `var password by remember { mutableStateOf("") }`; L62: `var passwordVisible by remember { mutableStateOf(false) }`; L110: `value = password,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/OTPVerificationScreen.kt` (151 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** OTPVerificationScreen() [L27]
- **Inputs, outputs, and state:** Properties: otpCode [L34], phoneState [L35], authState [L36], context [L37], timer [L39], canResend [L40], currentState [L110], currentState [L131], currentState [L140]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L42: `LaunchedEffect(timer) {`; L43: `if (timer > 0) {`; L46: `} else {`; L52: `if (authState is AdvancedAuthState.Success && !isLinking) {`; L55: `if (phoneState is PhoneAuthState.Verified && isLinking) {`; L91: `onValueChange = { if (it.length <= 6) otpCode = it },`; L104: `if (canResend) {`; L111: `if (currentState is PhoneAuthState.CodeSent) {`; L118: `} else {`; L129: `text = if (phoneState is PhoneAuthState.Loading) "Verifying..." else "Verify",`; L132: `if (currentState is PhoneAuthState.CodeSent && otpCode.length == 6) {`; L141: `if (currentState is PhoneAuthState.Error) {`
- **Dependencies:** Project imports: 20:import com.example.food.ui.components.CustomTextField; 21:import com.example.food.ui.components.PrimaryButton; 22:import com.example.food.ui.components.TopNavBar. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.text.KeyboardOptions; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.filled.Lock; 9:import androidx.compose.material3.*.
- **Implemented vs placeholder/mock:** Explicit markers: 92: placeholder = "******",.
- **Edge/security notes:** Concrete edge/security evidence: L65: `TopNavBar(title = "Verify OTP", onBackClick = onNavigateBack)`; L94: `keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)`; L112: `viewModel.resendOtp(context as Activity, phoneNumber, currentState.resendToken)`; L129: `text = if (phoneState is PhoneAuthState.Loading) "Verifying..." else "Verify",`; L133: `viewModel.verifyOtp(currentState.verificationId, otpCode, isLinking)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/PhoneLoginScreen.kt` (101 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** PhoneLoginScreen() [L25]
- **Inputs, outputs, and state:** Properties: phoneNumber [L31], phoneState [L32], context [L33]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L32: `val phoneState by viewModel.phoneAuthState.collectAsState()`; L35: `LaunchedEffect(phoneState) {`; L36: `if (phoneState is PhoneAuthState.CodeSent) {`; L46: `TopNavBar(title = if (isLinking) "Link Phone" else "Phone Login", onBackClick = onNavigateBack)`; L56: `text = if (isLinking) "Link Your Number" else "Enter Phone Number",`; L72: `onValueChange = { phoneNumber = it },`; L81: `text = if (phoneState is PhoneAuthState.Loading) "Sending..." else "Send Code",`; L82: `onClick = {`; L83: `if (phoneNumber.isNotEmpty()) {`; L91: `if (phoneState is PhoneAuthState.Error) {`
- **Dependencies:** Project imports: 19:import com.example.food.ui.components.CustomTextField; 20:import com.example.food.ui.components.PrimaryButton; 21:import com.example.food.ui.components.TopNavBar. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.text.KeyboardOptions; 6:import androidx.compose.material.icons.Icons; 7:import androidx.compose.material.icons.filled.Phone; 8:import androidx.compose.material3.*; 9:import androidx.compose.runtime.*.
- **Implemented vs placeholder/mock:** Explicit markers: 73: placeholder = "09xxxxxxxx or 07xxxxxxxx",.
- **Edge/security notes:** Concrete edge/security evidence: L29: `viewModel: AuthViewModel = viewModel()`; L32: `val phoneState by viewModel.phoneAuthState.collectAsState()`; L36: `if (phoneState is PhoneAuthState.CodeSent) {`; L81: `text = if (phoneState is PhoneAuthState.Loading) "Sending..." else "Send Code",`; L87: `enabled = phoneNumber.length >= 9 && phoneState !is PhoneAuthState.Loading,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/PreferencesOnboardingScreen.kt` (117 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** PreferencesOnboardingScreen() [L15]
- **Inputs, outputs, and state:** Properties: selectedGoals [L18], selectedDiets [L19], goals [L21], diets [L22]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L62: `selectedGoals = if (isSelected) selectedGoals + goal else selectedGoals - goal`; L68: `if (rowItems.size < 2) {`; L95: `selectedDiets = if (isSelected) selectedDiets + diet else selectedDiets - diet`; L100: `if (rowItems.size < 2) {`; L111: `onClick = { onComplete(selectedGoals.toList(), selectedDiets.toList()) },`
- **Dependencies:** Project imports: 11:import com.example.food.ui.components.PreferenceChip; 12:import com.example.food.ui.components.PrimaryButton. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.material3.MaterialTheme; 5:import androidx.compose.material3.Text; 6:import androidx.compose.runtime.*; 7:import androidx.compose.ui.Modifier; 8:import androidx.compose.ui.text.font.FontWeight; 9:import androidx.compose.ui.unit.dp.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L62: `selectedGoals = if (isSelected) selectedGoals + goal else selectedGoals - goal`; L68: `if (rowItems.size < 2) {`; L95: `selectedDiets = if (isSelected) selectedDiets + diet else selectedDiets - diet`; L100: `if (rowItems.size < 2) {`; L112: `enabled = selectedGoals.isNotEmpty() || selectedDiets.isNotEmpty()`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/ResetPasswordScreen.kt` (115 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** ResetPasswordScreen() [L21]
- **Inputs, outputs, and state:** Properties: newPassword [L26], confirmPassword [L27], authState [L28]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L28: `val authState by authViewModel.authState.collectAsState()`; L61: `onValueChange = { newPassword = it },`; L71: `onValueChange = { confirmPassword = it },`; L81: `onClick = { authViewModel.resetPassword(token, newPassword) },`; L88: `when (authState) {`; L99: `TextButton(onClick = onNavigateToLogin) {`; L111: `else -> {}`
- **Dependencies:** Project imports: 16:import com.example.food.ui.components.CustomTextField; 17:import com.example.food.ui.components.PrimaryButton; 18:import com.example.food.ui.components.TopNavBar. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.material.icons.Icons; 6:import androidx.compose.material.icons.filled.Lock; 7:import androidx.compose.material3.*; 8:import androidx.compose.runtime.*; 9:import androidx.compose.ui.Alignment.
- **Implemented vs placeholder/mock:** Explicit markers: 62: placeholder = "New Password",; 72: placeholder = "Confirm Password",.
- **Edge/security notes:** Concrete edge/security evidence: L21: `fun ResetPasswordScreen(`; L26: `var newPassword by remember { mutableStateOf("") }`; L27: `var confirmPassword by remember { mutableStateOf("") }`; L35: `TopNavBar(title = "Reset Password")`; L44: `text = "Set new password",`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/SignUpScreen.kt` (265 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** SignUpScreen() [L31]; RoleTab() [L248]
- **Inputs, outputs, and state:** Properties: authState [L36], selectedRole [L37], emailError [L39], passwordError [L40], fullNameError [L41], confirmPasswordError [L42], fullName [L54], email [L55], password [L56], confirmPassword [L57], passwordVisible [L58], confirmPasswordVisible [L59]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L44: `LaunchedEffect(Unit) {`; L48: `LaunchedEffect(authState) {`; L49: `if (authState is AdvancedAuthState.Success) {`; L104: `onClick = { selectedRole = UserRole.CUSTOMER },`; L153: `if (confirmPassword.isNotEmpty()) {`; L159: `visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),`; L163: `val image = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff`; L179: `visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),`; L183: `val image = if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff`; L221: `if (authState is AdvancedAuthState.Error) {`; L253: `color = if (isSelected) Color(0xFFF16B24) else Color.Transparent,`; L259: `color = if (isSelected) Color.White else Color.Gray,`
- **Dependencies:** Project imports: 25:import com.example.food.data.model.UserRole; 26:import com.example.food.ui.components.CustomTextField; 27:import com.example.food.ui.components.PrimaryButton; 28:import com.example.food.ui.components.TopNavBar. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.rememberScrollState; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.foundation.text.KeyboardOptions; 9:import androidx.compose.foundation.verticalScroll.
- **Implemented vs placeholder/mock:** Explicit markers: 129: placeholder = "Full Name",; 141: placeholder = "Email Address",; 157: placeholder = "Password",; 177: placeholder = "Confirm Password",.
- **Edge/security notes:** Concrete edge/security evidence: L40: `val passwordError by viewModel.passwordError.collectAsState()`; L42: `val confirmPasswordError by viewModel.confirmPasswordError.collectAsState()`; L56: `var password by remember { mutableStateOf("") }`; L57: `var confirmPassword by remember { mutableStateOf("") }`; L58: `var passwordVisible by remember { mutableStateOf(false) }`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/SplashScreen.kt` (56 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** SplashScreen() [L20]
- **Inputs, outputs, and state:** Properties: context [L25], onboardingDataStore [L26], completed [L31]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L28: `LaunchedEffect(key1 = true) {`; L29: `delay(2000L) // 2 second delay for splash`; L32: `if (!completed) {`; L34: `} else if (FirebaseAuth.getInstance().currentUser != null) {`; L36: `} else {`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.Box; 5:import androidx.compose.foundation.layout.fillMaxSize; 6:import androidx.compose.material3.MaterialTheme; 7:import androidx.compose.material3.Text; 8:import androidx.compose.runtime.Composable; 9:import androidx.compose.runtime.LaunchedEffect.
- **Implemented vs placeholder/mock:** Explicit markers: 47: // Placeholder for Logo, using stylized text for now.
- **Edge/security notes:** Concrete edge/security evidence: L32: `if (!completed) {`; L34: `} else if (FirebaseAuth.getInstance().currentUser != null) {`; L36: `} else {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/auth/WelcomeScreen.kt` (135 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** WelcomeScreen() [L32]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L93: `onClick = onNavigateToLogin,`; L101: `onClick = onNavigateToSignUp,`; L122: `onClick = onNavigateToPhone,`
- **Dependencies:** Project imports: 29:import com.example.food.ui.components.PrimaryButton. Platform imports: 3:import androidx.compose.foundation.BorderStroke; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.layout.Arrangement; 6:import androidx.compose.foundation.layout.Box; 7:import androidx.compose.foundation.layout.Column; 8:import androidx.compose.foundation.layout.Spacer; 9:import androidx.compose.foundation.layout.fillMaxSize.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### Android `ui/screens/cart/`

##### `app/src/main/java/com/example/food/ui/screens/cart/CartScreen.kt` (392 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** CartScreen() [L34]; CartItemCard() [L183]; ReceiptRow() [L317]; ComboRecommendationCard() [L339]
- **Inputs, outputs, and state:** Properties: cartState [L39], suggestionsState [L40], userViewModel: com.example.food.ui.viewmodel.UserViewModel [L41], user [L43], colorScheme [L44], cartMeals [L47], suggestions [L132], dummyMeal [L148], colorScheme [L192], colorScheme [L318], colorScheme [L343]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L48: `if (cartMeals.isNotEmpty()) {`; L60: `if (cartState.meals.isEmpty() && cartState.mealPlans.isEmpty()) {`; L84: `} else {`; L131: `if (suggestionsState is RecommendationState.CartSuggestionsLoaded) {`; L134: `if (suggestions.isNotEmpty()) {`; L208: `if (imageUrl.isNotEmpty()) {`; L217: `} else {`; L325: `fontSize = if (isTotal) 18.sp else 14.sp,`; L326: `fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Medium,`; L327: `color = if (isTotal) colorScheme.onBackground else colorScheme.onSurfaceVariant`; L331: `fontSize = if (isTotal) 18.sp else 14.sp,`; L332: `fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Medium,`
- **Dependencies:** Project imports: 26:import com.example.food.ui.components.PrimaryButton; 27:import com.example.food.ui.components.TopNavBar; 28:import com.example.food.ui.viewmodel.CartViewModel; 29:import com.example.food.ui.viewmodel.RecommendationViewModel; 30:import com.example.food.ui.viewmodel.RecommendationState; 31:import com.example.food.domain.model.ScoredMealResponse. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.foundation.shape.CircleShape; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L48: `if (cartMeals.isNotEmpty()) {`; L60: `if (cartState.meals.isEmpty() && cartState.mealPlans.isEmpty()) {`; L131: `if (suggestionsState is RecommendationState.CartSuggestionsLoaded) {`; L134: `if (suggestions.isNotEmpty()) {`; L208: `if (imageUrl.isNotEmpty()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/cart/CheckoutScreen.kt` (429 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** CheckoutScreen() [L38]; openCheckoutInBrowser() [L349]; CheckoutOptionCard() [L367]; SummaryRow() [L388]; PaymentMethodChip() [L414]
- **Inputs, outputs, and state:** Properties: user [L47], cartState [L48], pointsBalance [L49], scope [L50], snackbarHostState [L51], context [L52], pointsToRedeem [L54], rewardDiscount [L55], selectedOrderType [L57], deliveryFee [L58], takeawayFee [L59], subtotal [L60]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L58: `val deliveryFee = if (selectedOrderType == OrderType.DELIVERY) 50.0 else 0.0`; L59: `val takeawayFee = if (selectedOrderType == OrderType.TAKEAWAY) 20.0 else 0.0`; L75: `if (paymentState is PaymentState.CheckoutReady &&`; L85: `when (paymentState) {`; L92: `if (pointsToRedeem > 0) {`; L104: `else -> {}`; L130: `val label = when (type) {`; L134: `else -> type.name`; L140: `color = if (selectedOrderType == type) Color(0xFFF16B24) else Color(0xFF1A1A1A),`; L141: `border = if (selectedOrderType != type)`; L143: `else null`; L287: `repeat(qty) { allMealIds.add(meal.id) }`
- **Dependencies:** Project imports: 24:import com.example.food.core.util.Resource; 25:import com.example.food.ui.components.PrimaryButton; 26:import com.example.food.ui.components.TopNavBar; 27:import com.example.food.data.model.*; 28:import com.example.food.ui.viewmodel.PaymentViewModel; 29:import com.example.food.ui.viewmodel.PaymentState; 30:import com.example.food.ui.viewmodel.CartViewModel; 31:import com.example.food.ui.viewmodel.OrderViewModel; 32:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 6:import androidx.compose.foundation.background; 7:import androidx.compose.foundation.clickable; 8:import androidx.compose.foundation.layout.*; 9:import androidx.compose.foundation.rememberScrollState; 10:import androidx.compose.foundation.shape.RoundedCornerShape; 11:import androidx.compose.foundation.verticalScroll; 12:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L79: `paymentViewModel.verifyPayment()`; L261: `is PaymentState.Verifying -> "Verifying Payment..."`; L267: `&& paymentState !is PaymentState.Verifying`; L278: `paymentViewModel.verifyPayment()`; L325: `onClick = { paymentViewModel.verifyPayment() },`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/cart/OrderSuccessScreen.kt` (65 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** OrderSuccessScreen() [L16]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L50: `onClick = { onTrackOrder(orderId) },`; L56: `onClick = onGoToHome,`; L61: `TextButton(onClick = onViewOrders) {`
- **Dependencies:** Project imports: 13:import com.example.food.ui.components.PrimaryButton. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.material.icons.Icons; 5:import androidx.compose.material.icons.filled.CheckCircle; 6:import androidx.compose.material3.*; 7:import androidx.compose.runtime.Composable; 8:import androidx.compose.ui.Alignment; 9:import androidx.compose.ui.Modifier.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L29: `contentDescription = null,`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/checkout/`

##### `app/src/main/java/com/example/food/ui/screens/checkout/CheckoutScreen.kt` (576 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** CheckoutScreen() [L38]; RewardSection() [L306]; OrderSummarySection() [L327]; SummaryRow() [L353]; DeliverySection() [L364]; TakeawaySection() [L485]; DineInSection() [L500]; PaymentMethodSection() [L525]; PaymentChip() [L538]; CheckoutBottomBar() [L548]; openCheckoutInBrowser() [L568]
- **Inputs, outputs, and state:** Properties: context [L50], user [L51], cartState [L52], uiState [L53], smartTableState [L54], isPlacingOrder [L55], paymentState [L56], pointsBalance [L57], locationState [L58], scope [L60], snackbarHostState [L61], locationPermissionLauncher [L63]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L69: `if (fineLocation || coarseLocation) {`; L71: `} else {`; L83: `if (locationState.address.isNotEmpty()) {`; L135: `if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {`; L136: `if (paymentState is PaymentState.CheckoutReady && com.example.food.MainActivity.pendingPaymentReturn) {`; L147: `when (paymentState) {`; L152: `if (checkoutViewModel.pointsToRedeem > 0) {`; L163: `else -> {}`; L169: `if (cartVendorId.isNotEmpty()) {`; L204: `val currentUser = user ?: return@CheckoutBottomBar`; L208: `cartState.meals.forEach { pair -> repeat(pair.second) { allMealIds.add(pair.first.id) } }`; L228: `deliveryInfo = if (uiState.orderType == OrderType.DELIVERY) uiState.deliveryInfo else null,`
- **Dependencies:** Project imports: 23:import com.example.food.core.util.Resource; 24:import com.example.food.data.model.*; 25:import com.example.food.domain.delivery.EtaCalculator; 26:import com.example.food.ui.components.OrderTypeSelector; 27:import com.example.food.ui.viewmodel.*. Platform imports: 6:import androidx.compose.animation.*; 7:import androidx.compose.foundation.background; 8:import androidx.compose.foundation.clickable; 9:import androidx.compose.foundation.layout.*; 10:import androidx.compose.foundation.lazy.LazyColumn; 11:import androidx.compose.foundation.shape.RoundedCornerShape; 12:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** Explicit markers: 517: placeholder = { Text("12:30 PM") },.
- **Edge/security notes:** Concrete edge/security evidence: L63: `val locationPermissionLauncher = rememberLauncherForActivityResult(`; L64: `contract = ActivityResultContracts.RequestMultiplePermissions()`; L65: `) { permissions ->`; L138: `paymentViewModel.verifyPayment()`; L201: `isLoading = isPlacingOrder || paymentState is PaymentState.Loading || paymentState is PaymentState.Verifying,`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/details/`

##### `app/src/main/java/com/example/food/ui/screens/details/MealPlanDetailsScreen.kt` (290 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** MealPlanDetailsScreen() [L34]; StatItem() [L257]; MealDetailItem() [L266]
- **Inputs, outputs, and state:** Properties: selectedPlanState [L43], mealsState [L44], user [L45], generatedCodeResource [L46], allAvailableMeals [L48], selectedDay [L49], showCodeDialog [L50], state [L91], plan [L103], isOwner [L104], totalMealsCount [L154], isSelected [L172]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L56: `if (showCodeDialog && generatedCodeResource is Resource.Success) {`; L63: `Text("Share this code with friends! You'll earn 10 points when they import it.", color = Color.Gray, fontSize = 14.sp)`; L91: `when (val state = selectedPlanState) {`; L157: `StatItem("📑", if (plan.mpcode.isNotEmpty()) plan.mpcode else "No Code")`; L178: `color = if (isSelected) Color(0xFFF16B24) else Color(0xFF1A1A1A),`; L185: `color = if (isSelected) Color.White else Color.Gray,`; L198: `if (mealIds.isEmpty()) {`; L199: `Text(text = "No meals planned for this day", color = Color.Gray, modifier = Modifier.padding(32.dp))`; L200: `} else {`; L203: `if (meal != null) {`; L227: `if (isOwner) {`; L242: `if (generatedCodeResource is Resource.Loading) {`
- **Dependencies:** Project imports: 14:import com.example.food.data.model.*; 25:import com.example.food.ui.components.PrimaryButton; 26:import com.example.food.ui.viewmodel.UserViewModel; 27:import com.example.food.ui.viewmodel.MealPlanViewModel; 28:import com.example.food.ui.viewmodel.CartViewModel; 29:import com.example.food.ui.viewmodel.MealViewModel; 31:import com.example.food.core.util.Resource. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.clickable; 6:import androidx.compose.foundation.rememberScrollState; 7:import androidx.compose.foundation.shape.CircleShape; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.foundation.verticalScroll.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L56: `if (showCodeDialog && generatedCodeResource is Resource.Success) {`; L104: `val isOwner = user?.userId == plan.ownerId`; L157: `StatItem("📑", if (plan.mpcode.isNotEmpty()) plan.mpcode else "No Code")`; L178: `color = if (isSelected) Color(0xFFF16B24) else Color(0xFF1A1A1A),`; L227: `if (isOwner) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/details/ProductDetailsScreen.kt` (179 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** ProductDetailsScreen() [L34]
- **Inputs, outputs, and state:** Properties: user [L42], mealsState [L43], quantity [L44], product [L48]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L42: `val user by userViewModel.user.collectAsState()`; L43: `val mealsState by mealViewModel.mealsState.collectAsState()`; L58: `LaunchedEffect(productId) {`; L141: `onClick = { if (quantity > 1) quantity-- },`; L154: `onClick = { quantity++ },`; L167: `onClick = {`
- **Dependencies:** Project imports: 24:import com.example.food.ui.components.PrimaryButton; 25:import com.example.food.ui.components.TopNavBar; 26:import com.example.food.data.model.Meal; 27:import com.example.food.ui.viewmodel.CartViewModel; 28:import com.example.food.ui.viewmodel.MealViewModel; 29:import com.example.food.ui.viewmodel.RecommendationViewModel; 30:import com.example.food.ui.viewmodel.UserViewModel; 31:import com.example.food.core.util.Resource. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.rememberScrollState; 6:import androidx.compose.foundation.shape.CircleShape; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.foundation.verticalScroll; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** Explicit markers: 47: // For now, we find it in the current list or fallback to mock if list is empty; 54: vendorId = "mock-vendor",.
- **Edge/security notes:** Concrete edge/security evidence: L54: `vendorId = "mock-vendor",`; L141: `onClick = { if (quantity > 1) quantity-- },`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/driver/`

##### `app/src/main/java/com/example/food/ui/screens/driver/DriverDashboardScreen.kt` (184 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** DriverDashboardScreen() [L30]
- **Inputs, outputs, and state:** Properties: user [L36], state [L37], coroutineScope [L38], snackbarHostState [L39], db [L40], selectedTab [L42], message [L45], u [L51], driverRef [L52], snapshot [L53], driver [L54], driver [L72]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L45: `val message = state.errorMessage ?: state.successMessage ?: return@LaunchedEffect`; L51: `val u = user ?: return@LaunchedEffect`; L52: `val driverRef = db.collection(DeliveryConstants.COLLECTION_DRIVERS).document(u.userId)`; L53: `val snapshot = driverRef.get().await()`; L61: `if (!snapshot.exists()) {`; L62: `driverRef.set(driver).await()`; L64: `if (u.role != com.example.food.data.model.UserRole.DRIVER) {`; L124: `db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)`; L125: `.document(driver.uid)`; L126: `.update(mapOf("isOnline" to false, "isAvailable" to false))`; L127: `.await()`; L150: `onClick = { if (currentOrderId.isNullOrEmpty()) selectedTab = 0 }`
- **Dependencies:** Project imports: 16:import com.example.food.data.model.DeliveryConstants; 17:import com.example.food.data.model.Driver; 18:import com.example.food.ui.screens.driver.active.ActiveDeliveryScreen; 19:import com.example.food.ui.screens.driver.history.HistoryScreen; 20:import com.example.food.ui.screens.driver.requests.RequestsScreen; 21:import com.example.food.ui.viewmodel.DeliveryViewModel; 22:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.material.icons.Icons; 5:import androidx.compose.material.icons.automirrored.filled.ListAlt; 6:import androidx.compose.material.icons.filled.*; 7:import androidx.compose.material3.*; 8:import androidx.compose.runtime.*; 9:import androidx.compose.ui.Alignment.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L55: `uid = u.userId,`; L61: `if (!snapshot.exists()) {`; L64: `if (u.role != com.example.food.data.model.UserRole.DRIVER) {`; L110: `hasDriverRole = user?.role == com.example.food.data.model.UserRole.DRIVER`; L125: `.document(driver.uid)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/driver/DriverVerificationStateScreen.kt` (109 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** DriverVerificationStateScreen() [L19]; Quad [class, L104]
- **Inputs, outputs, and state:** Properties: icon: ImageVector, [L105], title: String, [L106], message: String, [L107], color: Color [L108]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L34: `val (icon, title, message, color) = when (status.uppercase()) {`; L44: `"Your driver account has been suspended. Please contact ZapFood support for more details.",`; L53: `else -> Quad(`; L91: `onClick = onLogout,`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.material.icons.Icons; 5:import androidx.compose.material.icons.automirrored.filled.Logout; 6:import androidx.compose.material.icons.filled.*; 7:import androidx.compose.material3.*; 8:import androidx.compose.runtime.Composable; 9:import androidx.compose.ui.Alignment.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L34: `val (icon, title, message, color) = when (status.uppercase()) {`; L36: `Icons.Default.HourglassEmpty,`; L38: `"Your driver application has been submitted and is currently under review by the ZapFood Admin team. You will be able to accept deliveries once approved.",`; L63: `contentDescription = null,`; L96: `Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.White)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/driver/active/ActiveDeliveryScreen.kt` (203 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** ActiveDeliveryScreen() [L20]
- **Inputs, outputs, and state:** Properties: state [L23], request [L24], order [L25], contact [L26], context [L27], showPickUpConfirm [L29], showDeliverConfirm [L30], lat [L69], lon [L70], gmmIntentUri [L71], mapIntent [L72], phoneIntent [L88]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L32: `if (request == null) {`; L39: `return`; L68: `onClick = {`; L83: `if (contact != null) {`; L87: `onClick = {`; L96: `if (contact.cashToCollect != null && contact.cashToCollect > 0) {`; L135: `if (request.status == "ACCEPTED") {`; L137: `onClick = { showPickUpConfirm = true },`; L145: `if (request.status == "PICKED_UP") {`; L147: `onClick = { showDeliverConfirm = true },`; L162: `if (showPickUpConfirm) {`; L183: `if (showDeliverConfirm) {`
- **Dependencies:** Project imports: 17:import com.example.food.ui.viewmodel.DeliveryViewModel. Platform imports: 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.lazy.LazyColumn; 7:import androidx.compose.foundation.lazy.items; 8:import androidx.compose.material3.*; 9:import androidx.compose.runtime.*; 10:import androidx.compose.ui.Alignment; 11:import androidx.compose.ui.Modifier.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L32: `if (request == null) {`; L83: `if (contact != null) {`; L96: `if (contact.cashToCollect != null && contact.cashToCollect > 0) {`; L135: `if (request.status == "ACCEPTED") {`; L145: `if (request.status == "PICKED_UP") {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/driver/history/HistoryScreen.kt` (86 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** HistoryScreen() [L22]; HistoryCard() [L65]
- **Inputs, outputs, and state:** Properties: state [L25], history [L26], dateFormat [L66], dateStr [L67]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L25: `val state by viewModel.uiState.collectAsState()`; L42: `if (history.isEmpty()) {`; L51: `} else {`
- **Dependencies:** Project imports: 16:import com.example.food.data.model.DeliveryRequest; 17:import com.example.food.ui.viewmodel.DeliveryViewModel. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.foundation.lazy.LazyColumn; 5:import androidx.compose.foundation.lazy.items; 6:import androidx.compose.material3.*; 7:import androidx.compose.runtime.Composable; 8:import androidx.compose.runtime.collectAsState; 9:import androidx.compose.runtime.getValue.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L42: `if (history.isEmpty()) {`; L51: `} else {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/driver/requests/RequestsScreen.kt` (215 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** RequestsScreen() [L19]; RequestCard() [L133]
- **Inputs, outputs, and state:** Properties: state [L23], isOnline [L24], currentOrderId [L25], remainingSec [L182]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L27: `LaunchedEffect(currentOrderId) {`; L28: `if (!currentOrderId.isNullOrEmpty()) {`; L51: `containerColor = if (isOnline) Color(0xFF009B4D) else Color.Gray`; L54: `text = if (isOnline) "ONLINE" else "OFFLINE",`; L63: `if (!isOnline) {`; L77: `} else if (state.isLoading) {`; L86: `} else if (state.openRequests.isEmpty()) {`; L99: `} else {`; L110: `if (request.status == "OFFERED") {`; L112: `} else {`; L180: `if (request.status == "OFFERED" && request.expiresAt != null) {`; L201: `Text(text = if (request.status == "OFFERED") "Decline" else "Skip")`
- **Dependencies:** Project imports: 14:import com.example.food.data.model.DeliveryRequest; 15:import com.example.food.ui.viewmodel.DeliveryUiState; 16:import com.example.food.ui.viewmodel.DeliveryViewModel. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.foundation.lazy.LazyColumn; 5:import androidx.compose.foundation.lazy.items; 6:import androidx.compose.material3.*; 7:import androidx.compose.runtime.*; 8:import androidx.compose.ui.Alignment; 9:import androidx.compose.ui.Modifier.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L28: `if (!currentOrderId.isNullOrEmpty()) {`; L51: `containerColor = if (isOnline) Color(0xFF009B4D) else Color.Gray`; L54: `text = if (isOnline) "ONLINE" else "OFFLINE",`; L63: `if (!isOnline) {`; L77: `} else if (state.isLoading) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/feedback/`

##### `app/src/main/java/com/example/food/ui/screens/feedback/FeedbackScreen.kt` (105 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** FeedbackScreen() [L18]
- **Inputs, outputs, and state:** Properties: user [L24], rating [L26], comment [L27], submitState [L28]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L24: `val user by userViewModel.user.collectAsState()`; L35: `IconButton(onClick = onNavigateBack) {`; L54: `for (i in 1..5) {`; L56: `onClick = { rating = i },`; L58: `containerColor = if (i <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,`; L59: `contentColor = if (i <= rating) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant`; L70: `onValueChange = { comment = it },`; L76: `if (submitState is Resource.Loading) {`; L79: `if (submitState is Resource.Error) {`; L85: `if (submitState is Resource.Success) {`; L90: `onClick = {`
- **Dependencies:** Project imports: 12:import com.example.food.core.util.Resource; 13:import com.example.food.ui.viewmodel.FeedbackViewModel; 14:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.material.icons.Icons; 5:import androidx.compose.material.icons.automirrored.filled.ArrowBack; 6:import androidx.compose.material3.*; 7:import androidx.compose.runtime.*; 8:import androidx.compose.ui.Alignment; 9:import androidx.compose.ui.Modifier.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L58: `containerColor = if (i <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,`; L59: `contentColor = if (i <= rating) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant`; L76: `if (submitState is Resource.Loading) {`; L79: `if (submitState is Resource.Error) {`; L85: `if (submitState is Resource.Success) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/home/`

##### `app/src/main/java/com/example/food/ui/screens/home/HomeScreen.kt` (659 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** HomeScreen() [L46]; PopularMealCard() [L309]; PopularMealCard() [L365]; FilterChip() [L392]; HomeSearchBar() [L421]; HomeHeader() [L453]; FeaturedPromoBanner() [L521]; SectionHeader() [L584]; HotelCheckInCard() [L610]; FoodFilter [class, L654]
- **Inputs, outputs, and state:** Properties: user [L62], discoverPlansState [L63], mealsState [L64], recommendationState [L65], smartTableState [L66], mealPlans [L68], meals [L69], colorScheme [L71], foodFilters [L73], selectedFilter [L79], showFastingPrompt [L80], recData [L226]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L83: `if (EthiopianBehaviorIntelligence.isFastingDay()) {`; L143: `if (showFastingPrompt) {`; L150: `colors = CardDefaults.cardColors(containerColor = if (isSystemInDarkTheme()) Color(0xFF1E3A2F) else Color(0xFFE8F5E9))`; L158: `color = if (isSystemInDarkTheme()) Color.White else Color(0xFF2E7D32),`; L165: `"Looking for the best fasting stews in the city?",`; L166: `color = if (isSystemInDarkTheme()) Color.LightGray else Color(0xFF555555),`; L181: `Text("Maybe later", color = if (isSystemInDarkTheme()) Color.LightGray else Color.Gray)`; L205: `selectedFilter = if (selectedFilter == filter) null else filter`; L219: `if (recommendationState is RecommendationState.Loading) {`; L225: `} else if (recommendationState is RecommendationState.Success) {`; L263: `if (recData.fastingMeals.isNotEmpty()) {`; L276: `} else {`
- **Dependencies:** Project imports: 28:import com.example.food.ui.viewmodel.UserViewModel; 29:import com.example.food.ui.viewmodel.MealPlanViewModel; 30:import com.example.food.ui.viewmodel.MealViewModel; 31:import com.example.food.ui.viewmodel.RecommendationViewModel; 32:import com.example.food.ui.viewmodel.RecommendationState; 33:import com.example.food.domain.model.ScoredMealResponse; 34:import com.example.food.R; 36:import com.example.food.data.model.MealPlan; 37:import com.example.food.data.model.Meal; 38:import com.example.food.ui.components.MPCodeDialog; 39:import com.example.food.core.util.Resource; 40:import com.example.food.domain.usecase.EthiopianBehaviorIntelligence; 42:import com.example.food.ui.viewmodel.SmartTableViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.isSystemInDarkTheme; 5:import androidx.compose.foundation.clickable; 6:import androidx.compose.foundation.layout.*; 7:import androidx.compose.foundation.lazy.LazyColumn; 8:import androidx.compose.foundation.lazy.LazyRow; 9:import androidx.compose.foundation.lazy.items.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L83: `if (EthiopianBehaviorIntelligence.isFastingDay()) {`; L143: `if (showFastingPrompt) {`; L150: `colors = CardDefaults.cardColors(containerColor = if (isSystemInDarkTheme()) Color(0xFF1E3A2F) else Color(0xFFE8F5E9))`; L158: `color = if (isSystemInDarkTheme()) Color.White else Color(0xFF2E7D32),`; L166: `color = if (isSystemInDarkTheme()) Color.LightGray else Color(0xFF555555),`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/menu/`

##### `app/src/main/java/com/example/food/ui/screens/menu/CustomPlanCreatorScreen.kt` (129 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** CustomPlanCreatorScreen() [L29]; CustomMealItem() [L90]
- **Inputs, outputs, and state:** Properties: mealsState [L35], availableMeals [L36], selectedMeals [L38], isSelected [L62]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L35: `val mealsState by mealViewModel.mealsState.collectAsState()`; L49: `text = "Select meals for your plan",`; L66: `onClick = {`; L67: `selectedMeals = if (isSelected) {`; L69: `} else {`; L81: `onClick = onPlanCreated,`; L99: `color = if (isSelected) Color(0xFFF16B24).copy(alpha = 0.1f) else Color(0xFF1A1A1A),`; L101: `border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFF16B24)) else null`; L119: `if (isSelected) {`
- **Dependencies:** Project imports: 22:import com.example.food.ui.components.PrimaryButton; 23:import com.example.food.ui.components.TopNavBar; 24:import com.example.food.ui.viewmodel.MealPlanViewModel; 25:import com.example.food.data.model.Meal. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.lazy.LazyColumn; 7:import androidx.compose.foundation.lazy.items; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L36: `val availableMeals = (mealsState as? com.example.food.core.util.Resource.Success)?.data ?: emptyList()`; L67: `selectedMeals = if (isSelected) {`; L99: `color = if (isSelected) Color(0xFFF16B24).copy(alpha = 0.1f) else Color(0xFF1A1A1A),`; L101: `border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFF16B24)) else null`; L119: `if (isSelected) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/menu/MenuScreen.kt` (862 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** MenuScreen() [L51]; SmartPicksTabContent() [L242]; SavedPicksTabContent() [L385]; SmartRecommendationHeroCard() [L451]; CompactPreferenceCard() [L485]; SmartCategoryChipRow() [L533]; SmartMealRecommendationCard() [L574]; ColdStartFallbackView() [L784]; RecommendationSkeletonLoader() [L823]
- **Inputs, outputs, and state:** Properties: coroutineScope [L64], user [L65], userId [L66], context [L69], savedRepo [L70], cacheManager [L71], interactionTracker [L72], engine [L73], preferencesState [L76], preferences [L77], selectedTab [L87], tabs [L88]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L81: `if (userId.isNotEmpty()) {`; L99: `if (userId.isNotEmpty()) {`; L101: `if (resource is Resource.Success) {`; L172: `color = if (selectedTab == index) Color.White else Color.Gray,`; L173: `fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal`; L189: `when (tab) {`; L203: `if (savedMealIds.contains(mealId)) {`; L205: `} else {`; L268: `if (availableMeals.isNotEmpty()) {`; L270: `} else {`; L277: `if (rankedResults.isNotEmpty()) {`; L457: `val hour = calendar.get(Calendar.HOUR_OF_DAY)`
- **Dependencies:** Project imports: 31:import com.example.food.core.util.Resource; 32:import com.example.food.data.model.*; 33:import com.example.food.data.repository.SavedRecommendationRepository; 34:import com.example.food.domain.manager.RecommendationCacheManager; 35:import com.example.food.domain.usecase.ContextAwareRecommendationEngine; 36:import com.example.food.domain.usecase.EthiopianBehaviorIntelligence; 37:import com.example.food.domain.usecase.RecommendationResult; 38:import com.example.food.domain.usecase.UserInteractionTracker; 39:import com.example.food.ui.components.onboarding.FeatureDiscoveryHint; 40:import com.example.food.ui.viewmodel.CartViewModel; 41:import com.example.food.ui.viewmodel.MealViewModel; 42:import com.example.food.ui.viewmodel.PreferenceViewModel; 43:import com.example.food.ui.viewmodel.RecommendationViewModel; 44:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.animation.*; 4:import androidx.compose.foundation.ExperimentalFoundationApi; 5:import androidx.compose.foundation.background; 6:import androidx.compose.foundation.clickable; 7:import androidx.compose.foundation.horizontalScroll; 8:import androidx.compose.foundation.layout.*; 9:import androidx.compose.foundation.lazy.LazyColumn.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L81: `if (userId.isNotEmpty()) {`; L99: `if (userId.isNotEmpty()) {`; L101: `if (resource is Resource.Success) {`; L172: `color = if (selectedTab == index) Color.White else Color.Gray,`; L173: `fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/menu/SmartPreferenceScreen.kt` (264 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** SmartPreferenceScreen() [L30]; PreferenceSection() [L258]
- **Inputs, outputs, and state:** Properties: user [L37], userId [L38], preferencesState [L39], fastingMode [L42], selectedSpice [L43], favoriteFoods [L44], selectedBudget [L45], dietaryType [L46], preferredMealTime [L47], hasLoadedInitialData [L49], isSaving [L50], prefs [L60]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L52: `LaunchedEffect(userId) {`; L53: `if (userId.isNotEmpty()) {`; L58: `LaunchedEffect(preferencesState) {`; L59: `if (preferencesState is Resource.Success) {`; L61: `if (prefs != null) {`; L70: `} else if (preferencesState is Resource.Error) {`; L85: `if (!hasLoadedInitialData && userId.isNotEmpty()) {`; L94: `} else {`; L117: `LaunchedEffect(fastingMode, selectedSpice, selectedBudget, dietaryType) {`; L118: `if (hasLoadedInitialData && userId.isNotEmpty()) {`; L168: `onClick = { dietaryType = type },`; L193: `onClick = { selectedSpice = spice },`
- **Dependencies:** Project imports: 19:import com.example.food.core.util.Resource; 20:import com.example.food.data.model.*; 21:import com.example.food.ui.components.CustomTextField; 22:import com.example.food.ui.components.PrimaryButton; 23:import com.example.food.ui.components.TopNavBar; 24:import com.example.food.ui.viewmodel.UserViewModel; 25:import com.example.food.ui.viewmodel.PreferenceViewModel; 26:import com.example.food.ui.viewmodel.RecommendationViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.rememberScrollState; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.foundation.verticalScroll; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.*.
- **Implemented vs placeholder/mock:** Explicit markers: 214: placeholder = "e.g. Shiro, Tibs, Kitfo",.
- **Edge/security notes:** Concrete edge/security evidence: L53: `if (userId.isNotEmpty()) {`; L59: `if (preferencesState is Resource.Success) {`; L61: `if (prefs != null) {`; L70: `} else if (preferencesState is Resource.Error) {`; L85: `if (!hasLoadedInitialData && userId.isNotEmpty()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/menu/VendorMenuFromQRScreen.kt` (167 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorMenuFromQRScreen() [L22]; SimpleMealCard() [L120]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L35: `IconButton(onClick = onNavigateBack) {`; L47: `when {`; L72: `else -> {`; L106: `onClick = { onMealClick(meal) }`; L125: `onClick = onClick`
- **Dependencies:** Project imports: 18:import com.example.food.data.model.Meal. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.ArrowBack.
- **Implemented vs placeholder/mock:** Explicit markers: 136: // Placeholder for image.
- **Edge/security notes:** Concrete edge/security evidence: L47: `when {`; L58: `meals.isEmpty() -> {`; L72: `else -> {`; L142: `text = meal.name.firstOrNull()?.toString() ?: "?",`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/menu/VendorMenuQRScannerScreen.kt` (162 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorMenuQRScannerScreen() [L24]
- **Inputs, outputs, and state:** Properties: uiState [L29], context [L30], activity [L34], originalBrightness [L35], scanLauncher [L40]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L29: `val uiState by viewModel.uiState.collectAsState()`; L43: `if (result.contents != null) {`; L48: `LaunchedEffect(uiState.scanSuccess) {`; L49: `if (uiState.scanSuccess && uiState.vendor != null) {`; L121: `onClick = {`; L122: `scanLauncher.launch(`; L145: `if (uiState.error != null) {`
- **Dependencies:** Project imports: 20:import com.example.food.ui.components.TopNavBar; 21:import com.example.food.ui.viewmodel.VendorMenuQRScannerViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.shape.RoundedCornerShape; 6:import androidx.compose.material.icons.Icons; 7:import androidx.compose.material.icons.filled.QrCodeScanner; 8:import androidx.compose.material.icons.filled.Info; 9:import androidx.compose.material.icons.filled.Error.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L43: `if (result.contents != null) {`; L49: `if (uiState.scanSuccess && uiState.vendor != null) {`; L73: `Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFF16B24))`; L145: `if (uiState.error != null) {`; L152: `Icon(Icons.Default.Error, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/notifications/`

##### `app/src/main/java/com/example/food/ui/screens/notifications/NotificationScreen.kt` (281 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** NotificationScreen() [L38]; NotificationList() [L134]; NotificationItem() [L153]; EmptyNotificationsState() [L256]
- **Inputs, outputs, and state:** Properties: user [L44], notificationsResource [L45], unreadCount [L46], resource [L76], notifications [L92], orderId [L102], role [L103], explicitRoute [L104], fallbackRoute [L105], targetRoute [L116], isAllowed [L117]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L66: `if (unreadCount > 0) {`; L76: `when (val resource = notificationsResource) {`; L93: `if (notifications.isEmpty()) {`; L95: `} else {`; L99: `if (!notification.isRead) {`; L105: `val fallbackRoute = when {`; L114: `else -> null`; L122: `if (isAllowed && onNavigateToRoute != null) {`; L162: `containerColor = if (notification.isRead)`; L164: `else`; L167: `elevation = CardDefaults.cardElevation(defaultElevation = if (notification.isRead) 0.dp else 2.dp),`; L168: `border = if (!notification.isRead)`
- **Dependencies:** Project imports: 3:import com.example.food.MainActivity; 27:import com.example.food.core.util.Resource; 28:import com.example.food.data.model.Notification; 29:import com.example.food.ui.components.TopNavBar; 30:import com.example.food.ui.viewmodel.NotificationViewModel; 31:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 6:import androidx.compose.foundation.background; 7:import androidx.compose.foundation.clickable; 8:import androidx.compose.foundation.layout.*; 9:import androidx.compose.foundation.lazy.LazyColumn; 10:import androidx.compose.foundation.lazy.items; 11:import androidx.compose.foundation.shape.CircleShape; 12:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L103: `val role = user?.role`; L106: `role == com.example.food.data.model.UserRole.CUSTOMER && !orderId.isNullOrBlank() ->`; L108: `role == com.example.food.data.model.UserRole.VENDOR && !orderId.isNullOrBlank() ->`; L110: `role == com.example.food.data.model.UserRole.VENDOR ->`; L112: `role == com.example.food.data.model.UserRole.DRIVER ->`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/onboarding/`

##### `app/src/main/java/com/example/food/ui/screens/onboarding/OnboardingScreen.kt` (773 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** OnboardingScreen() [L38]; ModernOnboardingScreen() [L49]; OnboardingPager() [L225]; OnboardingCard() [L261]; DiscoverIllustration() [L332]; OrderIllustration() [L510]; PersonalizedIllustration() [L637]
- **Inputs, outputs, and state:** Properties: onboardingItems [L53], pagerState [L54], scope [L55], infiniteTransition [L63], glowOffset [L64], isSelected [L160], width [L161], isLastPage [L179], item [L233], pageOffset [L236], scale [L237], alpha [L238]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L108: `if (pagerState.currentPage < onboardingItems.size - 1) {`; L142: `if (onboardingItems.isNotEmpty()) {`; L162: `targetValue = if (isSelected) 24.dp else 8.dp,`; L172: `if (isSelected) Color(0xFFF16B24) else Color.White.copy(alpha = 0.2f)`; L182: `if (isLastPage) {`; L185: `} else {`; L204: `text = if (isLastPage) "Get Started" else "Next",`; L208: `if (!isLastPage) {`; L233: `val item = onboardingItems.getOrNull(page) ?: return@HorizontalPager`; L250: `when (item.type) {`; L254: `else -> Box(modifier = Modifier.size(200.dp))`; L378: `for (i in 0 until 3) {`
- **Dependencies:** Project imports: 33:import com.example.food.data.model.OnboardingItem; 34:import com.example.food.ui.viewmodel.OnboardingViewModel. Platform imports: 3:import androidx.compose.animation.core.*; 4:import androidx.compose.foundation.Canvas; 5:import androidx.compose.foundation.background; 6:import androidx.compose.foundation.border; 7:import androidx.compose.foundation.clickable; 8:import androidx.compose.foundation.layout.*; 9:import androidx.compose.foundation.pager.HorizontalPager.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L108: `if (pagerState.currentPage < onboardingItems.size - 1) {`; L142: `if (onboardingItems.isNotEmpty()) {`; L162: `targetValue = if (isSelected) 24.dp else 8.dp,`; L172: `if (isSelected) Color(0xFFF16B24) else Color.White.copy(alpha = 0.2f)`; L182: `if (isLastPage) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/orders/`

##### `app/src/main/java/com/example/food/ui/screens/orders/OrderHistoryScreen.kt` (308 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** OrderHistoryScreen() [L34]; OrderHistoryCard() [L139]; PaymentBadge() [L259]; StatusBadge() [L283]
- **Inputs, outputs, and state:** Properties: notifiedOrderStates [L31], user [L42], ordersState [L43], colorScheme [L44], context [L50], state [L52], notificationKey [L55], dateFormat [L74], state [L83], orders [L95], colorScheme [L147], color [L260]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L53: `if (state is Resource.Success) {`; L56: `if (!notifiedOrderStates.contains(notificationKey)) {`; L57: `if (latestOrder.orderStatus == com.example.food.data.model.OrderStatus.ACCEPTED ||`; L66: `notifiedOrderStates.add(notificationKey)`; L83: `when (val state = ordersState) {`; L96: `if (orders.isEmpty()) {`; L100: `} else {`; L201: `if (order.paymentStatus == PaymentStatus.FAILED && order.orderStatus == OrderStatus.PENDING) {`; L213: `if (order.orderStatus == OrderStatus.PENDING) {`; L226: `if (order.orderStatus == OrderStatus.PENDING || order.orderStatus == OrderStatus.ACCEPTED ||`; L243: `if (order.orderStatus == OrderStatus.DELIVERED) {`; L260: `val color = when (status) {`
- **Dependencies:** Project imports: 18:import com.example.food.core.util.Resource; 19:import com.example.food.data.model.Order; 20:import com.example.food.data.model.OrderStatus; 21:import com.example.food.ui.components.TopNavBar; 22:import com.example.food.ui.viewmodel.OrderViewModel; 23:import com.example.food.ui.viewmodel.UserViewModel; 26:import com.example.food.data.model.PaymentStatus; 27:import com.example.food.data.model.PaymentMethod; 28:import com.example.food.ui.viewmodel.PaymentViewModel; 29:import com.example.food.ui.viewmodel.PaymentState. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.Place.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L59: `user?.userId?.let { uid ->`; L62: `uid,`; L115: `onRetryPayment = {`; L117: `paymentViewModel.retryPayment(`; L143: `onRetryPayment: () -> Unit,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/orders/OrderTrackingScreen.kt` (508 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** OrderTrackingScreen() [L36]; OrderTrackingContent() [L145]; TrackingHeaderCard() [L333]; HorizontalProgressIndicator() [L387]; TimelineItem() [L425]; formatStatusName() [L505]
- **Inputs, outputs, and state:** Properties: timelineResource [L44], user [L45], context [L52], resource [L54], timeline [L56], resource [L92], timeline [L104], showNotifyTooltip [L108], hasNotifyPermission [L109], activity [L121], statuses [L153], currentStatusIndex [L160]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L55: `if (resource is Resource.Success) {`; L57: `if (timeline != null) {`; L58: `when (timeline.currentStatus) {`; L79: `else -> {}`; L92: `when (val resource = timelineResource) {`; L105: `if (timeline != null) {`; L111: `if (showNotifyTooltip && !hasNotifyPermission) {`; L122: `if (activity != null) {`; L153: `val statuses = if (timeline.orderType == com.example.food.data.model.OrderType.DINE_IN) {`; L155: `} else {`; L193: `if (timeline.orderType == com.example.food.data.model.OrderType.DINE_IN) {`; L194: `when (timeline.currentStatus) {`
- **Dependencies:** Project imports: 26:import com.example.food.core.util.Resource; 27:import com.example.food.data.model.OrderStatus; 28:import com.example.food.data.model.OrderTimeline; 29:import com.example.food.ui.components.TopNavBar; 30:import com.example.food.ui.viewmodel.OrderTrackingViewModel; 31:import com.example.food.ui.components.QRCodeDisplay. Platform imports: 3:import androidx.compose.animation.*; 4:import androidx.compose.animation.core.*; 5:import androidx.compose.foundation.background; 6:import androidx.compose.foundation.layout.*; 7:import androidx.compose.foundation.lazy.LazyColumn; 8:import androidx.compose.foundation.lazy.itemsIndexed; 9:import androidx.compose.foundation.shape.CircleShape.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L60: `user?.userId?.let { uid ->`; L109: `val hasNotifyPermission = com.example.food.core.util.permissions.PermissionManager.hasNotificationPermission(context)`; L111: `if (showNotifyTooltip && !hasNotifyPermission) {`; L123: `com.example.food.core.util.permissions.PermissionManager.requestNotificationPermission(activity, 1002)`; L303: `text = "Token: ${timeline.pickupToken}",`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/orders/PickupQRCodeScreen.kt` (193 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** PickupQRCodeScreen() [L29]; PickupInstructionCard() [L145]; QRCountdownTimer() [L167]
- **Inputs, outputs, and state:** Properties: timelineResource [L34], context [L35], activity [L39], originalBrightness [L40], resource [L72], timeline [L84], timeLeft [L168], minutes [L177], seconds [L178]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L34: `val timelineResource by viewModel.timelineState.collectAsState()`; L53: `LaunchedEffect(orderId) {`; L63: `IconButton(onClick = onNavigateBack) {`; L72: `when (val resource = timelineResource) {`; L85: `if (timeline != null) {`; L112: `QRCountdownTimer(expiresAt = System.currentTimeMillis() + 300000) // Mock 5 min for now`; L127: `onClick = { viewModel.observeOrder(orderId) },`; L170: `LaunchedEffect(expiresAt) {`; L171: `while (timeLeft > 0) {`; L188: `color = if (timeLeft < 60000) Color.Red else Color.White,`
- **Dependencies:** Project imports: 22:import com.example.food.core.util.Resource; 23:import com.example.food.ui.components.QRCodeDisplay; 24:import com.example.food.ui.viewmodel.OrderTrackingViewModel. Platform imports: 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.automirrored.filled.ArrowBack; 9:import androidx.compose.material.icons.filled.Info; 10:import androidx.compose.material.icons.filled.Refresh.
- **Implemented vs placeholder/mock:** Explicit markers: 112: QRCountdownTimer(expiresAt = System.currentTimeMillis() + 300000) // Mock 5 min for now.
- **Edge/security notes:** Concrete edge/security evidence: L85: `if (timeline != null) {`; L112: `QRCountdownTimer(expiresAt = System.currentTimeMillis() + 300000) // Mock 5 min for now`; L117: `text = "Token: ${timeline.pickupToken}",`; L158: `text = "Show this QR code to the vendor staff to verify your pickup.",`; L188: `color = if (timeLeft < 60000) Color.Red else Color.White,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/orders/SmartTableScannerScreen.kt` (158 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** SmartTableScannerScreen() [L25]
- **Inputs, outputs, and state:** Properties: uiState [L31], user [L32], context [L33], activity [L37], originalBrightness [L38], scanLauncher [L43]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L31: `val uiState by viewModel.uiState.collectAsState()`; L32: `val user by userViewModel.user.collectAsState()`; L46: `if (result.contents != null) {`; L53: `LaunchedEffect(uiState.session) {`; L54: `if (uiState.session != null) {`; L119: `onClick = {`; L120: `scanLauncher.launch(`; L141: `if (uiState.error != null) {`
- **Dependencies:** Project imports: 20:import com.example.food.ui.components.TopNavBar; 21:import com.example.food.ui.viewmodel.SmartTableViewModel; 22:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.shape.RoundedCornerShape; 6:import androidx.compose.material.icons.Icons; 7:import androidx.compose.material.icons.filled.QrCodeScanner; 8:import androidx.compose.material.icons.filled.Info; 9:import androidx.compose.material.icons.filled.Error.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L46: `if (result.contents != null) {`; L47: `user?.userId?.let { uid ->`; L48: `viewModel.parseQRCode(result.contents, uid)`; L54: `if (uiState.session != null) {`; L141: `if (uiState.error != null) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/orders/SmartTableSessionScreen.kt` (301 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** SmartTableSessionScreen() [L30]; VendorHeader() [L174]; OrderMoreCard() [L219]; BillItemRow() [L257]
- **Inputs, outputs, and state:** Properties: uiState [L35], snackbarHostState [L36], statusColor [L278]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L42: `if (uiState.session == null) {`; L46: `} else {`; L63: `OrderMoreCard(onClick = { onNavigateToMenu(uiState.session!!.vendorId) })`; L100: `if (uiState.runningTab.isEmpty()) {`; L110: `} else {`; L147: `onClick = {`; L149: `if (result is Resource.Success) {`; L159: `if (uiState.isSettling) {`; L161: `} else {`; L187: `IconButton(onClick = onBack) {`; L278: `val statusColor = when(order.orderStatus) {`; L281: `else -> Color.Gray`
- **Dependencies:** Project imports: 25:import com.example.food.core.util.Resource; 26:import com.example.food.ui.components.TopNavBar; 27:import com.example.food.ui.viewmodel.SmartTableViewModel. Platform imports: 3:import androidx.compose.foundation.BorderStroke; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.clickable; 6:import androidx.compose.foundation.layout.*; 7:import androidx.compose.foundation.lazy.LazyColumn; 8:import androidx.compose.foundation.lazy.items; 9:import androidx.compose.foundation.shape.CircleShape.
- **Implemented vs placeholder/mock:** Explicit markers: 176: // Background Gradient/Image Placeholder.
- **Edge/security notes:** Concrete edge/security evidence: L42: `if (uiState.session == null) {`; L100: `if (uiState.runningTab.isEmpty()) {`; L104: `Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))`; L141: `Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color(0xFFF16B24), modifier = Modifier.size(32.dp))`; L149: `if (result is Resource.Success) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/orders/components/DeliveryTrackingSection.kt` (264 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** DeliveryTrackingSection() [L29]; DeliveryStepRow() [L228]
- **Inputs, outputs, and state:** Properties: state [L33], order [L34], context [L42], assignment [L43], status [L44], isCancelled [L46], isDelivered [L47], isOnTheWay [L48], isReady [L49], isPreparing [L50], isAccepted [L51], isPlaced [L52]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L40: `if (order == null || order.orderType != OrderType.DELIVERY) return`; L70: `if (isCancelled) {`; L85: `return`; L93: `val arrivalText: String? = when {`; L114: `else -> null`; L117: `if (!arrivalText.isNullOrEmpty()) {`; L136: `if (driverAssigned && assignment != null) {`; L155: `if (!assignment.driverPhone.isNullOrEmpty()) {`; L175: `if (isOnTheWay) {`; L192: `when {`; L194: `Text(text = "Waiting for driver location...", fontSize = 13.sp, color = Color.Gray)`; L199: `else -> {`
- **Dependencies:** Project imports: 22:import com.example.food.data.model.*; 23:import com.example.food.domain.delivery.EtaCalculator; 24:import com.example.food.ui.viewmodel.DeliveryTrackingViewModel. Platform imports: 5:import androidx.compose.foundation.background; 6:import androidx.compose.foundation.layout.*; 7:import androidx.compose.foundation.shape.CircleShape; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons; 10:import androidx.compose.material.icons.filled.*; 11:import androidx.compose.material3.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L40: `if (order == null || order.orderType != OrderType.DELIVERY) return`; L70: `if (isCancelled) {`; L117: `if (!arrivalText.isNullOrEmpty()) {`; L136: `if (driverAssigned && assignment != null) {`; L155: `if (!assignment.driverPhone.isNullOrEmpty()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/payment/`

##### `app/src/main/java/com/example/food/ui/screens/payment/QRPaymentScreen.kt` (172 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** QRPaymentScreen() [L29]; PaymentMethodSelector() [L146]
- **Inputs, outputs, and state:** Properties: timelineResource [L35], selectedMethod [L36], isSimulatingPayment [L37], resource [L58], order [L63], methods [L147], isSelected [L153]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L39: `LaunchedEffect(orderId) {`; L49: `IconButton(onClick = onNavigateBack) {`; L58: `when (val resource = timelineResource) {`; L64: `if (order != null) {`; L123: `if (isSimulatingPayment) {`; L125: `} else {`; L132: `else -> {}`; L137: `if (isSimulatingPayment) {`; L158: `color = if (isSelected) Color(0xFFF16B24).copy(alpha = 0.1f) else Color(0xFF1A1A1A),`; L159: `border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF16B24)) else null`; L164: `color = if (isSelected) Color(0xFFF16B24) else Color.Gray,`; L166: `fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal`
- **Dependencies:** Project imports: 21:import com.example.food.ui.components.QRCodeDisplay; 22:import com.example.food.ui.viewmodel.OrderTrackingViewModel; 23:import com.example.food.core.util.Resource; 24:import com.example.food.data.model.PaymentStatus. Platform imports: 3:import androidx.compose.foundation.Image; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.automirrored.filled.ArrowBack; 9:import androidx.compose.material.icons.filled.CheckCircle.
- **Implemented vs placeholder/mock:** Explicit markers: 75: text = "ETB ${"%,.2f".format(150.0)}", // Mock total.
- **Edge/security notes:** Concrete edge/security evidence: L64: `if (order != null) {`; L75: `text = "ETB ${"%,.2f".format(150.0)}", // Mock total`; L123: `if (isSimulatingPayment) {`; L137: `if (isSimulatingPayment) {`; L158: `color = if (isSelected) Color(0xFFF16B24).copy(alpha = 0.1f) else Color(0xFF1A1A1A),`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/profile/`

##### `app/src/main/java/com/example/food/ui/screens/profile/AdvancedProfileEditScreen.kt` (232 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** AdvancedProfileEditScreen() [L35]; SectionTitle() [L222]
- **Inputs, outputs, and state:** Properties: user [L39], uploadProgress [L40], errorMessage [L41], snackbarHostState [L42], displayName [L44], email [L45], phoneNumber [L46], bio [L47], gender [L48], context [L58], imagePickerLauncher [L59], updated [L201]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L39: `val user by userViewModel.user.collectAsState()`; L51: `LaunchedEffect(errorMessage) {`; L112: `if (uploadProgress != null) {`; L113: `if (uploadProgress == 0) {`; L119: `} else {`; L135: `onValueChange = { displayName = it },`; L142: `onValueChange = { email = it },`; L149: `onValueChange = { phoneNumber = it },`; L169: `onClick = { gender = "Male" },`; L180: `onClick = { gender = "Female" },`; L188: `onValueChange = { bio = it },`; L199: `onClick = {`
- **Dependencies:** Project imports: 26:import com.example.food.ui.components.ProfileImage; 27:import com.example.food.data.model.UserRole; 28:import com.example.food.ui.components.CustomTextField; 29:import com.example.food.ui.components.PrimaryButton; 30:import com.example.food.ui.components.TopNavBar; 31:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 4:import androidx.activity.compose.rememberLauncherForActivityResult; 6:import androidx.compose.foundation.background; 7:import androidx.compose.foundation.border; 8:import androidx.compose.foundation.clickable; 9:import androidx.compose.foundation.layout.*; 10:import androidx.compose.foundation.rememberScrollState; 11:import androidx.compose.foundation.shape.CircleShape.
- **Implemented vs placeholder/mock:** Explicit markers: 136: placeholder = "Full Name",; 143: placeholder = "Email Address",; 150: placeholder = "Phone Number",; 189: placeholder = "A short bio about yourself...",.
- **Edge/security notes:** Concrete edge/security evidence: L112: `if (uploadProgress != null) {`; L113: `if (uploadProgress == 0) {`; L119: `} else {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/profile/PreferenceOnboardingScreen.kt` (168 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** PreferenceOnboardingScreen() [L21]
- **Inputs, outputs, and state:** Properties: selectedSpice [L26], fastingPreference [L27], budgetRange [L28], popularMeals [L31], selectedMeals [L32], status [L34], isSelected [L77], isSelected [L98], isSelected [L120]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L36: `LaunchedEffect(status) {`; L37: `if (status is Resource.Success) {`; L81: `.background(if (isSelected) Color(0xFFF16B24) else Color(0xFF2A2A2A), RoundedCornerShape(8.dp))`; L86: `Text(level.name, color = if (isSelected) Color.White else Color.Gray, fontSize = 12.sp)`; L102: `.background(if (isSelected) Color(0xFFF16B24) else Color(0xFF2A2A2A), RoundedCornerShape(8.dp))`; L107: `Text(budget, color = if (isSelected) Color.White else Color.Gray, fontSize = 12.sp)`; L123: `color = if (isSelected) Color(0xFFF16B24) else Color(0xFF2A2A2A),`; L125: `selectedMeals = if (isSelected) selectedMeals - meal else selectedMeals + meal`; L130: `color = if (isSelected) Color.White else Color.LightGray,`; L153: `if (status is Resource.Loading) {`; L155: `} else {`; L164: `Text("Skip for now", color = Color.Gray)`
- **Dependencies:** Project imports: 15:import com.example.food.core.util.Resource; 16:import com.example.food.data.model.SpiceLevel; 17:import com.example.food.ui.viewmodel.PreferenceViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.material3.*; 8:import androidx.compose.runtime.*; 9:import androidx.compose.ui.Alignment.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L37: `if (status is Resource.Success) {`; L81: `.background(if (isSelected) Color(0xFFF16B24) else Color(0xFF2A2A2A), RoundedCornerShape(8.dp))`; L86: `Text(level.name, color = if (isSelected) Color.White else Color.Gray, fontSize = 12.sp)`; L102: `.background(if (isSelected) Color(0xFFF16B24) else Color(0xFF2A2A2A), RoundedCornerShape(8.dp))`; L107: `Text(budget, color = if (isSelected) Color.White else Color.Gray, fontSize = 12.sp)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/profile/ProfileEditScreen.kt` (127 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** ProfileEditScreen() [L29]
- **Inputs, outputs, and state:** Properties: user [L34], profileState [L35], displayName [L37], dietaryNeeds [L38], updatedUser [L101]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L34: `val user by userViewModel.user.collectAsState()`; L35: `val profileState by profileViewModel.profileState.collectAsState()`; L40: `LaunchedEffect(profileState) {`; L41: `if (profileState is ProfileState.Success) {`; L72: `onValueChange = { displayName = it },`; L91: `onValueChange = { dietaryNeeds = it },`; L100: `onClick = {`; L105: `if (updatedUser != null) {`; L113: `if (profileState is ProfileState.Loading) {`; L118: `if (profileState is ProfileState.Error) {`
- **Dependencies:** Project imports: 20:import com.example.food.data.model.UserRole; 21:import com.example.food.ui.components.CustomTextField; 22:import com.example.food.ui.components.PrimaryButton; 23:import com.example.food.ui.components.TopNavBar; 24:import com.example.food.ui.viewmodel.ProfileState; 25:import com.example.food.ui.viewmodel.ProfileViewModel; 26:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.rememberScrollState; 6:import androidx.compose.foundation.verticalScroll; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.filled.Business; 9:import androidx.compose.material.icons.filled.Person.
- **Implemented vs placeholder/mock:** Explicit markers: 73: placeholder = "Display Name",; 92: placeholder = "Dietary Needs (comma separated)",.
- **Edge/security notes:** Concrete edge/security evidence: L41: `if (profileState is ProfileState.Success) {`; L103: `dietaryNeeds = dietaryNeeds.split(",").map { it.trim() }.filter { it.isNotEmpty() }`; L105: `if (updatedUser != null) {`; L113: `if (profileState is ProfileState.Loading) {`; L118: `if (profileState is ProfileState.Error) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/profile/ProfileScreen.kt` (269 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** ProfileScreen() [L33]; ProfileMenuItem() [L231]
- **Inputs, outputs, and state:** Properties: user [L51], pointsBalance [L52], colorScheme [L53], vendorUIState [L133], colorScheme [L237], titleColor [L246], iconColor [L247]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L55: `LaunchedEffect(user) {`; L58: `try {`; L60: `} catch (e: Exception) {`; L123: `if (user?.role == UserRole.ADMIN) {`; L128: `if (user?.role == UserRole.VENDOR) {`; L135: `if (user?.role == UserRole.VENDOR && vendorUIState == com.example.food.ui.viewmodel.VendorUIState.OnboardingRequired) {`; L156: `} else if (user?.role == UserRole.VENDOR && (vendorUIState is com.example.food.ui.viewmodel.VendorUIState.PendingReview || vendorUIState is com.example.foo…`; L179: `if (user?.role == UserRole.CUSTOMER) {`; L206: `if (user?.phoneNumber.isNullOrEmpty()) {`; L246: `val titleColor = if (isDestructive) colorScheme.error else colorScheme.onSurface`; L247: `val iconColor = if (isDestructive) colorScheme.error else colorScheme.primary`; L258: `if (!isDestructive) {`
- **Dependencies:** Project imports: 25:import com.example.food.ui.components.ProfileImage; 26:import com.example.food.ui.components.TopNavBar; 27:import com.example.food.ui.viewmodel.UserViewModel; 28:import com.example.food.ui.screens.auth.AuthViewModel; 29:import com.example.food.data.model.UserRole. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.rememberScrollState; 7:import androidx.compose.foundation.shape.CircleShape; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.foundation.verticalScroll.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L107: `text = user?.role?.name ?: "CUSTOMER",`; L123: `if (user?.role == UserRole.ADMIN) {`; L128: `if (user?.role == UserRole.VENDOR) {`; L135: `if (user?.role == UserRole.VENDOR && vendorUIState == com.example.food.ui.viewmodel.VendorUIState.OnboardingRequired) {`; L156: `} else if (user?.role == UserRole.VENDOR && (vendorUIState is com.example.food.ui.viewmodel.VendorUIState.PendingReview || vendorUIState is com.example.foo…`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/search/`

##### `app/src/main/java/com/example/food/ui/screens/search/GlobalSearchScreen.kt` (446 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** GlobalSearchScreen() [L38]; SearchHeader() [L93]; SearchModeTab() [L165]; QuickFilterBar() [L184]; InitialSearchContent() [L218]; SearchResultsContent() [L284]; FoodSearchResultCard() [L321]; VendorSearchResultCard() [L372]; SearchShimmerContent() [L411]
- **Inputs, outputs, and state:** Properties: uiState [L44], query [L45], colorScheme [L46], trending [L267]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L71: `if (query.isEmpty()) {`; L77: `} else {`; L145: `placeholder = { Text(if (searchMode == SearchMode.FOOD) "Search meals, snacks..." else "Search restaurants, cafes...") },`; L148: `if (query.isNotEmpty()) {`; L169: `.background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)`; L176: `color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,`; L177: `fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,`; L194: `leadingIcon = { if (isFasting) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },`; L224: `if (recentSearches.isNotEmpty()) {`; L292: `if (isLoading) {`; L294: `return`; L297: `if (mode == SearchMode.FOOD) {`
- **Dependencies:** Project imports: 31:import com.example.food.data.model.Meal; 32:import com.example.food.data.model.Vendor; 33:import com.example.food.data.model.VendorType; 34:import com.example.food.ui.viewmodel.SearchMode; 35:import com.example.food.ui.viewmodel.SearchViewModel. Platform imports: 3:import androidx.compose.animation.*; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.clickable; 6:import androidx.compose.foundation.layout.*; 7:import androidx.compose.foundation.lazy.LazyColumn; 8:import androidx.compose.foundation.lazy.LazyRow; 9:import androidx.compose.foundation.lazy.grid.GridCells.
- **Implemented vs placeholder/mock:** Explicit markers: 145: placeholder = { Text(if (searchMode == SearchMode.FOOD) "Search meals, snacks..." else "Search restaurants, cafes...") },.
- **Edge/security notes:** Concrete edge/security evidence: L71: `if (query.isEmpty()) {`; L145: `placeholder = { Text(if (searchMode == SearchMode.FOOD) "Search meals, snacks..." else "Search restaurants, cafes...") },`; L148: `if (query.isNotEmpty()) {`; L169: `.background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)`; L176: `color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/search/SearchScreen.kt` (154 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** SearchScreen() [L28]; MealSearchItem() [L121]
- **Inputs, outputs, and state:** Properties: searchQuery [L32], vendorId [L34], allItems [L37], filteredItems [L76]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L34: `val vendorId = java.util.UUID.randomUUID().toString()`; L39: `id = java.util.UUID.randomUUID().toString(),`; L48: `id = java.util.UUID.randomUUID().toString(),`; L57: `id = java.util.UUID.randomUUID().toString(),`; L66: `id = java.util.UUID.randomUUID().toString(),`; L89: `IconButton(onClick = onNavigateBack) {`; L94: `onValueChange = { searchQuery = it },`; L107: `MealSearchItem(meal = item, onClick = { onNavigateToDetails(item.id) })`; L109: `if (filteredItems.isEmpty()) {`
- **Dependencies:** Project imports: 23:import com.example.food.ui.components.CustomTextField; 24:import com.example.food.data.model.Meal. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.lazy.LazyColumn; 7:import androidx.compose.foundation.lazy.items; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** Explicit markers: 36: // Placeholder items for search; 95: placeholder = "Search meals...",.
- **Edge/security notes:** Concrete edge/security evidence: L34: `val vendorId = java.util.UUID.randomUUID().toString()`; L39: `id = java.util.UUID.randomUUID().toString(),`; L48: `id = java.util.UUID.randomUUID().toString(),`; L57: `id = java.util.UUID.randomUUID().toString(),`; L66: `id = java.util.UUID.randomUUID().toString(),`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/settings/`

##### `app/src/main/java/com/example/food/ui/screens/settings/NotificationSettingsScreen.kt` (193 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** NotificationSettingsScreen() [L26]; NotificationSection() [L123]; NotificationToggle() [L144]; NotificationDivider() [L187]
- **Inputs, outputs, and state:** Properties: notifOrder [L30], notifPromo [L31], notifSystem [L32], notifVendor [L33], notifChef [L34], notifSupport [L35], colorScheme [L37], colorScheme [L151]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L30: `val notifOrder by settingsViewModel.notificationsOrder.collectAsState()`; L31: `val notifPromo by settingsViewModel.notificationsPromo.collectAsState()`; L32: `val notifSystem by settingsViewModel.notificationsSystem.collectAsState()`; L33: `val notifVendor by settingsViewModel.notificationsVendor.collectAsState()`; L34: `val notifChef by settingsViewModel.notificationsChef.collectAsState()`; L35: `val notifSupport by settingsViewModel.notificationsSupport.collectAsState()`; L71: `subtitle = "Confirmations and reminders for private chef sessions",`; L103: `subtitle = "Replies and status updates for your support requests",`
- **Dependencies:** Project imports: 22:import com.example.food.ui.components.TopNavBar; 23:import com.example.food.ui.viewmodel.SettingsViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.rememberScrollState; 6:import androidx.compose.foundation.shape.CircleShape; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.foundation.verticalScroll; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L165: `Icon(icon, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/settings/SettingsScreen.kt` (363 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** SettingsScreen() [L33]; SectionHeader() [L237]; SettingsCard() [L248]; SettingsDivider() [L260]; ThemeChip() [L269]; ActionRow() [L301]; ConfirmDialog() [L338]
- **Inputs, outputs, and state:** Properties: theme [L40], language [L41], showDeleteDialog [L43], showLogoutDialog [L44], showLanguagePicker [L45], colorScheme [L47], isSelected [L176], colorScheme [L276], bgColor [L277], contentColor [L282], colorScheme [L309], finalTitleColor [L310]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L105: `subtitle = "Manage alerts for orders, promos, and more",`; L107: `onClick = onNavigateToNotifications`; L166: `if (showLanguagePicker) {`; L181: `.background(if (isSelected) colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)`; L191: `color = if (isSelected) colorScheme.primary else colorScheme.onSurface,`; L192: `fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,`; L195: `if (isSelected) {`; L207: `if (showLogoutDialog) {`; L219: `if (showDeleteDialog) {`; L278: `targetValue = if (selected) colorScheme.primary else colorScheme.surfaceVariant,`; L282: `val contentColor = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant`; L288: `.border(1.dp, if (selected) colorScheme.primary else colorScheme.outline, RoundedCornerShape(12.dp))`
- **Dependencies:** Project imports: 26:import com.example.food.data.datastore.AppLanguage; 27:import com.example.food.data.datastore.AppTheme; 28:import com.example.food.ui.components.TopNavBar; 29:import com.example.food.ui.viewmodel.SettingsViewModel; 30:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.animation.animateColorAsState; 4:import androidx.compose.animation.core.tween; 5:import androidx.compose.foundation.background; 6:import androidx.compose.foundation.border; 7:import androidx.compose.foundation.clickable; 8:import androidx.compose.foundation.layout.*; 9:import androidx.compose.foundation.rememberScrollState.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L166: `if (showLanguagePicker) {`; L181: `.background(if (isSelected) colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)`; L191: `color = if (isSelected) colorScheme.primary else colorScheme.onSurface,`; L192: `fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,`; L195: `if (isSelected) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/support/`

##### `app/src/main/java/com/example/food/ui/screens/support/SupportTicketScreen.kt` (316 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** SupportTicketScreen() [L27]; TicketDetailsDialog() [L159]; TicketItem() [L287]
- **Inputs, outputs, and state:** Properties: user [L32], ticketsState [L34], showCreateDialog [L36], selectedCategory [L37], message [L38], createStatus [L39], selectedTicket [L40], state [L66], tickets [L74], responsesState [L165], replyText [L166], isSending [L167]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L66: `when (val state = ticketsState) {`; L75: `if (tickets.isEmpty()) {`; L77: `} else {`; L88: `if (showCreateDialog) {`; L113: `if (createStatus is Resource.Loading) {`; L116: `if (createStatus is Resource.Error) {`; L124: `if (message.isNotBlank()) {`; L128: `if (result is Resource.Success) {`; L147: `if (selectedTicket != null) {`; L201: `when (val state = responsesState) {`; L210: `if (responses.isEmpty()) {`; L212: `} else {`
- **Dependencies:** Project imports: 16:import com.example.food.core.util.Resource; 17:import com.example.food.data.model.SupportTicket; 18:import com.example.food.data.model.TicketCategory; 19:import com.example.food.data.model.TicketResponse; 20:import com.example.food.ui.viewmodel.SupportViewModel; 21:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.foundation.clickable; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.automirrored.filled.ArrowBack; 9:import androidx.compose.material3.*.
- **Implemented vs placeholder/mock:** Explicit markers: 253: placeholder = { Text("Type a reply...") },.
- **Edge/security notes:** Concrete edge/security evidence: L75: `if (tickets.isEmpty()) {`; L88: `if (showCreateDialog) {`; L113: `if (createStatus is Resource.Loading) {`; L116: `if (createStatus is Resource.Error) {`; L124: `if (message.isNotBlank()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/screens/vendor/`

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorAnalyticsScreen.kt` (256 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorAnalyticsScreen() [L28]; RevenueOverviewCard() [L154]; TopMealItem() [L202]; PeakTimesCard() [L226]; TimeSlot() [L251]
- **Inputs, outputs, and state:** Properties: ordersState [L29], orders [L31], validOrders [L34], calendar [L40], currentMonth [L41], currentYear [L42], lastMonth [L45], lastMonthYear [L46], currentMonthRevenue [L48], lastMonthRevenue [L49], last7DaysRevenue [L52], todayStart [L53]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L41: `val currentMonth = calendar.get(Calendar.MONTH)`; L42: `val currentYear = calendar.get(Calendar.YEAR)`; L44: `calendar.add(Calendar.MONTH, -1)`; L45: `val lastMonth = calendar.get(Calendar.MONTH)`; L46: `val lastMonthYear = calendar.get(Calendar.YEAR)`; L65: `val month = cal.get(Calendar.MONTH)`; L66: `val year = cal.get(Calendar.YEAR)`; L68: `if (month == currentMonth && year == currentYear) {`; L70: `} else if (month == lastMonth && year == lastMonthYear) {`; L75: `if (daysAgo in 0..6) {`; L81: `hourCounts[cal.get(Calendar.HOUR_OF_DAY)]++`; L89: `val growthPercentage = if (lastMonthRevenue > 0) {`
- **Dependencies:** Project imports: 18:import com.example.food.ui.components.TopNavBar; 19:import com.example.food.ui.viewmodel.OrderViewModel; 20:import com.example.food.core.util.Resource; 21:import com.example.food.data.model.Order; 22:import com.example.food.data.model.OrderStatus; 23:import com.example.food.data.model.PaymentStatus; 24:import com.example.food.data.model.PaymentMethod. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.filled.*; 9:import androidx.compose.material3.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L68: `if (month == currentMonth && year == currentYear) {`; L70: `} else if (month == lastMonth && year == lastMonthYear) {`; L75: `if (daysAgo in 0..6) {`; L89: `val growthPercentage = if (lastMonthRevenue > 0) {`; L91: `} else if (currentMonthRevenue > 0) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorDashboardScreen.kt` (361 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorDashboardScreen() [L29]; BusinessMetricsGrid() [L139]; MetricCard() [L207]; QuickActionCard() [L231]; PerformanceInsightCard() [L251]; UrgentOrdersList() [L288]; UrgentOrderCard() [L320]
- **Inputs, outputs, and state:** Properties: user [L38], ordersState [L39], vendor [L40], isStoreOpen [L42], paidOrdersState [L49], paidOrders [L51], orders [L140], activeOrders [L141], todayRevenue [L146], pendingPickups [L150], orders [L252], allItems [L253]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L49: `val paidOrdersState = when (val state = ordersState) {`; L57: `else -> state`; L77: `text = if (isStoreOpen) "OPEN" else "CLOSED",`; L78: `color = if (isStoreOpen) Color(0xFF4CAF50) else Color.Red,`; L171: `if (pendingPickups > 0) {`; L260: `val insightText = if (mostPopularMeal != null) {`; L262: `} else {`; L297: `if (orders.isEmpty()) {`; L310: `} else {`; L337: `if (order.orderStatus == com.example.food.data.model.OrderStatus.ARRIVED) Color.Yellow.copy(alpha = 0.1f)`; L338: `else Color(0xFF9C27B0).copy(alpha = 0.1f)`; L343: `if (order.orderStatus == com.example.food.data.model.OrderStatus.ARRIVED) Icons.Default.TableBar else Icons.Default.ShoppingBag,`
- **Dependencies:** Project imports: 22:import com.example.food.ui.viewmodel.OrderViewModel; 23:import com.example.food.ui.viewmodel.UserViewModel; 25:import com.example.food.core.util.Resource; 26:import com.example.food.ui.components.TopNavBar. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.lazy.LazyColumn; 7:import androidx.compose.foundation.shape.CircleShape; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** Explicit markers: 145: // Revenue = sum of actual paid order amounts (no mock multiplier).
- **Edge/security notes:** Concrete edge/security evidence: L77: `text = if (isStoreOpen) "OPEN" else "CLOSED",`; L78: `color = if (isStoreOpen) Color(0xFF4CAF50) else Color.Red,`; L171: `if (pendingPickups > 0) {`; L221: `Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))`; L243: `Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorDiscoveryScreen.kt` (525 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorDiscoveryScreen() [L32]; DiscoveryTopBar() [L141]; VendorCategoryFilter() [L194]; VendorSectionRow() [L222]; SectionHeader() [L243]; VendorCard() [L268]; ShimmerDiscoveryContent() [L436]; VendorListCard() [L485]
- **Inputs, outputs, and state:** Properties: uiState [L37], searchQuery [L38], selectedCategory [L39], colorScheme [L40], isOpen [L318]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L51: `if (uiState.isLoading) {`; L53: `} else {`; L68: `if (searchQuery.isNotBlank() || selectedCategory != null) {`; L74: `VendorListCard(vendor = vendor, onClick = { onNavigateToVendor(vendor.userId) })`; L76: `} else {`; L177: `if (searchQuery.isNotEmpty()) {`; L227: `if (vendors.isEmpty()) return`; L256: `if (showViewAll) {`; L324: `color = if (isOpen) Color(0xFF4CAF50) else Color(0xFFF44336)`; L327: `if (isOpen) "OPEN" else "CLOSED",`; L424: `if (vendor.deliveryFee == 0.0) "Free Delivery" else "$${vendor.deliveryFee} Delivery",`; L427: `color = if (vendor.deliveryFee == 0.0) Color(0xFF009B4D) else MaterialTheme.colorScheme.onSurface`
- **Dependencies:** Project imports: 27:import com.example.food.data.model.Vendor; 28:import com.example.food.data.model.VendorType; 29:import com.example.food.ui.viewmodel.VendorDiscoveryViewModel. Platform imports: 3:import androidx.compose.animation.*; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.clickable; 6:import androidx.compose.foundation.layout.*; 7:import androidx.compose.foundation.lazy.LazyColumn; 8:import androidx.compose.foundation.lazy.LazyRow; 9:import androidx.compose.foundation.lazy.items.
- **Implemented vs placeholder/mock:** Explicit markers: 174: placeholder = { Text("Search restaurants or cuisines...") },.
- **Edge/security notes:** Concrete edge/security evidence: L51: `if (uiState.isLoading) {`; L68: `if (searchQuery.isNotBlank() || selectedCategory != null) {`; L177: `if (searchQuery.isNotEmpty()) {`; L227: `if (vendors.isEmpty()) return`; L256: `if (showViewAll) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorFeedbackScreen.kt` (257 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorFeedbackScreen() [L29]; RatingSummaryCard() [L128]; FeedbackItemRow() [L205]
- **Inputs, outputs, and state:** Properties: feedbackState [L34], state [L55], feedbacks [L80], averageRating [L90], totalReviews [L91], stars [L152], count [L175], fraction [L176], sdf [L224], formattedDate [L225]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L36: `LaunchedEffect(vendorId) {`; L55: `when (val state = feedbackState) {`; L71: `onClick = { feedbackViewModel.fetchVendorFeedback(vendorId) },`; L81: `if (feedbacks.isEmpty()) {`; L89: `} else {`; L153: `for (i in 1..5) {`; L155: `imageVector = if (i <= stars) Icons.Filled.Star else Icons.Filled.StarBorder,`; L174: `for (stars in 5 downTo 1) {`; L176: `val fraction = if (totalReviews > 0) count.toFloat() / totalReviews else 0f`; L236: `for (i in 1..5) {`; L238: `imageVector = if (i <= feedback.rating) Icons.Filled.Star else Icons.Filled.StarBorder,`; L246: `if (feedback.comment.isNotBlank()) {`
- **Dependencies:** Project imports: 20:import com.example.food.core.util.Resource; 21:import com.example.food.data.model.Feedback; 22:import com.example.food.ui.components.TopNavBar; 23:import com.example.food.ui.viewmodel.FeedbackViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.Star.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L74: `Text("Retry", color = Color.White)`; L81: `if (feedbacks.isEmpty()) {`; L155: `imageVector = if (i <= stars) Icons.Filled.Star else Icons.Filled.StarBorder,`; L176: `val fraction = if (totalReviews > 0) count.toFloat() / totalReviews else 0f`; L238: `imageVector = if (i <= feedback.rating) Icons.Filled.Star else Icons.Filled.StarBorder,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorMenuManagementScreen.kt` (504 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorMenuManagementScreen() [L36]; MealFormDialog() [L220]; VendorMealItem() [L437]
- **Inputs, outputs, and state:** Properties: user [L41], mealsState [L42], showAddDialog [L44], mealToEdit [L45], mealToDelete [L46], snackbarHostState [L48], scope [L49], state [L77], meals [L89], updatedMeal [L133], newMeal [L157], id [L197]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L77: `when (val state = mealsState) {`; L90: `if (meals.isEmpty()) {`; L94: `} else {`; L105: `if (result is Resource.Error) {`; L123: `if (showAddDialog || mealToEdit != null) {`; L132: `if (mealToEdit != null) {`; L149: `if (result is Resource.Success) {`; L152: `} else if (result is Resource.Error) {`; L156: `} else {`; L176: `if (result is Resource.Success) {`; L179: `} else if (result is Resource.Error) {`; L189: `if (mealToDelete != null) {`
- **Dependencies:** Project imports: 21:import com.example.food.core.util.Resource; 22:import com.example.food.data.model.Meal; 23:import com.example.food.data.model.MealFilters; 24:import com.example.food.ui.components.TopNavBar; 25:import com.example.food.ui.viewmodel.MealViewModel; 26:import com.example.food.ui.viewmodel.UserViewModel; 27:import com.example.food.data.model.MealTime; 28:import com.example.food.data.model.CuisineType; 29:import com.example.food.data.model.EthiopianFoodCategory; 30:import com.example.food.data.model.OilLevel; 31:import com.example.food.data.model.SpiceLevel; 32:import com.example.food.data.model.ProteinLevel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.Add.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L90: `if (meals.isEmpty()) {`; L105: `if (result is Resource.Error) {`; L123: `if (showAddDialog || mealToEdit != null) {`; L132: `if (mealToEdit != null) {`; L421: `val priceVal = price.toDoubleOrNull() ?: 0.0`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorMenuQRScreen.kt` (181 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorMenuQRScreen() [L26]
- **Inputs, outputs, and state:** Properties: uiState [L31]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L31: `val uiState by viewModel.uiState.collectAsState()`; L33: `LaunchedEffect(vendorId) {`; L48: `when {`; L141: `onClick = { viewModel.regenerateQR() },`
- **Dependencies:** Project imports: 21:import com.example.food.ui.components.TopNavBar; 22:import com.example.food.ui.viewmodel.VendorMenuQRViewModel. Platform imports: 3:import androidx.compose.foundation.Image; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.shape.RoundedCornerShape; 7:import androidx.compose.material.icons.Icons; 8:import androidx.compose.material.icons.filled.QrCode; 9:import androidx.compose.material.icons.filled.Refresh.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L48: `when {`; L55: `uiState.error != null -> {`; L67: `uiState.qrBitmap != null -> {`; L146: `Icon(Icons.Default.Refresh, contentDescription = null)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorOrdersScreen.kt` (386 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorOrdersScreen() [L29]; VendorProfessionalOrderCard() [L149]; OrderStatusBadge() [L363]
- **Inputs, outputs, and state:** Properties: user [L35], ordersState [L36], selectedTab [L38], tabs [L39], targetOrder [L50], filteredOrders [L98], allOrders [L99], orders [L105], context [L154], dateFormat [L155], gmmIntentUri [L249], mapIntent [L252]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L43: `android.util.Log.d("VENDOR_ORDERS", "Fetching orders for vendor: ${it.userId}")`; L49: `if (!highlightOrderId.isNullOrBlank() && ordersState is Resource.Success) {`; L52: `if (targetOrder != null) {`; L53: `selectedTab = when (targetOrder.orderStatus) {`; L60: `else -> selectedTab`; L91: `text = { Text(title, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal) }`; L106: `when (selectedTab) {`; L113: `else -> orders`; L119: `if (ordersState is Resource.Loading) {`; L121: `} else if (filteredOrders.isEmpty()) {`; L127: `} else {`; L162: `width = if (isHighlighted) 2.dp else 1.dp,`
- **Dependencies:** Project imports: 20:import com.example.food.core.util.Resource; 21:import com.example.food.data.model.Order; 22:import com.example.food.data.model.OrderStatus; 23:import com.example.food.ui.viewmodel.OrderViewModel; 24:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.layout.*; 5:import androidx.compose.foundation.lazy.LazyColumn; 6:import androidx.compose.foundation.lazy.items; 7:import androidx.compose.foundation.shape.RoundedCornerShape; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L49: `if (!highlightOrderId.isNullOrBlank() && ordersState is Resource.Success) {`; L52: `if (targetOrder != null) {`; L91: `text = { Text(title, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal) }`; L119: `if (ordersState is Resource.Loading) {`; L121: `} else if (filteredOrders.isEmpty()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorPickupScannerScreen.kt` (375 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** ScanResult [class, L32]; VendorPickupScannerScreen() [L35]; ManualTokenEntry() [L325]
- **Inputs, outputs, and state:** Properties: user [L40], scanState [L41], scannedOrderId [L42], scannedToken [L43], message [L44], scanLauncher [L46], contentStr [L48], securePayload [L49], parts [L70], tokenStr [L90], ordersList [L91], matchingOrder [L92]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L47: `if (result.contents != null) {`; L51: `if (securePayload != null) {`; L56: `when (res) {`; L65: `else -> {}`; L68: `} else {`; L71: `if (parts.size >= 3 && parts[0] == "PICKUP") {`; L76: `when (res) {`; L85: `else -> {}`; L88: `} else if (contentStr.length == 6) {`; L94: `if (matchingOrder != null) {`; L99: `when (res) {`; L366: `onClick = { if (token.isNotBlank()) onVerify(orderId.trim(), token.trim()) },`
- **Dependencies:** Project imports: 25:import com.example.food.core.util.Resource; 26:import com.example.food.ui.components.TopNavBar; 27:import com.example.food.ui.viewmodel.OrderViewModel; 28:import com.example.food.ui.viewmodel.UserViewModel. Platform imports: 3:import androidx.activity.compose.rememberLauncherForActivityResult; 4:import androidx.compose.animation.AnimatedVisibility; 5:import androidx.compose.animation.fadeIn; 6:import androidx.compose.animation.fadeOut; 7:import androidx.compose.foundation.background; 8:import androidx.compose.foundation.layout.*; 9:import androidx.compose.foundation.shape.CircleShape.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L55: `orderViewModel.verifyPickup(user?.userId ?: "", scannedOrderId, scannedToken) { res ->`; L75: `orderViewModel.verifyPickup(user?.userId ?: "", scannedOrderId, scannedToken) { res ->`; L98: `orderViewModel.verifyPickup(user?.userId ?: "", scannedOrderId, scannedToken) { res ->`; L204: `ScanResult.SCANNING -> "Verifying…"`; L281: `onVerify = { ordId, tok ->`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorRegistrationScreen.kt` (447 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorRegistrationScreen() [L34]; RegistrationStepper() [L132]; StepCircle() [L150]; StepperLine() [L181]; BasicInfoStep() [L192]; OperationsStep() [L250]; VerificationStep() [L314]; DocumentUploadItem() [L413]
- **Inputs, outputs, and state:** Properties: currentStep [L40], uiState [L41], colorScheme [L42], colorScheme [L133], active [L151], completed [L152], colorScheme [L153], businessName [L193], description [L194], businessTypes [L195], chunks [L213], selected [L220]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L45: `if (uiState is VendorRegistrationState.Success) {`; L69: `if (targetState > initialState) {`; L71: `} else {`; L77: `when (step) {`; L92: `if (currentStep > 1) {`; L103: `text = if (currentStep == 3) "Submit Application" else "Continue",`; L105: `if (currentStep < 3) {`; L107: `} else {`; L117: `if (uiState is VendorRegistrationState.Error) {`; L160: `.background(if (active) colorScheme.primary else colorScheme.surfaceVariant)`; L161: `.border(2.dp, if (active) colorScheme.primary else colorScheme.outline, CircleShape),`; L164: `if (completed) {`
- **Dependencies:** Project imports: 26:import com.example.food.data.model.VendorType; 27:import com.example.food.data.model.ServiceTag; 28:import com.example.food.ui.components.PrimaryButton; 29:import com.example.food.ui.components.TopNavBar; 30:import com.example.food.ui.viewmodel.VendorRegistrationState; 31:import com.example.food.ui.viewmodel.VendorRegistrationViewModel. Platform imports: 3:import androidx.compose.foundation.layout.ExperimentalLayoutApi; 4:import androidx.compose.animation.*; 5:import androidx.compose.foundation.background; 6:import androidx.compose.foundation.border; 7:import androidx.compose.foundation.clickable; 8:import androidx.compose.foundation.layout.*; 9:import androidx.compose.foundation.rememberScrollState.
- **Implemented vs placeholder/mock:** Explicit markers: 342: placeholder = { Text("Bank Name, Account Number") }.
- **Edge/security notes:** Concrete edge/security evidence: L45: `if (uiState is VendorRegistrationState.Success) {`; L69: `if (targetState > initialState) {`; L92: `if (currentStep > 1) {`; L103: `text = if (currentStep == 3) "Submit Application" else "Continue",`; L105: `if (currentStep < 3) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorStoreScreen.kt` (143 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorStoreScreen() [L26]; StoreProfileHeader() [L79]; StoreStatusCard() [L106]
- **Inputs, outputs, and state:** Properties: user [L31], vendor [L32], isStoreOpen [L34], displayName [L47], displayEmail [L48], initial [L93]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L31: `val user by userViewModel.user.collectAsState()`; L32: `val vendor by vendorStateManager.vendor.collectAsState()`; L64: `onClick = onLogout,`; L93: `val initial = if (name.isNotEmpty()) name.take(1).uppercase() else "V"`; L112: `color = if (isOnline) Color(0xFF4CAF50).copy(alpha = 0.1f) else Color.Red.copy(alpha = 0.1f),`; L114: `border = androidx.compose.foundation.BorderStroke(1.dp, if (isOnline) Color(0xFF4CAF50).copy(alpha = 0.3f) else Color.Red.copy(alpha = 0.3f))`; L123: `text = if (isOnline) "Store is Online" else "Store is Offline",`; L124: `color = if (isOnline) Color(0xFF4CAF50) else Color.Red,`; L128: `text = if (isOnline) "Customers can place orders now" else "You are not receiving new orders",`
- **Dependencies:** Project imports: 21:import com.example.food.ui.components.TopNavBar; 22:import com.example.food.ui.viewmodel.UserViewModel; 23:import com.example.food.ui.viewmodel.VendorStateManager. Platform imports: 3:import androidx.compose.foundation.background; 4:import androidx.compose.foundation.clickable; 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.lazy.LazyColumn; 7:import androidx.compose.foundation.shape.CircleShape; 8:import androidx.compose.foundation.shape.RoundedCornerShape; 9:import androidx.compose.material.icons.Icons.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L93: `val initial = if (name.isNotEmpty()) name.take(1).uppercase() else "V"`; L112: `color = if (isOnline) Color(0xFF4CAF50).copy(alpha = 0.1f) else Color.Red.copy(alpha = 0.1f),`; L114: `border = androidx.compose.foundation.BorderStroke(1.dp, if (isOnline) Color(0xFF4CAF50).copy(alpha = 0.3f) else Color.Red.copy(alpha = 0.3f))`; L123: `text = if (isOnline) "Store is Online" else "Store is Offline",`; L124: `color = if (isOnline) Color(0xFF4CAF50) else Color.Red,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorStorefrontScreen.kt` (673 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorStorefrontScreen() [L39]; VendorHeaderSection() [L303]; VendorInfoCard() [L375]; InfoChip() [L422]; VendorMealSearchBar() [L440]; VendorMenuTabs() [L459]; MealCard() [L488]; MealBadgeSystem() [L552]; EmptyMenuPlaceholder() [L592]; ShimmerStorefrontContent() [L606]
- **Inputs, outputs, and state:** Properties: uiState [L45], scrollBehavior [L46], showReviewsSheet [L47], averageRating [L172], totalReviews [L173], ratingsCount [L174], count [L212], fraction [L213], isOpen [L355], modifier [L428], isSelected [L468]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L71: `if (uiState.isLoading) {`; L73: `} else if (uiState.vendor != null) {`; L112: `if (uiState.filteredMeals.isEmpty()) {`; L116: `} else {`; L129: `if (rowItems.size == 1) {`; L139: `if (showReviewsSheet) {`; L158: `if (uiState.reviews.isEmpty()) {`; L166: `text = "No reviews yet for this vendor.",`; L171: `} else {`; L195: `imageVector = if (index < averageRating.toInt()) Icons.Default.Star else Icons.Default.StarBorder,`; L211: `for (star in 5 downTo 1) {`; L213: `val fraction = if (totalReviews > 0) count.toFloat() / totalReviews else 0f`
- **Dependencies:** Project imports: 32:import com.example.food.data.model.Meal; 33:import com.example.food.data.model.Vendor; 34:import com.example.food.ui.viewmodel.VendorStorefrontViewModel. Platform imports: 3:import androidx.compose.animation.*; 4:import androidx.compose.foundation.background; 5:import androidx.compose.foundation.clickable; 6:import androidx.compose.foundation.layout.*; 7:import androidx.compose.foundation.lazy.LazyColumn; 8:import androidx.compose.foundation.lazy.LazyRow; 9:import androidx.compose.foundation.lazy.grid.GridCells.
- **Implemented vs placeholder/mock:** Explicit markers: 355: val isOpen = true // Mock; 447: placeholder = { Text("Search inside $businessName...") },.
- **Edge/security notes:** Concrete edge/security evidence: L71: `if (uiState.isLoading) {`; L73: `} else if (uiState.vendor != null) {`; L112: `if (uiState.filteredMeals.isEmpty()) {`; L129: `if (rowItems.size == 1) {`; L355: `val isOpen = true // Mock`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/VendorVerificationStateScreen.kt` (119 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorVerificationStateScreen() [L19]; Quad [class, L114]
- **Inputs, outputs, and state:** Properties: icon: ImageVector, [L115], title: String, [L116], message: String, [L117], color: Color [L118]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L35: `val (icon, title, message, color) = when (state) {`; L51: `"Your vendor account has been suspended due to a policy violation. Please contact support for more information.",`; L57: `"Unfortunately, your application was not approved at this time. Please check your email for detailed feedback.",`; L60: `else -> Quad(`; L97: `onClick = onContactSupport,`; L105: `onClick = onNavigateBack,`
- **Dependencies:** Project imports: 16:import com.example.food.ui.viewmodel.VendorUIState. Platform imports: 3:import androidx.compose.foundation.layout.*; 4:import androidx.compose.material.icons.Icons; 5:import androidx.compose.material.icons.filled.*; 6:import androidx.compose.material3.*; 7:import androidx.compose.runtime.Composable; 8:import androidx.compose.ui.Alignment; 9:import androidx.compose.ui.Modifier.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L35: `val (icon, title, message, color) = when (state) {`; L37: `Icons.Default.HourglassEmpty,`; L42: `VendorUIState.Verifying -> Quad(`; L45: `"We are currently verifying your credentials. You will be notified once your account is activated.",`; L70: `contentDescription = null,`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/screens/vendor/components/VendorDeliverySection.kt` (331 lines)

- **Purpose:** Compose screen for the feature named by package and filename.
- **Key declarations:** VendorDeliverySection() [L28]
- **Inputs, outputs, and state:** Properties: isReady [L30], db [L32], coroutineScope [L33], deliveryManager [L34], deliveryBackendApi [L35], context [L36], deliveryRequest [L38], isLoading [L39], errorMessage [L40], hasVendorLocation [L41], showChooseDriverSheet [L42], availableDrivers [L43]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L29: `if (order.orderType != OrderType.DELIVERY) return`; L47: `db.collection(DeliveryConstants.COLLECTION_DELIVERY_REQUESTS)`; L48: `.document(order.orderId)`; L49: `.addSnapshotListener { snapshot, _ ->`; L56: `if (order.vendorId.isNotEmpty()) {`; L57: `try {`; L58: `val doc = db.collection("vendors").document(order.vendorId).get().await()`; L62: `} catch (e: Exception) {`; L68: `if (!isReady && deliveryRequest == null) return`; L130: `val snap = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)`; L133: `.get()`; L134: `.await()`
- **Dependencies:** Project imports: 19:import com.example.food.data.api.DeliveryBackendApi; 20:import com.example.food.data.model.*; 21:import com.example.food.domain.manager.DeliveryManager. Platform imports: 5:import androidx.compose.foundation.layout.*; 6:import androidx.compose.foundation.lazy.LazyColumn; 7:import androidx.compose.foundation.lazy.items; 8:import androidx.compose.material.icons.Icons; 9:import androidx.compose.material.icons.filled.Phone; 10:import androidx.compose.material3.*; 11:import androidx.compose.runtime.*.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L89: `deliveryRequest == null || reqStatus == "CANCELLED" || reqStatus == "EXPIRED" -> {`; L181: `val isExpired = remainingSec <= 0`; L193: `if (isExpired) {`; L300: `deliveryManager.offerToDriver(order.orderId, driver.uid)`; L318: `deliveryManager.offerToDriver(order.orderId, driver.uid)`. Evidence identifies a code path/field, not proof of deployed authorization.

#### Android `ui/theme/`

##### `app/src/main/java/com/example/food/ui/theme/Color.kt` (12 lines)

- **Purpose:** Compose color/typography/theme configuration.
- **Key declarations:** No class/function matched; inspect file-level declarations/constants.
- **Inputs, outputs, and state:** Properties: PrimaryOrange [L5], BackgroundDark [L6], SurfaceDark [L7], TextPrimary [L8], TextSecondary [L9], ErrorRed [L10], DividerColor [L11], CardBackground [L12]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.ui.graphics.Color.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/ui/theme/Theme.kt` (70 lines)

- **Purpose:** Compose color/typography/theme configuration.
- **Key declarations:** FoodTheme() [L50]
- **Inputs, outputs, and state:** Properties: DarkColorScheme [L15], LightColorScheme [L32], colorScheme [L54], view [L56], window [L59]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L54: `val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme`; L57: `if (!view.isInEditMode) {`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 4:import androidx.compose.foundation.isSystemInDarkTheme; 5:import androidx.compose.material3.MaterialTheme; 6:import androidx.compose.material3.darkColorScheme; 7:import androidx.compose.material3.lightColorScheme; 8:import androidx.compose.runtime.Composable; 9:import androidx.compose.runtime.SideEffect; 10:import androidx.compose.ui.graphics.Color.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L54: `val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme`; L57: `if (!view.isInEditMode) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/theme/ThemeManager.kt` (16 lines)

- **Purpose:** Compose color/typography/theme configuration.
- **Key declarations:** ThemeManager [object, L7]; shouldUserDarkTheme() [L9]
- **Inputs, outputs, and state:** No state property matched. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L10: `return when (appTheme) {`
- **Dependencies:** Project imports: 5:import com.example.food.data.datastore.AppTheme. Platform imports: 3:import androidx.compose.foundation.isSystemInDarkTheme; 4:import androidx.compose.runtime.Composable; 5:import com.example.food.data.datastore.AppTheme.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L10: `return when (appTheme) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/theme/Type.kt` (34 lines)

- **Purpose:** Compose color/typography/theme configuration.
- **Key declarations:** No class/function matched; inspect file-level declarations/constants.
- **Inputs, outputs, and state:** Properties: Typography [L10]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No `com.example.food` import detected. Platform imports: 3:import androidx.compose.material3.Typography; 4:import androidx.compose.ui.text.TextStyle; 5:import androidx.compose.ui.text.font.FontFamily; 6:import androidx.compose.ui.text.font.FontWeight; 7:import androidx.compose.ui.unit.sp.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### Android `ui/viewmodel/`

##### `app/src/main/java/com/example/food/ui/viewmodel/AddressViewModel.kt` (58 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** AddressViewModel [class, L12]; fetchAddresses() [L22]; addAddress() [L33]; deleteAddress() [L45]; setDefaultAddress() [L52]
- **Inputs, outputs, and state:** Properties: addressRepository: AddressRepository [L13], _addresses [L16], addresses: StateFlow<List<Address>> [L17], _isLoading [L19], isLoading: StateFlow<Boolean> [L20]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L23: `viewModelScope.launch {`; L24: `_isLoading.value = true`; L25: `try {`; L26: `_addresses.value = addressRepository.getAddresses(userId)`; L27: `} finally {`; L28: `_isLoading.value = false`; L34: `viewModelScope.launch {`; L35: `_isLoading.value = true`; L36: `try {`; L39: `} finally {`; L40: `_isLoading.value = false`; L46: `viewModelScope.launch {`
- **Dependencies:** Project imports: 5:import com.example.food.data.model.Address; 6:import com.example.food.data.repository.AddressRepository. Platform imports: 7:import kotlinx.coroutines.flow.MutableStateFlow; 8:import kotlinx.coroutines.flow.StateFlow; 9:import kotlinx.coroutines.flow.asStateFlow; 10:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L16: `private val _addresses = MutableStateFlow<List<Address>>(emptyList())`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/AdminViewModel.kt` (178 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** AdminViewModel [class, L15]; observeDashboard() [L56]; refreshDashboard() [L67]; fetchUsers() [L71]; toggleUserStatus() [L86]; updateVendorStatus() [L95]; fetchDrivers() [L105]; updateDriverStatus() [L112]; sendBroadcast() [L127]; observeSystemConfig() [L134]; updateSystemConfig() [L142]; observeLogsAndMetrics() [L148]; triggerBackup() [L166]; logAdminActivity() [L173]
- **Inputs, outputs, and state:** Properties: adminUseCase: AdminUseCase [L16], analyticsUseCase: AnalyticsUseCase [L17], _dashboardState [L20], dashboardState: StateFlow<Resource<AdminDashboardData>> [L21], _usersState [L23], usersState: StateFlow<Resource<List<User>>> [L24], _vendorsState [L26], vendorsState: StateFlow<Resource<List<User>>> [L27], _vendorsApplicationsState [L29], vendorsApplicationsState: StateFlow<Resource<List<VendorApplication>>> [L30], _driversState [L32], driversState: StateFlow<Resource<List<Driver>>> [L33], _systemHealth [L35], systemHealth: StateFlow<SystemHealth> [L36], _systemConfigState [L38], systemConfigState: StateFlow<SystemConfig> [L39], _adminLogsState [L41], adminLogsState: StateFlow<List<Map<String, Any>>> [L42], _abuseReportsCountState [L44], abuseReportsCountState: StateFlow<Int> [L45], _lastBackupTimeState [L47], lastBackupTimeState: StateFlow<Long> [L48]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L59: `_dashboardState.value = it`; L60: `if (it is Resource.Success) {`; L61: `_systemHealth.value = analyticsUseCase.getSystemHealth()`; L73: `if (role == UserRole.VENDOR) {`; L74: `_vendorsState.value = Resource.Loading()`; L75: `_vendorsState.value = adminUseCase.getUsers(query, role)`; L77: `_vendorsApplicationsState.value = Resource.Loading()`; L78: `_vendorsApplicationsState.value = adminUseCase.getVendorApplications()`; L79: `} else {`; L89: `if (result is Resource.Success<*>) {`; L98: `if (result is Resource.Success<*>) {`; L119: `if (result is Resource.Success<*>) {`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.*; 7:import com.example.food.domain.usecase.AdminUseCase; 8:import com.example.food.domain.usecase.AnalyticsUseCase; 9:import com.example.food.domain.usecase.VendorAction. Platform imports: 10:import kotlinx.coroutines.flow.MutableStateFlow; 11:import kotlinx.coroutines.flow.StateFlow; 12:import kotlinx.coroutines.flow.asStateFlow; 13:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L71: `fun fetchUsers(query: String = "", role: UserRole? = null) {`; L73: `if (role == UserRole.VENDOR) {`; L75: `_vendorsState.value = adminUseCase.getUsers(query, role)`; L81: `_usersState.value = adminUseCase.getUsers(query, role)`; L99: `fetchUsers(role = UserRole.VENDOR) // Refresh vendor list`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/CartViewModel.kt` (100 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** CartState [class, L14]; CartViewModel [class, L26]; addMeal() [L30]; addMealPlan() [L46]; decreaseMeal() [L59]; decreaseMealPlan() [L72]; removeMeal() [L85]; removeMealPlan() [L91]; clearCart() [L97]
- **Inputs, outputs, and state:** Properties: meals: List<Pair<Meal, Int>> [L15], mealPlans: List<Pair<MealPlan, Int>> [L16], subtotal: Double [L18], mealPrices [L20], planPrices [L21], _cartState [L27], cartState: StateFlow<CartState> [L28], existing [L32], existing [L48], existing [L61], existing [L74]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L22: `return com.example.food.domain.manager.PricingEngine.calculateSubtotal(mealPrices + planPrices)`; L33: `if (existing != null) {`; L35: `if (it.first.id == meal.id) it.first to it.second + 1 else it`; L37: `} else {`; L49: `if (existing != null) {`; L51: `if (it.first.id == plan.id) it.first to it.second + 1 else it`; L53: `} else {`; L61: `val existing = state.meals.find { it.first.id == mealId } ?: return@update state`; L62: `if (existing.second <= 1) {`; L64: `} else {`; L66: `if (it.first.id == mealId) it.first to it.second - 1 else it`; L74: `val existing = state.mealPlans.find { it.first.id == planId } ?: return@update state`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.AnalyticsTracker; 4:import com.example.food.data.model.InteractionType; 7:import com.example.food.data.model.Meal; 8:import com.example.food.data.model.MealPlan. Platform imports: 9:import kotlinx.coroutines.flow.MutableStateFlow; 10:import kotlinx.coroutines.flow.StateFlow; 11:import kotlinx.coroutines.flow.asStateFlow; 12:import kotlinx.coroutines.flow.update.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L33: `if (existing != null) {`; L35: `if (it.first.id == meal.id) it.first to it.second + 1 else it`; L41: `userId?.let { uid ->`; L42: `AnalyticsTracker.logEvent(uid, InteractionType.CART_ADD, meal)`; L49: `if (existing != null) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/CheckoutViewModel.kt` (131 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** CheckoutUiState [class, L21]; CheckoutViewModel [class, L34]; initializeWithSession() [L51]; loadVendor() [L61]; setOrderType() [L71]; updateDeliveryInfo() [L75]; updatePickupInfo() [L79]; updateDineInInfo() [L83]; setPaymentMethod() [L87]; setPlacingOrder() [L91]; placeOrder() [L100]; clearError() [L128]
- **Inputs, outputs, and state:** Properties: orderType: OrderType [L22], deliveryInfo: DeliveryDetails [L24], pickupInfo: TakeawayDetails [L25], dineInInfo: DineInDetails [L26], paymentMethod: PaymentMethod [L27], isLoading: Boolean [L28], error: String? [L29], placedOrder: Order? [L30], vendor: Vendor? [L31], orderRepository [L36], vendorRepository [L37], unifiedOrderManager [L38], _uiState [L43], uiState: StateFlow<CheckoutUiState> [L44], _isPlacingOrder [L46], isPlacingOrder: StateFlow<Boolean> [L47]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L52: `_uiState.value = _uiState.value.copy(`; L62: `if (vendorId.isBlank() || _uiState.value.vendor?.id == vendorId) return`; L65: `if (vendor != null) {`; L66: `_uiState.value = _uiState.value.copy(vendor = vendor)`; L72: `_uiState.value = _uiState.value.copy(orderType = type, error = null)`; L76: `_uiState.value = _uiState.value.copy(deliveryInfo = details)`; L80: `_uiState.value = _uiState.value.copy(pickupInfo = details)`; L84: `_uiState.value = _uiState.value.copy(dineInInfo = details)`; L88: `_uiState.value = _uiState.value.copy(paymentMethod = method)`; L92: `_isPlacingOrder.value = placing`; L118: `if (result is Resource.Error) {`; L120: `} else if (result is Resource.Success) {`
- **Dependencies:** Project imports: 8:import com.example.food.core.util.Resource; 9:import com.example.food.data.model.*; 10:import com.example.food.data.repository.OrderRepository; 11:import com.example.food.domain.manager.OrderStateSynchronizer; 12:import com.example.food.domain.manager.UnifiedOrderManager; 19:import com.example.food.data.repository.VendorRepository. Platform imports: 3:import androidx.compose.runtime.getValue; 4:import androidx.compose.runtime.mutableIntStateOf; 5:import androidx.compose.runtime.setValue; 13:import kotlinx.coroutines.flow.MutableStateFlow; 14:import kotlinx.coroutines.flow.StateFlow; 15:import kotlinx.coroutines.flow.asStateFlow; 16:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L29: `val error: String? = null,`; L62: `if (vendorId.isBlank() || _uiState.value.vendor?.id == vendorId) return`; L65: `if (vendor != null) {`; L118: `if (result is Resource.Error) {`; L120: `} else if (result is Resource.Success) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/DeliveryTrackingViewModel.kt` (76 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** DeliveryTrackingUiState [class, L19]; DeliveryTrackingViewModel [class, L27]; observeDelivery() [L35]; observeDriverLocation() [L60]; onCleared() [L71]
- **Inputs, outputs, and state:** Properties: order: Order? [L20], driverLocation: DriverLocation? [L21], isLocationStale: Boolean [L22], isLoading: Boolean [L23], errorMessage: String? [L24], db [L28], _uiState [L29], uiState: StateFlow<DeliveryTrackingUiState> [L30], orderListener: ListenerRegistration? [L32], locationListener: ListenerRegistration? [L33], order [L44], driverId [L47]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L28: `private val db = FirebaseFirestore.getInstance()`; L38: `orderListener = db.collection("orders").document(orderId)`; L39: `.addSnapshotListener { snapshot, error ->`; L40: `if (error != null) {`; L42: `return@addSnapshotListener`; L50: `if (isOnTheWay && !driverId.isNullOrEmpty()) {`; L52: `} else {`; L62: `locationListener = db.collection("driver_locations").document(driverId)`; L63: `.addSnapshotListener { snapshot, _ ->`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.DeliveryAssignment; 7:import com.example.food.data.model.DriverLocation; 8:import com.example.food.data.model.Order; 9:import com.example.food.data.model.OrderStatus; 10:import com.example.food.data.model.OrderType. Platform imports: 11:import com.google.firebase.firestore.FirebaseFirestore; 12:import com.google.firebase.firestore.ListenerRegistration; 13:import kotlinx.coroutines.flow.MutableStateFlow; 14:import kotlinx.coroutines.flow.StateFlow; 15:import kotlinx.coroutines.flow.asStateFlow; 16:import kotlinx.coroutines.flow.update; 17:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `val order: Order? = null,`; L21: `val driverLocation: DriverLocation? = null,`; L24: `val errorMessage: String? = null`; L40: `if (error != null) {`; L50: `if (isOnTheWay && !driverId.isNullOrEmpty()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/DeliveryViewModel.kt` (295 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** DeliveryUiState [class, L16]; DeliveryViewModel [class, L32]; initDriver() [L48]; observePresence() [L55]; setOnline() [L83]; reportError() [L129]; observeRequests() [L133]; observeActiveRequest() [L156]; fetchOrderAndContact() [L175]; clearActiveDeliveryState() [L186]; observeHistory() [L200]; acceptRequest() [L211]; declineRequest() [L238]; skipRequest() [L245]; markPickedUp() [L253]; markDelivered() [L270]; clearMessages() [L287]; onCleared() [L291]
- **Inputs, outputs, and state:** Properties: driver: Driver? [L17], driverPresence: DriverPresence? [L18], openRequests: List<DeliveryRequest> [L19], activeRequest: DeliveryRequest? [L20], order: Order? [L21], customerContact: DeliveryContact? [L22], historyRequests: List<DeliveryRequest> [L23], skippedRequestIds: Set<String> [L24], isLoading: Boolean [L25], isAccepting: Boolean [L26], isUpdatingPresence: Boolean [L27], errorMessage: String? [L28], repository [L36], db [L38], _uiState [L40], uiState: StateFlow<DeliveryUiState> [L41]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L57: `presenceListener = db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)`; L58: `.document(driverId)`; L59: `.addSnapshotListener { snapshot, error ->`; L60: `if (error != null) {`; L64: `?: "Couldn't load your online status. Check your connection and try again."`; L67: `return@addSnapshotListener`; L74: `if (!currentOrderId.isNullOrEmpty()) {`; L107: `when (val result = driverRepository.setOnline(driver.uid, isOnline)) {`; L190: `db.collection(DeliveryConstants.COLLECTION_DRIVER_PRESENCE)`; L191: `.document(driver.uid)`; L192: `.update(mapOf("currentOrderId" to null, "isAvailable" to true))`; L193: `.await()`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.*; 7:import com.example.food.data.repository.FirebaseDeliveryRepository; 8:import com.example.food.data.repository.OrderRepository. Platform imports: 7:import com.example.food.data.repository.FirebaseDeliveryRepository; 9:import com.google.firebase.firestore.FirebaseFirestore; 10:import com.google.firebase.firestore.ListenerRegistration; 11:import kotlinx.coroutines.Job; 12:import kotlinx.coroutines.flow.*; 13:import kotlinx.coroutines.launch; 14:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L50: `observePresence(driver.uid)`; L51: `observeRequests(driver.uid)`; L52: `observeHistory(driver.uid)`; L83: `fun setOnline(isOnline: Boolean, hasDriverRole: Boolean = true) {`; L84: `if (!hasDriverRole) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/FeedbackViewModel.kt` (66 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** FeedbackViewModel [class, L16]; submitFeedback() [L27]; fetchAllFeedback() [L51]; fetchVendorFeedback() [L59]
- **Inputs, outputs, and state:** Properties: supportUseCase: SupportUseCase [L17], orderRepository: OrderRepository [L18], _feedbackListState [L21], feedbackListState: StateFlow<Resource<List<Feedback>>> [L22], _vendorFeedbackState [L24], vendorFeedbackState: StateFlow<Resource<List<Feedback>>> [L25], vendorId: String? [L35], vendorName: String? [L36], order [L39], result [L46]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L34: `viewModelScope.launch {`; L38: `if (orderId != null) {`; L40: `if (order != null) {`; L52: `viewModelScope.launch {`; L53: `supportUseCase.getFeedbackList(user).collect { result ->`; L54: `_feedbackListState.value = result`; L60: `viewModelScope.launch {`; L61: `supportUseCase.getVendorFeedback(vendorId).collect { result ->`; L62: `_vendorFeedbackState.value = result`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.Feedback; 7:import com.example.food.data.model.User; 8:import com.example.food.domain.usecase.SupportUseCase; 14:import com.example.food.data.repository.OrderRepository. Platform imports: 9:import kotlinx.coroutines.flow.StateFlow; 10:import kotlinx.coroutines.flow.asStateFlow; 11:import kotlinx.coroutines.launch; 12:import kotlinx.coroutines.flow.MutableStateFlow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L31: `orderId: String? = null,`; L35: `var vendorId: String? = null`; L36: `var vendorName: String? = null`; L38: `if (orderId != null) {`; L40: `if (order != null) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/LocationViewModel.kt` (140 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** LocationState [class, L20]; LocationViewModel [class, L32]; initialize() [L38]; checkLocationPermission() [L42]; getCurrentLocation() [L49]; performGeocoding() [L93]; getAddressString() [L124]; resetState() [L137]
- **Inputs, outputs, and state:** Properties: isLoading: Boolean [L21], latitude: Double [L22], longitude: Double [L23], address: String [L24], city: String [L25], subcity: String [L26], woreda: String [L27], street: String [L28], error: String? [L29], _locationState [L33], locationState: StateFlow<LocationState> [L34], fusedLocationClient: FusedLocationProviderClient? [L36]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L43: `return ContextCompat.checkSelfPermission(`; L50: `if (!checkLocationPermission(context)) {`; L54: `return`; L59: `try {`; L61: `if (location != null) {`; L73: `} else {`; L127: `address.thoroughfare?.let { addressParts.add(it) }`; L128: `address.subLocality?.let { addressParts.add(it) }`; L129: `address.subAdminArea?.let { addressParts.add(it) }`; L130: `address.locality?.let { addressParts.add(it) }`; L131: `address.adminArea?.let { addressParts.add(it) }`; L132: `address.countryName?.let { addressParts.add(it) }`
- **Dependencies:** No `com.example.food` import detected. Platform imports: 14:import kotlinx.coroutines.flow.MutableStateFlow; 15:import kotlinx.coroutines.flow.StateFlow; 16:import kotlinx.coroutines.flow.asStateFlow; 17:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L42: `fun checkLocationPermission(context: Context): Boolean {`; L43: `return ContextCompat.checkSelfPermission(`; L45: `Manifest.permission.ACCESS_FINE_LOCATION`; L46: `) == PackageManager.PERMISSION_GRANTED`; L50: `if (!checkLocationPermission(context)) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/MealPlanViewModel.kt` (101 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** MealPlanViewModel [class, L13]; fetchMyPlans() [L29]; fetchDiscoverPlans() [L37]; fetchPlanById() [L45]; selectPlan() [L52]; addMealToCurrentPlan() [L57]; removeMealFromCurrentPlan() [L67]; savePlan() [L77]; clonePlan() [L85]; seedPlans() [L92]
- **Inputs, outputs, and state:** Properties: mealPlanUseCase: MealPlanUseCase [L14], _myPlansState [L17], myPlansState: StateFlow<Resource<List<MealPlan>>> [L18], _discoverPlansState [L20], discoverPlansState: StateFlow<Resource<List<MealPlan>>> [L21], _selectedPlanState [L23], selectedPlanState: StateFlow<Resource<MealPlan>> [L24], _currentPlan [L26], currentPlan: StateFlow<MealPlan?> [L27], plan [L58], result [L60], plan [L68]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L32: `_myPlansState.value = it`; L40: `_discoverPlansState.value = it`; L47: `_selectedPlanState.value = Resource.Loading()`; L48: `_selectedPlanState.value = mealPlanUseCase.getMealPlanById(planId)`; L53: `_currentPlan.value = plan`; L54: `_selectedPlanState.value = Resource.Success(plan)`; L58: `val plan = _currentPlan.value ?: return`; L61: `if (result is Resource.Success) {`; L68: `val plan = _currentPlan.value ?: return`; L71: `if (result is Resource.Success) {`; L78: `val plan = _currentPlan.value ?: return`; L95: `if (result is Resource.Success) {`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.*; 7:import com.example.food.domain.usecase.MealPlanUseCase. Platform imports: 8:import kotlinx.coroutines.flow.MutableStateFlow; 9:import kotlinx.coroutines.flow.StateFlow; 10:import kotlinx.coroutines.flow.asStateFlow; 11:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L26: `private val _currentPlan = MutableStateFlow<MealPlan?>(null)`; L61: `if (result is Resource.Success) {`; L71: `if (result is Resource.Success) {`; L95: `if (result is Resource.Success) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/MealViewModel.kt` (103 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** MealViewModel [class, L18]; fetchMeals() [L34]; updateFilters() [L43]; searchMeals() [L48]; applyCategory() [L52]; createMeal() [L59]; seedMeals() [L66]; seedMealsForVendor() [L73]; deleteMeal() [L80]; updateMeal() [L87]; fetchMealsByVendor() [L94]
- **Inputs, outputs, and state:** Properties: mealUseCase: MealUseCase [L19], _mealsState [L22], mealsState: StateFlow<Resource<List<Meal>>> [L23], _currentFilters [L25], currentFilters: StateFlow<MealFilters> [L26], fetchJob: Job? [L28], result [L61], result [L68], result [L75], result [L82], result [L89]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L36: `fetchJob = viewModelScope.launch {`; L37: `mealUseCase.getFilteredMeals(_currentFilters.value).collect {`; L38: `_mealsState.value = it`; L44: `_currentFilters.value = newFilters`; L60: `viewModelScope.launch {`; L67: `viewModelScope.launch {`; L74: `viewModelScope.launch {`; L81: `viewModelScope.launch {`; L88: `viewModelScope.launch {`; L96: `fetchJob = viewModelScope.launch {`; L97: `mealUseCase.getMealsByVendor(vendorId).collect {`; L98: `_mealsState.value = it`
- **Dependencies:** Project imports: 3:import com.example.food.core.util.AnalyticsTracker; 7:import com.example.food.core.util.Resource; 8:import com.example.food.data.model.Meal; 9:import com.example.food.data.model.MealFilters; 10:import com.example.food.data.model.User; 11:import com.example.food.domain.usecase.MealUseCase. Platform imports: 12:import kotlinx.coroutines.flow.MutableStateFlow; 13:import kotlinx.coroutines.flow.StateFlow; 14:import kotlinx.coroutines.flow.asStateFlow; 15:import kotlinx.coroutines.launch; 16:import kotlinx.coroutines.Job.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L28: `private var fetchJob: Job? = null`; L35: `fetchJob?.cancel()`; L52: `fun applyCategory(category: com.example.food.data.model.EthiopianFoodCategory?, userId: String? = null) {`; L54: `userId?.let { uid ->`; L95: `fetchJob?.cancel()`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/NotificationViewModel.kt` (150 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** NotificationViewModel [class, L21]; startObserving() [L47]; startObservingBroadcasts() [L70]; loadNotifications() [L81]; markAsRead() [L111]; markAllAsRead() [L125]; deleteNotification() [L138]; onCleared() [L144]
- **Inputs, outputs, and state:** Properties: notificationUseCase: NotificationUseCase [L22], stateManager [L25], _notificationsState [L27], notificationsState: State<Resource<List<Notification>>> [L28], _unreadCountState [L30], unreadCountState: State<Int> [L31], _latestBroadcastState [L33], latestBroadcastState: State<com.example.food.data.model.SystemBroadcast? [L34], observationJob: Job? [L36], unreadCountJob: Job? [L37], broadcastJob: Job? [L38], allNotifications [L40]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L48: `if (userId.isBlank()) return`; L58: `if (resource is Resource.Success) {`; L59: `_unreadCountState.value = resource.data ?: 0`; L61: `}.launchIn(viewModelScope)`; L74: `_latestBroadcastState.value = broadcast`; L85: `when (resource) {`; L91: `_notificationsState.value = Resource.Success(stateManager.notifications.value)`; L95: `_notificationsState.value = Resource.Error(resource.message ?: "An error occurred")`; L99: `if (allNotifications.isEmpty()) {`; L100: `_notificationsState.value = Resource.Loading()`; L114: `_notificationsState.value = Resource.Success(stateManager.notifications.value)`; L128: `_notificationsState.value = Resource.Success(stateManager.notifications.value)`
- **Dependencies:** Project imports: 7:import com.example.food.core.util.Resource; 8:import com.example.food.data.model.Notification; 9:import com.example.food.domain.usecase.NotificationUseCase; 15:import com.example.food.domain.manager.NotificationStateManager. Platform imports: 3:import androidx.compose.runtime.State; 4:import androidx.compose.runtime.mutableStateOf; 10:import kotlinx.coroutines.Job; 11:import kotlinx.coroutines.flow.launchIn; 12:import kotlinx.coroutines.flow.onEach; 13:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L33: `private val _latestBroadcastState = mutableStateOf<com.example.food.data.model.SystemBroadcast?>(null)`; L48: `if (userId.isBlank()) return`; L58: `if (resource is Resource.Success) {`; L83: `observationJob = notificationUseCase.observeNotifications(userId, limit = 20, lastTimestamp = lastTimestamp)`; L99: `if (allNotifications.isEmpty()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/OnboardingViewModel.kt` (60 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** OnboardingViewModel [class, L13]; loadOnboardingItems() [L32]; completeOnboarding() [L55]
- **Inputs, outputs, and state:** Properties: onboardingDataStore: OnboardingDataStore [L14], _onboardingCompleted [L17], onboardingCompleted: StateFlow<Boolean> [L18], _onboardingItems [L20], onboardingItems: StateFlow<List<OnboardingItem>> [L21]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L25: `viewModelScope.launch {`; L27: `_onboardingCompleted.value = completed`; L33: `_onboardingItems.value = listOf(`; L42: `description = "Get your meals delivered hot to your doorstep, prepared for quick takeaway, or enjoy dining in at restaurants.",`; L48: `description = "Get AI-powered smart recommendations, find nearby restaurants, and quickly reorders customized just for you.",`; L56: `viewModelScope.launch {`
- **Dependencies:** Project imports: 5:import com.example.food.data.datastore.OnboardingDataStore; 6:import com.example.food.data.model.OnboardingItem. Platform imports: 5:import com.example.food.data.datastore.OnboardingDataStore; 7:import kotlinx.coroutines.flow.MutableStateFlow; 8:import kotlinx.coroutines.flow.StateFlow; 9:import kotlinx.coroutines.flow.asStateFlow; 10:import kotlinx.coroutines.flow.collectLatest; 11:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `private val _onboardingItems = MutableStateFlow<List<OnboardingItem>>(emptyList())`; L36: `description = "Experience authentic Injera, savory Tibs, traditional coffee, and delicious cultural meals from local restaurants.",`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/OrderTrackingViewModel.kt` (44 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** OrderTrackingViewModel [class, L16]; observeOrder() [L23]; checkIn() [L31]; settleBill() [L38]
- **Inputs, outputs, and state:** Properties: orderRepository: OrderRepository [L17], _timelineState [L20], timelineState: StateFlow<Resource<OrderTimeline>> [L21], result [L33], result [L40]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L24: `viewModelScope.launch {`; L25: `orderRepository.observeOrderTimeline(orderId).collect {`; L26: `_timelineState.value = it`; L32: `viewModelScope.launch {`; L39: `viewModelScope.launch {`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.OrderTimeline; 7:import com.example.food.data.repository.OrderRepository. Platform imports: 8:import kotlinx.coroutines.flow.MutableStateFlow; 9:import kotlinx.coroutines.flow.StateFlow; 10:import kotlinx.coroutines.flow.asStateFlow; 11:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/ui/viewmodel/OrderViewModel.kt` (69 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** OrderViewModel [class, L15]; fetchUserOrders() [L25]; fetchVendorOrders() [L33]; placeOrder() [L41]; updateStatus() [L48]; cancelOrder() [L55]; acceptOrder() [L59]; verifyPickup() [L63]
- **Inputs, outputs, and state:** Properties: orderUseCase: OrderUseCase [L16], _userOrders [L19], userOrders: StateFlow<Resource<List<Order>>> [L20], _vendorOrders [L22], vendorOrders: StateFlow<Resource<List<Order>>> [L23], result [L43], result [L50], result [L65]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L26: `viewModelScope.launch {`; L27: `orderUseCase.getMyOrders(userId).collect {`; L28: `_userOrders.value = it`; L34: `viewModelScope.launch {`; L35: `orderUseCase.getIncomingOrders(vendorId).collect {`; L36: `_vendorOrders.value = it`; L42: `viewModelScope.launch {`; L49: `viewModelScope.launch {`; L64: `viewModelScope.launch {`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.Order; 7:import com.example.food.data.model.OrderStatus; 8:import com.example.food.data.model.User; 9:import com.example.food.domain.usecase.OrderUseCase. Platform imports: 10:import kotlinx.coroutines.flow.MutableStateFlow; 11:import kotlinx.coroutines.flow.StateFlow; 12:import kotlinx.coroutines.flow.asStateFlow; 13:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L41: `fun placeOrder(user: User, mealIds: List<String>, mealPlanId: String? = null, onResult: (Resource<Order>) -> Unit) {`; L55: `fun cancelOrder(user: User, orderId: String, onResult: (Resource<Unit>) -> Unit) {`; L56: `updateStatus(user, orderId, OrderStatus.CANCELLED, onResult)`; L63: `fun verifyPickup(vendorId: String, orderId: String, token: String, onResult: (Resource<Unit>) -> Unit) {`; L65: `val result = orderUseCase.verifyPickup(vendorId, orderId, token)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/PaymentViewModel.kt` (216 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** PaymentState [class, L22]; Idle [object, L24]; Loading [object, L27]; CheckoutReady [class, L33]; Success [class, L40]; Error [class, L43]; Verifying [object, L46]; PaymentViewModel [class, L57]; initiatePayment() [L80]; verifyPayment() [L126]; retryPayment() [L203]; resetState() [L211]
- **Inputs, outputs, and state:** Properties: checkoutUrl: String, [L34], txRef: String, [L35], paymentId: String [L36], payment: Payment) : PaymentState() [L40], message: String) : PaymentState() [L43], gateway: ChapaPaymentGateway [L58], TAG [L62], MAX_VERIFY_RETRIES [L63], VERIFY_RETRY_DELAY_MS [L64], _paymentState [L67], paymentState: StateFlow<PaymentState> [L68], currentTxRef: String? [L71]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L91: `try {`; L94: `if (result.success && result.checkoutUrl.isNotEmpty()) {`; L102: `} else {`; L108: `} catch (e: Exception) {`; L128: `if (ref.isNullOrEmpty()) {`; L130: `return`; L137: `for (attempt in 1..MAX_VERIFY_RETRIES) {`; L138: `try {`; L141: `when (response) {`; L145: `if (orderId.isNotEmpty()) {`; L146: `try {`; L153: `} catch (e: Exception) {`
- **Dependencies:** Project imports: 6:import com.example.food.data.api.PaymentBackendApi; 7:import com.example.food.data.gateway.ChapaPaymentGateway; 8:import com.example.food.data.gateway.ChapaInitResponse; 9:import com.example.food.data.model.Payment; 10:import com.example.food.data.model.PaymentMethod; 11:import com.example.food.data.model.PaymentStatus; 12:import com.example.food.domain.gateway.GatewayResponse. Platform imports: 13:import kotlinx.coroutines.flow.MutableStateFlow; 14:import kotlinx.coroutines.flow.StateFlow; 15:import kotlinx.coroutines.flow.asStateFlow; 16:import kotlinx.coroutines.launch; 17:import kotlinx.coroutines.delay.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L46: `object Verifying : PaymentState()`; L63: `private const val MAX_VERIFY_RETRIES = 5`; L64: `private const val VERIFY_RETRY_DELAY_MS = 2000L`; L126: `fun verifyPayment(txRef: String? = null) {`; L129: `_paymentState.value = PaymentState.Error("No transaction to verify")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/PreferenceViewModel.kt` (62 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** PreferenceViewModel [class, L14]; loadPreferences() [L24]; saveOnboardingPreferences() [L32]; savePreferences() [L53]; resetOnboardingStatus() [L59]
- **Inputs, outputs, and state:** Properties: useCase: UserPreferenceUseCase [L15], _preferences [L18], preferences: StateFlow<Resource<UserFoodPreference>> [L19], _onboardingStatus [L21], onboardingStatus: StateFlow<Resource<Unit>?> [L22], newPrefs [L41], result [L48]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L25: `viewModelScope.launch {`; L27: `_preferences.value = it`; L39: `viewModelScope.launch {`; L40: `_onboardingStatus.value = Resource.Loading()`; L49: `_onboardingStatus.value = result`; L54: `viewModelScope.launch {`; L60: `_onboardingStatus.value = null`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.SpiceLevel; 7:import com.example.food.data.model.UserFoodPreference; 8:import com.example.food.domain.usecase.UserPreferenceUseCase. Platform imports: 9:import kotlinx.coroutines.flow.MutableStateFlow; 10:import kotlinx.coroutines.flow.StateFlow; 11:import kotlinx.coroutines.flow.collectLatest; 12:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L21: `private val _onboardingStatus = MutableStateFlow<Resource<Unit>?>(null)`; L60: `_onboardingStatus.value = null`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/ProfileViewModel.kt` (62 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** ProfileState [class, L13]; Idle [object, L14]; Loading [object, L15]; Success [object, L16]; Error [class, L17]; ProfileViewModel [class, L20]; updateGeneralProfile() [L27]; updateCustomerPreferences() [L35]; updateVendorInfo() [L43]; handleResource() [L51]; resetState() [L59]
- **Inputs, outputs, and state:** Properties: message: String) : ProfileState() [L17], profileUseCase: ProfileUseCase [L21], _profileState [L24], profileState: StateFlow<ProfileState> [L25]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L28: `viewModelScope.launch {`; L29: `profileUseCase.updateProfile(user).collect { resource ->`; L36: `viewModelScope.launch {`; L37: `profileUseCase.updateCustomerPreferences(userId, preferences, dietaryNeeds).collect { resource ->`; L44: `viewModelScope.launch {`; L45: `profileUseCase.updateVendorBusinessInfo(userId, cuisineType, address).collect { resource ->`; L52: `when (resource) {`; L53: `is Resource.Loading -> _profileState.value = ProfileState.Loading`; L54: `is Resource.Success -> _profileState.value = ProfileState.Success`; L55: `is Resource.Error -> _profileState.value = ProfileState.Error(resource.message ?: "Update failed")`; L60: `_profileState.value = ProfileState.Idle`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.User; 7:import com.example.food.domain.usecase.ProfileUseCase. Platform imports: 8:import kotlinx.coroutines.flow.MutableStateFlow; 9:import kotlinx.coroutines.flow.StateFlow; 10:import kotlinx.coroutines.flow.asStateFlow; 11:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L52: `when (resource) {`; L55: `is Resource.Error -> _profileState.value = ProfileState.Error(resource.message ?: "Update failed")`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/RecommendationViewModel.kt` (101 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** RecommendationState [class, L14]; Initial [object, L15]; Loading [object, L16]; Success [class, L17]; Error [class, L24]; CartSuggestionsLoaded [class, L27]; RecommendationViewModel [class, L30]; loadHomeRecommendations() [L37]; loadCartSuggestions() [L64]; trackAnalyticsEvent() [L85]; saveUserPreferences() [L91]
- **Inputs, outputs, and state:** Properties: smartPicks: List<ScoredMealResponse> [L18], fastingMeals: List<ScoredMealResponse> [L19], popularInAddis: List<ScoredMealResponse> [L20], reasoning: String [L21], nutritionSummary: String [L22], message: String) : RecommendationState() [L24], suggestions: List<ScoredMealResponse>) : RecommendationState() [L27], repository: RecommendationRepository [L31], _uiState [L34], uiState: StateFlow<RecommendationState> [L35], result [L41], data [L44], _cartSuggestionsState [L61], cartSuggestionsState: StateFlow<RecommendationState> [L62]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L39: `_uiState.value = RecommendationState.Loading`; L40: `try {`; L43: `if (result.isSuccess) {`; L52: `} else {`; L55: `} catch (e: Exception) {`; L65: `if (cartMeals.isEmpty()) {`; L67: `return`; L71: `try {`; L74: `if (result.isSuccess) {`; L76: `} else {`; L79: `} catch (e: Exception) {`; L94: `if (result.isSuccess) {`
- **Dependencies:** Project imports: 5:import com.example.food.data.repository.RecommendationRepository; 6:import com.example.food.domain.model.ScoredMealResponse; 7:import com.example.food.domain.model.AIRecommendationResponse; 12:import com.example.food.data.model.Meal. Platform imports: 8:import kotlinx.coroutines.flow.MutableStateFlow; 9:import kotlinx.coroutines.flow.StateFlow; 10:import kotlinx.coroutines.flow.asStateFlow; 11:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L43: `if (result.isSuccess) {`; L53: `_uiState.value = RecommendationState.Error(result.exceptionOrNull()?.message ?: "Failed to load recommendations")`; L55: `} catch (e: Exception) {`; L65: `if (cartMeals.isEmpty()) {`; L74: `if (result.isSuccess) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/RewardViewModel.kt` (63 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** RewardViewModel [class, L14]; fetchBalance() [L28]; generateCode() [L37]; importPlan() [L44]; redeemPoints() [L55]
- **Inputs, outputs, and state:** Properties: rewardUseCase: RewardUseCase [L15], mpCodeUseCase: MPCodeUseCase [L16], _pointsBalance [L19], pointsBalance: StateFlow<Int> [L20], _importState [L22], importState: StateFlow<Resource<MealPlan>?> [L23], _generatedCode [L25], generatedCode: StateFlow<Resource<String>?> [L26], result [L30], result [L47], result [L57]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L29: `viewModelScope.launch {`; L31: `if (result is Resource.Success) {`; L32: `_pointsBalance.value = result.data ?: 0`; L38: `viewModelScope.launch {`; L39: `_generatedCode.value = Resource.Loading()`; L40: `_generatedCode.value = mpCodeUseCase.generateCode(user, planId)`; L45: `viewModelScope.launch {`; L46: `_importState.value = Resource.Loading()`; L48: `_importState.value = result`; L49: `if (result is Resource.Success) {`; L56: `viewModelScope.launch {`; L58: `if (result is Resource.Success) {`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.domain.usecase.MPCodeUseCase; 7:import com.example.food.domain.usecase.RewardUseCase; 8:import com.example.food.data.model.*. Platform imports: 9:import kotlinx.coroutines.flow.MutableStateFlow; 10:import kotlinx.coroutines.flow.StateFlow; 11:import kotlinx.coroutines.flow.asStateFlow; 12:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L22: `private val _importState = MutableStateFlow<Resource<MealPlan>?>(null)`; L25: `private val _generatedCode = MutableStateFlow<Resource<String>?>(null)`; L31: `if (result is Resource.Success) {`; L49: `if (result is Resource.Success) {`; L58: `if (result is Resource.Success) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/SearchViewModel.kt` (125 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** SearchMode [class, L15]; SearchUiState [class, L19]; SearchViewModel [class, L32]; setMode() [L52]; onQueryChanged() [L57]; setVendorCategory() [L62]; toggleFastingFilter() [L67]; addRecentSearch() [L72]; clearHistory() [L78]; performSearch() [L84]
- **Inputs, outputs, and state:** Properties: searchMode: SearchMode [L20], foodResults: List<Meal> [L21], vendorResults: List<Vendor> [L22], recentSearches: List<String> [L23], isLoading: Boolean [L24], error: String? [L25], selectedVendorCategory: VendorType? [L26], isFastingFilter: Boolean [L27], isVeganFilter: Boolean [L28], isSpicyFilter: Boolean [L29], mealRepository: MealRepository [L33], vendorRepository: VendorRepository [L34], _uiState [L38], uiState: StateFlow<SearchUiState> [L39], _query [L41], query: StateFlow<String> [L42]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L47: `_uiState.value = _uiState.value.copy(recentSearches = searches)`; L53: `_uiState.value = _uiState.value.copy(searchMode = mode)`; L58: `_query.value = newQuery`; L63: `_uiState.value = _uiState.value.copy(selectedVendorCategory = category)`; L68: `_uiState.value = _uiState.value.copy(isFastingFilter = !_uiState.value.isFastingFilter)`; L91: `if (state.searchMode == SearchMode.FOOD) {`; L94: `if (resource is Resource.Success) {`; L98: `if (currentQuery.isNotBlank()) {`; L106: `if (state.isFastingFilter) filtered = filtered.filter { meal: Meal -> meal.fastingFriendly }`; L107: `if (state.isVeganFilter) filtered = filtered.filter { meal: Meal -> meal.veganFriendly }`; L112: `} else {`; L118: `if (resource is Resource.Success) {`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.Meal; 7:import com.example.food.data.model.Vendor; 8:import com.example.food.data.model.VendorType; 9:import com.example.food.data.repository.MealRepository; 10:import com.example.food.data.repository.VendorRepository; 11:import com.example.food.data.repository.RecentSearchRepository. Platform imports: 12:import kotlinx.coroutines.flow.*; 13:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L91: `if (state.searchMode == SearchMode.FOOD) {`; L94: `if (resource is Resource.Success) {`; L98: `if (currentQuery.isNotBlank()) {`; L106: `if (state.isFastingFilter) filtered = filtered.filter { meal: Meal -> meal.fastingFriendly }`; L107: `if (state.isVeganFilter) filtered = filtered.filter { meal: Meal -> meal.veganFriendly }`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/SettingsViewModel.kt` (34 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** SettingsViewModel [class, L13]; setTheme() [L26]; setNotificationsOrder() [L27]; setNotificationsPromo() [L28]; setNotificationsSystem() [L29]; setNotificationsVendor() [L30]; setNotificationsChef() [L31]; setNotificationsSupport() [L32]; setLanguage() [L33]
- **Inputs, outputs, and state:** Properties: repo [L15], theme [L17], notificationsOrder [L18], notificationsPromo [L19], notificationsSystem [L20], notificationsVendor [L21], notificationsChef [L22], notificationsSupport [L23], language [L24]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L17: `val theme = repo.theme.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppTheme.DARK)`; L18: `val notificationsOrder = repo.notificationsOrder.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)`; L19: `val notificationsPromo = repo.notificationsPromo.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)`; L20: `val notificationsSystem = repo.notificationsSystem.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)`; L26: `fun setTheme(theme: AppTheme) = viewModelScope.launch { repo.setTheme(theme) }`; L27: `fun setNotificationsOrder(enabled: Boolean) = viewModelScope.launch { repo.setNotificationsOrder(enabled) }`; L28: `fun setNotificationsPromo(enabled: Boolean) = viewModelScope.launch { repo.setNotificationsPromo(enabled) }`; L29: `fun setNotificationsSystem(enabled: Boolean) = viewModelScope.launch { repo.setNotificationsSystem(enabled) }`; L30: `fun setNotificationsVendor(enabled: Boolean) = viewModelScope.launch { repo.setNotificationsVendor(enabled) }`; L31: `fun setNotificationsChef(enabled: Boolean) = viewModelScope.launch { repo.setNotificationsChef(enabled) }`; L32: `fun setNotificationsSupport(enabled: Boolean) = viewModelScope.launch { repo.setNotificationsSupport(enabled) }`; L33: `fun setLanguage(lang: AppLanguage) = viewModelScope.launch { repo.setLanguage(lang) }`
- **Dependencies:** Project imports: 6:import com.example.food.data.datastore.AppLanguage; 7:import com.example.food.data.datastore.AppTheme; 8:import com.example.food.data.datastore.SettingsRepository. Platform imports: 6:import com.example.food.data.datastore.AppLanguage; 7:import com.example.food.data.datastore.AppTheme; 8:import com.example.food.data.datastore.SettingsRepository; 9:import kotlinx.coroutines.flow.SharingStarted; 10:import kotlinx.coroutines.flow.stateIn; 11:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

##### `app/src/main/java/com/example/food/ui/viewmodel/SmartTableViewModel.kt` (138 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** SmartTableUiState [class, L16]; SmartTableViewModel [class, L27]; checkForActiveBooking() [L47]; parseQRCode() [L54]; loadVendorInfo() [L82]; loadRunningTab() [L89]; settleBill() [L109]; clearError() [L135]
- **Inputs, outputs, and state:** Properties: session: SmartTableSession? [L17], activeBooking: Order? [L18], vendor: Vendor? [L19], runningTab: List<Order> [L20], totalAmount: Double [L21], isLoading: Boolean [L22], error: String? [L23], isSettling: Boolean [L24], sessionManager [L28], orderRepository [L29], vendorRepository [L30], _uiState [L32], uiState: StateFlow<SmartTableUiState> [L33]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L39: `if (session != null) {`; L56: `try {`; L58: `val vendorId = Regex("\"vendorId\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1)`; L59: `val tableId = Regex("\"tableId\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1)`; L60: `val tableNumber = Regex("\"tableNumber\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1)`; L61: `val branchId = Regex("\"branchId\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1)`; L63: `if (vendorId != null && tableId != null && tableNumber != null) {`; L68: `if (activeBooking != null && activeBooking.vendorId == vendorId) {`; L73: `} else {`; L76: `} catch (e: Exception) {`; L77: `_uiState.value = _uiState.value.copy(error = "Scanning failed. Please try again.")`; L92: `if (resource is Resource.Success) {`
- **Dependencies:** Project imports: 6:import com.example.food.core.util.Resource; 7:import com.example.food.data.model.*; 8:import com.example.food.data.repository.OrderRepository; 9:import com.example.food.data.repository.VendorRepository; 10:import com.example.food.domain.manager.TableSessionManager. Platform imports: 11:import kotlinx.coroutines.flow.MutableStateFlow; 12:import kotlinx.coroutines.flow.StateFlow; 13:import kotlinx.coroutines.flow.asStateFlow; 14:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L39: `if (session != null) {`; L63: `if (vendorId != null && tableId != null && tableNumber != null) {`; L68: `if (activeBooking != null && activeBooking.vendorId == vendorId) {`; L76: `} catch (e: Exception) {`; L92: `if (resource is Resource.Success) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/SupportViewModel.kt` (84 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** SupportViewModel [class, L13]; createTicket() [L23]; fetchMyTickets() [L39]; fetchAllTickets() [L47]; updateTicketStatus() [L55]; fetchResponses() [L65]; sendResponse() [L73]
- **Inputs, outputs, and state:** Properties: supportUseCase: SupportUseCase [L14], _ticketsState [L17], ticketsState: StateFlow<Resource<List<SupportTicket>>> [L18], _responsesState [L20], responsesState: StateFlow<Resource<List<TicketResponse>>> [L21], result [L31], result [L57], result [L80]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L30: `viewModelScope.launch {`; L33: `if (result is Resource.Success) {`; L40: `viewModelScope.launch {`; L41: `supportUseCase.getMyTickets(userId).collect {`; L42: `_ticketsState.value = it`; L48: `viewModelScope.launch {`; L49: `supportUseCase.getAllTickets(user).collect {`; L50: `_ticketsState.value = it`; L56: `viewModelScope.launch {`; L59: `if (result is Resource.Success) {`; L66: `viewModelScope.launch {`; L68: `_responsesState.value = it`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.*; 7:import com.example.food.domain.usecase.SupportUseCase. Platform imports: 8:import kotlinx.coroutines.flow.StateFlow; 9:import kotlinx.coroutines.flow.asStateFlow; 10:import kotlinx.coroutines.launch; 11:import kotlinx.coroutines.flow.MutableStateFlow.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L27: `orderId: String? = null,`; L33: `if (result is Resource.Success) {`; L59: `if (result is Resource.Success) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/UserViewModel.kt` (126 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** UserViewModel [class, L12]; fetchUser() [L35]; updateRewardPoints() [L61]; updateRole() [L66]; updateProfile() [L71]; uploadProfilePicture() [L83]; clearError() [L111]; deleteAccount() [L115]
- **Inputs, outputs, and state:** Properties: userRepository: UserRepository [L13], profileRepository: com.example.food.data.repository.UserProfileReposi [L14], _uploadProgress [L17], uploadProgress: StateFlow<Int?> [L18], _user [L20], user: StateFlow<User?> [L21], _isVendorProfileComplete [L23], isVendorProfileComplete: StateFlow<Boolean?> [L24], _errorMessage [L26], errorMessage: StateFlow<String?> [L27], vendorRepository [L29], vendor [L40]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L38: `if (profile != null && profile.role == com.example.food.data.model.UserRole.VENDOR) {`; L39: `try {`; L41: `if (vendor != null) {`; L44: `} else {`; L48: `} catch (e: Exception) {`; L52: `} else {`; L62: `val currentUser = _user.value ?: return`; L67: `val currentUser = _user.value ?: return`; L73: `try {`; L77: `} catch (e: Exception) {`; L84: `val userId = _user.value?.userId ?: return`; L86: `try {`
- **Dependencies:** Project imports: 5:import com.example.food.data.model.User; 6:import com.example.food.data.repository.UserRepository. Platform imports: 7:import kotlinx.coroutines.flow.MutableStateFlow; 8:import kotlinx.coroutines.flow.StateFlow; 9:import kotlinx.coroutines.flow.asStateFlow; 10:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L38: `if (profile != null && profile.role == com.example.food.data.model.UserRole.VENDOR) {`; L41: `if (vendor != null) {`; L48: `} catch (e: Exception) {`; L66: `fun updateRole(newRole: com.example.food.data.model.UserRole) {`; L68: `_user.value = currentUser.copy(role = newRole)`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/VendorDiscoveryViewModel.kt` (114 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** DiscoveryUiState [class, L15]; VendorDiscoveryViewModel [class, L28]; loadDiscoveryData() [L45]; fetchSection() [L84]; onSearchQueryChanged() [L92]; onCategorySelected() [L97]; performFilteredSearch() [L102]
- **Inputs, outputs, and state:** Properties: topRated: List<Vendor> [L16], popular: List<Vendor> [L17], fastDelivery: List<Vendor> [L18], newVendors: List<Vendor> [L19], traditional: List<Vendor> [L20], cafes: List<Vendor> [L21], budget: List<Vendor> [L22], filteredVendors: List<Vendor> [L23], isLoading: Boolean [L24], error: String? [L25], vendorRepository: VendorRepository [L29], _uiState [L32], uiState: StateFlow<DiscoveryUiState> [L33], _searchQuery [L35], searchQuery: StateFlow<String> [L36], _selectedCategory [L38], selectedCategory: StateFlow<VendorType?> [L39]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L47: `_uiState.value = _uiState.value.copy(isLoading = true)`; L53: `fetchSection("rating") { _uiState.value = _uiState.value.copy(topRated = it) }`; L54: `fetchSection("totalOrders") { _uiState.value = _uiState.value.copy(popular = it) }`; L55: `fetchSection("createdAt") { _uiState.value = _uiState.value.copy(newVendors = it) }`; L58: `if (resource is Resource.Success) {`; L59: `_uiState.value = _uiState.value.copy(fastDelivery = resource.data ?: emptyList())`; L64: `if (resource is Resource.Success) {`; L65: `_uiState.value = _uiState.value.copy(traditional = resource.data ?: emptyList())`; L70: `if (resource is Resource.Success) {`; L77: `if (resource is Resource.Success) {`; L86: `if (resource is Resource.Success) {`; L108: `if (resource is Resource.Success) {`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.Vendor; 7:import com.example.food.data.model.VendorType; 8:import com.example.food.data.repository.VendorRepository. Platform imports: 9:import kotlinx.coroutines.flow.MutableStateFlow; 10:import kotlinx.coroutines.flow.StateFlow; 11:import kotlinx.coroutines.flow.asStateFlow; 12:import kotlinx.coroutines.flow.collectLatest; 13:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L58: `if (resource is Resource.Success) {`; L64: `if (resource is Resource.Success) {`; L70: `if (resource is Resource.Success) {`; L77: `if (resource is Resource.Success) {`; L86: `if (resource is Resource.Success) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/VendorMenuQRScannerViewModel.kt` (60 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** VendorMenuQRScannerUiState [class, L13]; VendorMenuQRScannerViewModel [class, L20]; parseQRCode() [L26]; resetState() [L57]
- **Inputs, outputs, and state:** Properties: isLoading: Boolean [L14], vendor: Vendor? [L15], error: String? [L16], scanSuccess: Boolean [L17], vendorRepository: VendorRepository [L21], _uiState [L23], uiState: StateFlow<VendorMenuQRScannerUiState> [L24], payload [L30], vendor [L39]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L27: `viewModelScope.launch {`; L28: `_uiState.value = _uiState.value.copy(isLoading = true, error = null)`; L31: `if (payload == null) {`; L32: `_uiState.value = _uiState.value.copy(`; L36: `return@launch`; L40: `if (vendor == null) {`; L41: `_uiState.value = _uiState.value.copy(`; L45: `return@launch`; L48: `_uiState.value = _uiState.value.copy(`; L58: `_uiState.value = VendorMenuQRScannerUiState()`
- **Dependencies:** Project imports: 5:import com.example.food.core.qr.VendorMenuQRPayload; 6:import com.example.food.data.model.Vendor; 7:import com.example.food.data.repository.VendorRepository. Platform imports: 8:import kotlinx.coroutines.flow.MutableStateFlow; 9:import kotlinx.coroutines.flow.StateFlow; 10:import kotlinx.coroutines.flow.asStateFlow; 11:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `val vendor: Vendor? = null,`; L16: `val error: String? = null,`; L28: `_uiState.value = _uiState.value.copy(isLoading = true, error = null)`; L31: `if (payload == null) {`; L40: `if (vendor == null) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/VendorMenuQRViewModel.kt` (69 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** VendorMenuQRUiState [class, L15]; VendorMenuQRViewModel [class, L23]; loadVendorAndGenerateQR() [L30]; regenerateQR() [L57]
- **Inputs, outputs, and state:** Properties: isLoading: Boolean [L16], qrBitmap: Bitmap? [L17], qrContent: String? [L18], error: String? [L19], vendor: Vendor? [L20], vendorRepository: VendorRepository [L24], qrGeneratorService: VendorQRGeneratorService [L25], _uiState [L27], uiState: StateFlow<VendorMenuQRUiState> [L28], vendorResult [L34], qrBitmap: Bitmap? [L45], qrContent: String [L46]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L31: `viewModelScope.launch {`; L32: `_uiState.value = _uiState.value.copy(isLoading = true, error = null)`; L35: `if (vendorResult == null) {`; L36: `_uiState.value = _uiState.value.copy(`; L40: `return@launch`; L43: `_uiState.value = _uiState.value.copy(vendor = vendorResult)`; L48: `_uiState.value = _uiState.value.copy(`; L52: `error = if (qrBitmap == null) "Failed to generate QR code" else null`; L59: `if (vendor != null) {`; L62: `_uiState.value = _uiState.value.copy(`; L65: `error = if (qrBitmap == null) "Failed to regenerate QR code" else null`
- **Dependencies:** Project imports: 6:import com.example.food.core.util.Resource; 7:import com.example.food.data.model.Vendor; 8:import com.example.food.data.repository.VendorRepository; 9:import com.example.food.domain.manager.VendorQRGeneratorService. Platform imports: 10:import kotlinx.coroutines.flow.MutableStateFlow; 11:import kotlinx.coroutines.flow.StateFlow; 12:import kotlinx.coroutines.flow.asStateFlow; 13:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L17: `val qrBitmap: Bitmap? = null,`; L35: `if (vendorResult == null) {`; L52: `error = if (qrBitmap == null) "Failed to generate QR code" else null`; L59: `if (vendor != null) {`; L65: `error = if (qrBitmap == null) "Failed to regenerate QR code" else null`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/VendorRegistrationViewModel.kt` (129 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** VendorRegistrationState [class, L13]; Idle [object, L14]; Loading [object, L15]; Success [object, L16]; Error [class, L17]; VendorRegistrationViewModel [class, L20]; toggleBusinessType() [L48]; toggleServiceTag() [L58]; uploadFile() [L68]; register() [L80]; resetState() [L126]
- **Inputs, outputs, and state:** Properties: message: String) : VendorRegistrationState() [L17], vendorRepository: VendorRepository [L21], _uiState [L24], uiState: StateFlow<VendorRegistrationState> [L25], businessName [L28], businessTypes [L30], description [L31], phoneNumber [L32], deliveryRadius [L33], cuisineTypes [L34], serviceTags [L37], taxId [L40], bankInfo [L41], mobileMoney [L42], payoutAccountName [L43], licenseUri [L44], sanitationUri [L45], nationalIdUri [L46], ref [L70]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L50: `if (current.contains(type)) {`; L51: `if (current.size > 1) current.remove(type)`; L52: `} else {`; L53: `current.add(type)`; L60: `if (current.contains(tag)) {`; L62: `} else {`; L63: `current.add(tag)`; L69: `return try {`; L72: `ref.putFile(uri).await()`; L73: `ref.downloadUrl.await().toString()`; L74: `} catch (e: Exception) {`; L121: `_uiState.value = VendorRegistrationState.Error("Registration failed. Please try again.")`
- **Dependencies:** Project imports: 5:import com.example.food.data.model.*; 6:import com.example.food.data.repository.VendorRepository. Platform imports: 7:import kotlinx.coroutines.flow.MutableStateFlow; 8:import kotlinx.coroutines.flow.StateFlow; 9:import kotlinx.coroutines.flow.asStateFlow; 10:import kotlinx.coroutines.launch; 11:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L50: `if (current.contains(type)) {`; L51: `if (current.size > 1) current.remove(type)`; L60: `if (current.contains(tag)) {`; L74: `} catch (e: Exception) {`; L81: `if (businessName.value.isBlank() || phoneNumber.value.isBlank()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/VendorStateManager.kt` (87 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** VendorUIState [class, L13]; Loading [object, L14]; OnboardingRequired [object, L15]; PendingReview [object, L16]; Verifying [object, L17]; Active [object, L18]; Suspended [object, L19]; Rejected [object, L20]; NotAVendor [object, L21]; VendorStateManager [class, L24]; startObserving() [L37]; mapVendorToUIState() [L52]; completeOnboarding() [L66]; toggleActiveStatus() [L72]
- **Inputs, outputs, and state:** Properties: repository: VendorRealtimeRepository [L25], statusListener: com.example.food.data.repository.VendorStatusListe [L26], _vendor [L29], vendor: StateFlow<Vendor?> [L30], _uiState [L32], uiState: StateFlow<VendorUIState> [L33], observationJob: kotlinx.coroutines.Job? [L35], currentVendor [L73]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L38: `if (userId == null || userId.isBlank()) {`; L40: `return`; L53: `if (vendor == null) return VendorUIState.OnboardingRequired`; L55: `if (!vendor.profileCompleted) return VendorUIState.OnboardingRequired`; L57: `return when (vendor.verificationStatus) {`; L73: `val currentVendor = _vendor.value ?: return`; L75: `try {`; L77: `.collection("vendors")`; L78: `.document(currentVendor.id)`; L79: `.update("isActive", isActive)`; L80: `.await()`; L81: `} catch (e: Exception) {`
- **Dependencies:** Project imports: 5:import com.example.food.data.model.Vendor; 6:import com.example.food.data.model.VerificationStatus; 7:import com.example.food.data.repository.VendorRealtimeRepository. Platform imports: 8:import kotlinx.coroutines.flow.*; 9:import kotlinx.coroutines.launch; 10:import kotlinx.coroutines.tasks.await.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L17: `object Verifying : VendorUIState()`; L38: `if (userId == null || userId.isBlank()) {`; L53: `if (vendor == null) return VendorUIState.OnboardingRequired`; L55: `if (!vendor.profileCompleted) return VendorUIState.OnboardingRequired`; L59: `VerificationStatus.VERIFYING -> VendorUIState.Verifying`. Evidence identifies a code path/field, not proof of deployed authorization.

##### `app/src/main/java/com/example/food/ui/viewmodel/VendorStorefrontViewModel.kt` (125 lines)

- **Purpose:** Compose-facing feature state and event orchestration.
- **Key declarations:** StorefrontUiState [class, L18]; VendorStorefrontViewModel [class, L30]; loadVendorStorefront() [L39]; onCategorySelected() [L83]; onSearchQueryChanged() [L88]; applyFilters() [L93]
- **Inputs, outputs, and state:** Properties: vendor: Vendor? [L19], meals: List<Meal> [L20], filteredMeals: List<Meal> [L21], reviews: List<Feedback> [L22], categories: List<String> [L23], selectedCategory: String [L24], searchQuery: String [L25], isLoading: Boolean [L26], error: String? [L27], vendorRepository: VendorRepository [L31], mealRepository: MealRepository [L32], supportRepository: SupportRepository [L33], _uiState [L36], uiState: StateFlow<StorefrontUiState> [L37]. Callable parameters and return contracts are defined on the cited declaration lines.
- **Detailed behavior/control flow (line anchors):** L41: `_uiState.value = _uiState.value.copy(isLoading = true)`; L45: `_uiState.value = _uiState.value.copy(vendor = vendor)`; L50: `when (resource) {`; L53: `_uiState.value = _uiState.value.copy(`; L60: `_uiState.value = _uiState.value.copy(`; L66: `_uiState.value = _uiState.value.copy(isLoading = true)`; L75: `if (resource is Resource.Success) {`; L76: `_uiState.value = _uiState.value.copy(reviews = resource.data ?: emptyList())`; L100: `val matchesCategory = when (category) {`; L109: `else -> true`; L112: `val matchesQuery = if (query.isBlank()) {`; L114: `} else {`
- **Dependencies:** Project imports: 5:import com.example.food.core.util.Resource; 6:import com.example.food.data.model.Feedback; 7:import com.example.food.data.model.Meal; 8:import com.example.food.data.model.Vendor; 9:import com.example.food.data.repository.MealRepository; 10:import com.example.food.data.repository.SupportRepository; 11:import com.example.food.data.repository.VendorRepository. Platform imports: 12:import kotlinx.coroutines.flow.MutableStateFlow; 13:import kotlinx.coroutines.flow.StateFlow; 14:import kotlinx.coroutines.flow.asStateFlow; 15:import kotlinx.coroutines.flow.collectLatest; 16:import kotlinx.coroutines.launch.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L19: `val vendor: Vendor? = null,`; L20: `val meals: List<Meal> = emptyList(),`; L21: `val filteredMeals: List<Meal> = emptyList(),`; L75: `if (resource is Resource.Success) {`; L112: `val matchesQuery = if (query.isBlank()) {`. Evidence identifies a code path/field, not proof of deployed authorization.

### A.3 Backend Python file inventory

#### `backend/ai/combo_engine.py` (107 lines)

- **Purpose:** Standalone scoring, knowledge, similarity, or recommendation implementation.
- **Key classes/functions:** class ComboRulesEngine [L6]; def get_valid_addons(context, candidate_meals) [L7]; class ComboScorer [L44]; def score_addon(candidate, context, base_rule_score) [L45]; class ComboEngine [L62]; def __init__() [L63]; def build_cart_suggestions(request) [L67]; def build_single_upsell(target_meal, request) [L93]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L11: `cart_names = [m.name.lower() for m in context.cart_meals]`; L13: `for candidate in candidate_meals:`; L14: `if any(candidate.id == cm.id for cm in context.cart_meals):`; L17: `cart_is_fasting = all(cm.fastingFriendly for cm in context.cart_meals) if context.cart_meals else False`; L18: `if is_fasting_day and cart_is_fasting and not candidate.fastingFriendly:`; L25: `for target_key, rules in ETHIOPIAN_COMBO_RULES.items():`; L26: `if any(target_key in cn for cn in cart_names):`; L27: `if any(addon in c_name for addon in rules["addons"]):`; L32: `weather_rule = CONTEXTUAL_RULES.get(context.weather)`; L33: `if weather_rule:`; L34: `if any(bt in c_name for bt in weather_rule["boost_tags"]) or any(bt in tag.lower() for tag in candidate.tags for bt in weather_rule["boost_tags"]):`; L35: `if base_score == 0.0:`
- **Dependencies:** Project imports: from app.models.combo import CartContext, ComboRequest, ComboRecommendation; from app.models.recommendation import Meal. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L14: `if any(candidate.id == cm.id for cm in context.cart_meals):`; L17: `cart_is_fasting = all(cm.fastingFriendly for cm in context.cart_meals) if context.cart_meals else False`; L18: `if is_fasting_day and cart_is_fasting and not candidate.fastingFriendly:`; L26: `if any(target_key in cn for cn in cart_names):`; L27: `if any(addon in c_name for addon in rules["addons"]):`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/ai/ethiopian_food_knowledge.py` (113 lines)

- **Purpose:** Standalone scoring, knowledge, similarity, or recommendation implementation.
- **Key classes/functions:** No class/function declaration (initializer or constants-only module).
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L61: `"reason": "Perfect sides for Shiro."`; L84: `"reason": "Perfect for the rainy weather."`
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** Explicit markers: 100: # 7. Popularity Intelligence (Mock weights for scoring).
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/ai/nutrition_engine.py` (101 lines)

- **Purpose:** Standalone scoring, knowledge, similarity, or recommendation implementation.
- **Key classes/functions:** class NutritionEngine [L20]; def __init__() [L21]; def analyze_meal(meal) [L24]; def generate_nutritional_labels(meal) [L41]; def score_for_health_goal(meal, goal) [L60]; def constrain_excessive_oil(recent_orders, candidate_meals) [L86]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L31: `for key, p in NUTRITION_PROFILES.items():`; L32: `if key in meal_name:`; L39: `return profile`; L46: `if profile["protein"] == "high":`; L49: `if profile["oil"] == "low":`; L52: `if meal.fastingFriendly or profile["veg"] == "high":`; L55: `if profile["protein"] == "high" and profile["oil"] == "low":`; L58: `return labels`; L65: `if goal == "high_protein" and profile["protein"] == "high":`; L68: `if goal == "low_oil":`; L69: `if profile["oil"] == "low":`; L71: `elif profile["oil"] == "high":`
- **Dependencies:** Project imports: from app.models.recommendation import Meal. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L32: `if key in meal_name:`; L46: `if profile["protein"] == "high":`; L49: `if profile["oil"] == "low":`; L52: `if meal.fastingFriendly or profile["veg"] == "high":`; L55: `if profile["protein"] == "high" and profile["oil"] == "low":`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/ai/preference_learning.py` (5 lines)

- **Purpose:** Standalone scoring, knowledge, similarity, or recommendation implementation.
- **Key classes/functions:** class PreferenceLearningEngine [L4]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L5: `pass`
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** Explicit markers: 1: # Placeholder for future Reinforcement Learning or Collaborative Filtering Model.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/ai/recommendation_engine.py` (99 lines)

- **Purpose:** Standalone scoring, knowledge, similarity, or recommendation implementation.
- **Key classes/functions:** class RecommendationEngine [L5]; def __init__() [L8]; def _generate_explanation(meal, breakdown, current_day, pref) [L21]; def score_meals(candidate_meals, pref, current_time, current_day) [L43]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L23: `if breakdown["fasting"] == 1.0 and current_day in ["Wednesday", "Friday"]:`; L24: `return f"Recommended because you often order fasting foods on {current_day}s."`; L26: `if breakdown["time"] == 1.0:`; L27: `return f"A perfect choice for this time of day."`; L29: `if breakdown["history"] == 1.0:`; L30: `return "Recommended because you frequently order and enjoy this."`; L32: `if breakdown["preference"] > 0.8:`; L33: `return "Matches your spice tolerance and dietary preferences closely."`; L35: `if breakdown["similarity"] > 0.7:`; L36: `return "Recommended because it shares ingredients and spice profile with your favorites."`; L38: `if breakdown["popularity"] > 0.8:`; L39: `return "Highly rated and trending among other users."`
- **Dependencies:** Project imports: from app.models.recommendation import Meal, UserFoodPreference, ScoredMeal. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L23: `if breakdown["fasting"] == 1.0 and current_day in ["Wednesday", "Friday"]:`; L26: `if breakdown["time"] == 1.0:`; L29: `if breakdown["history"] == 1.0:`; L32: `if breakdown["preference"] > 0.8:`; L35: `if breakdown["similarity"] > 0.7:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/ai/scoring_engine.py` (97 lines)

- **Purpose:** Standalone scoring, knowledge, similarity, or recommendation implementation.
- **Key classes/functions:** class ScoringEngine [L5]; def __init__() [L8]; def calculate_preference_score(meal, pref) [L11]; def calculate_similarity_score(candidate, pref, candidate_meals) [L34]; def calculate_history_score(meal, pref) [L52]; def calculate_fasting_score(meal, current_day, pref) [L59]; def calculate_time_score(meal, current_time) [L75]; def calculate_popularity_score(meal) [L96]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L15: `if pref.fastingMode and meal.fastingFriendly:`; L19: `ing_intel = INGREDIENT_INTELLIGENCE.get(meal_name)`; L20: `if ing_intel:`; L21: `if ing_intel["spice_level"] == pref.spiceTolerance:`; L23: `elif meal.spiceLevel == pref.spiceTolerance:`; L26: `if meal.category in pref.frequentlyOrderedCategories:`; L29: `if meal.vendorId in pref.favoriteVendors:`; L32: `return min(1.0, score)`; L35: `if not pref.favoriteMeals:`; L36: `return 0.0`; L39: `for fav_id in pref.favoriteMeals:`; L45: `for rec in recommendations:`
- **Dependencies:** Project imports: from app.models.recommendation import Meal, UserFoodPreference. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `if pref.fastingMode and meal.fastingFriendly:`; L20: `if ing_intel:`; L21: `if ing_intel["spice_level"] == pref.spiceTolerance:`; L26: `if meal.category in pref.frequentlyOrderedCategories:`; L29: `if meal.vendorId in pref.favoriteVendors:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/ai/similarity_engine.py` (163 lines)

- **Purpose:** Standalone scoring, knowledge, similarity, or recommendation implementation.
- **Key classes/functions:** class MLSimilarityEngine [L9]; def __init__() [L10]; def precompute_similarity_matrix(all_meals) [L16]; def get_precomputed_similar(target_meal_id, all_meals, top_n) [L45]; def compute_similar_meals(target_meal_id, candidate_meals, top_n) [L57]; def _generate_explainability(target, candidate, breakdown) [L152]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L19: `if not all_meals:`; L20: `return`; L22: `self.meal_index_map = {m.id: i for i, m in enumerate(all_meals)}`; L25: `ingredients_texts = [" ".join([i.replace(" ", "") for i in m.ingredients]) for m in all_meals]`; L27: `try:`; L30: `except ValueError:`; L34: `tags_texts = [" ".join([t.replace(" ", "") for t in m.tags]) for m in all_meals]`; L36: `try:`; L39: `except ValueError:`; L46: `if self.similarity_matrix is None or target_meal_id not in self.meal_index_map:`; L47: `return []`; L54: `similar_indices = [i[0] for i in sim_scores[1:top_n+1]]`
- **Dependencies:** Project imports: from app.models.recommendation import Meal, ScoredMeal. Framework/provider imports: import numpy as np; import pandas as pd; from sklearn.feature_extraction.text import TfidfVectorizer; from sklearn.metrics.pairwise import cosine_similarity.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L19: `if not all_meals:`; L26: `vectorizer_ing = TfidfVectorizer(token_pattern=r"(?u)\b\w+\b")`; L35: `vectorizer_tags = TfidfVectorizer(token_pattern=r"(?u)\b\w+\b")`; L76: `vectorizer_ing = TfidfVectorizer(token_pattern=r"(?u)\b\w+\b")`; L85: `vectorizer_tags = TfidfVectorizer(token_pattern=r"(?u)\b\w+\b")`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/__init__.py` (8 lines)

- **Purpose:** Backend package initializer or source module.
- **Key classes/functions:** No class/function declaration (initializer or constants-only module).
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/ai/gemini_client.py` (47 lines)

- **Purpose:** Prompt/Gemini/AI recommendation integration.
- **Key classes/functions:** class GeminiClient [L9]; def __init__() [L10]; def generate_recommendations(prompt) [L24]; def _call_gemini_api(prompt) [L33]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L7: `logger = logging.getLogger("gemini-client")`; L9: `class GeminiClient:`; L12: `if not self.settings.gemini_api_key:`; L13: `logger.error("GEMINI_API_KEY is not configured!")`; L16: `genai.configure(api_key=self.settings.gemini_api_key)`; L18: `model_name=self.settings.gemini_model_name,`; L28: `if not self.settings.gemini_api_key:`; L29: `raise ValueError("Gemini API Key missing")`; L30: `return self._call_gemini_api(prompt)`; L33: `def _call_gemini_api(self, prompt: str) -> dict:`; L35: `logger.info(f"Sending prompt to Gemini (Model: {self.settings.gemini_model_name})")`; L42: `logger.info(f"Raw Gemini response: {raw_text}")`
- **Dependencies:** Project imports: from app.config import get_settings. Framework/provider imports: import google.generativeai as genai.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L4: `from tenacity import retry, stop_after_attempt, wait_exponential`; L12: `if not self.settings.gemini_api_key:`; L28: `if not self.settings.gemini_api_key:`; L32: `@retry(stop=stop_after_attempt(3), wait=wait_exponential(multiplier=1, min=2, max=10))`; L45: `except Exception as e:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/ai/prompt_builder.py` (67 lines)

- **Purpose:** Prompt/Gemini/AI recommendation integration.
- **Key classes/functions:** class EthiopianFoodPromptBuilder [L3]; def build_recommendation_prompt(available_meals, user_habits, context) [L5]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L15: `f"- ID: {m.get('id')}, Name: {m.get('name')}, Vendor: {m.get('vendorName')}, "`; L16: `f"Tags: {m.get('tags')}, MealTime: {m.get('mealTime')}, "`; L17: `f"SpiceLevel: {m.get('spiceLevel')}, Price: {m.get('price')}"`; L18: `for m in available_meals`; L67: `return prompt`
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L22: `You are the 'ZapFood Smart Assistant'. Your mission is to provide the most authentic,`; L36: `2. FASTING ADHERENCE: If 'fastingMode' is true, NEVER recommend meat or dairy.`; L37: `3. MEAL TIME: If it's BREAKFAST time, prioritize breakfast items.`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/ai/recommendation_service.py` (174 lines)

- **Purpose:** Prompt/Gemini/AI recommendation integration.
- **Key classes/functions:** class RecommendationService [L11]; def __init__() [L12]; async def get_ai_recommendations(user_id, user_profile) [L18]; def _map_to_scored_meal(meal, reason) [L156]; def _get_fallback_recommendations(reason) [L164]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L3: `from app.ai.gemini_client import GeminiClient`; L13: `self.gemini = GeminiClient()`; L33: `user_fasting_mode = user_profile.get("fastingMode", False)`; L59: `user_spice = user_profile.get("spicePreference", "MEDIUM").upper()`; L77: `"orderHistory": [h.get("mealId") for h in history if h.get("interactionType") == "PURCHASE"],`; L78: `"favoriteMeals": user_profile.get("favoriteFoods", []),`; L79: `"repeatedMeals": patterns.get("repeated_meal_ids", []),`; L80: `"topCategories": user_profile.get("favoriteCategories", []),`; L82: `"spicePreference": user_profile.get("spicePreference", "MEDIUM"),`; L83: `"budgetPreference": user_profile.get("budgetPreference", "STANDARD")`; L119: `valid_ids = [m['id'] for m in candidates_for_gemini]`; L120: `for mid in response.get("recommendedMealIds", []):`
- **Dependencies:** Project imports: from app.ai.gemini_client import GeminiClient; from app.ai.prompt_builder import EthiopianFoodPromptBuilder; from app.repositories.meal_repository import MealRepository; from app.repositories.behavior_repository import BehaviorRepository; from app.services.behavior_service import BehaviorService. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L22: `if not all_meals:`; L38: `if 5 <= hour < 10: current_meal_time = "BREAKFAST"`; L50: `if is_fasting_friendly:`; L55: `if effective_fasting and not is_fasting_friendly:`; L60: `meal_spice = m.spiceLevel.upper() if m.spiceLevel else "MEDIUM"`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/auth/__init__.py` (105 lines)

- **Purpose:** Backend package initializer or source module.
- **Key classes/functions:** async def verify_firebase_token(token) [L22]; async def require_auth(credentials) [L57]; async def get_current_user(credentials) [L78]; def require_roles() [L88]; async def _role_checker(user) [L93]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L27: `if not is_firebase_connected():`; L30: `try:`; L31: `decoded = firebase_auth.verify_id_token(token)`; L32: `except Exception as exc:`; L34: `raise HTTPException(`; L40: `uid = decoded.get("uid") or decoded.get("user_id") or decoded.get("sub")`; L41: `if not uid:`; L42: `raise HTTPException(`; L48: `user_doc = await get_document("users", uid)`; L49: `role = (user_doc or {}).get("role")`; L53: `"email": decoded.get("email"),`; L94: `role = user.get("role")`
- **Dependencies:** Project imports: from app.services.firebase_client import get_document, initialize_firebase, is_firebase_connected. Framework/provider imports: from fastapi import Depends, HTTPException, status; from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer; from firebase_admin import auth as firebase_auth.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L11: `from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer`; L58: `credentials: HTTPAuthorizationCredentials | None = Depends(security_scheme),`; L65: `credentials is None`; L66: `or credentials.scheme.lower() != "bearer"`; L67: `or not credentials.credentials.strip()`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/config.py` (64 lines)

- **Purpose:** Environment-backed backend settings.
- **Key classes/functions:** class Settings [L6]; def is_chapa_configured() [L46]; class Config [L53]; def get_settings() [L59]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L17: `chapa_secret_key: Optional[str] = None`; L18: `chapa_public_key: Optional[str] = None`; L19: `chapa_webhook_secret: Optional[str] = None`; L20: `chapa_base_url: str = "https://api.chapa.co/v1"`; L23: `gemini_api_key: Optional[str] = None`; L24: `gemini_model_name: str = "gemini-2.0-flash"`; L46: `def is_chapa_configured(self) -> bool:`; L48: `return (`; L49: `bool(self.chapa_secret_key)`; L50: `and "xxxxxxxx" not in (self.chapa_secret_key or "")`; L64: `return Settings()`
- **Dependencies:** No internal project import matched. Framework/provider imports: from pydantic_settings import BaseSettings.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L13: `firebase_credentials_path: Optional[str] = "./firebase-service-account.json"`; L17: `chapa_secret_key: Optional[str] = None`; L19: `chapa_webhook_secret: Optional[str] = None`; L31: `jwt_secret_key: str = "dev-secret-key-change-in-production"`; L47: `"""Check if Chapa secret key has been set to a real value."""`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/main.py` (174 lines)

- **Purpose:** FastAPI composition, startup/lifespan, middleware, and router mounting.
- **Key classes/functions:** async def lifespan(app) [L54]; async def _assignment_timeout_scanner() [L90]; async def root() [L167]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L47: `logger = logging.getLogger("chapa-backend")`; L63: `logger.info("  Chapa Payment Backend — Starting Up")`; L67: `logger.info(f"  Chapa URL   : {settings.chapa_base_url}")`; L78: `if settings.is_chapa_configured:`; L79: `logger.info("  Chapa Key   : ✓ Configured")`; L81: `logger.warning("  Chapa Key   : ✗ Not configured (using placeholder)")`; L109: `stop_event.set()`; L115: `logger.info("Chapa Payment Backend — Shutting down")`; L122: `title="Chapa Payment Backend",`; L125: `"food delivery app. Handles Chapa API integration, webhook "`; L166: `@app.get("/", include_in_schema=False)`; L170: `"service": "Chapa Payment Backend",`
- **Dependencies:** Project imports: from app.config import get_settings; from app.services.assignment_service import AssignmentService; from app.services.firebase_client import initialize_firebase, is_firebase_connected; from app.routes.health import router as health_router; from app.routes.payments import router as payments_router; from app.routes.recommendations import router as recommendations_router; from app.routes.similarity import router as similarity_router; from app.routes.combos import router as combos_router; from app.routes.ai_routes import router as ai_router; from app.routes.analytics_routes import router as analytics_router; from app.routes.delivery_assignment import router as delivery_assignment_router. Framework/provider imports: from fastapi import FastAPI; from fastapi.middleware.cors import CORSMiddleware.
- **Implemented vs placeholder/mock:** Explicit markers: 81: logger.warning("  Chapa Key   : ✗ Not configured (using placeholder)"); 143: "*",                           # TODO: Restrict in production.
- **Edge/security notes:** Concrete edge/security evidence: L75: `logger.warning("  Firebase    : ✗ Not connected (check credentials)")`; L90: `async def _assignment_timeout_scanner():`; L96: `await asyncio.to_thread(service.scan_expired_offers)`; L125: `"food delivery app. Handles Chapa API integration, webhook "`; L145: `allow_credentials=True,`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/models/__init__.py` (3 lines)

- **Purpose:** Pydantic/API/domain models.
- **Key classes/functions:** No class/function declaration (initializer or constants-only module).
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/models/ai_api.py` (43 lines)

- **Purpose:** Pydantic/API/domain models.
- **Key classes/functions:** class AIPersonalizedRequest [L4]; class AICartComboRequest [L11]; class ScoredMealResponse [L15]; class AIAnalyticsEventRequest [L25]; class AIRecommendationResponse [L31]; class AIChatRequest [L36]; class AIChatResponse [L40]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. Framework/provider imports: from pydantic import BaseModel.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/models/behavior.py` (25 lines)

- **Purpose:** Pydantic/API/domain models.
- **Key classes/functions:** class BehaviorEvent [L5]; class AnalyticsSummary [L20]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. Framework/provider imports: from pydantic import BaseModel, Field.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/models/combo.py` (20 lines)

- **Purpose:** Pydantic/API/domain models.
- **Key classes/functions:** class CartContext [L5]; class ComboRequest [L12]; class ComboRecommendation [L17]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** Project imports: from app.models.recommendation import Meal. Framework/provider imports: from pydantic import BaseModel.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/models/recommendation.py` (76 lines)

- **Purpose:** Pydantic/API/domain models.
- **Key classes/functions:** class Meal [L4]; def mealTimes() [L26]; class UserFoodPreference [L29]; def spiceTolerance() [L42]; def frequentlyOrderedCategories() [L46]; def favoriteMeals() [L50]; def dislikedMeals() [L54]; class RecommendationRequest [L57]; class ScoredMeal [L63]; class RecommendationResponse [L69]; class SimilarityRequest [L73]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L27: `return self.mealTime`; L43: `return self.spicePreference`; L47: `return self.favoriteCategories`; L51: `return self.favoriteFoods`; L55: `return []`
- **Dependencies:** No internal project import matched. Framework/provider imports: from pydantic import BaseModel, Field.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/models/schemas.py` (152 lines)

- **Purpose:** Pydantic/API/domain models.
- **Key classes/functions:** class PaymentStatus [L23]; class PaymentMethod [L32]; class ApiResponse [L43]; def ok(data, message) [L54]; def error(message, data) [L58]; class HealthStatus [L66]; class InitializePaymentRequest [L80]; class InitializePaymentResponse [L86]; class VerifyPaymentRequest [L97]; class VerifyPaymentResponse [L102]; class ChapaWebhookPayload [L116]; def transaction_ref() [L128]; class PaymentDocument [L137]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L55: `return cls(success=True, message=message, data=data)`; L59: `return cls(success=False, message=message, data=data)`; L71: `chapa_configured: bool = False`; L82: `order_id: str = Field(..., min_length=1, description="Firestore order document ID")`; L88: `checkout_url: str = Field(..., description="Chapa hosted checkout page URL")`; L90: `payment_id: str = Field(..., description="Firestore payment document ID")`; L116: `class ChapaWebhookPayload(BaseModel):`; L130: `return self.tx_ref or self.trx_ref or ""`; L137: `class PaymentDocument(BaseModel):`; L149: `chapaRef: str | None = None`
- **Dependencies:** No internal project import matched. Framework/provider imports: from pydantic import BaseModel, Field.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L97: `class VerifyPaymentRequest(BaseModel):`; L98: `"""Query for GET /api/payments/verify/{tx_ref}."""`; L102: `class VerifyPaymentResponse(BaseModel):`; L103: `"""Returned after verifying a transaction with Chapa."""`; L116: `class ChapaWebhookPayload(BaseModel):`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/repositories/__init__.py` (205 lines)

- **Purpose:** Backend persistence/repository implementation.
- **Key classes/functions:** class PaymentRepository [L26]; async def create_payment(order_id, user_id, amount, method, currency) [L34]; async def get_payment_by_id(payment_id) [L71]; async def get_payment_by_order_id(order_id) [L75]; async def get_payment_by_tx_ref(tx_ref) [L82]; async def update_status(payment_id, status, transaction_ref, chapa_ref, checkout_url) [L89]; async def is_order_paid(order_id) [L119]; class OrderRepository [L125]; async def get_order(order_id) [L133]; async def update_payment_status(order_id, status) [L140]; async def get_order_total(order_id) [L159]; async def get_order_customer(order_id) [L166]; class UserRepository [L181]; async def get_user(user_id) [L189]; async def get_user_email(user_id) [L193]; async def get_user_phone(user_id) [L200]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L58: `"chapaRef": None,`; L64: `success = await set_document(self.COLLECTION, payment_id, payment_data)`; L73: `return await get_document(self.COLLECTION, payment_id)`; L94: `chapa_ref: str | None = None,`; L107: `if chapa_ref is not None:`; L108: `updates["chapaRef"] = chapa_ref`; L112: `success = await update_document(self.COLLECTION, payment_id, updates)`; L122: `return payment is not None and payment.get("status") == "SUCCESS"`; L164: `return order.get("totalAmount", 0.0)`; L191: `return await get_document(self.COLLECTION, user_id)`; L198: `return user.get("email")`; L205: `return user.get("phoneNumber")`
- **Dependencies:** Project imports: from app.services.firebase_client import (. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L46: `payment_id = str(uuid.uuid4())`; L65: `if not success:`; L80: `return results[0] if results else None`; L120: `"""Check if an order already has a successful payment (duplicate prevention)."""`; L190: `"""Fetch a user document by Firebase UID."""`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/repositories/behavior_repository.py` (62 lines)

- **Purpose:** Backend persistence/repository implementation.
- **Key classes/functions:** class BehaviorRepository [L9]; def __init__() [L10]; def collection() [L16]; def add_event(event) [L20]; def get_user_behavior(user_id, limit) [L32]; def get_all_behavior(limit) [L49]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L16: `def collection(self):`; L18: `return get_firestore_client().collection(self._collection_name)`; L21: `if not is_firebase_connected():`; L23: `return False`; L24: `try:`; L25: `doc_ref = self.collection.document(event.id)`; L26: `doc_ref.set(event.model_dump())`; L27: `return True`; L28: `except Exception as e:`; L30: `return False`; L33: `if not is_firebase_connected():`; L34: `return []`
- **Dependencies:** Project imports: from app.models.behavior import BehaviorEvent; from app.config import get_settings; from app.services.firebase_client import get_firestore_client, is_firebase_connected. Framework/provider imports: from google.cloud.firestore_v1.base_query import FieldFilter.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L21: `if not is_firebase_connected():`; L28: `except Exception as e:`; L33: `if not is_firebase_connected():`; L45: `except Exception as e:`; L50: `if not is_firebase_connected():`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/repositories/delivery_repository.py` (171 lines)

- **Purpose:** Backend persistence/repository implementation.
- **Key classes/functions:** def utc_now() [L20]; def to_utc_datetime(value) [L25]; class DeliveryRepository [L42]; def _db() [L54]; def get_order(order_id) [L57]; def get_request(order_id) [L65]; def list_offered_requests() [L73]; def list_online_available_presence() [L88]; def get_driver_profile(uid) [L104]; def get_driver_location(uid) [L112]; def run_request_transaction(order_id, callback) [L120]; def _in_tx(tx) [L134]; def save_vendor_no_driver_notification(order_id, vendor_id) [L146]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L58: `doc = self._db().collection(self.COLLECTION_ORDERS).document(order_id).get()`; L66: `doc = self._db().collection(self.COLLECTION_REQUESTS).document(order_id).get()`; L76: `.collection(self.COLLECTION_REQUESTS)`; L78: `.get()`; L91: `.collection(self.COLLECTION_PRESENCE)`; L94: `.get()`; L105: `doc = self._db().collection(self.COLLECTION_DRIVERS).document(uid).get()`; L113: `doc = self._db().collection(self.COLLECTION_LOCATIONS).document(uid).get()`; L130: `req_ref = db.collection(self.COLLECTION_REQUESTS).document(order_id)`; L135: `snap = req_ref.get(transaction=tx)`; L141: `tx.update(req_ref, updates)`; L169: `self._db().collection(self.COLLECTION_NOTIFICATIONS).document(notif_id).set(payload)`
- **Dependencies:** Project imports: from app.services.firebase_client import get_firestore_client. Framework/provider imports: from firebase_admin import firestore as fb_firestore.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L100: `data.setdefault("uid", doc.id)`; L104: `def get_driver_profile(self, uid: str) -> dict[str, Any] | None:`; L105: `doc = self._db().collection(self.COLLECTION_DRIVERS).document(uid).get()`; L108: `data.setdefault("uid", doc.id)`; L112: `def get_driver_location(self, uid: str) -> dict[str, Any] | None:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/repositories/meal_repository.py` (70 lines)

- **Purpose:** Backend persistence/repository implementation.
- **Key classes/functions:** class MealRepository [L9]; def __init__() [L10]; def _fetch_meals_from_firestore() [L16]; def get_available_meals() [L54]; def get_meals_by_ids(meal_ids) [L68]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L23: `meals_ref = db.collection("meals").where("isAvailable", "==", True)`; L33: `name=data.get("name", ""),`; L34: `vendorId=data.get("vendorId", ""),`; L35: `vendorName=data.get("vendorName", "ZapFood Vendor"),`; L36: `price=float(data.get("price", 0.0)),`; L37: `category=data.get("category", "traditional"),`; L38: `tags=data.get("tags", []),`; L39: `ingredients=data.get("ingredients", []),`; L40: `spiceLevel=data.get("spiceLevel", "medium"),`; L41: `fastingFriendly=data.get("fastingFriendly", False),`; L42: `veganFriendly=data.get("veganFriendly", False),`; L43: `popularityScore=data.get("popularityScore", 50),`
- **Dependencies:** Project imports: from app.models.recommendation import Meal; from app.services.firebase_client import get_firestore_client, is_firebase_connected. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L17: `if not is_firebase_connected():`; L47: `except Exception as map_err:`; L50: `except Exception as e:`; L57: `if self._cache and (current_time - self._last_fetch_time) < self._cache_ttl:`; L62: `if fresh_meals:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/repositories/recommendation_repository.py` (4 lines)

- **Purpose:** Backend persistence/repository implementation.
- **Key classes/functions:** class RecommendationRepository [L1]; def save_recommendation_history(user_id, recommendations) [L2]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L4: `pass`
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** Explicit markers: 3: # TODO: Save to Firebase for analytics.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/repositories/user_repository.py` (50 lines)

- **Purpose:** Backend persistence/repository implementation.
- **Key classes/functions:** class UserRepository [L8]; def _get_default_preferences() [L9]; def get_user_preferences(user_id) [L22]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L10: `return UserFoodPreference(`; L28: `user_doc = db.collection("users").document(user_id).get()`; L34: `prefs_data = data.get("preferences", {})`; L38: `favoriteCategories=prefs_data.get("favoriteCategories", ["traditional"]),`; L39: `favoriteVendors=prefs_data.get("favoriteVendors", []),`; L40: `spicePreference=prefs_data.get("spicePreference", "MEDIUM"),`; L41: `fastingMode=prefs_data.get("fastingMode", False),`; L42: `dietaryType=prefs_data.get("dietaryType", "ANY"),`; L43: `budgetPreference=prefs_data.get("budgetPreference", "STANDARD"),`; L44: `favoriteFoods=prefs_data.get("favoriteFoods", []),`; L45: `preferredMealTime=prefs_data.get("preferredMealTime", "ANY"),`; L46: `lastUpdated=prefs_data.get("lastUpdated")`
- **Dependencies:** Project imports: from app.models.recommendation import UserFoodPreference; from app.services.firebase_client import get_firestore_client, is_firebase_connected. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L23: `if not is_firebase_connected():`; L30: `if not user_doc.exists:`; L48: `except Exception as e:`; L49: `logger.error(f"Failed to fetch user preferences from Firestore: {e}")`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/routes/__init__.py` (3 lines)

- **Purpose:** FastAPI route module and HTTP handlers.
- **Key classes/functions:** No class/function declaration (initializer or constants-only module).
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/routes/ai_routes.py` (277 lines)

- **Purpose:** FastAPI route module and HTTP handlers.
- **Key classes/functions:** def format_response(scored_meals, start_time) [L24]; async def get_personalized_recommendations(request) [L48]; async def get_similar_meals(meal_id) [L71]; async def get_combos(meal_id) [L85]; async def get_trending_meals() [L116]; async def get_fasting_meals() [L141]; async def get_breakfast_meals() [L159]; async def get_recommended_vendors(user_id) [L176]; async def log_analytics_event(event) [L181]; async def chat_with_ai(request) [L201]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L47: `@router.post("/recommendations", response_model=AIRecommendationResponse)`; L70: `@router.get("/meals/{meal_id}/similar", response_model=AIRecommendationResponse)`; L84: `@router.get("/combos/{meal_id}", response_model=AIRecommendationResponse)`; L115: `@router.get("/trending", response_model=AIRecommendationResponse)`; L140: `@router.get("/fasting", response_model=AIRecommendationResponse)`; L158: `@router.get("/breakfast", response_model=AIRecommendationResponse)`; L175: `@router.get("/vendors/recommended/{user_id}")`; L180: `@router.post("/analytics/event")`; L187: `db.collection("ai_analytics").add({`; L200: `@router.post("/chat", response_model=AIChatResponse)`; L237: `reply_text = response_dict.get("replyText", "I found some great options for you!")`; L239: `except Exception as gemini_err:`
- **Dependencies:** Project imports: from app.models.ai_api import AIPersonalizedRequest, AICartComboRequest, AIRecommendationResponse, ScoredMealResponse, AIAnalyticsEventRequest, AIChatRequest, AIChatResponse; from app.repositories.meal_repository import MealRepository; from app.repositories.user_repository import UserRepository; from app.models.recommendation import ScoredMeal; from app.services.firebase_client import get_firestore_client, is_firebase_connected; from app.ai.gemini_client import GeminiClient. Framework/provider imports: from fastapi import APIRouter, HTTPException, Depends.
- **Implemented vs placeholder/mock:** Explicit markers: 25: # Build similarity matrix periodically or on startup ideally, but doing it here for the mock; 177: # Stub for personalized vendor feed; 234: # Use existing JSON parsing in gemini client with mock fallback if Gemini fails/key missing; 240: print(f"Gemini API call failed, using mock fallback: {gemini_err}"); 241: # Heuristic-based mock dietitian fallback.
- **Edge/security notes:** Concrete edge/security evidence: L3: `from fastapi import APIRouter, HTTPException, Depends`; L54: `if request.fastingMode:`; L67: `except Exception as e:`; L144: `pref = user_repo.get_user_preferences("fasting_user") # Mocking a fasting user`; L240: `print(f"Gemini API call failed, using mock fallback: {gemini_err}")`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/routes/analytics_routes.py` (54 lines)

- **Purpose:** FastAPI route module and HTTP handlers.
- **Key classes/functions:** def get_behavior_service() [L11]; async def track_behavior(event, service) [L15]; def get_recommendation_service() [L29]; def get_user_repository() [L32]; async def get_ai_recommendations(user_id, service, user_repo) [L36]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L2: `from fastapi import APIRouter, Depends, HTTPException`; L8: `router = APIRouter(prefix="/api", tags=["Analytics & AI"])`; L12: `return BehaviorService()`; L14: `@router.post("/analytics/track", response_model=None)`; L17: `service: BehaviorService = Depends(get_behavior_service)`; L23: `if not success:`; L24: `raise HTTPException(status_code=500, detail="Failed to log event")`; L25: `return {"status": "ok"}`; L30: `return RecommendationService()`; L33: `return UserRepository()`; L35: `@router.get("/recommendations/ai/{user_id}", response_model=None)`; L54: `return result`
- **Dependencies:** Project imports: from app.models.behavior import BehaviorEvent; from app.services.behavior_service import BehaviorService; from app.ai.recommendation_service import RecommendationService; from app.config import get_settings; from app.repositories.user_repository import UserRepository. Framework/provider imports: from fastapi import APIRouter, Depends, HTTPException.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L2: `from fastapi import APIRouter, Depends, HTTPException`; L23: `if not success:`; L24: `raise HTTPException(status_code=500, detail="Failed to log event")`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/routes/combos.py` (30 lines)

- **Purpose:** FastAPI route module and HTTP handlers.
- **Key classes/functions:** async def get_recommended_combo_for_meal(meal_id, request) [L10]; async def get_cart_suggestions(request) [L26]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L9: `@router.post("/recommended/{meal_id}", response_model=List[ComboRecommendation])`; L11: `try:`; L14: `target_meal = next((m for m in request.candidate_meals if m.id == meal_id), None)`; L15: `if not target_meal:`; L16: `target_meal = next((m for m in request.context.cart_meals if m.id == meal_id), None)`; L18: `if not target_meal:`; L19: `raise HTTPException(status_code=404, detail="Target meal not found in candidates or context.")`; L21: `return builder.build_single_upsell(target_meal, request)`; L22: `except Exception as e:`; L23: `raise HTTPException(status_code=500, detail=str(e))`; L25: `@router.post("/cart-suggestions", response_model=List[ComboRecommendation])`; L27: `try:`
- **Dependencies:** Project imports: from app.models.combo import ComboRequest, ComboRecommendation. Framework/provider imports: from fastapi import APIRouter, HTTPException.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L1: `from fastapi import APIRouter, HTTPException`; L14: `target_meal = next((m for m in request.candidate_meals if m.id == meal_id), None)`; L15: `if not target_meal:`; L16: `target_meal = next((m for m in request.context.cart_meals if m.id == meal_id), None)`; L18: `if not target_meal:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/routes/delivery_assignment.py` (34 lines)

- **Purpose:** FastAPI route module and HTTP handlers.
- **Key classes/functions:** def get_assignment_service() [L16]; async def auto_assign_driver(order_id, user, service) [L29]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L8: `from fastapi import APIRouter, Depends`; L13: `router = APIRouter(prefix="/delivery", tags=["Delivery Assignment"])`; L17: `return AssignmentService()`; L20: `@router.post(`; L31: `user: dict = Depends(require_vendor),`; L32: `service: AssignmentService = Depends(get_assignment_service),`; L34: `return service.start_auto_assign(order_id=order_id, vendor_uid=user["uid"])`
- **Dependencies:** Project imports: from app.auth import require_vendor; from app.services.assignment_service import AssignmentService. Framework/provider imports: from fastapi import APIRouter, Depends.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L10: `from app.auth import require_vendor`; L25: `"online driver when fresh locations are unavailable) and advances on timeout. "`; L26: `"Requires a valid Firebase ID token belonging to the owning VENDOR."`; L34: `return service.start_auto_assign(order_id=order_id, vendor_uid=user["uid"])`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/routes/health.py` (42 lines)

- **Purpose:** FastAPI route module and HTTP handlers.
- **Key classes/functions:** async def health_check() [L23]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L8: `from fastapi import APIRouter`; L14: `router = APIRouter(tags=["System"])`; L17: `@router.get(`; L37: `chapa_configured=settings.is_chapa_configured,`; L42: `return ApiResponse.ok(data=status, message="Payment backend is running")`
- **Dependencies:** Project imports: from app.config import get_settings; from app.models.schemas import ApiResponse, HealthStatus; from app.services.firebase_client import is_firebase_connected. Framework/provider imports: from fastapi import APIRouter.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/routes/payments.py` (170 lines)

- **Purpose:** FastAPI route module and HTTP handlers.
- **Key classes/functions:** async def initialize_payment(request) [L31]; async def verify_payment(tx_ref) [L64]; async def chapa_webhook(request, chapa_signature) [L89]; async def webhook_stats() [L154]; async def payment_return() [L164]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L25: `@router.post(`; L29: `description="Create a Chapa transaction for an order. Returns a checkout URL.",`; L58: `@router.get(`; L83: `@router.post(`; L86: `summary="Chapa Webhook",`; L87: `description="Receives payment event notifications from Chapa.",`; L89: `async def chapa_webhook(`; L91: `chapa_signature: str | None = Header(None, alias="Chapa-Signature"),`; L105: `if not validate_webhook_signature(raw_body, chapa_signature):`; L115: `tx_ref = payload.get("tx_ref") or payload.get("trx_ref") or ""`; L116: `status = payload.get("status") or ""`; L117: `ref_id = payload.get("ref_id")`
- **Dependencies:** Project imports: from app.models.schemas import (; from app.services.payment_service import get_payment_service, PaymentServiceError; from app.services.webhook_security import (. Framework/provider imports: from fastapi import APIRouter, Request, Header; from fastapi.responses import RedirectResponse.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L2: `Payment Routes — Live Chapa payment endpoints with webhook security.`; L14: `VerifyPaymentResponse,`; L17: `from app.services.webhook_security import (`; L18: `validate_webhook_signature,`; L19: `get_webhook_stats,`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/routes/recommendations.py` (107 lines)

- **Purpose:** FastAPI route module and HTTP handlers.
- **Key classes/functions:** async def get_personalized_recommendations(request) [L10]; async def get_homefeed_recommendations(request) [L28]; async def get_trending_recommendations(request) [L46]; async def get_fasting_recommendations(request) [L76]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L9: `@router.post("/personalized", response_model=RecommendationResponse)`; L12: `try:`; L20: `return RecommendationResponse(`; L24: `except Exception as e:`; L25: `raise HTTPException(status_code=500, detail=str(e))`; L27: `@router.post("/homefeed", response_model=RecommendationResponse)`; L30: `try:`; L38: `return RecommendationResponse(`; L42: `except Exception as e:`; L43: `raise HTTPException(status_code=500, detail=str(e))`; L45: `@router.post("/trending", response_model=RecommendationResponse)`; L75: `@router.post("/fasting", response_model=RecommendationResponse)`
- **Dependencies:** Project imports: from app.models.recommendation import RecommendationRequest, RecommendationResponse. Framework/provider imports: from fastapi import APIRouter, HTTPException.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L2: `from fastapi import APIRouter, HTTPException`; L24: `except Exception as e:`; L25: `raise HTTPException(status_code=500, detail=str(e))`; L42: `except Exception as e:`; L43: `raise HTTPException(status_code=500, detail=str(e))`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/routes/similarity.py` (79 lines)

- **Purpose:** FastAPI route module and HTTP handlers.
- **Key classes/functions:** async def get_similar_meals_get(meal_id) [L12]; async def get_similar_meals_post(meal_id, request) [L40]; async def get_because_you_liked(meal_id, request) [L64]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L11: `@router.get("/meals/{meal_id}/similar", response_model=RecommendationResponse)`; L18: `try:`; L22: `if not candidate_meals:`; L23: `return RecommendationResponse(recommendations=[], processing_time_ms=0)`; L32: `return RecommendationResponse(`; L36: `except Exception as e:`; L37: `raise HTTPException(status_code=500, detail=str(e))`; L39: `@router.post("/meals/{meal_id}/similar", response_model=RecommendationResponse)`; L46: `try:`; L56: `return RecommendationResponse(`; L60: `except Exception as e:`; L63: `@router.post("/because-you-liked/{meal_id}", response_model=RecommendationResponse)`
- **Dependencies:** Project imports: from app.models.recommendation import SimilarityRequest, RecommendationResponse; from app.repositories.meal_repository import MealRepository. Framework/provider imports: from fastapi import APIRouter, HTTPException, Depends.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L2: `from fastapi import APIRouter, HTTPException, Depends`; L22: `if not candidate_meals:`; L36: `except Exception as e:`; L37: `raise HTTPException(status_code=500, detail=str(e))`; L60: `except Exception as e:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/__init__.py` (3 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** No class/function declaration (initializer or constants-only module).
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/services/assignment_service.py` (456 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** def can_transition_request_status(current, next_status) [L39]; def extract_lat_lon(geo) [L46]; def haversine_km(lat1, lon1, lat2, lon2) [L62]; class RankedCandidate [L78]; class AssignmentService [L84]; def __init__(repository, settings, clock) [L90]; def _now() [L100]; def find_candidates(pickup_location, declined_by, now) [L104]; def start_auto_assign(order_id, vendor_uid) [L172]; def _tx_callback(current) [L206]; def process_expired_offer(order_id) [L327]; def _tx_callback(current) [L341]; def scan_expired_offers() [L441]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L43: `return next_status in ALLOWED_REQUEST_TRANSITIONS.get(current, set())`; L55: `lat = geo.get("latitude", geo.get("lat"))`; L56: `lon = geo.get("longitude", geo.get("lng", geo.get("lon")))`; L126: `uid = pres.get("uid") or ""`; L129: `if not pres.get("isOnline") or not pres.get("isAvailable"):`; L131: `if pres.get("currentOrderId"):`; L135: `if not driver_profile or driver_profile.get("verificationStatus") != "APPROVED":`; L138: `pres_updated = to_utc_datetime(pres.get("updatedAt")) or now`; L184: `if order.get("vendorId") != vendor_uid:`; L350: `if current.get("autoAssignEnabled") is False:`; L436: `if outcome.pop("notifyVendor", False) and outcome.get("vendorId"):`; L450: `if req.get("autoAssignEnabled") is not True:`
- **Dependencies:** Project imports: from app.config import Settings, get_settings; from app.repositories.delivery_repository import (. Framework/provider imports: from fastapi import HTTPException, status.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L3: `and timeout/deadline progression for Delivery 9.`; L29: `"OFFERED": {"OFFERED", "ACCEPTED", "OPEN", "EXPIRED", "CANCELLED"},`; L175: `Verifies ownership because Admin SDK bypasses Firestore security rules.`; L186: `status_code=status.HTTP_403_FORBIDDEN,`; L187: `detail="Forbidden: you do not own this order",`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/behavior_service.py` (106 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** class BehaviorService [L10]; def __init__(repository) [L11]; def process_event(event) [L14]; def get_user_patterns(user_id) [L39]; def build_preference_summary(patterns) [L83]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L20: `if 6 <= hour < 11:`; L22: `elif 11 <= hour < 15:`; L56: `if b.get("mealCategory"):`; L58: `if b.get("mealTime"):`; L60: `if b.get("interactionType") == "PURCHASE" and b.get("mealId"):`; L64: `if b.get("fastingRelevant"):`; L67: `if b.get("metadata", {}).get("isFastingChoice"):`; L92: `if patterns.get("top_categories"):`; L95: `if patterns.get("favorite_meal_times"):`; L98: `if patterns.get("fasting_adherence_score", 0) > 0.7:`; L100: `elif patterns.get("fasting_adherence_score", 0) > 0.3:`; L103: `if patterns.get("repeated_meal_ids"):`
- **Dependencies:** Project imports: from app.models.behavior import BehaviorEvent; from app.repositories.behavior_repository import BehaviorRepository. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `if 6 <= hour < 11:`; L32: `if weekday in [2, 4]:`; L46: `if not behaviors:`; L56: `if b.get("mealCategory"):`; L58: `if b.get("mealTime"):`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/chapa_client.py` (402 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** class ChapaInitResult [L33]; class ChapaVerifyResult [L43]; class ChapaClient [L62]; def __init__() [L77]; async def initialize_transaction(amount, email, first_name, last_name, tx_ref, phone_number, callback_url, return_url, customization_title, customization_description, meta) [L88]; async def verify_transaction(tx_ref) [L194]; async def _post(path, payload) [L258]; async def _get(path) [L265]; async def _request(method, url, json_data) [L270]; def _generate_tx_ref() [L365]; def _parse_error_response(response) [L371]; async def _wait_before_retry(attempt) [L383]; def get_chapa_client() [L397]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L33: `class ChapaInitResult:`; L43: `class ChapaVerifyResult:`; L62: `class ChapaClient:`; L157: `return ChapaInitResult(`; L168: `if status == "success" and data.get("checkout_url"):`; L174: `return ChapaInitResult(`; L187: `return ChapaInitResult(`; L211: `return ChapaVerifyResult(`; L230: `return ChapaVerifyResult(`; L249: `return ChapaVerifyResult(`; L338: `except httpx.TimeoutException:`; L345: `except httpx.ConnectError as e:`
- **Dependencies:** Project imports: from app.config import get_settings. Framework/provider imports: import httpx.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L12: `- GET  /transaction/verify/{tx_ref} → Verify transaction status`; L43: `class ChapaVerifyResult:`; L69: `verify = await client.verify_transaction(tx_ref)`; L80: `self._secret_key = settings.chapa_secret_key`; L82: `"Authorization": f"Bearer {self._secret_key}",`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/combo/__init__.py` (1 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** No class/function declaration (initializer or constants-only module).
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/services/combo/combo_builder.py` (59 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** class ComboBuilder [L7]; def __init__() [L8]; def build_cart_suggestions(request) [L12]; def build_single_upsell(target_meal, request) [L43]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L13: `if not request.context.cart_meals:`; L14: `return []`; L21: `for candidate, reason, base_score in valid_addons:`; L25: `if not reason:`; L26: `if len(request.context.cart_meals) == 1:`; L28: `else:`; L41: `return recommendations[:request.top_n]`; L59: `return self.build_cart_suggestions(temp_request)`
- **Dependencies:** Project imports: from app.models.combo import ComboRequest, ComboRecommendation, CartContext; from app.models.recommendation import Meal; from app.services.combo.rules_engine import ComboRulesEngine; from app.services.combo.combo_scorer import ComboScorer. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L13: `if not request.context.cart_meals:`; L25: `if not reason:`; L26: `if len(request.context.cart_meals) == 1:`; L28: `else:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/combo/combo_scorer.py` (24 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** class ComboScorer [L4]; def score_addon(candidate, context, base_rule_score) [L5]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L9: `cart_vendors = {m.vendorId for m in context.cart_meals}`; L10: `if candidate.vendorId in cart_vendors:`; L19: `if context.cart_meals:`; L20: `avg_cart_price = sum(m.price for m in context.cart_meals) / len(context.cart_meals)`; L21: `if candidate.price <= avg_cart_price * 0.5:`; L22: `score += 0.1 # Bonus for cheap add-ons`; L24: `return min(1.0, score)`
- **Dependencies:** Project imports: from app.models.combo import CartContext; from app.models.recommendation import Meal. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L10: `if candidate.vendorId in cart_vendors:`; L19: `if context.cart_meals:`; L21: `if candidate.price <= avg_cart_price * 0.5:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/combo/knowledge_base.py` (44 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** No class/function declaration (initializer or constants-only module).
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L38: `"reason": "Perfect for this rainy weather."`; L42: `"reason": "Refreshing for a hot day."`
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/services/combo/rules_engine.py` (51 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** class ComboRulesEngine [L6]; def get_valid_addons(context, candidate_meals) [L7]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L15: `cart_names = [m.name.lower() for m in context.cart_meals]`; L17: `for candidate in candidate_meals:`; L19: `if any(candidate.id == cm.id for cm in context.cart_meals):`; L24: `cart_is_fasting = all(cm.fastingFriendly for cm in context.cart_meals) if context.cart_meals else False`; L25: `if is_fasting_day and cart_is_fasting and not candidate.fastingFriendly:`; L33: `for target_key, rules in ETHIOPIAN_COMBO_RULES.items():`; L34: `if any(target_key in cn for cn in cart_names):`; L35: `if any(addon in c_name for addon in rules["addons"]):`; L41: `weather_rule = CONTEXTUAL_RULES.get(context.weather)`; L42: `if weather_rule:`; L43: `if any(bt in c_name for bt in weather_rule["boost_tags"]) or any(bt in tag.lower() for tag in candidate.tags for bt in weather_rule["boost_tags"]):`; L44: `if base_score == 0.0:`
- **Dependencies:** Project imports: from app.models.recommendation import Meal; from app.models.combo import CartContext; from app.services.combo.knowledge_base import ETHIOPIAN_COMBO_RULES, CONTEXTUAL_RULES. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L19: `if any(candidate.id == cm.id for cm in context.cart_meals):`; L24: `cart_is_fasting = all(cm.fastingFriendly for cm in context.cart_meals) if context.cart_meals else False`; L25: `if is_fasting_day and cart_is_fasting and not candidate.fastingFriendly:`; L34: `if any(target_key in cn for cn in cart_names):`; L35: `if any(addon in c_name for addon in rules["addons"]):`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/firebase_client.py` (228 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** def initialize_firebase() [L32]; def get_firestore_client() [L100]; def is_firebase_connected() [L110]; def _get_collection(collection_name) [L119]; async def get_document(collection_name, doc_id) [L124]; async def set_document(collection_name, doc_id, data) [L139]; async def update_document(collection_name, doc_id, updates) [L154]; async def query_documents(collection_name, field, operator, value, limit) [L169]; async def run_transaction(callback) [L193]; def _in_transaction(transaction) [L213]; def now_millis() [L226]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L66: `project_id = _sa.get("project_id", "")`; L87: `_firestore_client.collection("_health_check").limit(1).get()`; L119: `def _get_collection(collection_name: str):`; L121: `return get_firestore_client().collection(collection_name)`; L124: `async def get_document(collection_name: str, doc_id: str) -> dict[str, Any] | None:`; L130: `doc = _get_collection(collection_name).document(doc_id).get()`; L139: `async def set_document(`; L147: `_get_collection(collection_name).document(doc_id).set(data)`; L154: `async def update_document(`; L162: `_get_collection(collection_name).document(doc_id).update(updates)`; L182: `_get_collection(collection_name)`; L186: `docs = query.get()`
- **Dependencies:** Project imports: from app.config import get_settings. Framework/provider imports: import firebase_admin; from firebase_admin import credentials, firestore; from google.cloud.firestore_v1.base_query import FieldFilter.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `from firebase_admin import credentials, firestore`; L46: `cred_path = settings.firebase_credentials_path`; L51: `f"Firebase credentials file not found at '{cred_path}'. "`; L58: `cred = credentials.Certificate(cred_path)`; L105: `"Ensure Firebase credentials are configured."`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/ml_similarity_engine.py` (126 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** class MLSimilarityEngine [L8]; def __init__() [L9]; def compute_similar_meals(target_meal_id, candidate_meals, top_n) [L14]; def _generate_explainability(target, candidate, breakdown) [L115]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L15: `if not candidate_meals:`; L16: `return []`; L19: `target_meal = next((m for m in candidate_meals if m.id == target_meal_id), None)`; L20: `if not target_meal:`; L21: `return []`; L24: `pool = [m for m in candidate_meals if m.id != target_meal_id]`; L25: `if not pool:`; L26: `return []`; L32: `ingredients_texts = [" ".join([i.replace(" ", "") for i in m.ingredients]) for m in all_meals]`; L34: `try:`; L37: `except ValueError:`; L42: `tags_texts = [" ".join([t.replace(" ", "") for t in m.tags]) for m in all_meals]`
- **Dependencies:** Project imports: from app.models.recommendation import Meal, ScoredMeal. Framework/provider imports: import numpy as np; import pandas as pd; from sklearn.feature_extraction.text import TfidfVectorizer; from sklearn.metrics.pairwise import cosine_similarity.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L15: `if not candidate_meals:`; L19: `target_meal = next((m for m in candidate_meals if m.id == target_meal_id), None)`; L20: `if not target_meal:`; L33: `vectorizer_ing = TfidfVectorizer(token_pattern=r"(?u)\b\w+\b")`; L43: `vectorizer_tags = TfidfVectorizer(token_pattern=r"(?u)\b\w+\b")`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/payment_service.py` (423 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** class PaymentServiceError [L30]; class PaymentService [L35]; def __init__() [L45]; async def initialize_payment(order_id, user_id) [L56]; async def verify_payment(tx_ref) [L187]; async def handle_webhook(tx_ref, status, ref_id) [L277]; def _map_chapa_status(chapa_status) [L395]; def get_payment_service() [L418]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L25: `from app.services.chapa_client import get_chapa_client, ChapaInitResult, ChapaVerifyResult`; L49: `self.chapa = get_chapa_client()`; L79: `if order.get("customerId") != user_id:`; L92: `if existing and existing.get("status") == "PROCESSING":`; L94: `checkout_url = existing.get("checkoutUrl")`; L152: `if not chapa_result.success or not chapa_result.checkout_url:`; L206: `if payment and payment.get("status") in ("SUCCESS", "REFUNDED"):`; L223: `if not chapa_result.success:`; L228: `payment_id=payment.get("paymentId") if payment else None,`; L229: `order_id=payment.get("orderId") if payment else None,`; L340: `if not chapa_result.success:`; L408: `return mapping.get(status_lower, PaymentStatus.FAILED)`
- **Dependencies:** Project imports: from app.config import get_settings; from app.models.schemas import (; from app.repositories import PaymentRepository, OrderRepository, UserRepository; from app.services.chapa_client import get_chapa_client, ChapaInitResult, ChapaVerifyResult; from app.services.webhook_security import check_dedup, mark_processed. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L6: `2. Verify: Call Chapa verify → update Payment status → update Order paymentStatus`; L7: `3. Webhook: Validate → idempotency check → verify with Chapa → sync Firestore`; L22: `VerifyPaymentResponse,`; L25: `from app.services.chapa_client import get_chapa_client, ChapaInitResult, ChapaVerifyResult`; L42: `verify = await service.verify_payment(tx_ref)`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/recommendation_engine.py` (89 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** class RecommendationEngine [L10]; def __init__() [L11]; def generate_recommendations(request) [L22]; def _generate_reasoning(meal, breakdown, user, day_of_week, time_of_day) [L72]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L29: `valid_candidates = [m for m in candidates if m.id not in user.dislikedMeals]`; L32: `max_pop = max([m.popularityScore for m in valid_candidates]) if valid_candidates else 1.0`; L33: `if max_pop == 0:`; L37: `for meal in valid_candidates:`; L70: `return scored_meals`; L76: `if highest_factor == "fasting" and day_of_week in ["Wednesday", "Friday"] and meal.fastingFriendly:`; L77: `return f"Recommended because today is a fasting day ({day_of_week}) and this is fasting-friendly."`; L78: `elif highest_factor == "preference":`; L79: `if meal.category in user.favoriteCategories:`; L80: `return f"Recommended because you prefer {meal.category}."`; L81: `return "Recommended based on your spice and dietary preferences."`; L82: `elif highest_factor == "history":`
- **Dependencies:** Project imports: from app.models.recommendation import Meal, UserFoodPreference, ScoredMeal, RecommendationRequest; from app.services.scoring.preference_scorer import calculate_preference_score; from app.services.scoring.fasting_scorer import calculate_fasting_score; from app.services.scoring.meal_time_scorer import calculate_meal_time_score; from app.services.scoring.history_scorer import calculate_history_score; from app.services.scoring.popularity_scorer import calculate_popularity_score; from app.services.scoring.similarity_scorer import calculate_similarity_score. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L29: `valid_candidates = [m for m in candidates if m.id not in user.dislikedMeals]`; L32: `max_pop = max([m.popularityScore for m in valid_candidates]) if valid_candidates else 1.0`; L33: `if max_pop == 0:`; L76: `if highest_factor == "fasting" and day_of_week in ["Wednesday", "Friday"] and meal.fastingFriendly:`; L79: `if meal.category in user.favoriteCategories:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/scoring/__init__.py` (1 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** No class/function declaration (initializer or constants-only module).
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/services/scoring/fasting_scorer.py` (24 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** def calculate_fasting_score(meal, user, day_of_week) [L3]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L7: `if user.fastingBehavior == "Strict":`; L8: `if is_fasting_day:`; L9: `return 1.0 if meal.fastingFriendly else 0.0`; L10: `else:`; L11: `return 0.5 # Doesn't care much, but can eat fasting food`; L14: `if user.fastingBehavior == "Occasional":`; L15: `if is_fasting_day:`; L16: `return 0.8 if meal.fastingFriendly else 0.2`; L17: `else:`; L18: `return 0.5`; L21: `if is_fasting_day:`; L22: `return 0.5 # Normal`
- **Dependencies:** Project imports: from app.models.recommendation import Meal, UserFoodPreference. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L7: `if user.fastingBehavior == "Strict":`; L8: `if is_fasting_day:`; L9: `return 1.0 if meal.fastingFriendly else 0.0`; L14: `if user.fastingBehavior == "Occasional":`; L15: `if is_fasting_day:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/scoring/history_scorer.py` (23 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** def calculate_history_score(meal, user) [L3]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L7: `if meal.vendorId in user.favoriteVendors:`; L11: `if meal.id in user.favoriteMeals:`; L15: `if meal.id in user.explicitFavoriteMeals:`; L19: `if meal.mealRegion in user.cuisineAffinity:`; L23: `return min(1.0, score)`
- **Dependencies:** Project imports: from app.models.recommendation import Meal, UserFoodPreference. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L7: `if meal.vendorId in user.favoriteVendors:`; L11: `if meal.id in user.favoriteMeals:`; L15: `if meal.id in user.explicitFavoriteMeals:`; L19: `if meal.mealRegion in user.cuisineAffinity:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/scoring/meal_time_scorer.py` (27 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** def calculate_meal_time_score(meal, time_of_day) [L3]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L4: `if not time_of_day:`; L5: `return 0.5`; L14: `expected_time = time_map.get(time_of_day, "")`; L17: `if expected_time in [mt.upper() for mt in meal.mealTime]:`; L18: `return 1.0`; L22: `if time_of_day == "Morning" and any(x in lower_name for x in ["ful", "chechebsa", "kinche", "firfir"]):`; L23: `return 1.0`; L24: `if time_of_day == "Evening" and any(x in lower_name for x in ["tibs", "beyaynetu"]):`; L25: `return 0.8`; L27: `return 0.2`
- **Dependencies:** Project imports: from app.models.recommendation import Meal. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L4: `if not time_of_day:`; L17: `if expected_time in [mt.upper() for mt in meal.mealTime]:`; L22: `if time_of_day == "Morning" and any(x in lower_name for x in ["ful", "chechebsa", "kinche", "firfir"]):`; L24: `if time_of_day == "Evening" and any(x in lower_name for x in ["tibs", "beyaynetu"]):`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/scoring/popularity_scorer.py` (7 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** def calculate_popularity_score(meal, max_popularity_in_dataset) [L3]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L5: `if max_popularity_in_dataset <= 0:`; L6: `return 0.0`; L7: `return min(1.0, meal.popularityScore / max_popularity_in_dataset)`
- **Dependencies:** Project imports: from app.models.recommendation import Meal. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L5: `if max_popularity_in_dataset <= 0:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/scoring/preference_scorer.py` (20 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** def calculate_preference_score(meal, user) [L3]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L7: `if user.spiceTolerance == meal.spiceLevel:`; L9: `elif (user.spiceTolerance == "MEDIUM" and meal.spiceLevel in ["MILD", "SPICY"]):`; L13: `if meal.veganFriendly and "vegan" in [d.lower() for d in user.dietaryPreferences]:`; L17: `if meal.category in user.favoriteCategories:`; L20: `return min(1.0, score)`
- **Dependencies:** Project imports: from app.models.recommendation import Meal, UserFoodPreference. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L7: `if user.spiceTolerance == meal.spiceLevel:`; L13: `if meal.veganFriendly and "vegan" in [d.lower() for d in user.dietaryPreferences]:`; L17: `if meal.category in user.favoriteCategories:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/scoring/similarity_scorer.py` (26 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** def calculate_similarity_score(meal, candidate_meals, user_favorite_meals) [L6]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L7: `if not user_favorite_meals:`; L8: `return 0.5`; L15: `for fav_meal_id in user_favorite_meals:`; L18: `match = next((r for r in results if r.meal.id == meal.id), None)`; L19: `if match:`; L23: `if valid_comparisons == 0:`; L24: `return 0.5`; L26: `return total_score / valid_comparisons`
- **Dependencies:** Project imports: from app.models.recommendation import Meal; from app.services.ml_similarity_engine import MLSimilarityEngine. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L7: `if not user_favorite_meals:`; L18: `match = next((r for r in results if r.meal.id == meal.id), None)`; L19: `if match:`; L23: `if valid_comparisons == 0:`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/services/webhook_security.py` (137 lines)

- **Purpose:** Backend service logic for the named feature.
- **Key classes/functions:** def validate_webhook_signature(raw_body, signature_header) [L31]; def check_dedup(tx_ref) [L92]; def mark_processed(tx_ref) [L121]; def get_webhook_stats() [L126]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L50: `webhook_secret = settings.chapa_webhook_secret`; L53: `if not webhook_secret:`; L54: `if settings.backend_debug:`; L57: `"Set CHAPA_WEBHOOK_SECRET in .env for production."`; L59: `return True`; L60: `else:`; L65: `return False`; L68: `if not signature_header:`; L70: `return False`; L82: `if not is_valid:`; L89: `return is_valid`; L103: `ref for ref, ts in _processed_webhooks.items()`
- **Dependencies:** Project imports: from app.config import get_settings. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L4: `Chapa signs webhook payloads using your webhook secret.`; L37: `Chapa sends the webhook secret hash in the request header.`; L39: `webhook secret and compare.`; L46: `True if signature is valid or if webhook secret is not configured`; L50: `webhook_secret = settings.chapa_webhook_secret`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/tests/__init__.py` (1 lines)

- **Purpose:** Backend test module; test names and fakes identify covered behavior.
- **Key classes/functions:** No class/function declaration (initializer or constants-only module).
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `backend/app/tests/test_chapa_client.py` (71 lines)

- **Purpose:** Backend test module; test names and fakes identify covered behavior.
- **Key classes/functions:** async def test_initialize() [L16]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L13: `from app.services.chapa_client import ChapaClient`; L18: `client = ChapaClient()`; L21: `print("  Chapa Client - Integration Test")`; L34: `return_url="https://zapfood.com/payment/return",`; L42: `if not result.success:`; L44: `return False`; L46: `print(f"\n  [PASS] Initialize PASSED")`; L61: `print(f"\n  [PASS] Verify PASSED (response received)")`; L66: `return True`; L69: `if __name__ == "__main__":`; L70: `success = asyncio.run(test_initialize())`; L71: `sys.exit(0 if success else 1)`
- **Dependencies:** Project imports: from app.services.chapa_client import ChapaClient. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L49: `print(f"\n[TEST 2] Verify Transaction (tx_ref={result.tx_ref})")`; L52: `verify = await client.verify_transaction(result.tx_ref)`; L54: `print(f"  Success  : {verify.success}")`; L55: `print(f"  Status   : {verify.status}")`; L56: `print(f"  TX Ref   : {verify.tx_ref}")`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/tests/test_delivery_assignment.py` (389 lines)

- **Purpose:** Backend test module; test names and fakes identify covered behavior.
- **Key classes/functions:** class FakeDeliveryRepository [L28]; def __init__() [L31]; def get_order(order_id) [L39]; def get_request(order_id) [L43]; def list_offered_requests() [L47]; def list_online_available_presence() [L54]; def get_driver_profile(uid) [L61]; def get_driver_location(uid) [L65]; def run_request_transaction(order_id, callback) [L69]; def save_vendor_no_driver_notification(order_id, vendor_id) [L76]; def _make_settings() [L86]; def _seed_base_order(repo, now, order_id, vendor_id) [L97]; def _add_driver(repo, uid, now) [L108]; def test_ranks_by_distance_and_skips_ineligible_drivers() [L138]; def test_fallback_to_longest_waiting_when_no_fresh_locations() [L165]; def test_timeout_moves_offer_to_next_driver() [L181]; def test_no_candidates_leaves_request_open_and_notifies_vendor() [L204]; def test_attempt_limit_stops_assignment_and_sets_open() [L219]; def test_overall_deadline_stops_assignment_and_sets_open() [L248]; def test_double_call_is_idempotent() [L270]; def test_accepted_request_is_never_overwritten() [L288]; def test_manual_offer_is_not_auto_reassigned_by_scanner() [L313]; def test_http_endpoint_auth_and_ownership() [L330]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L40: `doc = self.orders.get(order_id)`; L44: `doc = self.requests.get(order_id)`; L50: `for req in self.requests.values()`; L51: `if req.get("status") == "OFFERED"`; L58: `if p.get("isOnline") and p.get("isAvailable")`; L62: `doc = self.drivers.get(uid)`; L66: `doc = self.locations.get(uid)`; L70: `current = copy.deepcopy(self.requests.get(order_id))`; L73: `self.requests[order_id].update(copy.deepcopy(updates))`; L93: `defaults.update(overrides)`; L346: `with patch("app.auth.firebase_auth.verify_id_token", side_effect=ValueError("bad token")):`; L355: `patch("app.auth.firebase_auth.verify_id_token", return_value={"uid": "cust-1"}),`
- **Dependencies:** Project imports: from app.config import Settings; from app.main import app; from app.routes.delivery_assignment import get_assignment_service; from app.services.assignment_service import AssignmentService. Framework/provider imports: import pytest; from fastapi.testclient import TestClient.
- **Implemented vs placeholder/mock:** Explicit markers: 12: from unittest.mock import AsyncMock, patch.
- **Edge/security notes:** Concrete edge/security evidence: L2: `Pytest suite for Delivery 9 automatic driver assignment and Firebase ID token auth.`; L346: `with patch("app.auth.firebase_auth.verify_id_token", side_effect=ValueError("bad token")):`; L355: `patch("app.auth.firebase_auth.verify_id_token", return_value={"uid": "cust-1"}),`; L366: `patch("app.auth.firebase_auth.verify_id_token", return_value={"uid": "other-vendor"}),`; L377: `patch("app.auth.firebase_auth.verify_id_token", return_value={"uid": "vendor-owner"}),`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `backend/app/utils/logger.py` (20 lines)

- **Purpose:** Backend package initializer or source module.
- **Key classes/functions:** def setup_logger(name) [L4]
- **Inputs, outputs, and state:** Parameter names appear above; annotations, defaults, Pydantic contracts, and return branches at those lines define types and behavior. Test names identify cases and fakes where present.
- **Detailed behavior/control flow (line anchors):** L9: `if not logger.handlers:`; L17: `return logger`
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L9: `if not logger.handlers:`. Evidence identifies a code path/field, not proof of deployed authorization.

### A.4 Admin web TypeScript/TSX file inventory

#### `admin-web/src/app/analytics/page.tsx` (234 lines)

- **Purpose:** Next.js App Router page/root layout for route /analytics.
- **Key declarations:** AnalyticsPage [L19]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L24: `useEffect(() => {`; L27: `setData(next);`; L28: `setLoading(false);`; L29: `setError(null);`; L32: `setError(msg);`; L36: `return () => unsub();`; L39: `return (`; L113: `return { x, y, ...d };`; L117: `return (`; L166: `return (`; L171: `return (`; L207: `return top.map((c) => (`
- **Dependencies:** Project imports: import { Layout } from "@/components/Layout";; import { observeDashboardData } from "@/services/adminService";; import { formatETB } from "@/lib/format";; import type { AdminDashboardData } from "@/types/admin";. Framework/provider imports: import React, { useEffect, useState } from "react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `const [data, setData] = useState<AdminDashboardData | null>(null);`; L22: `const [error, setError] = useState<string | null>(null);`; L29: `setError(null);`; L231: `) : null}`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/broadcasts/page.tsx` (134 lines)

- **Purpose:** Next.js App Router page/root layout for route /broadcasts.
- **Key declarations:** BroadcastsPage [L16]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L24: `useEffect(() => {`; L26: `return () => unsub();`; L31: `if (!message.trim()) return;`; L32: `setSending(true);`; L33: `setError(null);`; L41: `setMessage("");`; L42: `setNotice("Broadcast published to Firestore.");`; L43: `setTimeout(() => setNotice(null), 4000);`; L45: `setError(`; L49: `setSending(false);`; L53: `return (`; L84: `onChange={(e) => setMessage(e.target.value)}`
- **Dependencies:** Project imports: import { Layout } from "@/components/Layout";; import { StatusBadge } from "@/components/StatusBadge";; import { useAuth } from "@/hooks/useAuth";; import { formatDateTime } from "@/lib/format";; import type { SystemBroadcast } from "@/types/admin";. Framework/provider imports: import React, { useEffect, useState } from "react";; import { Megaphone } from "lucide-react";.
- **Implemented vs placeholder/mock:** Explicit markers: 85: placeholder="Write an announcement for all users..."; 86: className="w-full bg-zinc-50 dark:bg-[#090A0D] border border-zinc-200 dark:border-[#232732] focus:border-[#F59A08] focus:outline-none rounded-lg .
- **Edge/security notes:** Concrete edge/security evidence: L17: `const { user } = useAuth();`; L21: `const [error, setError] = useState<string | null>(null);`; L31: `if (!message.trim()) return;`; L43: `setTimeout(() => setNotice(null), 4000);`; L44: `} catch (err) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/controls/page.tsx` (721 lines)

- **Purpose:** Next.js App Router page/root layout for route /controls.
- **Key declarations:** ActiveModal [L35]; ControlsPage [L45]; ControlRow [L654]; Modal [L694]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L63: `useEffect(() => {`; L65: `setConfig(c);`; L66: `setRateInput(String(c.commissionRate));`; L71: `return () => {`; L80: `setNotice(msg);`; L81: `setTimeout(() => setNotice(null), 4000);`; L87: `if (Number.isNaN(parsed) || parsed < 0 || parsed > 100) {`; L89: `return;`; L147: `if (!broadcastMessage.trim()) return;`; L169: `return (`; L669: `return (`; L703: `return (`
- **Dependencies:** Project imports: import { Layout } from "@/components/Layout";; import { useAuth } from "@/hooks/useAuth";; import { formatDateTime, formatTimeAgo } from "@/lib/format";; import type { AdminLog, SystemConfig } from "@/types/admin";. Framework/provider imports: import React, { useEffect, useState } from "react";; import Link from "next/link";.
- **Implemented vs placeholder/mock:** Explicit markers: 581: placeholder="Broadcast Message".
- **Edge/security notes:** Concrete edge/security evidence: L46: `const { user, signOut } = useAuth();`; L81: `setTimeout(() => setNotice(null), 4000);`; L87: `if (Number.isNaN(parsed) || parsed < 0 || parsed > 100) {`; L102: `} catch (err) {`; L123: `} catch (err) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/dashboard/page.tsx` (393 lines)

- **Purpose:** Next.js App Router page/root layout for route /dashboard.
- **Key declarations:** DashboardPage [L26]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L37: `useEffect(() => {`; L40: `setData(next);`; L41: `setLoading(false);`; L42: `setError(null);`; L45: `setError(msg);`; L46: `setLoading(false);`; L49: `return () => unsub();`; L54: `if (!broadcastMessage.trim()) return;`; L55: `setSending(true);`; L63: `setBroadcastMessage("");`; L64: `setBroadcastOpen(false);`; L76: `return (`
- **Dependencies:** Project imports: import { Layout } from "@/components/Layout";; import { StatusBadge } from "@/components/StatusBadge";; import { DataTable } from "@/components/DataTable";; import { useAuth } from "@/hooks/useAuth";; import { formatDateTime, formatETB } from "@/lib/format";; import type { AdminDashboardData, Order } from "@/types/admin";. Framework/provider imports: import React, { useEffect, useState } from "react";; import Link from "next/link";.
- **Implemented vs placeholder/mock:** Explicit markers: 368: placeholder="Enter announcement message..."; 369: className="w-full bg-zinc-50 dark:bg-[#090A0D] border border-zinc-200 dark:border-[#232732] focus:border-[#F59A08] focus:outline-none rounded-lg .
- **Edge/security notes:** Concrete edge/security evidence: L27: `const { user } = useAuth();`; L28: `const [data, setData] = useState<AdminDashboardData | null>(null);`; L54: `if (!broadcastMessage.trim()) return;`; L66: `setTimeout(() => setFeedback(null), 4000);`; L67: `} catch (err) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/layout.tsx` (25 lines)

- **Purpose:** Next.js App Router page/root layout for route /.
- **Key declarations:** metadata [L6]; RootLayout [L11]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L16: `return (`
- **Dependencies:** Project imports: import { AuthProvider } from "@/hooks/useAuth";; import { ThemeProvider } from "@/hooks/useTheme";. Framework/provider imports: import type { Metadata } from "next";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L7: `title: "ZapFood Admin",`; L8: `description: "ZapFood Platform Operations & Administration Console",`; L20: `<AuthProvider>{children}</AuthProvider>`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/login/page.tsx` (329 lines)

- **Purpose:** Next.js App Router page/root layout for route /login.
- **Key declarations:** LoginPage [L36]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L49: `useEffect(() => {`; L50: `if (!loading && user) {`; L51: `router.replace("/dashboard");`; L55: `useEffect(() => {`; L59: `return () => clearInterval(timer);`; L68: `if (!email.trim() || !password) {`; L70: `return;`; L76: `router.replace("/dashboard");`; L89: `if (!email.trim()) {`; L91: `return;`; L106: `return (`; L182: `return (`
- **Dependencies:** Project imports: import { getFirebaseAuth } from "@/config/firebase";; import { useAuth } from "@/hooks/useAuth";; import { ThemeToggle } from "@/components/ThemeToggle";. Framework/provider imports: import React, { useEffect, useState } from "react";; import { useRouter } from "next/navigation";; import { sendPasswordResetEmail } from "firebase/auth";; import { AlertCircle, Check, Eye, EyeOff } from "lucide-react";.
- **Implemented vs placeholder/mock:** Explicit markers: 238: placeholder="Input your email"; 239: className="w-full h-12 rounded-[10px] border border-[#E2E4E7] dark:border-[#262B36] bg-white dark:bg-[#090A0D] px-4 text-sm text-black dark:text-; 258: placeholder="Input your password"; 259: className="w-full h-12 rounded-[10px] border border-[#E2E4E7] dark:border-[#262B36] bg-white dark:bg-[#090A0D] pl-4 pr-11 text-sm text-black dark.
- **Edge/security notes:** Concrete edge/security evidence: L41: `const [password, setPassword] = useState("");`; L42: `const [showPassword, setShowPassword] = useState(false);`; L68: `if (!email.trim() || !password) {`; L69: `setLocalError("Enter both email and password.");`; L75: `await signIn(email, password);`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/orders/page.tsx` (148 lines)

- **Purpose:** Next.js App Router page/root layout for route /orders.
- **Key declarations:** OrdersPage [L21]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L22: `const [orders, setOrders] = useState<Order[]>([]);`; L27: `useEffect(() => {`; L30: `setOrders(data.allOrders);`; L31: `setLoading(false);`; L32: `setError(null);`; L35: `setError(msg);`; L36: `setLoading(false);`; L39: `return () => unsub();`; L43: `if (statusFilter === "ALL") return orders;`; L44: `return orders.filter((o) => o.orderStatus === statusFilter);`; L47: `return (`; L57: `onClick={() => setStatusFilter(s)}`
- **Dependencies:** Project imports: import { Layout } from "@/components/Layout";; import { DataTable } from "@/components/DataTable";; import { StatusBadge } from "@/components/StatusBadge";; import { observeDashboardData } from "@/services/adminService";; import { formatDateTime, formatETB } from "@/lib/format";; import type { Order, OrderStatus } from "@/types/admin";. Framework/provider imports: import React, { useEffect, useMemo, useState } from "react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `"CANCELLED",`; L24: `const [error, setError] = useState<string | null>(null);`; L32: `setError(null);`; L43: `if (statusFilter === "ALL") return orders;`; L81: `emptyMessage="No orders match this status."`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/page.tsx` (22 lines)

- **Purpose:** Next.js App Router page/root layout for route /.
- **Key declarations:** HomePage [L7]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L11: `useEffect(() => {`; L12: `if (!loading) {`; L13: `router.replace(user ? "/dashboard" : "/login");`; L17: `return (`
- **Dependencies:** Project imports: import { useAuth } from "@/hooks/useAuth";. Framework/provider imports: import { useEffect } from "react";; import { useRouter } from "next/navigation";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L8: `const { user, loading } = useAuth();`; L12: `if (!loading) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/payments/page.tsx` (110 lines)

- **Purpose:** Next.js App Router page/root layout for route /payments.
- **Key declarations:** PaymentsPage [L11]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L12: `const [payments, setPayments] = useState<Payment[]>([]);`; L13: `const [loading, setLoading] = useState(true);`; L14: `const [error, setError] = useState<string | null>(null);`; L16: `useEffect(() => {`; L19: `setPayments(list);`; L20: `setLoading(false);`; L23: `setError(`; L26: `setLoading(false);`; L30: `return (`
- **Dependencies:** Project imports: import { Layout } from "@/components/Layout";; import { DataTable } from "@/components/DataTable";; import { StatusBadge } from "@/components/StatusBadge";; import { getAllPayments } from "@/services/adminService";; import { formatDateTime, formatETB } from "@/lib/format";; import type { Payment } from "@/types/admin";. Framework/provider imports: import React, { useEffect, useState } from "react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L14: `const [error, setError] = useState<string | null>(null);`; L22: `.catch((err) => {`; L24: `err instanceof Error ? err.message : "Failed to load payments."`; L47: `emptyMessage="No payment records found."`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/support/page.tsx` (351 lines)

- **Purpose:** Next.js App Router page/root layout for route /support.
- **Key declarations:** SupportPage [L30]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L46: `useEffect(() => {`; L61: `return () => {`; L68: `if (!selectedTicket) {`; L70: `return;`; L76: `return () => unsub();`; L80: `if (statusFilter === "ALL") return tickets;`; L81: `return tickets.filter((t) => t.status === statusFilter);`; L85: `if (!selectedTicket) return null;`; L86: `return (`; L104: `if (!activeTicket || !user || !replyText.trim()) return;`; L121: `return (`; L304: `return (`
- **Dependencies:** Project imports: import { Layout } from "@/components/Layout";; import { StatusBadge } from "@/components/StatusBadge";; import { useAuth } from "@/hooks/useAuth";; import { formatDateTime } from "@/lib/format";. Framework/provider imports: import React, { useEffect, useMemo, useState } from "react";; import { X, Send } from "lucide-react";.
- **Implemented vs placeholder/mock:** Explicit markers: 334: placeholder="Write a response...".
- **Edge/security notes:** Concrete edge/security evidence: L31: `const { user } = useAuth();`; L68: `if (!selectedTicket) {`; L80: `if (statusFilter === "ALL") return tickets;`; L85: `if (!selectedTicket) return null;`; L95: `} catch (err) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/users/page.tsx` (197 lines)

- **Purpose:** Next.js App Router page/root layout for route /users.
- **Key declarations:** UsersPage [L19]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L28: `setLoading(true);`; L29: `setError(null);`; L32: `setUsers(list);`; L34: `setError(err instanceof Error ? err.message : "Failed to load users.");`; L36: `setLoading(false);`; L40: `useEffect(() => {`; L46: `return users.filter((u) => {`; L47: `if (roleFilter !== "ALL" && u.role !== roleFilter) return false;`; L48: `if (!q) return true;`; L49: `return (`; L58: `setUpdatingId(u.userId);`; L77: `return (`
- **Dependencies:** Project imports: import { Layout } from "@/components/Layout";; import { DataTable } from "@/components/DataTable";; import { StatusBadge } from "@/components/StatusBadge";; import { getAllUsers, updateUserStatus } from "@/services/adminService";; import { formatDateTime } from "@/lib/format";; import type { User, UserRole } from "@/types/admin";. Framework/provider imports: import React, { useEffect, useMemo, useState } from "react";; import { Search } from "lucide-react";.
- **Implemented vs placeholder/mock:** Explicit markers: 90: placeholder="Search by name, email, or phone..."; 91: className="w-full bg-white dark:bg-[#111318] border border-zinc-200 dark:border-[#1E222B] focus:border-[#F59A08] focus:outline-none rounded-lg pl.
- **Edge/security notes:** Concrete edge/security evidence: L12: `const ROLE_FILTERS: { label: string; value: UserRole | "ALL" }[] = [`; L24: `const [roleFilter, setRoleFilter] = useState<UserRole | "ALL">("ALL");`; L47: `if (roleFilter !== "ALL" && u.role !== roleFilter) return false;`; L55: `}, [users, queryText, roleFilter]);`; L96: `{ROLE_FILTERS.map((f) => (`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/app/vendors/page.tsx` (413 lines)

- **Purpose:** Next.js App Router page/root layout for route /vendors.
- **Key declarations:** VendorsPage [L24]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L37: `setLoading(true);`; L38: `setError(null);`; L41: `setApplications(list);`; L43: `setError(`; L47: `setLoading(false);`; L51: `useEffect(() => {`; L56: `setProcessingId(userId);`; L57: `setError(null);`; L66: `if (selected?.user.userId === userId) {`; L78: `return (`; L111: `return (`; L243: `return (`
- **Dependencies:** Project imports: import { Layout } from "@/components/Layout";; import { StatusBadge } from "@/components/StatusBadge";; import { useAuth } from "@/hooks/useAuth";; import type { VendorAction, VendorApplication } from "@/types/admin";. Framework/provider imports: import React, { useEffect, useState } from "react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L25: `const { user: adminUser } = useAuth();`; L42: `} catch (err) {`; L66: `if (selected?.user.userId === userId) {`; L128: `Owner: {app.user.displayName || app.user.email}`; L176: `status === "VERIFYING") && (`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/components/DataTable.tsx` (81 lines)

- **Purpose:** Reusable React/Next.js admin component.
- **Key declarations:** Column [L3]; DataTableProps [L10]; DataTable [L18]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L25: `if (data.length === 0) {`; L26: `return (`; L35: `return (`; L57: `onClick={onRowClick ? () => onRowClick(row) : undefined}`
- **Dependencies:** No internal project import matched. Framework/provider imports: import React from "react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L14: `emptyMessage?: string;`; L22: `emptyMessage = "No records found.",`; L25: `if (data.length === 0) {`; L29: `{emptyMessage}`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/components/Layout.tsx` (58 lines)

- **Purpose:** Reusable React/Next.js admin component.
- **Key declarations:** LayoutProps [L10]; Layout [L17]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L18: `const [sidebarOpen, setSidebarOpen] = useState(false);`; L20: `return (`; L23: `<Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />`; L29: `onClick={() => setSidebarOpen(true)}`
- **Dependencies:** Project imports: import { Sidebar } from "@/components/Sidebar";; import { ProtectedRoute } from "@/components/ProtectedRoute";; import { NotificationBell } from "@/components/NotificationBell";; import { ThemeToggle } from "@/components/ThemeToggle";. Framework/provider imports: import React, { useState } from "react";; import { Menu } from "lucide-react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `admin-web/src/components/NotificationBell.tsx` (178 lines)

- **Purpose:** Reusable React/Next.js admin component.
- **Key declarations:** NotificationBell [L15]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L29: `useEffect(() => {`; L32: `setWarnings({`; L41: `return () => unsubDash();`; L44: `useEffect(() => {`; L45: `if (!user?.userId) return;`; L47: `return () => unsub();`; L50: `useEffect(() => {`; L52: `if (`; L56: `setOpen(false);`; L60: `return () => document.removeEventListener("mousedown", handleClickOutside);`; L66: `return (`; L70: `onClick={() => setOpen((v) => !v)}`
- **Dependencies:** Project imports: import { useAuth } from "@/hooks/useAuth";; import { formatTimeAgo } from "@/lib/format";. Framework/provider imports: import React, { useEffect, useRef, useState } from "react";; import Link from "next/link";; import { Bell, AlertTriangle, CheckCheck } from "lucide-react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L8: `observeAdminNotifications,`; L10: `type AdminNotificationItem,`; L16: `const { user } = useAuth();`; L24: `const [notifications, setNotifications] = useState<AdminNotificationItem[]>(`; L45: `if (!user?.userId) return;`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/components/ProtectedRoute.tsx` (23 lines)

- **Purpose:** Reusable React/Next.js admin component.
- **Key declarations:** ProtectedRoute [L6]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L9: `if (loading || !user) {`; L10: `return (`; L22: `return <>{children}</>;`
- **Dependencies:** Project imports: import { useAdminGuard } from "@/hooks/useAuth";. Framework/provider imports: import React from "react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L7: `const { user, loading } = useAdminGuard();`; L9: `if (loading || !user) {`; L15: `Verifying admin session`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/components/Sidebar.tsx` (128 lines)

- **Purpose:** Reusable React/Next.js admin component.
- **Key declarations:** SidebarProps [L33]; Sidebar [L38]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L42: `return (`; L47: `onClick={onClose}`; L70: `onClick={onClose}`; L84: `return (`; L88: `onClick={onClose}`; L118: `onClick={() => signOut()}`
- **Dependencies:** Project imports: import { useAuth } from "@/hooks/useAuth";. Framework/provider imports: import React from "react";; import Link from "next/link";; import { usePathname } from "next/navigation";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L40: `const { user, signOut } = useAuth();`; L66: `Admin`; L111: `{user?.displayName || "Super Admin"}`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/components/StatusBadge.tsx` (75 lines)

- **Purpose:** Reusable React/Next.js admin component.
- **Key declarations:** Tone [L3]; inferStatusTone [L18]; StatusBadge [L59]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L29: `return "green";`; L37: `return "amber";`; L43: `return "red";`; L48: `return "blue";`; L53: `return "purple";`; L55: `return "neutral";`; L68: `return (`
- **Dependencies:** No internal project import matched. Framework/provider imports: import React from "react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L18: `export function inferStatusTone(status?: string | null): Tone {`; L32: `case "VERIFYING":`; L40: `case "CANCELLED":`; L41: `case "FAILED":`; L63: `label?: string | null;`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/components/ThemeToggle.tsx` (31 lines)

- **Purpose:** Reusable React/Next.js admin component.
- **Key declarations:** ThemeToggle [L7]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L8: `const { theme, toggleTheme } = useTheme();`; L10: `return (`; L13: `onClick={toggleTheme}`
- **Dependencies:** Project imports: import { useTheme } from "@/hooks/useTheme";. Framework/provider imports: import React from "react";; import { Moon, Sun } from "lucide-react";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** No obvious security/edge branch matched the source scan; callers, runtime configuration, and deployed rules are not determined here (unknown).

#### `admin-web/src/config/firebase.ts` (39 lines)

- **Purpose:** Firebase/web client configuration.
- **Key declarations:** isFirebaseConfigured [L16]; getFirebaseApp [L24]; getFirebaseAuth [L33]; getFirebaseDb [L37]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L17: `return Boolean(`; L25: `if (!isFirebaseConfigured()) {`; L26: `throw new Error(`; L30: `return getApps().length > 0 ? getApp() : initializeApp(firebaseConfig);`; L34: `return getAuth(getFirebaseApp());`; L38: `return getFirestore(getFirebaseApp());`
- **Dependencies:** No internal project import matched. Framework/provider imports: import { initializeApp, getApps, getApp, type FirebaseApp } from "firebase/app";; import { getAuth, type Auth } from "firebase/auth";; import { getFirestore, type Firestore } from "firebase/firestore";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L7: `authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN,`; L19: `firebaseConfig.authDomain &&`; L25: `if (!isFirebaseConfigured()) {`; L33: `export function getFirebaseAuth(): Auth {`; L34: `return getAuth(getFirebaseApp());`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/hooks/useAuth.tsx` (130 lines)

- **Purpose:** React auth/theme hook or provider.
- **Key declarations:** AuthContextValue [L20]; AuthProvider [L31]; useAuth [L111]; useAdminGuard [L119]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L37: `if (!isFirebaseConfigured()) {`; L42: `return;`; L46: `if (!fbUser) {`; L49: `return;`; L54: `if (!profile || profile.role !== "ADMIN") {`; L58: `} else if (!profile.isActive) {`; L62: `} else {`; L76: `return () => unsub();`; L89: `throw err;`; L102: `return (`; L113: `if (!ctx) {`; L125: `router.replace("/login");`
- **Dependencies:** Project imports: import { isFirebaseConfigured } from "@/config/firebase";; import type { User } from "@/types/admin";. Framework/provider imports: import { useRouter } from "next/navigation";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L24: `signIn: (email: string, password: string) => Promise<void>;`; L54: `if (!profile || profile.role !== "ADMIN") {`; L68: `err instanceof Error ? err.message : "Failed to verify admin session"`; L79: `const signIn = useCallback(async (email: string, password: string) => {`; L83: `const profile = await loginAdmin(email, password);`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/hooks/useTheme.tsx` (55 lines)

- **Purpose:** React auth/theme hook or provider.
- **Key declarations:** Theme [L11]; ThemeContextValue [L13]; ThemeProvider [L22]; useTheme [L49]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L6: `useEffect,`; L7: `useState,`; L23: `const [theme, setThemeState] = useState<Theme>("light");`; L25: `useEffect(() => {`; L28: `setThemeState(initial);`; L33: `setThemeState(next);`; L34: `window.localStorage.setItem(STORAGE_KEY, next);`; L39: `setTheme(theme === "light" ? "dark" : "light");`; L42: `return (`; L51: `if (!ctx) {`; L52: `throw new Error("useTheme must be used inside ThemeProvider");`; L54: `return ctx;`
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L20: `const STORAGE_KEY = "zapfood_admin_theme";`; L51: `if (!ctx) {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/lib/format.ts` (30 lines)

- **Purpose:** Admin web shared helper module.
- **Key declarations:** formatETB [L1]; formatDateTime [L9]; formatTimeAgo [L20]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L3: `return `ETB ${val.toLocaleString("en-US", {`; L10: `if (!ts) return "—";`; L11: `return new Intl.DateTimeFormat("en-US", {`; L21: `if (!ts) return "Never";`; L23: `if (diffSec < 60) return "Just now";`; L25: `if (diffMin < 60) return `${diffMin}m ago`;`; L27: `if (diffHr < 24) return `${diffHr}h ago`;`; L29: `return `${diffDay}d ago`;`
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L10: `if (!ts) return "—";`; L21: `if (!ts) return "Never";`; L23: `if (diffSec < 60) return "Just now";`; L25: `if (diffMin < 60) return `${diffMin}m ago`;`; L27: `if (diffHr < 24) return `${diffHr}h ago`;`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/services/adminService.ts` (532 lines)

- **Purpose:** Client-side Firebase service operations.
- **Key declarations:** computeDashboardData [L37]; observeDashboardData [L163]; getAllUsers [L248]; updateUserStatus [L257]; getVendorApplications [L265]; updateVendorStatus [L291]; getAllPayments [L339]; sendBroadcast [L361]; observeBroadcasts [L378]; observeSystemConfig [L397]; updateSystemConfig [L414]; logAdminActivity [L419]; observeAdminLogs [L433]; observeAbuseReportsCount [L455]; observeLastBackupTime [L468]; triggerBackup [L477]; AdminNotificationItem [L490]; observeAdminNotifications [L498]; markNotificationRead [L525]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L5: `onSnapshot,`; L179: `const unsubOrders = onSnapshot(`; L180: `collection(db, "orders"),`; L205: `const unsubUsers = onSnapshot(`; L206: `collection(db, "users"),`; L217: `const unsubVendors = onSnapshot(`; L387: `return onSnapshot(q, (snap) => {`; L401: `return onSnapshot(doc(db, "settings", "system_config"), (snap) => {`; L442: `return onSnapshot(q, (snap) => {`; L463: `return onSnapshot(q, (snap) => {`; L472: `return onSnapshot(doc(db, "settings", "backup_info"), (snap) => {`; L507: `return onSnapshot(q, (snap) => {`
- **Dependencies:** Project imports: import { getFirebaseDb } from "@/config/firebase";. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L96: `if (item.fastingFriendly) fastingCount += 1;`; L122: `if (revenueByDayMap.has(label)) {`; L277: `.filter((u) => u.role === "VENDOR");`; L323: `verificationStatus: "VERIFYING",`; L366: `const id = crypto.randomUUID();`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/services/authService.ts` (62 lines)

- **Purpose:** Client-side Firebase service operations.
- **Key declarations:** fetchUserProfile [L11]; loginAdmin [L31]; logoutAdmin [L52]; subscribeToAuth [L57]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L2: `signInWithEmailAndPassword,`; L4: `onAuthStateChanged,`; L13: `const snap = await getDoc(doc(db, "users", uid));`; L14: `if (!snap.exists()) return null;`; L16: `return {`; L36: `const cred = await signInWithEmailAndPassword(auth, email.trim(), password);`; L39: `if (!profile || profile.role !== "ADMIN") {`; L41: `throw new Error("Access denied: admin only");`; L44: `if (!profile.isActive) {`; L46: `throw new Error("This admin account is deactivated.");`; L49: `return profile;`; L61: `return onAuthStateChanged(auth, callback);`
- **Dependencies:** Project imports: import { getFirebaseAuth, getFirebaseDb } from "@/config/firebase";; import type { User } from "@/types/admin";. Framework/provider imports: import { doc, getDoc } from "firebase/firestore";.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L2: `signInWithEmailAndPassword,`; L22: `role: data.role || "CUSTOMER",`; L33: `password: string`; L36: `const cred = await signInWithEmailAndPassword(auth, email.trim(), password);`; L39: `if (!profile || profile.role !== "ADMIN") {`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/services/supportService.ts` (110 lines)

- **Purpose:** Client-side Firebase service operations.
- **Key declarations:** observeAllTickets [L19]; updateTicketStatus [L42]; observeTicketResponses [L53]; sendTicketResponse [L73]; observeAllFeedback [L92]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** L4: `onSnapshot,`; L24: `const q = query(`; L25: `collection(db, "support_tickets"),`; L26: `orderBy("createdAt", "desc")`; L28: `return onSnapshot(`; L47: `await updateDoc(doc(db, "support_tickets", ticketId), {`; L58: `const q = query(`; L59: `collection(db, "ticket_responses"),`; L62: `return onSnapshot(q, (snap) => {`; L89: `await setDoc(doc(db, "ticket_responses", responseId), payload);`; L97: `const q = query(collection(db, "feedback"), orderBy("createdAt", "desc"));`; L98: `return onSnapshot(`
- **Dependencies:** Project imports: import { getFirebaseDb } from "@/config/firebase";. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L17: `} from "@/types/admin";`; L80: `const responseId = crypto.randomUUID();`. Evidence identifies a code path/field, not proof of deployed authorization.

#### `admin-web/src/types/admin.ts` (226 lines)

- **Purpose:** TypeScript admin/domain declarations.
- **Key declarations:** UserRole [L1]; User [L3]; VerificationStatus [L20]; VendorAction [L30]; VendorVerificationInfo [L37]; Vendor [L47]; VendorApplication [L73]; OrderStatus [L78]; OrderType [L95]; PaymentStatus [L97]; PaymentMethod [L104]; OrderItem [L106]; Order [L115]; Payment [L134]; TicketCategory [L149]; TicketStatus [L150]; SupportTicket [L152]; TicketResponse [L164]; Feedback [L173]; SystemBroadcast [L185]; SystemConfig [L193]; AdminLog [L198]; AdminDashboardData [L206]
- **Inputs, outputs, and state:** Props, callback arguments, forms, hook state, and exported types are declared in the file; declaration references locate them. Listener cleanup/loading/error/empty branches are in the body.
- **Detailed behavior/control flow (line anchors):** No branch/effect pattern found by scan; declarations above are the operative behavior for type/model files, and other local logic remains in source.
- **Dependencies:** No internal project import matched. No relevant framework/provider import matched.
- **Implemented vs placeholder/mock:** No explicit TODO/FIXME/mock/placeholder/stub/simulated/unsupported marker; absence is not a completeness guarantee.
- **Edge/security notes:** Concrete edge/security evidence: L1: `export type UserRole = "CUSTOMER" | "VENDOR" | "ADMIN";`; L9: `role: UserRole;`; L14: `fcmToken?: string | null;`; L23: `| "VERIFYING"`; L68: `verificationInfo?: VendorVerificationInfo | null;`. Evidence identifies a code path/field, not proof of deployed authorization.

### A.5 Inventory completeness and limits

**Completeness check:** one entry per scoped path: 258 Kotlin + 60 Python + 27 TypeScript/TSX = 345 files. This is a per-file index/effect trace, not a verbatim source copy. Chapters 3–15 retain the existing higher-level explanations; this appendix supplements them with all scoped files, declarations, signature/state pointers, effects, explicit mock markers, and tests.

**Ambiguity policy:** client-side checks, mock paths, sample defaults, a rules proposal, or external integration do not establish production authorization/provider behavior. Runtime Firestore data and deployed Firebase rules are not included. Field names/status representations may differ across Android, FastAPI, and web; verify models with their writers/readers.
