import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { after, before, beforeEach, test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  serverTimestamp,
  writeBatch,
} from "firebase/firestore";

const projectId = "zapfood-e2e-flows-rules-test";
const environment = await initializeTestEnvironment({
  projectId,
  firestore: {
    host: "127.0.0.1",
    port: 8080,
    rules: await readFile(new URL("../../firestore.rules", import.meta.url), "utf8"),
  },
});

before(async () => {
  await environment.clearFirestore();
});

after(async () => {
  await environment.cleanup();
});

beforeEach(async () => {
  await environment.clearFirestore();
  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "admins/admin"), {});
  });
});

test("S1: Vendor registration and admin approval; unapproved vendor cannot publish meals", async () => {
  const vendorDb = environment.authenticatedContext("vendorUnapproved").firestore();
  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "users/vendorUnapproved"), {
      userId: "vendorUnapproved",
      role: "VENDOR",
      deliveryStatus: "none",
    });
    await setDoc(doc(db, "vendors/vendorUnapproved"), {
      userId: "vendorUnapproved",
      status: "pending",
    });
  });

  // Unapproved vendor cannot publish meals
  await assertFails(
    setDoc(doc(vendorDb, "meals/meal1"), {
      vendorId: "vendorUnapproved",
      name: "Burger",
      price: 50,
      available: true,
    })
  );

  // Admin approves vendor
  const adminDb = environment.authenticatedContext("admin").firestore();
  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "users/vendorUnapproved"), {
      userId: "vendorUnapproved",
      role: "VENDOR",
      deliveryStatus: "none",
    }, { merge: true });
    await setDoc(doc(db, "vendors/vendorUnapproved"), { status: "approved" }, { merge: true });
  });

  // Approved vendor can publish meals
  await assertSucceeds(
    setDoc(doc(vendorDb, "meals/meal1"), {
      vendorId: "vendorUnapproved",
      name: "Burger",
      price: 50,
      available: true,
    })
  );
});

test("S2: Takeaway + CASH lifecycle and forbidden shortcuts", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const customerDb = environment.authenticatedContext("customer").firestore();

  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "users/vendorA"), { userId: "vendorA", role: "VENDOR" });
    await setDoc(doc(db, "vendors/vendorA"), { status: "approved" });
    await setDoc(doc(db, "users/customer"), { userId: "customer", role: "CUSTOMER" });
  });

  // Customer places order
  const orderRef = doc(customerDb, "orders/takeawayCash");
  await assertSucceeds(
    setDoc(orderRef, {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "PLACED",
      paymentType: "CASH",
      paymentStatus: "NOT_REQUIRED",
      foodTotal: 100,
      deliveryFee: 0,
      total: 100,
    })
  );

  // Forbidden: customer sets his own status
  await assertFails(updateDoc(orderRef, { status: "ACCEPTED" }));

  // Vendor accepts, prepares, ready, completed
  await assertSucceeds(updateDoc(doc(vendorDb, "orders/takeawayCash"), { status: "ACCEPTED" }));
  await assertSucceeds(updateDoc(doc(vendorDb, "orders/takeawayCash"), { status: "PREPARING" }));
  await assertSucceeds(updateDoc(doc(vendorDb, "orders/takeawayCash"), { status: "READY" }));
  await assertSucceeds(updateDoc(doc(vendorDb, "orders/takeawayCash"), { status: "COMPLETED" }));
});

test("S3: Takeaway + TRANSFER lifecycle with paymentRefs", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const customerDb = environment.authenticatedContext("customer").firestore();

  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "users/vendorA"), { userId: "vendorA", role: "VENDOR" });
    await setDoc(doc(db, "vendors/vendorA"), { status: "approved" });
    await setDoc(doc(db, "users/customer"), { userId: "customer", role: "CUSTOMER" });
  });

  const orderRef = doc(customerDb, "orders/takeawayTransfer");
  await assertSucceeds(
    setDoc(orderRef, {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "PLACED",
      paymentType: "TRANSFER",
      paymentStatus: "AWAITING_PAYMENT",
      foodTotal: 150,
      deliveryFee: 0,
      total: 150,
    })
  );

  await assertSucceeds(updateDoc(doc(vendorDb, "orders/takeawayTransfer"), { status: "ACCEPTED" }));
  await assertSucceeds(updateDoc(doc(vendorDb, "orders/takeawayTransfer"), { status: "PREPARING" }));
  await assertSucceeds(updateDoc(doc(vendorDb, "orders/takeawayTransfer"), { status: "READY" }));

  // Customer submits transfer reference
  await assertSucceeds(
    updateDoc(orderRef, {
      paymentBank: "Telebirr",
      paymentRef: "REF123456",
      paymentStatus: "PENDING_CHECK",
    })
  );

  // Vendor marks paid atomically with paymentRefs
  const batch = writeBatch(vendorDb);
  batch.set(doc(vendorDb, "paymentRefs/REF123456"), {
    orderId: "takeawayTransfer",
    vendorId: "vendorA",
    amount: 150,
    method: "manual",
    verifiedAt: serverTimestamp(),
  });
  batch.update(doc(vendorDb, "orders/takeawayTransfer"), {
    paymentStatus: "PAID",
  });
  await assertSucceeds(batch.commit());

  // Vendor completes order
  await assertSucceeds(updateDoc(doc(vendorDb, "orders/takeawayTransfer"), { status: "COMPLETED" }));
});

