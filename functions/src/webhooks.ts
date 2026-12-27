import { FieldValue } from "firebase-admin/firestore";
import { logger } from "firebase-functions";
import { onRequest } from "firebase-functions/v2/https";
import {
  FUNCTIONS_REGION,
  RAZORPAYX_PAYOUTS_ENABLED,
  RAZORPAYX_WEBHOOK_SECRET,
} from "./config";
import { db } from "./firebaseAdmin";
import { verifyRazorpayxWebhookSignature } from "./razorpayxService";

interface RazorpayxWebhookPayload {
  event?: string;
  account_id?: string;
  payload?: {
    payout?: {
      entity?: {
        id?: string;
        reference_id?: string;
        utr?: string | null;
        status?: string;
        failure_reason?: string | null;
      };
    };
  };
}

/**
 * Future RazorpayX webhook endpoint for verified payout status reconciliation.
 * Safely disabled (returns 503) while RAZORPAYX_PAYOUTS_ENABLED=false.
 */
export const razorpayxWebhook = onRequest(
  {
    region: FUNCTIONS_REGION,
    secrets: [RAZORPAYX_WEBHOOK_SECRET],
    maxInstances: 10,
  },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    if (!RAZORPAYX_PAYOUTS_ENABLED.value()) {
      res.status(503).json({
        status: "disabled",
        message: "RazorpayX webhook processing is not enabled yet.",
      });
      return;
    }

    const signature = req.header("x-razorpay-signature");
    const eventId = req.header("x-razorpay-event-id");
    const secret = RAZORPAYX_WEBHOOK_SECRET.value();

    if (!verifyRazorpayxWebhookSignature(req.rawBody, signature, secret)) {
      logger.warn("Rejected RazorpayX webhook with invalid HMAC signature.");
      res.status(401).json({ error: "Invalid signature" });
      return;
    }

    const body = (req.body ?? {}) as RazorpayxWebhookPayload;
    const eventType = String(body.event ?? "");
    const payout = body.payload?.payout?.entity;
    const withdrawalId = String(payout?.reference_id ?? "");
    const payoutId = String(payout?.id ?? "");

    if (!eventId || !withdrawalId || !eventType) {
      res.status(400).json({ error: "Missing required webhook fields" });
      return;
    }

    const targetStatus =
      eventType === "payout.processed"
        ? "SUCCESS"
        : eventType === "payout.failed"
          ? "FAILED"
          : eventType === "payout.reversed"
            ? "REVERSED"
            : null;

    if (!targetStatus) {
      res.status(200).json({ ignored: true, eventType });
      return;
    }

    const eventRef = db.collection("webhookEvents").doc(`rzpx_${eventId}`);
    const wdRef = db.collection("withdrawals").doc(withdrawalId);

    try {
      await db.runTransaction(async (tx) => {
        const [eventSnap, wdSnap] = await Promise.all([tx.get(eventRef), tx.get(wdRef)]);
        if (eventSnap.exists) {
          return;
        }
        if (!wdSnap.exists) {
          throw new Error(`Withdrawal not found: ${withdrawalId}`);
        }

        const wd = wdSnap.data() ?? {};
        const currentStatus = String(wd.status ?? "");
        tx.set(eventRef, {
          eventType,
          withdrawalId,
          payoutId,
          processedAt: FieldValue.serverTimestamp(),
        });

        if (currentStatus === "SUCCESS" || currentStatus === "REVERSED") {
          return;
        }

        const userId = String(wd.userId ?? "");
        const amountPaise = Number(wd.amountPaise ?? 0);
        const userRef = db.collection("users").doc(userId);
        const userSnap = await tx.get(userRef);
        const user = userSnap.data() ?? {};

        const providerRefId = String(payout?.utr || payoutId);
        const note = String(payout?.failure_reason || `Webhook: ${eventType}`).slice(0, 200);

        tx.update(wdRef, {
          status: targetStatus,
          providerRefId,
          note,
          updatedAt: FieldValue.serverTimestamp(),
        });

        const currentAvailable = Number(user.availableBalancePaise ?? 0);
        const currentPending = Number(user.pendingBalancePaise ?? 0);
        const currentWithdrawn = Number(user.withdrawnTotalPaise ?? 0);

        if (targetStatus === "SUCCESS") {
          tx.update(userRef, {
            pendingBalancePaise: Math.max(0, currentPending - amountPaise),
            withdrawnTotalPaise: currentWithdrawn + amountPaise,
            updatedAt: FieldValue.serverTimestamp(),
          });
        } else {
          tx.update(userRef, {
            pendingBalancePaise: Math.max(0, currentPending - amountPaise),
            availableBalancePaise: currentAvailable + amountPaise,
            updatedAt: FieldValue.serverTimestamp(),
          });
          tx.set(userRef.collection("transactions").doc(`rev_${withdrawalId}`), {
            userId,
            type: "WITHDRAWAL_REVERSAL",
            title: `Withdrawal ${targetStatus}`,
            subtitle: note,
            amountPaise,
            credit: true,
            status: targetStatus,
            referenceId: withdrawalId,
            createdAt: FieldValue.serverTimestamp(),
          });
        }
      });

      res.status(200).json({ received: true });
    } catch (error) {
      logger.error("Failed processing RazorpayX webhook", error);
      res.status(500).json({ error: "Webhook processing failed" });
    }
  },
);
