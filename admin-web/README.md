# ZapFood Admin Web

Standalone Next.js (App Router + TypeScript) administration console for ZapFood, connected directly to the shared Firebase Auth and Cloud Firestore project (`zapfood-3e913`).

- **Live Deployment**: [https://admin-web-six-gilt.vercel.app](https://admin-web-six-gilt.vercel.app)

## Setup

1. Install dependencies:
   ```bash
   cd admin-web
   npm install
   ```

2. Configure environment variables:
   Copy `.env.example` to `.env.local` and fill in your Firebase Web App credentials (`NEXT_PUBLIC_FIREBASE_*`).

3. Run locally:
   ```bash
   npm run dev
   ```
   Open [http://localhost:3000](http://localhost:3000) and sign in with an account whose `users/{uid}.role` is `ADMIN`.

4. Production build:
   ```bash
   npm run build
   npm start
   ```

## Features

- **System Overview**: Real-time metrics (vendors, live/today/failed orders, revenue, commission, pending payouts) and quick broadcast.
- **Users**: Search and filter users across `CUSTOMER`, `VENDOR`, and `ADMIN` roles; toggle account active status.
- **Vendors**: Review vendor applications, inspect verification documents & geotag location, and Approve / Reject / Suspend / Request Info / Flag.
- **Orders**: Monitor platform orders with status and order type filtering.
- **Analytics**: 7-day revenue trajectory, average order value, hourly order distribution, and top categories.
- **Support & Feedback**: Manage support tickets (`OPEN`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`), reply to ticket threads, and review platform feedback.
- **Broadcasts**: Send platform-wide system announcements (`broadcasts` collection).
- **Control Center**: Update commission rate and maintenance mode (`settings/system_config`), view admin activity logs (`admin_logs`), view pending abuse reports (`abuse_reports`), and trigger backup metadata (`settings/backup_info`).
