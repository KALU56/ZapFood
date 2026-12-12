# ZapFood: Current Flow Comparison and Student-Focused Feedback

**Purpose:** Compare the delivery flow currently implemented in ZapFood with the simpler student-focused workflow described by the project owner. This is feedback and a recommendation only; it does not change application code.

## 1. The Problem to Solve

The main goal should be to help students order food and coordinate a reliable handoff between:

1. **Customer/student** — chooses food, specifies where to meet, and sees order progress.
2. **Vendor** — accepts the order, prepares it, and marks it ready.
3. **Driver/student courier** — chooses when available, accepts a delivery, delivers it, and sees what they earned.
4. **Admin** — verifies vendors/drivers, monitors orders, calculates platform commission, and records payouts.

The first version does not need live maps, GPS-based driver ranking, route optimization, or fancy tracking. It needs a clear order status, a usable delivery direction, reliable accept/decline actions, and transparent money records.

## 2. Current Implementation Compared with the Suggested Simpler Flow

| Area | Current code behavior | Simpler student-focused recommendation |
|---|---|---|
| Order type | Checkout already offers `DELIVERY`, `TAKEAWAY`, and `DINE_IN` in `OrderTypeSelector`. | Keep these three choices; show only the fields needed for the selected type. |
| Delivery address | `DeliveryDetails` has a written address, city, instructions, phone, and optional latitude/longitude. Checkout initializes location and may request location permission. | Make written campus location and landmark the required fields. Make GPS optional or remove it from the MVP screen. |
| Map and location | Driver assignment ranks fresh driver locations by distance and otherwise falls back to longest-waiting driver. Driver and vendor screens can open Google Maps. | Do not require customer GPS, map display, or nearest-driver calculation for the pilot. Use a clear typed campus destination and pickup details. |
| Driver selection | Vendor delivery UI can select an online driver, open an order to all, or start automatic assignment. Backend supports timed offers and candidate ranking. | For the simplest flow, vendor marks the order ready, then the job is shown to available drivers. First driver to accept gets the job. Keep manual vendor selection as a later option. |
| Driver availability | Presence has `isOnline`, `isAvailable`, and `currentOrderId`. Driver can toggle online/offline and can accept or decline an offer. | Explain availability in student language: **Available**, **In class**, and **Offline**. Only Available drivers receive new requests. |
| Vendor order flow | Vendor sees order tabs and can update statuses. Delivery dispatch is a separate section associated with the order. | Use one simple status sequence, with a clear “Accept order” and “Mark ready” action. Trigger driver request at the chosen point in that sequence. |
| Customer progress | Orders and delivery requests have separate status fields. Customer can view order tracking and delivery state. | Show plain status text and timestamps: Vendor accepted → Preparing → Ready → Driver accepted → Picked up → Delivered. Live GPS is not required. |
| Driver earnings | Driver request/history shows a delivery fee; driver profile has a total-deliveries count. No complete driver earnings ledger or weekly/monthly paid balance is established by these fields. | Record each completed delivery and its driver earnings. Show completed jobs, this week, this month, pending payout, and paid amount. |
| Admin commission | Admin analytics computes a commission from delivered order totals and a commission rate; the displayed payout is the remainder. This is not a complete driver payout/accounting ledger. | Separate vendor commission from driver delivery earnings. Store each transaction and payout explicitly. Do not infer driver earnings from total order revenue. |
| Notifications | FCM and Firestore notification/broadcast paths exist, with some parts dependent on deployment. | Start with in-app status updates and simple notifications. Do not promise push unless it is configured and tested. |

### Relevant source files

