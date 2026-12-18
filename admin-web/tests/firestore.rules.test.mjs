import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { after, before, beforeEach, test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  collection,
  deleteDoc,
  doc,
  getDocs,
  getDoc,
  query,
  runTransaction,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
} from "firebase/firestore";

const projectId = "zapfood-campus-lite-rules-test";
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
    await setDoc(doc(db, "users/customer"), {
      role: "CUSTOMER",
      deliveryStatus: "none",
    });
    await setDoc(doc(db, "users/studentA"), {
      role: "CUSTOMER",
      deliveryStatus: "approved",
    });
    await setDoc(doc(db, "users/studentB"), {
      role: "CUSTOMER",
      deliveryStatus: "approved",
    });
    await setDoc(doc(db, "users/studentPending"), {
      role: "CUSTOMER",
      deliveryStatus: "pending",
    });
    await setDoc(doc(db, "users/studentRejected"), {
      role: "CUSTOMER",
      deliveryStatus: "rejected",
    });
    await setDoc(doc(db, "users/reviewOtherCustomer"), {
      role: "CUSTOMER",
      deliveryStatus: "none",
    });
    await setDoc(doc(db, "users/vendorA"), {
      role: "VENDOR",
      deliveryStatus: "none",
    });
    await setDoc(doc(db, "users/vendorB"), {
      role: "VENDOR",
      deliveryStatus: "none",
    });
    await setDoc(doc(db, "users/vendorApplicant"), {
      userId: "vendorApplicant",
      role: "VENDOR",
      deliveryStatus: "none",
    });
    await setDoc(doc(db, "users/vendorApprovedApplicant"), {
      userId: "vendorApprovedApplicant",
      role: "VENDOR",
      deliveryStatus: "none",
    });
    await setDoc(doc(db, "admins/admin"), {});
    await setDoc(doc(db, "vendors/vendorA"), {
      status: "approved",
      payAccountNumber: "100200",
      payAccountType: "bank",
    });
    await setDoc(doc(db, "vendors/vendorB"), {
      status: "approved",
      payAccountNumber: "300400",
      payAccountType: "bank",
    });
    await setDoc(doc(db, "vendors/pendingVendor"), {
      status: "pending",
      payAccountNumber: "500600",
      payAccountType: "bank",
    });
    await setDoc(doc(db, "meals/availableMeal"), {
      vendorId: "vendorA",
      available: true,
    });
    await setDoc(doc(db, "meals/unavailableMeal"), {
      vendorId: "vendorA",
      available: false,
    });
    await setDoc(doc(db, "vendors/vendorA/private/keys"), {
      verifyKey: "test-secret",
    });
    await setDoc(doc(db, "vendors/vendorB/private/keys"), {
      verifyKey: "another-test-secret",
    });
    await setDoc(doc(db, "orders/deliveryOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "DELIVERY",
      status: "READY",
      paymentType: "TRANSFER",
      paymentStatus: "PAID",
      foodTotal: 100,
      deliveryFee: 20,
      total: 120,
      deliveryArea: "AB block",
      delivererId: "",
      delivererName: "",
      delivererPhone: "",
    });
    await setDoc(doc(db, "orders/takeawayOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "READY",
      paymentType: "CASH",
      paymentStatus: "NOT_REQUIRED",
      foodTotal: 100,
      deliveryFee: 0,
      total: 100,
      delivererId: "",
      delivererName: "",
      delivererPhone: "",
    });
    await setDoc(doc(db, "orders/deliveryOrder/private/contact"), {
      phone: "0911000000",
      place: "Room 12",
    });
    await setDoc(doc(db, "orders/transferOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "PLACED",
      paymentType: "TRANSFER",
      paymentBank: "Telebirr",
      paymentStatus: "PENDING_CHECK",
      paymentRef: "REF123",
      foodTotal: 100,
      deliveryFee: 0,
      total: 100,
      delivererId: "",
    });
    await setDoc(doc(db, "orders/secondTransferOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "PLACED",
      paymentType: "TRANSFER",
      paymentBank: "Telebirr",
      paymentStatus: "PENDING_CHECK",
      paymentRef: "REF123",
      foodTotal: 100,
      deliveryFee: 0,
      total: 100,
      delivererId: "",
    });
    await setDoc(doc(db, "orders/preparingOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "DELIVERY",
      status: "PREPARING",
      paymentType: "CASH",
      paymentStatus: "NOT_REQUIRED",
      foodTotal: 100,
      deliveryFee: 20,
      total: 120,
      delivererId: "",
    });
    await setDoc(doc(db, "orders/reviewDelivered"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "DELIVERY",
      status: "DELIVERED",
    });
    await setDoc(doc(db, "orders/reviewPlaced"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "PLACED",
    });
    await setDoc(doc(db, "orders/reviewCancelled"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "ONSITE",
      status: "CANCELLED",
    });
    await setDoc(doc(db, "orders/reviewCompleted"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "ONSITE",
      status: "COMPLETED",
    });
  });
});

