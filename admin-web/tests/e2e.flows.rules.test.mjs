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
  serverTimestamp,
  setDoc,
  updateDoc,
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

before(async () => environment.clearFirestore());
after(async () => environment.cleanup());

beforeEach(async () => {
  await environment.clearFirestore();
  // Admin identity is provisioned out-of-band; all other fixtures use real client writes.
  await environment.withSecurityRulesDisabled(async (context) => {
    await setDoc(doc(context.firestore(), "admins/admin"), {});
  });
});

function db(uid) {
  return environment.authenticatedContext(uid).firestore();
}

async function createCustomer(uid, role = "CUSTOMER") {
  await assertSucceeds(
    setDoc(doc(db(uid), `users/${uid}`), {
      userId: uid,
      role,
      deliveryStatus: "none",
    }),
  );
}

async function createVendor(uid = "vendor") {
  await assertSucceeds(
    setDoc(doc(db(uid), `users/${uid}`), {
      userId: uid,
      role: "VENDOR",
      deliveryStatus: "none",
    }),
  );
  await assertSucceeds(
    setDoc(doc(db(uid), `vendors/${uid}`), {
      status: "pending",
      isActive: false,
    }),
  );
  await assertSucceeds(
    updateDoc(doc(db("admin"), `vendors/${uid}`), { status: "approved" }),
  );
}

async function createDeliverer(uid, deliveryGender, status = "pending") {
  await createCustomer(uid);
  await assertSucceeds(
    updateDoc(doc(db(uid), `users/${uid}`), {
      studentId: `STU-${uid}`,
      nationalId: `ID-${uid}`,
      department: "Computer Science",
      phoneNumber: "0911000000",
      deliveryGender,
      deliveryStatus: status,
    }),
  );
}

async function approveDeliverer(uid, status = "approved") {
  await assertSucceeds(
    updateDoc(doc(db("admin"), `users/${uid}`), { deliveryStatus: status }),
  );
}

async function createOrder({
  id,
  customerId = "customer",
  vendorId = "vendor",
  type = "TAKEAWAY",
  paymentType = "TRANSFER",
  dropOffKey,
  dropOffGroup,
  contactPhone = "0911000000",
  room,
  note,
}) {
  const customerDb = db(customerId);
  const orderRef = doc(customerDb, `orders/${id}`);
  const order = {
    customerId,
    vendorId,
    type,
    status: "PLACED",
    paymentType,
    paymentStatus: paymentType === "CASH" ? "NOT_REQUIRED" : "AWAITING_PAYMENT",
    foodTotal: 100,
    deliveryFee: type === "DELIVERY" ? 20 : 0,
    total: type === "DELIVERY" ? 120 : 100,
    delivererId: "",
  };
  if (type === "DELIVERY") {
    order.dropOffKey = dropOffKey;
    order.dropOffGroup = dropOffGroup;
  }

  const batch = writeBatch(customerDb);
  batch.set(orderRef, order);
  if (type === "DELIVERY") {
    const contact = { phone: contactPhone };
    if (room !== undefined) contact.room = room;
    if (note !== undefined) contact.note = note;
    batch.set(doc(customerDb, `orders/${id}/private/contact`), contact);
  }
  await assertSucceeds(batch.commit());
  return orderRef;
}

async function makeReady(orderId, vendorId = "vendor") {
  const ref = doc(db(vendorId), `orders/${orderId}`);
  await assertSucceeds(updateDoc(ref, { status: "ACCEPTED" }));
  await assertSucceeds(updateDoc(ref, { status: "PREPARING" }));
  await assertSucceeds(updateDoc(ref, { status: "READY" }));
  return ref;
}

async function submitReference(orderId, reference, customerId = "customer") {
  await assertSucceeds(
    updateDoc(doc(db(customerId), `orders/${orderId}`), {
      paymentBank: "Telebirr",
      paymentRef: reference,
      paymentStatus: "PENDING_CHECK",
    }),
  );
}

