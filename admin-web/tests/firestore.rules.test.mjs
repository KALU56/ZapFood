import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { after, before, beforeEach, test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import { deleteDoc, doc, getDoc, setDoc, updateDoc } from "firebase/firestore";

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
      verificationStatus: "APPROVED",
      payAccountNumber: "100200",
      payAccountType: "bank",
    });
    await setDoc(doc(db, "vendors/vendorB"), {
      status: "approved",
      verificationStatus: "APPROVED",
      payAccountNumber: "300400",
      payAccountType: "bank",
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
      orderType: "DELIVERY",
      status: "READY",
      paymentMethod: "CASH",
      paymentStatus: "UNPAID",
      totalAmount: 120,
    });
    await setDoc(doc(db, "orders/transferOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      orderType: "TAKEAWAY",
      status: "PLACED",
      paymentMethod: "TRANSFER",
      paymentStatus: "PENDING_CHECK",
      paymentReference: "ref-123",
      totalAmount: 100,
    });
    await setDoc(doc(db, "orders/secondTransferOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      orderType: "TAKEAWAY",
      status: "PLACED",
      paymentMethod: "TRANSFER",
      paymentStatus: "PENDING_CHECK",
      paymentReference: "ref-123",
      totalAmount: 100,
    });
    await setDoc(doc(db, "orders/preparingOrder"), {
      customerId: "customer",
      vendorId: "vendorA",
      orderType: "DELIVERY",
      status: "PREPARING",
      paymentMethod: "CASH",
      paymentStatus: "UNPAID",
      totalAmount: 120,
    });
  });
});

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
      verificationStatus: "PENDING_REVIEW",
    }),
  );
  const approvedApplicantDb = environment.authenticatedContext("vendorApprovedApplicant").firestore();
  await assertFails(
    setDoc(doc(approvedApplicantDb, "vendors/vendorApprovedApplicant"), {
      userId: "vendorApprovedApplicant",
      status: "approved",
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

test("a customer cannot mark their transfer order paid", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  await assertFails(
    updateDoc(doc(db, "orders/transferOrder"), { paymentStatus: "PAID" }),
  );
});

test("a second order cannot create a payment reference that already exists", async () => {
  await environment.withSecurityRulesDisabled(async (context) => {
    await setDoc(doc(context.firestore(), "paymentRefs/ref-123"), {
      customerId: "customer",
      vendorId: "vendorA",
      orderId: "transferOrder",
      reference: "ref-123",
      amount: 100,
      receiverAccount: "100200",
      receiverAccountType: "bank",
    });
  });

  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  await assertFails(
    setDoc(doc(vendorDb, "paymentRefs/ref-123"), {
      customerId: "customer",
      vendorId: "vendorA",
      orderId: "secondTransferOrder",
      reference: "ref-123",
      amount: 100,
      receiverAccount: "100200",
      receiverAccountType: "bank",
    }),
  );
});

test("a vendor cannot update or delete a payment reference", async () => {
  await environment.withSecurityRulesDisabled(async (context) => {
    await setDoc(doc(context.firestore(), "paymentRefs/ref-123"), {
      customerId: "customer",
      vendorId: "vendorA",
      orderId: "transferOrder",
      reference: "ref-123",
      amount: 100,
      receiverAccount: "100200",
      receiverAccountType: "bank",
    });
  });

  const vendorDb = environment.authenticatedContext("vendorA").firestore();
  const paymentRef = doc(vendorDb, "paymentRefs/ref-123");
  await assertFails(updateDoc(paymentRef, { amount: 200 }));
  await assertFails(deleteDoc(paymentRef));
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
    updateDoc(doc(db, "orders/deliveryOrder"), { delivererId: "studentPending" }),
  );
});

test("only one approved student can claim a delivery order", async () => {
  const firstDb = environment.authenticatedContext("studentA").firestore();
  const secondDb = environment.authenticatedContext("studentB").firestore();
  await assertSucceeds(
    updateDoc(doc(firstDb, "orders/deliveryOrder"), { delivererId: "studentA" }),
  );
  await assertFails(
    updateDoc(doc(secondDb, "orders/deliveryOrder"), { delivererId: "studentB" }),
  );
  const result = await getDoc(doc(firstDb, "orders/deliveryOrder"));
  assert.equal(result.data().delivererId, "studentA");
});

test("a student cannot take their own order", async () => {
  const db = environment.authenticatedContext("customer").firestore();
  await assertFails(
    updateDoc(doc(db, "orders/deliveryOrder"), { delivererId: "customer" }),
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