async function seedTransferOrderAsReady(orderId = "transferOrder") {
  await environment.withSecurityRulesDisabled(async (context) => {
    await updateDoc(doc(context.firestore(), `orders/${orderId}`), {
      status: "READY",
    });
  });
}

test("a new user can create only their own customer or vendor profile with deliveryStatus none", async () => {
  const customerDb = environment.authenticatedContext("newCustomer").firestore();
  const vendorDb = environment.authenticatedContext("newVendor").firestore();
  await assertSucceeds(
    setDoc(doc(customerDb, "users/newCustomer"), {
      userId: "newCustomer",
      role: "CUSTOMER",
      deliveryStatus: "none",
    }),
  );
  await assertSucceeds(
    setDoc(doc(vendorDb, "users/newVendor"), {
      userId: "newVendor",
      role: "VENDOR",
      deliveryStatus: "none",
    }),
  );
});

test("a user cannot create a profile with role ADMIN", async () => {
  const db = environment.authenticatedContext("newAdmin").firestore();
  await assertFails(
    setDoc(doc(db, "users/newAdmin"), {
      userId: "newAdmin",
      role: "ADMIN",
      deliveryStatus: "none",
    }),
  );
});

test("a user cannot create a profile with approved delivery status", async () => {
  const db = environment.authenticatedContext("newDeliverer").firestore();
  await assertFails(
    setDoc(doc(db, "users/newDeliverer"), {
      userId: "newDeliverer",
      role: "CUSTOMER",
      deliveryStatus: "approved",
    }),
  );
});

test("a user cannot create a profile with an admin flag", async () => {
  const db = environment.authenticatedContext("newFlaggedUser").firestore();
  await assertFails(
    setDoc(doc(db, "users/newFlaggedUser"), {
      userId: "newFlaggedUser",
      role: "CUSTOMER",
      deliveryStatus: "none",
      isAdmin: true,
    }),
  );
});

test("a new vendor profile must start with pending status", async () => {
  const db = environment.authenticatedContext("vendorApplicant").firestore();
  await assertSucceeds(
    setDoc(doc(db, "vendors/vendorApplicant"), {
      userId: "vendorApplicant",
      status: "pending",
    }),
  );
  const approvedApplicantDb = environment.authenticatedContext("vendorApprovedApplicant").firestore();
  await assertFails(
    setDoc(doc(approvedApplicantDb, "vendors/vendorApprovedApplicant"), {
      userId: "vendorApprovedApplicant",
      status: "approved",
    }),
  );
  await assertFails(
    setDoc(doc(approvedApplicantDb, "vendors/vendorApprovedApplicant"), {
      userId: "vendorApprovedApplicant",
      status: "pending",
      verificationStatus: "APPROVED",
    }),
  );
});

