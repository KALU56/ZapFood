import {
  signInWithEmailAndPassword,
  signOut,
  onAuthStateChanged,
  type User as FirebaseUser,
} from "firebase/auth";
import { doc, getDoc } from "firebase/firestore";
import { getFirebaseAuth, getFirebaseDb } from "@/config/firebase";
import type { User } from "@/types/admin";

export async function fetchUserProfile(uid: string): Promise<User | null> {
  const db = getFirebaseDb();
  const snap = await getDoc(doc(db, "users", uid));
  if (!snap.exists()) return null;
  const data = snap.data() as Partial<User>;
  return {
    userId: data.userId || snap.id,
    displayName: data.displayName ?? null,
    email: data.email || "",
    phoneNumber: data.phoneNumber ?? null,
    photoUrl: data.photoUrl ?? null,
    role: data.role || "CUSTOMER",
    createdAt: data.createdAt ?? 0,
    lastLogin: data.lastLogin ?? 0,
    isActive: data.isActive ?? true,
    businessName: data.businessName ?? null,
  };
}

export async function fetchAdminProfile(
  uid: string,
  authEmail = "",
): Promise<User | null> {
  const db = getFirebaseDb();
  const adminDocument = await getDoc(doc(db, "admins", uid));
  if (!adminDocument.exists()) return null;

  const profile = await fetchUserProfile(uid);
  return {
    userId: uid,
    displayName: profile?.displayName ?? null,
    email: profile?.email || authEmail,
    phoneNumber: profile?.phoneNumber ?? null,
    photoUrl: profile?.photoUrl ?? null,
    role: "ADMIN",
    createdAt: profile?.createdAt ?? 0,
    lastLogin: profile?.lastLogin,
    isActive: true,
    businessName: profile?.businessName ?? null,
  };
}

export async function loginAdmin(
  email: string,
  password: string
): Promise<User> {
  const auth = getFirebaseAuth();
  const cred = await signInWithEmailAndPassword(auth, email.trim(), password);
  const profile = await fetchAdminProfile(
    cred.user.uid,
    cred.user.email || "",
  );

  if (!profile) {
    await signOut(auth);
    throw new Error("Access denied: admin only");
  }

  return profile;
}

export async function logoutAdmin(): Promise<void> {
  const auth = getFirebaseAuth();
  await signOut(auth);
}

export function subscribeToAuth(
  callback: (fbUser: FirebaseUser | null) => void
): () => void {
  const auth = getFirebaseAuth();
  return onAuthStateChanged(auth, callback);
}
