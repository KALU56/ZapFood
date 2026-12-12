# Deploy ZapFood to a new Firebase project

These steps prepare a new Firebase project for ZapFood. Do not use the old
`zapfood-36ba7` project. Nothing is deployed until you run the deploy command
in step 8.

## 1. Create the Firebase project

1. In the [Firebase console](https://console.firebase.google.com/), choose
   **Add project** and create a new project.
2. Record the project ID. Replace
   `REPLACE_WITH_YOUR_FIREBASE_PROJECT_ID` in the root `.firebaserc` with it.
   The project ID cannot be changed later.
3. This repository's `firebase.json` selects the Firestore location `nam5`.
   Firestore's location is permanent after creation. Create the database in
   `nam5` to match this configuration; if you choose another location, update
   `firebase.json` before deployment.

## 2. Enable email and password sign-in

1. In the Firebase console, open **Build → Authentication**.
2. Select **Get started → Sign-in method**.
3. Enable **Email/Password** and save.

## 3. Create Firestore and Storage

1. Open **Build → Firestore Database**, choose **Create database**, select
   **Production mode**, and choose the `nam5` location.
2. Open **Build → Storage** and choose **Get started**. Create the default
   Storage bucket in the location offered for the project.
3. Do not add broad temporary allow rules. The rules in this repository are
   deployed in step 8.

## 4. Register the Android app

1. In **Project settings → Your apps**, add an Android app with package name
   `com.example.food`.
2. Download its `google-services.json` and place it at
   `app/google-services.json`.
3. That file is ignored by Git. Do not commit it.

## 5. Register the web app

1. In **Project settings → Your apps**, add a Web app and copy its Firebase
   configuration.
2. Create `admin-web/.env.local` from the example:

   ```bash
   cp admin-web/.env.example admin-web/.env.local
   ```

3. Fill in these values from the Web app configuration:

   ```dotenv
   NEXT_PUBLIC_FIREBASE_API_KEY=
   NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN=
   NEXT_PUBLIC_FIREBASE_PROJECT_ID=
   NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET=
   NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID=
   NEXT_PUBLIC_FIREBASE_APP_ID=
   ```

   `admin-web/.env.local` is ignored by Git. Do not commit it.

## 6. Install and run the admin website

```bash
cd admin-web
npm install
npm run dev
```

Open <http://localhost:3000>. Sign-in will work after creating an admin
identity in step 9.

## 7. Log in to Firebase CLI and select the new project

From the repository root, install the Firebase CLI if needed, log in, then
select the project:

```bash
npm install --global firebase-tools
firebase login
firebase use --add
```

Choose the new project and make it the default. Verify the selected project
before deploying:

```bash
firebase use
```

The root `.firebaserc` is only a template until its project ID is replaced.

## 8. Deploy Firestore rules, indexes, and Storage rules

Review the selected project ID one last time, then run:

```bash
firebase deploy --only firestore:rules,firestore:indexes,storage
```

This command does not deploy Hosting or any application code.

## 9. Create the first admin

1. Create an account with Email/Password sign-in, for example by signing up in
   the Android app.
2. In Firebase console **Authentication → Users**, copy that account's UID.
3. In **Firestore Database**, create an empty document at `admins/{uid}`, using
   the copied UID as the document ID. For example, create `admins/AbC123...`.
4. Do this only in the Firebase console. Never grant admin access from the
   website, and do not set `users/{uid}.role` to `ADMIN`.
5. Sign in to the admin website with that account.

## 10. Create and approve the first vendor

1. In the Android app, sign up or sign in with a vendor account and complete
   the vendor registration form. It creates a vendor profile with status
   `pending`.
2. Sign in to the admin website and open **Vendors**.
3. Review the application and choose **Approve**. The vendor can then manage
   available meals in the Android app.

## Files you create or replace locally

- Replace the placeholder project ID in `.firebaserc`.
- Create `app/google-services.json` from the Android app registration.
- Create `admin-web/.env.local` from `.env.example`.
- Create `admins/{uid}` manually in Firestore for the first admin.

The two configuration files containing Firebase app credentials are ignored
by Git and must remain untracked.
