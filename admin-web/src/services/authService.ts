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
    rewardPoints: data.rewardPoints ?? 0,
    createdAt: data.createdAt ?? 0,
    lastLogin: data.lastLogin ?? 0,
    isActive: data.isActive ?? true,
    businessName: data.businessName ?? null,
  };
}

export async function loginAdmin(
  email: string,
  password: string
): Promise<User> {
  const auth = getFirebaseAuth();
  const cred = await signInWithEmailAndPassword(auth, email.trim(), password);
  const profile = await fetchUserProfile(cred.user.uid);

  if (!profile || profile.role !== "ADMIN") {
    await signOut(auth);
    throw new Error("Access denied: admin only");
  }

  if (!profile.isActive) {
    await signOut(auth);
    throw new Error("This admin account is deactivated.");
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