- Android checkout: [CheckoutScreen.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/ui/screens/checkout/CheckoutScreen.kt)
- Order and address fields: [Order.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/data/model/Order.kt)
- Driver and delivery request models: [DeliveryModels.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/data/model/DeliveryModels.kt)
- Driver state and actions: [DeliveryViewModel.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/ui/viewmodel/DeliveryViewModel.kt)
- Firestore delivery operations: [FirebaseDeliveryRepository.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/data/repository/FirebaseDeliveryRepository.kt)
- Driver request screen: [RequestsScreen.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/ui/screens/driver/requests/RequestsScreen.kt)
- Driver active job: [ActiveDeliveryScreen.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/ui/screens/driver/active/ActiveDeliveryScreen.kt)
- Vendor delivery dispatch: [VendorDeliverySection.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/ui/screens/vendor/components/VendorDeliverySection.kt)
- Vendor order progression: [VendorOrdersScreen.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/ui/screens/vendor/VendorOrdersScreen.kt)
- Automatic assignment: [assignment_service.py](/home/liora_/ZapFood/backend/app/services/assignment_service.py)
- Admin summary/commission: [AdminRepository.kt](/home/liora_/ZapFood/app/src/main/java/com/example/food/data/repository/AdminRepository.kt)
- Web admin summary/commission: [adminService.ts](/home/liora_/ZapFood/admin-web/src/services/adminService.ts)

## 3. Recommended Simple Customer Flow

```text
Choose food
  -> Add to cart
  -> Proceed to checkout
  -> Choose Delivery / Takeaway / Dine-in
```

### Delivery

```text
Choose Delivery
  -> Enter campus/building/direction and landmark
  -> Enter contact phone and optional delivery note
  -> Confirm total and payment method
  -> Place order
  -> Vendor accepts and prepares
  -> Vendor marks ready
  -> Available drivers see the request
  -> One driver accepts
  -> Driver picks up
  -> Driver marks delivered
  -> Customer confirms or reports a problem
```

Example of useful written directions:

> Campus: Main campus; Building: Science block; Meet at: east entrance/security gate; Landmark: next to the library; Phone: customer contact number.

Use fields and labels students understand. A pin on a map is not necessary if the customer can describe a reliable meeting point.

### Takeaway

```text
Choose Takeaway
  -> Select/confirm vendor pickup location
  -> Place order
  -> Vendor accepts and prepares
  -> Vendor marks ready
  -> Customer collects from vendor
  -> Order is completed
```

Takeaway should not ask for a delivery address or driver.

### Dine-in

```text
Choose Dine-in
  -> Enter/select table or dining information
  -> Place order
  -> Vendor accepts and prepares
  -> Vendor marks ready/served
  -> Customer receives food at the venue
  -> Order is completed
```

Dine-in should not create a driver request or ask for a delivery destination.

## 4. Recommended Simple Vendor Flow

```text
New order appears
  -> Vendor accepts or rejects
  -> Accepted order is prepared
  -> Vendor marks order Ready
```

For each order, show:

- Items and quantities
- Order type
- Customer contact only when operationally needed
- Delivery direction for delivery orders
- Amount collected/paid and payment status
- One clear next action

For a delivery order:

```text
Vendor marks Ready
  -> Create delivery request
  -> Show request to Available drivers
  -> Driver accepts
  -> Vendor sees driver name/status
```

Do not make the vendor choose between several dispatch modes in the first version. Automatic broadcast is easier to explain and avoids requiring the vendor to understand driver ranking.

## 5. Recommended Simple Driver Flow

### Availability

Give the driver three clear choices:

- **Available** — can accept work now.
- **In class** — temporarily not receiving work.
- **Offline** — not working.

The current data model has online and available booleans. A separate `IN_CLASS` status is a suggestion, not an existing feature. It can be represented initially as an availability reason, or simply as a UI choice that sets the driver unavailable.

### Job lifecycle

```text
Available
  -> View delivery request
  -> Accept or decline
  -> Go to vendor pickup
  -> Confirm picked up
  -> Follow written customer direction
  -> Confirm delivered
```

Before accepting, show only enough information to make a decision:

- Pickup vendor and pickup area
- General destination/area
- Delivery fee/driver earning
- Approximate item/order size if needed

After acceptance, show the full delivery instructions and customer contact. This limits unnecessary exposure of a student's phone number and exact destination to every driver.