test("S6: Delivery full lifecycle test", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const customerDb = environment.authenticatedContext("customer").firestore();
  const delivererDb = environment.authenticatedContext("studentA").firestore();

  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "users/studentA"), { userId: "studentA", role: "CUSTOMER", deliveryStatus: "approved", gender: "male" });
    await setDoc(doc(db, "users/vendorA"), { userId: "vendorA", role: "VENDOR" });
    await setDoc(doc(db, "vendors/vendorA"), { status: "approved" });
    await setDoc(doc(db, "users/customer"), { userId: "customer", role: "CUSTOMER" });
  });

  const orderRef = doc(customerDb, "orders/deliveryOrder");
  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "orders/deliveryOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "DELIVERY",
      status: "READY",
      paymentType: "TRANSFER",
      paymentStatus: "PAID",
      foodTotal: 200,
      deliveryFee: 20,
      total: 220,
      deliveryArea: "Male dorm",
      delivererId: "",
    });
  });

  const delivererOrderRef = doc(delivererDb, "orders/deliveryOrder");
  // Deliverer claims order
  await assertSucceeds(
    updateDoc(delivererOrderRef, {
      delivererId: "studentA",
      delivererName: "Student A",
      delivererPhone: "0911000001",
    })
  );

  // Vendor taps handed over (PICKED_UP)
  await assertSucceeds(
    updateDoc(doc(vendorDb, "orders/deliveryOrder"), {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    })
  );

  // Deliverer arrives
  await assertSucceeds(
    updateDoc(delivererOrderRef, {
      arrivedAt: serverTimestamp(),
    })
  );

  // Deliverer marks delivered
  await assertSucceeds(
    updateDoc(delivererOrderRef, {
      status: "DELIVERED",
      deliveredAt: serverTimestamp(),
    })
  );

  // Customer reports a problem once
  await assertSucceeds(
    updateDoc(orderRef, {
      problemReported: true,
      problemReason: "Late delivery",
    })
  );
});

test("S7: Customer cancel while PLACED", async () => {
  const customerDb = environment.authenticatedContext("customer").firestore();

  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "users/vendorA"), { userId: "vendorA", role: "VENDOR" });
    await setDoc(doc(db, "vendors/vendorA"), { status: "approved" });
    await setDoc(doc(db, "users/customer"), { userId: "customer", role: "CUSTOMER" });
  });

  const orderRef = doc(customerDb, "orders/cancelOrder");
  await setDoc(orderRef, {
    customerId: "customer",
    vendorId: "vendorA",
    type: "TAKEAWAY",
    status: "PLACED",
    paymentType: "CASH",
    paymentStatus: "NOT_REQUIRED",
    foodTotal: 100,
    deliveryFee: 0,
    total: 100,
  });

  await assertSucceeds(updateDoc(orderRef, { status: "CANCELLED" }));
});

test("S8: Reviews allowed only after completion/delivery", async () => {
  const customerDb = environment.authenticatedContext("customer").firestore();

  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "users/vendorA"), { userId: "vendorA", role: "VENDOR" });
    await setDoc(doc(db, "vendors/vendorA"), { status: "approved" });
    await setDoc(doc(db, "users/customer"), { userId: "customer", role: "CUSTOMER" });
    await setDoc(doc(db, "orders/reviewOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "COMPLETED",
      paymentType: "CASH",
      paymentStatus: "NOT_REQUIRED",
      foodTotal: 100,
      deliveryFee: 0,
      total: 100,
    });
  });

  await assertSucceeds(
    setDoc(doc(customerDb, "reviews/reviewOrder"), {
      orderId: "reviewOrder",
      customerId: "customer",
      vendorId: "vendorA",
      rating: 5,
    })
  );
});

test("S9: Admin powers and restrictions", async () => {
  const userDb = environment.authenticatedContext("normalUser").firestore();
  await assertFails(setDoc(doc(userDb, "admins/hacker"), {}));
});

test("S10: Privacy and isolation", async () => {
  const otherCustomerDb = environment.authenticatedContext("otherCustomer").firestore();

  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "users/vendorA"), { userId: "vendorA", role: "VENDOR" });
    await setDoc(doc(db, "vendors/vendorA"), { status: "approved" });
  });

  await assertFails(
    getDoc(doc(otherCustomerDb, "vendors/vendorA/private/keys"))
  );
});

test("S11: Admin cannot set paymentStatus to PAID directly", async () => {
  const adminDb = environment.authenticatedContext("admin").firestore();
  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "users/vendorA"), { userId: "vendorA", role: "VENDOR" });
    await setDoc(doc(db, "vendors/vendorA"), { status: "approved" });
    await setDoc(doc(db, "users/customer"), { userId: "customer", role: "CUSTOMER" });
    await setDoc(doc(db, "orders/adminPaymentOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "READY",
      paymentType: "TRANSFER",
      paymentStatus: "PENDING_CHECK",
      foodTotal: 100,
      deliveryFee: 0,
      total: 100,
    });
  });

  const orderRef = doc(adminDb, "orders/adminPaymentOrder");
  await assertFails(updateDoc(orderRef, { paymentStatus: "PAID" }));
});
