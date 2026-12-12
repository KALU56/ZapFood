# ZapFood Admin Web

The admin website is a Next.js console for managing ZapFood vendors, orders, and student deliverers. It uses Firebase Authentication and Cloud Firestore directly.

ZapFood is configured for the free Firebase Spark plan and does not use Cloud
Storage. Vendor applications contain text details only; an admin verifies the
shop in person. Transfer orders use a transaction reference number and do not
include receipt uploads.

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