async function payWithReference(orderId, reference, vendorId = "vendor") {
  const vendorDb = db(vendorId);
  const batch = writeBatch(vendorDb);
  batch.set(doc(vendorDb, `paymentRefs/${reference}`), {
    orderId,
    vendorId,
    amount: 100,
    method: "manual",
    verifiedAt: serverTimestamp(),
  });
  batch.update(doc(vendorDb, `orders/${orderId}`), {
    paymentStatus: "PAID",
    paymentRef: reference,
  });
  return batch.commit();
}

function claim(dbForDeliverer, orderId, uid) {
  return updateDoc(doc(dbForDeliverer, `orders/${orderId}`), {
    delivererId: uid,
    delivererName: uid,
    delivererPhone: "0911000000",
  });
}

test("S3 rejects early/customer/admin payment shortcuts, premature completion, and reused references", async () => {
  await createCustomer("customer");
  await createCustomer("customer2");
  await createVendor();
  const orderRef = await createOrder({ id: "s3" });

  await assertFails(
    updateDoc(orderRef, {
      paymentBank: "Telebirr",
      paymentRef: "EARLY_S3",
      paymentStatus: "PENDING_CHECK",
    }),
  );
  const vendorOrder = await makeReady("s3");
  await submitReference("s3", "SHARED_S3");
  await assertFails(updateDoc(orderRef, { paymentStatus: "PAID" }));
  await assertFails(
    updateDoc(doc(db("admin"), "orders/s3"), { paymentStatus: "PAID" }),
  );
  await assertFails(updateDoc(vendorOrder, { status: "COMPLETED" }));
  await assertSucceeds(payWithReference("s3", "SHARED_S3"));
  await assertSucceeds(updateDoc(vendorOrder, { status: "COMPLETED" }));

  await createOrder({ id: "s3-reuse", customerId: "customer2" });
  const secondVendorOrder = await makeReady("s3-reuse");
  await submitReference("s3-reuse", "SHARED_S3", "customer2");
  await assertFails(payWithReference("s3-reuse", "SHARED_S3"));
  await assertFails(updateDoc(secondVendorOrder, { status: "COMPLETED" }));
});

test("S4 allows payment rejection, customer resubmission, and vendor payment", async () => {
  await createCustomer("customer");
  await createVendor();
  await createOrder({ id: "s4" });
  const vendorOrder = await makeReady("s4");
  await submitReference("s4", "OLD_S4");
  await assertSucceeds(
    updateDoc(vendorOrder, { paymentStatus: "FAILED" }),
  );
  await assertSucceeds(
    updateDoc(doc(db("customer"), "orders/s4"), {
      paymentBank: "CBE",
      paymentRef: "NEW_S4",
      paymentStatus: "PENDING_CHECK",
    }),
  );
  await assertSucceeds(payWithReference("s4", "NEW_S4"));
});

test("S5 supports on-site orders paid with CASH and TRANSFER", async () => {
  await createCustomer("customer");
  await createVendor();
  await createOrder({ id: "s5-cash", type: "ONSITE", paymentType: "CASH" });
  const cashVendorOrder = await makeReady("s5-cash");
  await assertSucceeds(updateDoc(cashVendorOrder, { status: "COMPLETED" }));

  await createOrder({ id: "s5-transfer", type: "ONSITE" });
  const transferVendorOrder = await makeReady("s5-transfer");
  await submitReference("s5-transfer", "S5_TRANSFER");
  await assertSucceeds(payWithReference("s5-transfer", "S5_TRANSFER"));
  await assertSucceeds(updateDoc(transferVendorOrder, { status: "COMPLETED" }));
});