test("only an admin can set vendor status to approved or suspended", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const adminDb = environment.authenticatedContext("admin").firestore();
  const customerDb = environment.authenticatedContext("customer").firestore();
  await assertFails(updateDoc(doc(vendorDb, "vendors/vendorA"), { status: "suspended" }));
  await assertSucceeds(updateDoc(doc(adminDb, "vendors/vendorA"), { status: "suspended" }));
  await assertFails(updateDoc(doc(vendorDb, "vendors/vendorA"), { status: "approved" }));
  await assertFails(
    setDoc(doc(vendorDb, "meals/vendorAMeal"), {
      vendorId: "vendorA",
      available: true,
    }),
  );
  await assertFails(getDoc(doc(customerDb, "vendors/vendorA")));
  await assertSucceeds(updateDoc(doc(adminDb, "vendors/vendorA"), { status: "approved" }));
});

test("a user cannot approve their own delivery status", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  await assertFails(
    updateDoc(doc(db, "users/customer"), { deliveryStatus: "approved" }),
  );
});

test("only an admin can approve or reject a delivery application", async () => {
  const adminDb = environment.authenticatedContext("admin").firestore();
  const customerDb = environment.authenticatedContext("customer").firestore();

  await assertSucceeds(
    updateDoc(doc(adminDb, "users/studentPending"), {
      deliveryStatus: "approved",
    }),
  );
  await assertSucceeds(
    updateDoc(doc(adminDb, "users/customer"), {
      deliveryStatus: "rejected",
    }),
  );
  await assertFails(
    updateDoc(doc(customerDb, "users/studentPending"), {
      deliveryStatus: "approved",
    }),
  );
  await assertFails(
    updateDoc(doc(customerDb, "users/studentPending"), {
      deliveryStatus: "rejected",
    }),
  );
});

test("a student may submit a complete delivery application from none to pending", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  await assertSucceeds(
    updateDoc(doc(db, "users/customer"), {
      studentId: "DBU-12345",
      nationalId: "ID-12345",
      department: "Computer Science",
      phoneNumber: "0911000000",
      deliveryStatus: "pending",
    }),
  );
});

test("a student cannot set approved while submitting a delivery application", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  await assertFails(
    updateDoc(doc(db, "users/customer"), {
      studentId: "DBU-12345",
      nationalId: "ID-12345",
      department: "Computer Science",
      phoneNumber: "0911000000",
      deliveryStatus: "approved",
    }),
  );
});

test("a rejected student may submit a delivery application again", async () => {
  const db = environment.authenticatedContext("studentRejected").firestore();
  await assertSucceeds(
    updateDoc(doc(db, "users/studentRejected"), {
      studentId: "DBU-54321",
      nationalId: "ID-54321",
      department: "Engineering",
      phoneNumber: "0911000001",
      deliveryStatus: "pending",
    }),
  );
});

test("an approved deliverer cannot submit another pending application", async () => {
  const db = environment.authenticatedContext("studentA").firestore();
  await assertFails(
    updateDoc(doc(db, "users/studentA"), {
      studentId: "DBU-12345",
      nationalId: "ID-12345",
      department: "Computer Science",
      phoneNumber: "0911000000",
      deliveryStatus: "pending",
    }),
  );
});

test("delivery applications require all four non-empty fields", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  await assertFails(
    updateDoc(doc(db, "users/customer"), {
      studentId: " ",
      nationalId: "ID-12345",
      department: "Computer Science",
      phoneNumber: "0911000000",
      deliveryStatus: "pending",
    }),
  );
});

test("a vendor cannot mark a transfer as paid without creating its payment reference", async () => {
  const db = environment.authenticatedContext("vendorA").firestore();
  await assertFails(
    updateDoc(doc(db, "orders/transferOrder"), { paymentStatus: "PAID" }),
  );
});

