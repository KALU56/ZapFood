import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { after, before, beforeEach, test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import { doc, getDoc, setDoc, updateDoc } from "firebase/firestore";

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
    await setDoc(doc(db, "users/vendor"), {
      role: "VENDOR",
      deliveryStatus: "none",
    });
    await setDoc(doc(db, "vendors/vendor"), {
      status: "APPROVED",
      payAccountNumber: "100200",
      payAccountType: "bank",
    });
    await setDoc(doc(db, "vendors/vendor/private/keys"), {
      verifyKey: "test-secret",
    });
    await setDoc(doc(db, "orders/deliveryOrder"), {
      customerId: "customer",
      vendorId: "vendor",
      orderType: "DELIVERY",
      status: "READY",
      paymentMethod: "CASH",
      paymentStatus: "UNPAID",
      totalAmount: 120,
    });
    await setDoc(doc(db, "orders/transferOrder"), {
      customerId: "customer",
      vendorId: "vendor",
      orderType: "TAKEAWAY",
      status: "PLACED",
      paymentMethod: "TRANSFER",
      paymentStatus: "PENDING_CHECK",
      paymentReference: "ref-123",
      totalAmount: 100,
    });
  });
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
  const vendorDb = environment.authenticatedContext("vendor").firestore();
  const customerDb = environment.authenticatedContext("customer").firestore();
  const otherVendorDb = environment.authenticatedContext("otherVendor").firestore();
  await assertSucceeds(
    getDoc(doc(vendorDb, "vendors/vendor/private/keys")),
  );
  await assertFails(
    getDoc(doc(customerDb, "vendors/vendor/private/keys")),
  );
  await assertFails(
    getDoc(doc(otherVendorDb, "vendors/vendor/private/keys")),
  );
});
