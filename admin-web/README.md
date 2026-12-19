# ZapFood Admin Web

The admin website is a Next.js console for managing ZapFood vendors, orders, and student deliverers. It uses Firebase Authentication and Cloud Firestore directly.

Note: Firestore rules still let the admin account read orders (needed to compute vendor monthly totals without a backend), but the website shows totals only (no individual order lists, customer details, or payment references).

The Deliverers page also reads delivered orders for the selected month using a `deliveredAt` range and computes delivery counts, timestamp-based stars, late deliveries, missing-time counts, and problem reports in the browser. It displays no customer details or payment references. The `orders` composite index on `status` and `deliveredAt` supports that query.

## Create the first admin

1. Create or choose the admin's Firebase Authentication account and copy its UID.
2. In the Firebase console, create an empty Firestore document at `admins/{uid}`, using that UID as the document ID.
3. Sign in to the website with that account.

The website recognizes admins only when `admins/{uid}` exists. Never create or grant admin access from the website.

## Run locally

1. Install dependencies:
   ```bash
   cd admin-web
   npm install
   ```
2. Copy `.env.example` to `.env.local` and set the `NEXT_PUBLIC_FIREBASE_*` values for the Firebase web app.
3. Start the development server:
   ```bash
   npm run dev
   ```
4. Open [http://localhost:3000](http://localhost:3000) and sign in with the admin account.

For a production build, run `npm run build` followed by `npm start`.