test("marking paid atomically creates a unique payment reference", async () => {
  await seedTransferOrderAsReady();
  await seedTransferOrderAsReady("secondTransferOrder");
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const firstBatch = writeBatch(vendorDb);
  firstBatch.update(doc(vendorDb, "orders/transferOrder"), { paymentStatus: "PAID" });
  firstBatch.set(doc(vendorDb, "paymentRefs/REF123"), {
    orderId: "transferOrder",
    vendorId: "vendorA",
    amount: 100,
    method: "manual",
    verifiedAt: new Date(),
  });
  await assertSucceeds(firstBatch.commit());

  const duplicateBatch = writeBatch(vendorDb);
  duplicateBatch.update(doc(vendorDb, "orders/secondTransferOrder"), {
    paymentStatus: "PAID",
  });
  duplicateBatch.set(doc(vendorDb, "paymentRefs/REF123"), {
    orderId: "secondTransferOrder",
    vendorId: "vendorA",
    amount: 100,
    method: "manual",
    verifiedAt: new Date(),
  });
  await assertFails(duplicateBatch.commit());
});

test("verify.et payment references record the response amount atomically", async () => {
  await seedTransferOrderAsReady();
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const underpaidBatch = writeBatch(vendorDb);
  underpaidBatch.update(doc(vendorDb, "orders/transferOrder"), {
    paymentStatus: "PAID",
  });
  underpaidBatch.set(doc(vendorDb, "paymentRefs/REF123"), {
    orderId: "transferOrder",
    vendorId: "vendorA",
    amount: 99,
    method: "verify.et",
    verifiedAt: new Date(),
  });
  await assertFails(underpaidBatch.commit());

  const verifiedBatch = writeBatch(vendorDb);
  verifiedBatch.update(doc(vendorDb, "orders/transferOrder"), {
    paymentStatus: "PAID",
  });
  verifiedBatch.set(doc(vendorDb, "paymentRefs/REF123"), {
    orderId: "transferOrder",
    vendorId: "vendorA",
    amount: 125,
    method: "verify.et",
    verifiedAt: new Date(),
  });
  await assertSucceeds(verifiedBatch.commit());
});

test("admin Cheki verification marks a ready transfer paid atomically", async () => {
  await seedTransferOrderAsReady();
  const adminDb = environment.authenticatedContext("admin").firestore();
  const batch = writeBatch(adminDb);
  batch.update(doc(adminDb, "orders/transferOrder"), {
    paymentStatus: "PAID",
  });
  batch.set(doc(adminDb, "paymentRefs/REF123"), {
    orderId: "transferOrder",
    vendorId: "vendorA",
    amount: 125,
    method: "cheki",
    verifiedAt: new Date(),
  });
  await assertSucceeds(batch.commit());
});

test("admin cannot mark a transfer paid without an atomic Cheki reference", async () => {
  await seedTransferOrderAsReady();
  const adminDb = environment.authenticatedContext("admin").firestore();
  await assertFails(
    updateDoc(doc(adminDb, "orders/transferOrder"), {
      paymentStatus: "PAID",
    }),
  );
});

test("vendors may prepare unpaid transfers but cannot hand them over", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const transferOrder = doc(vendorDb, "orders/transferOrder");
  await assertSucceeds(updateDoc(transferOrder, { status: "ACCEPTED" }));
  await assertSucceeds(updateDoc(transferOrder, { status: "PREPARING" }));
  await assertSucceeds(updateDoc(transferOrder, { status: "READY" }));
  await assertFails(updateDoc(transferOrder, { status: "COMPLETED" }));
});

test("payment references cannot be updated or deleted", async () => {
  await environment.withSecurityRulesDisabled(async (context) => {
    await setDoc(doc(context.firestore(), "paymentRefs/REF123"), {
      vendorId: "vendorA",
      orderId: "transferOrder",
      amount: 100,
      method: "manual",
      verifiedAt: new Date(),
    });
  });

  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const paymentRef = doc(vendorDb, "paymentRefs/REF123");
  await assertFails(updateDoc(paymentRef, { amount: 200 }));
  await assertFails(deleteDoc(paymentRef));
});

