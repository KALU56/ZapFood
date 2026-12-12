import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { after, before, beforeEach, test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import { doc, setDoc } from "firebase/firestore";
import { getBytes, ref, uploadBytes } from "firebase/storage";

const environment = await initializeTestEnvironment({
  projectId: "zapfood-campus-lite-rules-test",
  firestore: {
    host: "127.0.0.1",
    port: 8080,
    rules: await readFile(new URL("../../firestore.rules", import.meta.url), "utf8"),
  },
  storage: {
    host: "127.0.0.1",
    port: 9199,
    rules: await readFile(new URL("../../storage.rules", import.meta.url), "utf8"),
  },
});

before(async () => {
  await environment.clearStorage();
});

after(async () => {
  await environment.cleanup();
});

beforeEach(async () => {
  await environment.clearFirestore();
  await environment.clearStorage();
  await environment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, "admins/admin"), {});
    await setDoc(doc(db, "orders/order1"), {
      customerId: "customer",
      vendorId: "vendor",
    });
  });
});

test("customers upload receipt images only for their own order, and only parties read them", async () => {
  const image = new Uint8Array([0x89, 0x50, 0x4e, 0x47]);
  const customerStorage = environment.authenticatedContext("customer").storage();
  const vendorStorage = environment.authenticatedContext("vendor").storage();
  const otherStorage = environment.authenticatedContext("other").storage();
  const receipt = ref(customerStorage, "receipts/order1/receipt.png");

  await assertSucceeds(uploadBytes(receipt, image, { contentType: "image/png" }));
  await assertFails(
    uploadBytes(
      ref(otherStorage, "receipts/order1/receipt.png"),
      image,
      { contentType: "image/png" },
    ),
  );
  await assertFails(
    uploadBytes(
      ref(customerStorage, "receipts/order1/receipt.txt"),
      image,
      { contentType: "text/plain" },
    ),
  );
  await assertFails(
    uploadBytes(
      ref(customerStorage, "receipts/order1/too-large.png"),
      new Uint8Array(3 * 1024 * 1024 + 1),
      { contentType: "image/png" },
    ),
  );
  await assertSucceeds(getBytes(receipt));
  await assertSucceeds(
    getBytes(ref(vendorStorage, "receipts/order1/receipt.png")),
  );
  await assertFails(
    getBytes(ref(otherStorage, "receipts/order1/receipt.png")),
  );
});

test("vendor verification images are private to the vendor and admins", async () => {
  const image = new Uint8Array([0xff, 0xd8, 0xff]);
  const vendorStorage = environment.authenticatedContext("vendor").storage();
  const otherStorage = environment.authenticatedContext("otherVendor").storage();
  const adminStorage = environment.authenticatedContext("admin").storage();
  const verification = ref(vendorStorage, "vendors/vendor/verification/license.jpg");

  await assertSucceeds(
    uploadBytes(verification, image, { contentType: "image/jpeg" }),
  );
  await assertSucceeds(getBytes(verification));
  await assertSucceeds(
    getBytes(ref(adminStorage, "vendors/vendor/verification/license.jpg")),
  );
  await assertFails(
    getBytes(ref(otherStorage, "vendors/vendor/verification/license.jpg")),
  );
  await assertFails(
    uploadBytes(
      ref(otherStorage, "vendors/vendor/verification/other.jpg"),
      image,
      { contentType: "image/jpeg" },
    ),
  );
});