test("S6 requires delivery applications to include MALE or FEMALE and permits admin approval", async () => {
  await createDeliverer("male", "MALE");
  await createDeliverer("female", "FEMALE");
  await createCustomer("missingGender");
  await assertFails(
    updateDoc(doc(db("missingGender"), "users/missingGender"), {
      studentId: "STU-missing",
      nationalId: "ID-missing",
      department: "Computer Science",
      phoneNumber: "0911000000",
      deliveryStatus: "pending",
    }),
  );
  await approveDeliverer("male");
  await approveDeliverer("female");
  assert.equal((await getDoc(doc(db("male"), "users/male"))).data().deliveryGender, "MALE");
  assert.equal((await getDoc(doc(db("female"), "users/female"))).data().deliveryGender, "FEMALE");
});

test("S6 requires a paid order before claim and permits exactly one winner in a claim race", async () => {
  await createCustomer("customer");
  await createVendor();
  await createDeliverer("delivererA", "MALE");
  await createDeliverer("delivererB", "MALE");
  await approveDeliverer("delivererA");
  await approveDeliverer("delivererB");
  await createOrder({
    id: "race",
    type: "DELIVERY",
    dropOffKey: "male_block_1",
    dropOffGroup: "MALE_DORM",
    room: "101",
    note: "Call",
  });
  const vendorOrder = await makeReady("race");
  await assertFails(claim(db("delivererA"), "race", "delivererA"));
  await submitReference("race", "RACE_S6");
  await assertSucceeds(payWithReference("race", "RACE_S6"));

  const attempts = await Promise.allSettled([
    claim(db("delivererA"), "race", "delivererA"),
    claim(db("delivererB"), "race", "delivererB"),
  ]);
  assert.equal(attempts.filter((result) => result.status === "fulfilled").length, 1);
  assert.equal(attempts.filter((result) => result.status === "rejected").length, 1);
  await assertSucceeds(
    updateDoc(vendorOrder, {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    }),
  );
  await assertFails(
    updateDoc(doc(db("delivererA"), "orders/race"), {
      delivererId: "",
      delivererName: "",
      delivererPhone: "",
    }),
  );

  await createOrder({
    id: "own-order",
    customerId: "delivererA",
    type: "DELIVERY",
    dropOffKey: "male_block_1",
    dropOffGroup: "MALE_DORM",
  });
  await makeReady("own-order");
  await submitReference("own-order", "OWN_S6", "delivererA");
  await assertSucceeds(payWithReference("own-order", "OWN_S6"));
  await assertFails(claim(db("delivererA"), "own-order", "delivererA"));
});

test("S6 rejects invalid drop-off pairs and invalid private contact fields", async () => {
  await createCustomer("customer");
  await createVendor();
  await assertFails(
    createOrder({
      id: "mismatched-drop",
      type: "DELIVERY",
      dropOffKey: "female_block_1",
      dropOffGroup: "MALE_DORM",
    }),
  );
  await assertFails(
    createOrder({
      id: "room-not-dorm",
      type: "DELIVERY",
      dropOffKey: "main_gate",
      dropOffGroup: "GATE",
      room: "12",
    }),
  );
  await assertFails(
    createOrder({
      id: "long-note",
      type: "DELIVERY",
      dropOffKey: "male_block_1",
      dropOffGroup: "MALE_DORM",
      note: "x".repeat(61),
    }),
  );
  await assertFails(
    createOrder({
      id: "no-phone",
      type: "DELIVERY",
      dropOffKey: "male_block_1",
      dropOffGroup: "MALE_DORM",
      contactPhone: "",
    }),
  );
});

test("S6 restricts female-dorm claims to approved female deliverers", async () => {
  await createCustomer("customer");
  await createVendor();
  await createDeliverer("male", "MALE");
  await createDeliverer("female", "FEMALE");
  await createDeliverer("unapproved", "FEMALE");
  await approveDeliverer("male");
  await approveDeliverer("female");
  await createOrder({
    id: "female-drop",
    type: "DELIVERY",
    dropOffKey: "female_block_1",
    dropOffGroup: "FEMALE_DORM",
    room: "202",
  });
  const vendorOrder = await makeReady("female-drop");
  await submitReference("female-drop", "FEMALE_S6");
  await assertSucceeds(payWithReference("female-drop", "FEMALE_S6"));
  await assertFails(claim(db("male"), "female-drop", "male"));
  await assertFails(claim(db("unapproved"), "female-drop", "unapproved"));
  await assertSucceeds(claim(db("female"), "female-drop", "female"));
  await assertSucceeds(
    updateDoc(vendorOrder, {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    }),
  );
});