test("customers cannot set PAID or create payment references", async () => {
  const customerDb = environment.authenticatedContext("customer").firestore();
  await assertFails(
    updateDoc(doc(customerDb, "orders/transferOrder"), { paymentStatus: "PAID" }),
  );
  await assertFails(
    updateDoc(doc(customerDb, "orders/transferOrder"), { paymentStatus: "FAILED" }),
  );
  await assertFails(
    setDoc(doc(customerDb, "paymentRefs/REF123"), {
      orderId: "transferOrder",
      vendorId: "vendorA",
      amount: 100,
      method: "manual",
      verifiedAt: new Date(),
    }),
  );
});

test("another vendor cannot mark this vendor's transfer as paid", async () => {
  const vendorDb = environment.authenticatedContext("vendorB").firestore();
  const batch = writeBatch(vendorDb);
  batch.update(doc(vendorDb, "orders/transferOrder"), { paymentStatus: "PAID" });
  batch.set(doc(vendorDb, "paymentRefs/REF123"), {
    orderId: "transferOrder",
    vendorId: "vendorB",
    amount: 100,
    method: "manual",
    verifiedAt: new Date(),
  });
  await assertFails(batch.commit());
});

test("a customer can resubmit a rejected transfer after preparation", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  await assertSucceeds(
    updateDoc(doc(vendorDb, "orders/transferOrder"), { status: "ACCEPTED" }),
  );
  await assertSucceeds(
    updateDoc(doc(vendorDb, "orders/transferOrder"), { status: "PREPARING" }),
  );
  await assertSucceeds(
    updateDoc(doc(vendorDb, "orders/transferOrder"), { status: "READY" }),
  );
  await assertSucceeds(
    updateDoc(doc(vendorDb, "orders/transferOrder"), { paymentStatus: "FAILED" }),
  );

  const customerDb = environment.authenticatedContext("customer").firestore();
  await assertSucceeds(
    updateDoc(doc(customerDb, "orders/transferOrder"), {
      paymentBank: "CBE Birr",
      paymentRef: "NEWREF456",
      paymentExtra: "12345",
      paymentStatus: "PENDING_CHECK",
    }),
  );

  await environment.withSecurityRulesDisabled(async (context) => {
    await setDoc(doc(context.firestore(), "orders/acceptedFailedTransfer"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "ACCEPTED",
      paymentType: "TRANSFER",
      paymentBank: "Telebirr",
      paymentStatus: "FAILED",
      paymentRef: "OLDREF",
      foodTotal: 100,
      deliveryFee: 0,
      total: 100,
      delivererId: "",
    });
  });
  await assertFails(
    updateDoc(doc(customerDb, "orders/acceptedFailedTransfer"), {
      paymentBank: "CBE",
      paymentRef: "NEWREF",
      paymentStatus: "PENDING_CHECK",
    }),
  );
});

test("a customer cannot cancel an order after it is preparing", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  await assertFails(
    updateDoc(doc(db, "orders/preparingOrder"), { status: "CANCELLED" }),
  );
});

test("a user without approved delivery status cannot claim a delivery", async () => {
  const db = environment.authenticatedContext("studentPending").firestore();
  await assertFails(
    updateDoc(doc(db, "orders/deliveryOrder"), {
      delivererId: "studentPending",
      delivererName: "Pending Student",
      delivererPhone: "0911000003",
    }),
  );
});

test("only one approved student can claim a delivery order", async () => {
  const firstDb = environment.authenticatedContext("studentA").firestore();
  const secondDb = environment.authenticatedContext("studentB").firestore();
  await assertSucceeds(
    updateDoc(doc(firstDb, "orders/deliveryOrder"), {
      delivererId: "studentA",
      delivererName: "Student A",
      delivererPhone: "0911000001",
    }),
  );
  await assertFails(
    updateDoc(doc(secondDb, "orders/deliveryOrder"), {
      delivererId: "studentB",
      delivererName: "Student B",
      delivererPhone: "0911000002",
    }),
  );
  const result = await getDoc(doc(firstDb, "orders/deliveryOrder"));
  assert.equal(result.data().delivererId, "studentA");
});