## 6. Simple, Transparent Money Model

The project should keep three amounts separate:

1. **Food subtotal** — what the food costs.
2. **Delivery fee** — what the customer pays for delivery, if any.
3. **Platform commission** — what the platform keeps under the agreed business rule.

Recommended simplest rule for a pilot:

- Vendor commission is calculated from the food subtotal of a completed order.
- Driver earning is recorded separately as the agreed delivery amount for a completed delivery.
- Do not calculate driver earnings as the remainder after vendor commission.
- Do not count an order as completed/commissionable until delivery or pickup completion is recorded.
- Display pending earnings separately from amounts actually paid.

An example formula, without choosing rates:

```text
food_subtotal = sum of food item prices
platform_commission = food_subtotal × agreed_vendor_commission_rate
vendor_net = food_subtotal - platform_commission
driver_earning = agreed_driver_fee for a completed delivery
customer_total = food_subtotal + delivery_fee + other disclosed fees
```

The project owner must decide who funds the driver fee and whether it equals the delivery fee. The app must show the chosen rule clearly before implementation. Do not silently deduct a platform commission from driver earnings.

### Driver earnings dashboard

For the first version, show:

- Completed deliveries
- Earnings today
- Earnings this week
- Earnings this month
- Pending payout
- Paid-to-date
- A list of completed jobs with date, order reference, and earning

Each delivered job should create a durable earning record once. Retries or repeated status updates must not add the same earning twice.

### Admin payout workflow

For an initial student pilot, manual payout recording is simpler than integrating automatic bank/mobile-money payout:

1. Admin views completed driver earning records.
2. Admin selects a driver and payout period.
3. Admin records amount, date, and payment reference/method.
4. The system marks those earnings paid.
5. Driver sees paid and still-pending totals.

This is a payout ledger, not a real transfer. The app must not say money was transferred unless an actual payment integration confirms it.

## 7. Recommended MVP Order Statuses

Use a small, human-readable state flow:

```text
PLACED
  -> ACCEPTED_BY_VENDOR
  -> PREPARING
  -> READY
  -> WAITING_FOR_DRIVER      (delivery only)
  -> DRIVER_ACCEPTED        (delivery only)
  -> PICKED_UP               (delivery only)
  -> DELIVERED               (delivery only)
  -> COMPLETED               (takeaway/dine-in or confirmed delivery)
```

Alternative/exception outcomes:

```text
REJECTED_BY_VENDOR
CANCELLED
DELIVERY_NOT_FOUND           (request remains open for retry/manual help)
DELIVERY_FAILED              (requires admin/support resolution)
```

The current code has multiple status enums and fields (`orderStatus`, `deliveryStatus`, `delivery_requests.status`, and `paymentStatus`). Before implementation, agree which status is authoritative for each process and how they transition together. Avoid showing users raw internal enum names.

## 8. Suggested Dispatch Without Maps

For the first release:

1. A driver must be verified and set to Available.
2. A ready delivery request is shown to eligible available drivers.
3. The request card shows vendor, general destination, fee, and expiry.
4. The first valid driver acceptance wins through a Firestore transaction or trusted backend operation.
5. All other drivers see that the request is no longer available.
6. If nobody accepts, notify the vendor/admin and leave the request open or offer a manual retry.
7. Once accepted, reveal the exact written directions and contact information only to the assigned driver.

This removes location permission, background GPS, route calculations, maps SDK behavior, and live tracking from the MVP while retaining a real dispatch flow.

## 9. What to Keep, Delay, and Remove from the MVP

### Keep

- Food catalog, cart, and checkout
- Delivery/Takeaway/Dine-in choices
- Written campus directions and contact number
- Vendor accept/prepare/ready flow
- Driver Available/In class/Offline state
- Driver accept/decline and delivered confirmation
- Customer order status timeline
- Admin vendor/driver verification
- Commission and driver earning ledger
- Basic in-app or push status notifications once tested

