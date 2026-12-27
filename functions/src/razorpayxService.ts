import * as crypto from "node:crypto";
import { logger } from "firebase-functions";
import { RAZORPAYX_MODE, RAZORPAYX_PAYOUTS_ENABLED } from "./config";

/**
 * Typed payload shapes for future RazorpayX Payouts v1 API integration.
 * Reference: https://razorpay.com/docs/api/x/payouts/
 *
 * NOTE: Live HTTP calls are intentionally disabled until merchant approval,
 * Secret Manager keys, and webhook verification are enabled in production.
 */
export interface RazorpayxContactPayload {
  name: string;
  email?: string;
  contact?: string;
  type: "customer";
  reference_id: string;
}

export interface RazorpayxFundAccountPayload {
  contact_id: string;
  account_type: "vpa" | "bank_account";
  vpa?: { address: string };
  bank_account?: {
    name: string;
    ifsc: string;
    account_number: string;
  };
}

export interface RazorpayxPayoutRequest {
  withdrawalId: string;
  userId: string;
  accountHolderName: string;
  amountPaise: number;
  method: "UPI" | "BANK";
  upiId?: string;
  bankAccountNumber?: string;
  bankIfsc?: string;
}

export interface PayoutDispatchResult {
  dispatched: boolean;
  providerMode: "SANDBOX_PENDING_BACKEND" | "RAZORPAYX_SANDBOX" | "RAZORPAYX_LIVE";
  providerRefId: string | null;
  status: "PENDING" | "PROCESSING";
  message: string;
}

/**
 * Safe payout dispatcher stub. Returns SANDBOX_PENDING_BACKEND while
 * RAZORPAYX_PAYOUTS_ENABLED is false so no real money movement occurs.
 */
export async function dispatchPayoutIfEnabled(
  req: RazorpayxPayoutRequest,
): Promise<PayoutDispatchResult> {
  if (!RAZORPAYX_PAYOUTS_ENABLED.value()) {
    logger.info("RazorpayX payouts disabled; keeping withdrawal PENDING for manual review.", {
      withdrawalId: req.withdrawalId,
      method: req.method,
      amountPaise: req.amountPaise,
    });
    return {
      dispatched: false,
      providerMode: "SANDBOX_PENDING_BACKEND",
      providerRefId: null,
      status: "PENDING",
      message: "Live RazorpayX payouts are not yet enabled. Queued for admin verification.",
    };
  }

  // Future implementation step (once RazorpayX merchant approval is complete):
  // 1. Read RAZORPAYX_KEY_ID, RAZORPAYX_KEY_SECRET, RAZORPAYX_ACCOUNT_NUMBER
  //    from Firebase Secret Manager inside the handler function.
  // 2. Create/reuse Contact + Fund Account on https://api.razorpay.com/v1/.
  // 3. POST /v1/payouts with X-Payout-Idempotency header = req.withdrawalId.
  // 4. Return status "PROCESSING" and NEVER mark "SUCCESS" before webhook confirmation.
  const mode = RAZORPAYX_MODE.value().toUpperCase() === "LIVE"
    ? "RAZORPAYX_LIVE"
    : "RAZORPAYX_SANDBOX";

  logger.warn("RAZORPAYX_PAYOUTS_ENABLED is true, but live dispatch client is not activated yet.", {
    withdrawalId: req.withdrawalId,
    mode,
  });

  return {
    dispatched: false,
    providerMode: mode,
    providerRefId: null,
    status: "PENDING",
    message: "RazorpayX API client awaiting activation after merchant onboarding.",
  };
}

/**
 * Constant-time HMAC-SHA256 verification for RazorpayX webhook signatures.
 */
export function verifyRazorpayxWebhookSignature(
  rawBody: Buffer,
  signatureHeader: string | undefined,
  webhookSecret: string,
): boolean {
  if (!signatureHeader || !webhookSecret) {
    return false;
  }
  const expectedHex = crypto
    .createHmac("sha256", webhookSecret)
    .update(rawBody)
    .digest("hex");

  const actualBuf = Buffer.from(signatureHeader, "utf8");
  const expectedBuf = Buffer.from(expectedHex, "utf8");

  if (actualBuf.length !== expectedBuf.length) {
    return false;
  }
  return crypto.timingSafeEqual(actualBuf, expectedBuf);
}