test("a student cannot take their own order", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  await assertFails(
    updateDoc(doc(db, "orders/deliveryOrder"), {
      delivererId: "customer",
      delivererName: "Customer",
      delivererPhone: "0911000000",
    }),
  );
});

test("two approved deliverers racing to claim an order have exactly one winner", async () => {
  const studentA = environment.authenticatedContext("studentA").firestore();
  const studentB = environment.authenticatedContext("studentB").firestore();
  const attemptClaim = (db, id) =>
    runTransaction(db, async (transaction) => {
      const orderRef = doc(db, "orders/deliveryOrder");
      const snapshot = await transaction.get(orderRef);
      assert.equal(snapshot.data().delivererId, "");
      transaction.update(orderRef, {
        delivererId: id,
        delivererName: id,
        delivererPhone: "0911000000",
      });
    });

  const results = await Promise.allSettled([
    attemptClaim(studentA, "studentA"),
    attemptClaim(studentB, "studentB"),
  ]);
  assert.equal(results.filter((result) => result.status === "fulfilled").length, 1);
  assert.equal(results.filter((result) => result.status === "rejected").length, 1);
});

test("a delivery order can be claimed only when type is DELIVERY", async () => {
  const db = environment.authenticatedContext("studentA").firestore();
  await assertFails(
    updateDoc(doc(db, "orders/takeawayOrder"), {
      delivererId: "studentA",
      delivererName: "Student A",
      delivererPhone: "0911000001",
    }),
  );
});

test("a deliverer can read contact only after claiming the order", async () => {
  const studentA = environment.authenticatedContext("studentA").firestore();
  const studentB = environment.authenticatedContext("studentB").firestore();
  const contactRef = doc(studentA, "orders/deliveryOrder/private/contact");
  await assertFails(getDoc(contactRef));
  await assertSucceeds(
    updateDoc(doc(studentA, "orders/deliveryOrder"), {
      delivererId: "studentA",
      delivererName: "Student A",
      delivererPhone: "0911000001",
    }),
  );
  await assertSucceeds(getDoc(contactRef));
  await assertFails(
    getDoc(doc(studentB, "orders/deliveryOrder/private/contact")),
  );
});

test("the order customer and vendor can read private delivery contact", async () => {
  const customerDb = environment.authenticatedContext("customer").firestore();
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  await assertSucceeds(
    getDoc(doc(customerDb, "orders/deliveryOrder/private/contact")),
  );
  await assertSucceeds(
    getDoc(doc(vendorDb, "orders/deliveryOrder/private/contact")),
  );
});

test("vendor hands over and deliverer follows PICKED_UP to DELIVERED", async () => {
  const studentA = environment.authenticatedContext("studentA").firestore();
  const vendorA = environment.authenticatedContext("vendorA").firestore();
  const orderRef = doc(studentA, "orders/deliveryOrder");
  await assertSucceeds(
    updateDoc(orderRef, {
      delivererId: "studentA",
      delivererName: "Student A",
      delivererPhone: "0911000001",
    }),
  );
  await assertFails(updateDoc(orderRef, { status: "DELIVERED" }));
  await assertFails(updateDoc(orderRef, { status: "PICKED_UP" }));

  const vendorRef = doc(vendorA, "orders/deliveryOrder");
  await assertSucceeds(
    updateDoc(vendorRef, {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    }),
  );

  await assertSucceeds(
    updateDoc(orderRef, {
      arrivedAt: serverTimestamp(),
    }),
  );

  await assertSucceeds(
    updateDoc(orderRef, {
      status: "DELIVERED",
      deliveredAt: serverTimestamp(),
    }),
  );
  await assertFails(updateDoc(orderRef, { status: "COMPLETED" }));
});

test("a customer can review a delivered delivery order", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  await assertSucceeds(
    setDoc(doc(db, "reviews/reviewDelivered"), {
      orderId: "reviewDelivered",
      customerId: "customer",
      vendorId: "vendorA",
      rating: 5,
    }),
  );
});