test("S6 permits vendor handover only after a claim and prevents deliverers setting PICKED_UP", async () => {
  await createCustomer("customer");
  await createVendor();
  await createDeliverer("deliverer", "MALE");
  await approveDeliverer("deliverer");
  await createOrder({
    id: "handover",
    type: "DELIVERY",
    dropOffKey: "male_block_2",
    dropOffGroup: "MALE_DORM",
  });
  const vendorOrder = await makeReady("handover");
  await submitReference("handover", "HANDOVER_S6");
  await assertSucceeds(payWithReference("handover", "HANDOVER_S6"));
  await assertFails(
    updateDoc(vendorOrder, {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    }),
  );
  await assertSucceeds(claim(db("deliverer"), "handover", "deliverer"));
  await assertFails(
    updateDoc(doc(db("deliverer"), "orders/handover"), { status: "PICKED_UP" }),
  );
  await assertSucceeds(
    updateDoc(vendorOrder, {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    }),
  );
});

test("S6 allows only the claimed deliverer to arrive once with server time and deliver after arrival", async () => {
  await createCustomer("customer");
  await createVendor();
  await createDeliverer("deliverer", "MALE");
  await createDeliverer("other", "MALE");
  await approveDeliverer("deliverer");
  await approveDeliverer("other");
  await createOrder({
    id: "arrival",
    type: "DELIVERY",
    dropOffKey: "male_block_1",
    dropOffGroup: "MALE_DORM",
  });
  const vendorOrder = await makeReady("arrival");
  await submitReference("arrival", "ARRIVAL_S6");
  await assertSucceeds(payWithReference("arrival", "ARRIVAL_S6"));
  await assertSucceeds(claim(db("deliverer"), "arrival", "deliverer"));
  await assertSucceeds(
    updateDoc(vendorOrder, {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    }),
  );

  const deliveryOrder = doc(db("deliverer"), "orders/arrival");
  await assertFails(updateDoc(doc(db("other"), "orders/arrival"), { arrivedAt: serverTimestamp() }));
  await assertFails(
    updateDoc(deliveryOrder, {
      status: "DELIVERED",
      deliveredAt: serverTimestamp(),
    }),
  );
  await assertFails(updateDoc(deliveryOrder, { arrivedAt: Date.now() }));
  await assertSucceeds(updateDoc(deliveryOrder, { arrivedAt: serverTimestamp() }));
  await assertFails(updateDoc(deliveryOrder, { arrivedAt: serverTimestamp() }));
  await assertFails(
    updateDoc(deliveryOrder, {
      status: "DELIVERED",
      deliveredAt: Date.now(),
    }),
  );
  await assertSucceeds(
    updateDoc(deliveryOrder, {
      status: "DELIVERED",
      deliveredAt: serverTimestamp(),
    }),
  );
});

test("S6 protects private contacts and prevents release after pickup", async () => {
  await createCustomer("customer");
  await createVendor();
  await createDeliverer("deliverer", "MALE");
  await createDeliverer("other", "MALE");
  await approveDeliverer("deliverer");
  await approveDeliverer("other");
  await createOrder({
    id: "private",
    type: "DELIVERY",
    dropOffKey: "male_block_1",
    dropOffGroup: "MALE_DORM",
    room: "101",
  });
  const vendorOrder = await makeReady("private");
  await submitReference("private", "PRIVATE_S6");
  await assertSucceeds(payWithReference("private", "PRIVATE_S6"));
  await assertSucceeds(claim(db("deliverer"), "private", "deliverer"));
  const contactPath = "orders/private/private/contact";
  await assertSucceeds(getDoc(doc(db("customer"), contactPath)));
  await assertSucceeds(getDoc(doc(db("vendor"), contactPath)));
  await assertSucceeds(getDoc(doc(db("deliverer"), contactPath)));
  await assertFails(getDoc(doc(db("other"), contactPath)));
  await assertFails(getDoc(doc(db("admin"), contactPath)));
  await assertSucceeds(
    updateDoc(vendorOrder, {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    }),
  );
  await assertFails(
    updateDoc(doc(db("deliverer"), "orders/private"), {
      delivererId: "",
      delivererName: "",
      delivererPhone: "",
    }),
  );
});

