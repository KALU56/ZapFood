import { NextResponse } from "next/server";

export const runtime = "nodejs";
export const maxDuration = 75;

type FirestoreValue = {
  stringValue?: string;
  integerValue?: string;
  doubleValue?: number;
};

type FirestoreDocument = {
  name?: string;
  updateTime?: string;
  fields?: Record<string, FirestoreValue>;
};

type ChekiResult = {
  success?: boolean;
  verified?: boolean;
  bank?: string;
  bankCode?: string;
  reference?: string;
  amount?: number;
  currency?: string;
  senderName?: string;
  receiverName?: string;
  receiverAccount?: string;
  date?: string;
  sourceUrl?: string;
  cached?: boolean;
  error?: string;
  fallbackUrl?: string;
};

function stringField(document: FirestoreDocument, name: string): string {
  return document.fields?.[name]?.stringValue ?? "";
}

function numberField(document: FirestoreDocument, name: string): number | null {
  const field = document.fields?.[name];
  if (typeof field?.doubleValue === "number") return field.doubleValue;
  if (typeof field?.integerValue === "string") {
    const parsed = Number(field.integerValue);
    return Number.isFinite(parsed) ? parsed : null;
  }
  return null;
}

async function getFirestoreDocument(path: string, idToken: string) {
  const projectId = process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID;
  if (!projectId) throw new Error("Firebase project is not configured.");
  const encodedPath = path
    .split("/")
    .map((segment) => encodeURIComponent(segment))
    .join("/");
  const response = await fetch(
    `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/databases/(default)/documents/${encodedPath}`,
    {
      headers: { Authorization: `Bearer ${idToken}` },
      cache: "no-store",
    },
  );
  return response;
}