test("reviews are denied for placed and cancelled orders", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  for (const orderId of ["reviewPlaced", "reviewCancelled"]) {
    await assertFails(
      setDoc(doc(db, `reviews/${orderId}`), {
        orderId,
        customerId: "customer",
        vendorId: "vendorA",
        rating: 4,
      }),
    );
  }
});

test("a customer cannot submit a second review for the same order", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  const review = doc(db, "reviews/reviewCompleted");
  await assertSucceeds(
    setDoc(review, {
      orderId: "reviewCompleted",
      customerId: "customer",
      vendorId: "vendorA",
      rating: 5,
    }),
  );
  await assertFails(
    setDoc(review, {
      orderId: "reviewCompleted",
      customerId: "customer",
      vendorId: "vendorA",
      rating: 4,
    }),
  );
});

test("another customer cannot review an order", async () => {
  const db = environment.authenticatedContext("reviewOtherCustomer").firestore();
  await assertFails(
    setDoc(doc(db, "reviews/reviewDelivered"), {
      orderId: "reviewDelivered",
      customerId: "reviewOtherCustomer",
      vendorId: "vendorA",
      rating: 5,
    }),
  );
});

test("only the vendor can read its verify.et key", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const customerDb = environment.authenticatedContext("customer").firestore();
  const otherVendorDb = environment.authenticatedContext("otherVendor").firestore();
  await assertSucceeds(
    getDoc(doc(vendorDb, "vendors/vendorA/private/keys")),
  );
  await assertFails(
    getDoc(doc(customerDb, "vendors/vendorA/private/keys")),
  );
  await assertFails(
    getDoc(doc(otherVendorDb, "vendors/vendorA/private/keys")),
  );
  await assertFails(
    getDoc(doc(vendorDb, "vendors/vendorB/private/keys")),
  );
});

test("only the owning vendor can write a string verify.et key", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const customerDb = environment.authenticatedContext("customer").firestore();
  const otherVendorDb = environment.authenticatedContext("vendorB").firestore();
  const keyPath = "vendors/vendorA/private/keys";

  await assertSucceeds(
    updateDoc(doc(vendorDb, keyPath), { verifyKey: "replacement-test-key" }),
  );
  await assertFails(
    updateDoc(doc(customerDb, keyPath), { verifyKey: "customer-key" }),
  );
  await assertFails(
    updateDoc(doc(otherVendorDb, keyPath), { verifyKey: "other-vendor-key" }),
  );
  await assertFails(
    updateDoc(doc(vendorDb, keyPath), {
      verifyKey: "replacement-test-key",
      unrelated: "not allowed",
    }),
  );
});

test("customers can query only available meals while the owning vendor sees sold-out meals", async () => {
  const customerDb = environment.authenticatedContext("customer").firestore();
  const vendorDb = environment.authenticatedContext("vendorA").firestore();

  const availableMeals = await assertSucceeds(
    getDocs(query(collection(customerDb, "meals"), where("available", "==", true))),
  );
  assert.deepEqual(availableMeals.docs.map((meal) => meal.id), ["availableMeal"]);
  await assertFails(getDocs(collection(customerDb, "meals")));

  const vendorMeals = await assertSucceeds(
    getDocs(query(collection(vendorDb, "meals"), where("vendorId", "==", "vendorA"))),
  );
  assert.equal(vendorMeals.size, 2);
});

test("public vendor queries must prove the vendor is approved", async () => {
  const customerDb = environment.authenticatedContext("customer").firestore();
  const approvedVendors = await assertSucceeds(
    getDocs(query(collection(customerDb, "vendors"), where("status", "==", "approved"))),
  );
  assert.deepEqual(
    approvedVendors.docs.map((vendor) => vendor.id).sort(),
    ["vendorA", "vendorB"],
  );
  await assertFails(getDocs(collection(customerDb, "vendors")));
});