test("S6 allows a customer problem report once and only after arrival", async () => {
  await createCustomer("customer");
  await createVendor();
  await createDeliverer("deliverer", "MALE");
  await approveDeliverer("deliverer");
  await createOrder({
    id: "problem",
    type: "DELIVERY",
    dropOffKey: "male_block_1",
    dropOffGroup: "MALE_DORM",
  });
  const vendorOrder = await makeReady("problem");
  await submitReference("problem", "PROBLEM_S6");
  await assertSucceeds(payWithReference("problem", "PROBLEM_S6"));
  await assertSucceeds(claim(db("deliverer"), "problem", "deliverer"));
  await assertFails(
    updateDoc(doc(db("customer"), "orders/problem"), {
      problemReported: true,
      problemReason: "Not arrived yet",
    }),
  );
  await assertSucceeds(
    updateDoc(vendorOrder, {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    }),
  );
  await assertSucceeds(
    updateDoc(doc(db("deliverer"), "orders/problem"), {
      arrivedAt: serverTimestamp(),
    }),
  );
  await assertSucceeds(
    updateDoc(doc(db("customer"), "orders/problem"), {
      problemReported: true,
      problemReason: "Food was cold",
    }),
  );
  await assertFails(
    updateDoc(doc(db("customer"), "orders/problem"), {
      problemReported: true,
      problemReason: "Another report",
    }),
  );
});

test("S7 allows vendor rejection while PLACED and denies customer cancellation after ACCEPTED", async () => {
  await createCustomer("customer");
  await createVendor();
  await createOrder({ id: "reject", paymentType: "CASH" });
  await assertSucceeds(
    updateDoc(doc(db("vendor"), "orders/reject"), { status: "REJECTED" }),
  );
  await createOrder({ id: "cancel", paymentType: "CASH" });
  await assertSucceeds(
    updateDoc(doc(db("vendor"), "orders/cancel"), { status: "ACCEPTED" }),
  );
  await assertFails(
    updateDoc(doc(db("customer"), "orders/cancel"), { status: "CANCELLED" }),
  );
});

test("S8 allows one review only after completion/delivery and only by the order customer", async () => {
  await createCustomer("customer");
  await createCustomer("other");
  await createVendor();
  await createOrder({ id: "review-completed", paymentType: "CASH" });
  const completedOrder = await makeReady("review-completed");
  await assertFails(
    setDoc(doc(db("customer"), "reviews/review-completed"), {
      orderId: "review-completed",
      customerId: "customer",
      vendorId: "vendor",
      rating: 5,
    }),
  );
  await assertSucceeds(updateDoc(completedOrder, { status: "COMPLETED" }));
  const review = {
    orderId: "review-completed",
    customerId: "customer",
    vendorId: "vendor",
    rating: 5,
  };
  await assertSucceeds(setDoc(doc(db("customer"), "reviews/review-completed"), review));
  await assertFails(setDoc(doc(db("customer"), "reviews/review-completed"), review));
  await assertFails(
    setDoc(doc(db("other"), "reviews/review-completed-other"), {
      ...review,
      customerId: "other",
    }),
  );

  await createDeliverer("deliverer", "MALE");
  await approveDeliverer("deliverer");
  await createOrder({
    id: "review-delivered",
    type: "DELIVERY",
    dropOffKey: "male_block_1",
    dropOffGroup: "MALE_DORM",
  });
  const deliveryVendorOrder = await makeReady("review-delivered");
  await submitReference("review-delivered", "REVIEW_S8");
  await assertSucceeds(payWithReference("review-delivered", "REVIEW_S8"));
  await assertSucceeds(claim(db("deliverer"), "review-delivered", "deliverer"));
  await assertSucceeds(
    updateDoc(deliveryVendorOrder, {
      status: "PICKED_UP",
      pickedUpAt: serverTimestamp(),
    }),
  );
  await assertSucceeds(
    updateDoc(doc(db("deliverer"), "orders/review-delivered"), {
      arrivedAt: serverTimestamp(),
    }),
  );
  await assertSucceeds(
    updateDoc(doc(db("deliverer"), "orders/review-delivered"), {
      status: "DELIVERED",
      deliveredAt: serverTimestamp(),
    }),
  );
  await assertSucceeds(
    setDoc(doc(db("customer"), "reviews/review-delivered"), {
      orderId: "review-delivered",
      customerId: "customer",
      vendorId: "vendor",
      rating: 5,
    }),
  );
});