async function commitChekiPayment(
  orderPath: string,
  orderUpdateTime: string,
  reference: string,
  orderId: string,
  vendorId: string,
  amount: number,
  idToken: string,
) {
  const projectId = process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID;
  if (!projectId) throw new Error("Firebase project is not configured.");
  const response = await fetch(
    `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/databases/(default)/documents:commit`,
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${idToken}`,
        "Content-Type": "application/json",
      },
      cache: "no-store",
      body: JSON.stringify({
        writes: [
          {
            update: {
              name: `projects/${projectId}/databases/(default)/documents/${orderPath}`,
              fields: { paymentStatus: { stringValue: "PAID" } },
            },
            updateMask: { fieldPaths: ["paymentStatus"] },
            currentDocument: { updateTime: orderUpdateTime },
          },
          {
            update: {
              name: `projects/${projectId}/databases/(default)/documents/paymentRefs/${reference}`,
              fields: {
                orderId: { stringValue: orderId },
                vendorId: { stringValue: vendorId },
                amount: { doubleValue: amount },
                method: { stringValue: "cheki" },
                verifiedAt: { timestampValue: new Date().toISOString() },
              },
            },
            currentDocument: { exists: false },
          },
        ],
      }),
    },
  );
  return response;
}

function bankCode(name: string): string | null {
  const normalized = name.toLowerCase().replace(/[\s-]/g, "");
  const codes: Record<string, string> = {
    cbe: "cbe",
    telebirr: "telebirr",
    cbebirr: "cbebirr",
    bankofabyssinia: "boa",
    boa: "boa",
    awash: "awash",
    dashen: "dashen",
    mpesa: "mpesa",
  };
  return codes[normalized] ?? null;
}

function normalizeReference(reference: string): string {
  return reference.trim().replace(/\s+/g, "").toUpperCase();
}

function safeHttpsUrl(value: unknown): string | null {
  if (typeof value !== "string") return null;
  try {
    const url = new URL(value);
    return url.protocol === "https:" ? url.toString() : null;
  } catch {
    return null;
  }
}

function receiverMatch(
  expectedAccount: string,
  observedAccount: string,
): boolean | null {
  const expectedDigits = expectedAccount.replace(/\D/g, "");
  const observedDigits = observedAccount.replace(/\D/g, "");
  if (!expectedDigits || !observedDigits) return null;

  if (observedAccount.includes("*")) {
    if (observedDigits.length < 4) return null;
    return expectedDigits.endsWith(observedDigits);
  }
  if (observedDigits.length < 4) return null;
  if (observedDigits.length < expectedDigits.length) return null;
  return expectedDigits === observedDigits;
}

function jsonError(message: string, status: number) {
  return NextResponse.json({ error: message }, { status });
}

export async function POST(
  request: Request,
  context: { params: Promise<{ orderId: string }> },
) {
  const idToken = request.headers.get("authorization")?.replace(/^Bearer\s+/i, "");
  if (!idToken) return jsonError("Sign in as an admin to verify payments.", 401);

  const apiKey = process.env.NEXT_PUBLIC_FIREBASE_API_KEY;
  const projectId = process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID;
  if (!apiKey || !projectId) {
    return jsonError("Firebase is not configured on the server.", 500);
  }

  try {
    const authResponse = await fetch(
      `https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${encodeURIComponent(apiKey)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ idToken }),
        cache: "no-store",
      },
    );
    if (!authResponse.ok) {
      return jsonError("Your sign-in expired. Sign in again and retry.", 401);
    }

    const authBody = (await authResponse.json()) as {
      users?: Array<{ localId?: string }>;
    };
    const uid = authBody.users?.[0]?.localId;
    if (!uid) return jsonError("Could not verify the signed-in account.", 401);

    const adminResponse = await getFirestoreDocument(`admins/${uid}`, idToken);
    if (adminResponse.status === 404 || adminResponse.status === 403) {
      return jsonError("Only signed-in admins can verify payments.", 403);
    }
    if (!adminResponse.ok) {
      return jsonError("Could not confirm admin access.", 502);
    }

    const { orderId } = await context.params;
    if (!orderId || orderId.length > 200) {
      return jsonError("Invalid order ID.", 400);
    }
    const orderResponse = await getFirestoreDocument(`orders/${orderId}`, idToken);
    if (orderResponse.status === 404) return jsonError("Order not found.", 404);
    if (!orderResponse.ok) return jsonError("Could not read the order.", 502);

    const order = (await orderResponse.json()) as FirestoreDocument;
    const paymentType = stringField(order, "paymentType");
    const status = stringField(order, "status");
    const paymentStatus = stringField(order, "paymentStatus");
    if (paymentType !== "TRANSFER") {
      return jsonError("Only transfer orders can be checked with Cheki.", 400);
    }
    if (status !== "READY") {
      return jsonError(
        "Cheki verification is available after the vendor marks the order ready.",
        409,
      );
    }
    if (!["PENDING_CHECK", "PAID"].includes(paymentStatus)) {
      return jsonError("This order is not awaiting a transfer check.", 409);
    }

    const bank = stringField(order, "paymentBank");
    const code = bankCode(bank);
    const reference = stringField(order, "paymentRef");
    const total = numberField(order, "total");
    const vendorId = stringField(order, "vendorId");
    if (!code || !reference || total === null || !vendorId) {
      return jsonError("The order is missing transfer details.", 400);
    }

    const vendorResponse = await getFirestoreDocument(`vendors/${vendorId}`, idToken);
    if (!vendorResponse.ok) {
      return jsonError("Could not read the vendor's receiving account.", 502);
    }
    const vendor = (await vendorResponse.json()) as FirestoreDocument;
    const receivingAccount = stringField(vendor, "payAccountNumber");
    const paymentExtra = stringField(order, "paymentExtra");

    const payload: Record<string, string> = { bank: code, reference };
    if (code === "boa") {
      if (!paymentExtra) {
        return jsonError(
          "Bank of Abyssinia checks need the sender account's last five digits from the receipt.",
          400,
        );
      }
      payload.accountNumber = paymentExtra;
    } else if (code === "cbebirr") {
      if (!paymentExtra) {
        return jsonError(
          "CBE Birr checks need the sender phone number shown on the receipt.",
          400,
        );
      }
      payload.phoneNumber = paymentExtra;
    } else if (code === "cbe" && /^FT/i.test(reference)) {
      if (!receivingAccount) {
        return jsonError(
          "This older CBE reference needs the vendor's receiving account.",
          400,
        );
      }
      payload.accountNumber = receivingAccount;
    }

    const chekiResponse = await fetch("https://cheki.et/api/verify", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
      cache: "no-store",
      signal: AbortSignal.timeout(70_000),
    });

    let cheki: ChekiResult;
    try {
      cheki = (await chekiResponse.json()) as ChekiResult;
    } catch {
      return jsonError("Cheki returned an unreadable response.", 502);
    }

    if (chekiResponse.status === 429) {
      return NextResponse.json(
        {
          error: cheki.error || "Cheki is rate-limited. Please retry later.",
          retryAfter: chekiResponse.headers.get("Retry-After"),
        },
        { status: 429 },
      );
    }
    if (!chekiResponse.ok && chekiResponse.status === 502) {
      return NextResponse.json({
        decision: "manual_check",
        message:
          "Cheki cannot check this bank from its hosted service. Open the official receipt page and verify it manually.",
        fallbackUrl: safeHttpsUrl(cheki.fallbackUrl),
      });
    }
    if (chekiResponse.status === 422) {
      return NextResponse.json({
        decision: "not_verified",
        message: cheki.error || "The bank did not confirm this receipt.",
        sourceUrl: safeHttpsUrl(cheki.sourceUrl),
      });
    }
    if (!chekiResponse.ok) {
      return jsonError(
        cheki.error || `Cheki could not verify this receipt (HTTP ${chekiResponse.status}).`,
        502,
      );
    }

    const normalizedReference = normalizeReference(reference);
    if (
      !normalizedReference ||
      normalizedReference.length > 1500 ||
      normalizedReference.includes("/")
    ) {
      return jsonError("The order's payment reference is invalid.", 400);
    }
    const paymentRefResponse = await getFirestoreDocument(
      `paymentRefs/${normalizedReference}`,
      idToken,
    );
    if (!paymentRefResponse.ok && paymentRefResponse.status !== 404) {
      return jsonError("Could not check whether the reference was used before.", 502);
    }
    const existingPaymentRef = paymentRefResponse.ok
      ? ((await paymentRefResponse.json()) as FirestoreDocument)
      : null;
    const existingOrderId = existingPaymentRef
      ? stringField(existingPaymentRef, "orderId")
      : "";
    const duplicateReference = Boolean(
      existingOrderId &&
        (existingOrderId !== orderId || paymentStatus !== "PAID"),
    );
    const amount =
      typeof cheki.amount === "number" && Number.isFinite(cheki.amount)
        ? cheki.amount
        : null;
    const currency =
      typeof cheki.currency === "string" ? cheki.currency.trim().toUpperCase() : "";
    const observedReceiver = cheki.receiverAccount || "";
    const receiverMatches = receivingAccount
      ? receiverMatch(receivingAccount, observedReceiver)
      : null;

    let decision = "not_verified";
    let message = "Cheki did not confirm this receipt.";
    if (cheki.verified === true) {
      if (duplicateReference) {
        decision = "duplicate_reference";
        message = "This payment reference is already recorded for another order.";
      } else if (amount === null) {
        decision = "needs_review";
        message = "Cheki confirmed the receipt but did not return an amount.";
      } else if (currency && currency !== "ETB") {
        decision = "currency_mismatch";
        message = `Cheki returned ${currency}; only ETB receipts can be matched to this order.`;
      } else if (amount < total) {
        decision = "amount_too_low";
        message = `Verified amount ${amount} ETB is below the order total of ${total} ETB.`;
      } else if (receiverMatches === false) {
        decision = "receiver_mismatch";
        message = "The receipt's receiving account does not match the vendor's account.";
      } else if (receiverMatches === null) {
        decision = "needs_review";
        message =
          "Cheki confirmed the receipt and amount, but did not return enough receiver details to compare accounts.";
      } else {
        decision = existingOrderId === orderId && paymentStatus === "PAID"
          ? "already_recorded"
          : "verified";
        message =
          decision === "already_recorded"
            ? "Receipt verified; its reference is already recorded for this order."
            : "Receipt verified, amount covers the order, and the receiving account matches.";
      }
    } else if (cheki.error) {
      message = cheki.error;
    }

    if (decision === "verified") {
      if (!order.updateTime) {
        return jsonError("The order is missing a concurrency version.", 502);
      }
      const commitResponse = await commitChekiPayment(
        `orders/${orderId}`,
        order.updateTime,
        normalizedReference,
        orderId,
        vendorId,
        amount!,
        idToken,
      );
      if (!commitResponse.ok) {
        if (commitResponse.status === 409 || commitResponse.status === 400) {
          return jsonError(
            "The order or reference changed during verification. Refresh the order and check again.",
            409,
          );
        }
        return jsonError("Cheki confirmed the payment, but it could not be recorded.", 502);
      }
      message =
        "Payment verified and marked PAID. The vendor can now hand over the prepared order.";
    }

    return NextResponse.json({
      decision,
      message,
      bank: cheki.bank || bank,
      reference: cheki.reference || reference,
      amount,
      currency: currency || "ETB",
      senderName: cheki.senderName || null,
      receiverName: cheki.receiverName || null,
      receiverAccount: observedReceiver || null,
      date: cheki.date || null,
      sourceUrl: safeHttpsUrl(cheki.sourceUrl),
      cached: cheki.cached === true,
    });
  } catch (error) {
    const message =
      error instanceof Error && error.name === "TimeoutError"
        ? "Cheki took too long to respond. Try again."
        : "Could not complete the Cheki request. Check the connection and retry.";
    return jsonError(message, 502);
  }
}