test("users can manage only their own bounded profile data", async () => {
  const customerDb = environment.authenticatedContext("customer").firestore();
  const otherDb = environment.authenticatedContext("reviewOtherCustomer").firestore();

  await assertSucceeds(
    updateDoc(doc(customerDb, "users/customer"), {
      savedAddresses: [{ addressId: "home", city: "Debre Berhan" }],
      notifications: [{ id: "n1", title: "Order update", createdAt: 1 }],
      notificationSettings: { orderUpdates: true, promotions: false },
    }),
  );
  await assertFails(
    updateDoc(doc(otherDb, "users/customer"), {
      savedAddresses: [{ addressId: "intrusion" }],
    }),
  );
  await assertFails(
    updateDoc(doc(customerDb, "users/customer"), {
      savedAddresses: Array.from({ length: 21 }, (_, index) => ({ addressId: `${index}` })),
    }),
  );
  await assertFails(
    updateDoc(doc(customerDb, "users/customer"), {
      notifications: Array.from({ length: 101 }, (_, index) => ({ id: `${index}` })),
    }),
  );
  await assertFails(
    updateDoc(doc(customerDb, "users/customer"), {
      notificationSettings: { orderUpdates: "yes" },
    }),
  );
});

test("a user can delete only their own user profile", async () => {
  const customerDb = environment.authenticatedContext("customer").firestore();
  const otherDb = environment.authenticatedContext("reviewOtherCustomer").firestore();

  await assertFails(deleteDoc(doc(otherDb, "users/customer")));
  await assertSucceeds(deleteDoc(doc(customerDb, "users/customer")));
});

test("vendors can update their boolean active flag and business profile fields only", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  await assertSucceeds(
    updateDoc(doc(vendorDb, "vendors/vendorA"), {
      isActive: false,
      cuisineType: "Ethiopian",
      businessAddress: "Campus",
    }),
  );
  await assertFails(updateDoc(doc(vendorDb, "vendors/vendorA"), { isActive: "false" }));
  await assertFails(updateDoc(doc(vendorDb, "vendors/vendorA"), { status: "suspended" }));
});

test("admins can update vendor active status", async () => {
  const adminDb = environment.authenticatedContext("admin").firestore();
  await assertSucceeds(updateDoc(doc(adminDb, "vendors/vendorA"), { isActive: false }));
});

test("a customer can create a transfer order with awaiting payment status", async () => {
  const customerDb = environment.authenticatedContext("customer").firestore();
  await assertSucceeds(
    setDoc(doc(customerDb, "orders/newTransferOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "PLACED",
      paymentType: "TRANSFER",
      paymentStatus: "AWAITING_PAYMENT",
      foodTotal: 100,
      deliveryFee: 0,
      total: 100,
      delivererId: "",
    }),
  );
  await assertFails(
    setDoc(doc(customerDb, "orders/invalidTransferOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      type: "TAKEAWAY",
      status: "PLACED",
      paymentType: "TRANSFER",
      paymentStatus: "PAID",
      foodTotal: 100,
      deliveryFee: 0,
      total: 100,
      delivererId: "",
    }),
  );
});

test("meal imageData must be a string shorter than 200000 characters", async () => {
  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  await assertSucceeds(
    setDoc(doc(vendorDb, "meals/validImageMeal"), {
      vendorId: "vendorA",
      available: true,
      imageData: "a".repeat(199999),
    }),
  );
  await assertFails(
    setDoc(doc(vendorDb, "meals/tooLargeImageMeal"), {
      vendorId: "vendorA",
      available: true,
      imageData: "a".repeat(200000),
    }),
  );
  await assertFails(
    setDoc(doc(vendorDb, "meals/nonStringImageMeal"), {
      vendorId: "vendorA",
      available: true,
      imageData: 12345,
    }),
  );
  await assertSucceeds(
    updateDoc(doc(vendorDb, "meals/availableMeal"), {
      vendorId: "vendorA",
      available: true,
      imageData: "a".repeat(1024),
    }),
  );
  await assertFails(
    updateDoc(doc(vendorDb, "meals/availableMeal"), {
      vendorId: "vendorA",
      available: true,
      imageData: "a".repeat(200000),
    }),
  );
});