test("S9 admin can approve/reject vendors and deliverers; self-approval and tampering fail", async () => {
  await createCustomer("vendorApprove", "VENDOR");
  await createCustomer("vendorReject", "VENDOR");
  await assertSucceeds(
    setDoc(doc(db("vendorApprove"), "vendors/vendorApprove"), {
      status: "pending",
      isActive: false,
    }),
  );
  await assertSucceeds(
    setDoc(doc(db("vendorReject"), "vendors/vendorReject"), {
      status: "pending",
      isActive: false,
    }),
  );
  await assertSucceeds(
    updateDoc(doc(db("admin"), "vendors/vendorApprove"), { status: "approved" }),
  );
  await assertSucceeds(
    updateDoc(doc(db("admin"), "vendors/vendorReject"), { status: "rejected" }),
  );

  await createDeliverer("delivererApprove", "FEMALE");
  await createDeliverer("delivererReject", "MALE");
  await assertFails(
    updateDoc(doc(db("delivererApprove"), "users/delivererApprove"), {
      deliveryStatus: "approved",
    }),
  );
  await assertFails(
    updateDoc(doc(db("delivererApprove"), "users/delivererApprove"), {
      role: "ADMIN",
    }),
  );
  await approveDeliverer("delivererApprove");
  await approveDeliverer("delivererReject", "rejected");
  await assertFails(
    updateDoc(doc(db("delivererApprove"), "users/delivererApprove"), {
      deliveryGender: "MALE",
    }),
  );
  await assertSucceeds(
    updateDoc(doc(db("admin"), "users/delivererApprove"), {
      deliveryGender: "MALE",
    }),
  );
});

test("S10 prevents cross-customer, cross-vendor, and cross-user reads", async () => {
  await createCustomer("customerA");
  await createCustomer("customerB");
  await createCustomer("vendorA", "VENDOR");
  await createCustomer("vendorB", "VENDOR");
  await assertSucceeds(
    setDoc(doc(db("vendorA"), "vendors/vendorA"), {
      status: "pending",
      isActive: false,
    }),
  );
  await assertSucceeds(
    setDoc(doc(db("vendorB"), "vendors/vendorB"), {
      status: "pending",
      isActive: false,
    }),
  );
  await assertSucceeds(
    updateDoc(doc(db("admin"), "vendors/vendorA"), { status: "approved" }),
  );
  await assertSucceeds(
    updateDoc(doc(db("admin"), "vendors/vendorB"), { status: "approved" }),
  );
  await createOrder({ id: "tenant-a", customerId: "customerA", vendorId: "vendorA", paymentType: "CASH" });
  await assertFails(getDoc(doc(db("customerB"), "orders/tenant-a")));
  await assertFails(getDoc(doc(db("vendorB"), "orders/tenant-a")));
  await assertSucceeds(getDoc(doc(db("customerA"), "users/customerA")));
  await assertFails(getDoc(doc(db("customerA"), "users/customerB")));
});