### Delay

- GPS-based nearby driver ranking
- Live customer/driver map
- Route optimization and ETA predictions
- Driver ratings and complex incentives
- Automatic payouts
- Multiple vendor-selected dispatch modes
- Advanced analytics and recommendation features unrelated to ordering reliability

### Remove or label clearly during pilot

- Mock payment as if it were real payment
- Fake map/location/distance values
- Fake completed backup or payout messages
- Hardcoded delivery/order values in customer-facing screens
- Multiple competing status fields presented as if they were one source of truth

## 10. Important Current Gaps Before Building This Flow

1. **Checkout requests location:** the current delivery screen initializes location and may request permission. The proposed MVP should make typed directions sufficient.
2. **Assignment still favors GPS:** the backend uses Haversine ranking when locations are fresh and a fallback queue otherwise. A no-map pilot can use FIFO/first available instead.
3. **Driver job cards show limited drop-off area:** ensure the typed detailed directions are available after assignment.
4. **Vendor can dispatch in several ways:** manual select, open to all, and auto-assign all exist. Simplify the UI to one primary action.
5. **Driver earnings are incomplete:** fee visibility and `totalDeliveries` are not a full accounting ledger.
6. **Admin commission is not driver payout:** current summary calculations use delivered order totals and a commission percentage; they do not prove money moved to vendors or drivers.
7. **Payment choice affects timing:** decide whether the pilot supports cash, Chapa, or both, and make the payment state visible to vendor/driver/admin.
8. **Multiple status fields exist:** define one reliable order lifecycle and synchronized delivery sub-lifecycle before wiring screens.
9. **Firestore rules must enforce roles:** current repository contains a delivery rules proposal, not confirmation of the deployed rules.
10. **Failure and cancellation rules are needed:** specify who can cancel, what happens after vendor rejection, driver decline, no driver acceptance, late delivery, and customer not present.

## 11. Recommendation

Build the first student-focused version around a **written-direction, no-map delivery workflow**:

1. Customer selects food and one of three order types.
2. Delivery customer types campus/building/landmark directions and confirms contact details.
3. Vendor accepts, prepares, and marks ready.
4. Ready job is offered to drivers marked Available.
5. One driver accepts; detailed directions are then shown to that driver.
6. Driver confirms pickup and delivery.
7. Customer sees simple status updates, not a live map.
8. Admin sees completed orders, vendor commission records, and driver earning/payout records separately.
9. Driver sees completed deliveries and weekly/monthly earnings.

This is simpler to build and test, works when students are in class or GPS is unavailable, uses less sensitive location data, and directly solves the coordination and earnings problems. Add maps only if pilot users later demonstrate that typed directions are not enough.

## 12. Decisions to Confirm Before the Next Implementation Step

These are product decisions, not assumed facts:

1. Is a driver allowed to accept multiple active orders, or only one at a time? **Recommendation:** one active order for the MVP.
2. Does the vendor create a delivery request immediately after accepting, or only after marking Ready? **Recommendation:** create/show it after Ready for the simplest timing model.
3. Is the driver paid exactly the delivery fee, or is their fee a separate amount? **Recommendation:** make the driver earning a separate explicit field, even if it initially equals the delivery fee.
4. Who pays the vendor commission, and what is its basis? **Recommendation:** apply it only to the food subtotal of completed orders, not to the driver fee.
5. Which customer payment methods are supported in the pilot? **Recommendation:** choose and test one primary method before adding more.
6. How are earnings paid? **Recommendation:** admin-recorded manual payouts for the pilot, clearly labeled as recorded rather than automatically transferred.
7. Which campus zones/buildings are valid? **Recommendation:** use a simple editable list plus a free-text landmark.
8. What happens when no driver accepts? **Recommendation:** keep the order visible to vendor/admin, allow retry, and do not mark it delivered or create driver earnings.

---

**This file is a proposal for discussion. It does not change the existing implementation or commit the project to these business rules.**
