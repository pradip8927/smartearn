"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.razorpayxWebhook = void 0;
const firestore_1 = require("firebase-admin/firestore");
const firebase_functions_1 = require("firebase-functions");
const https_1 = require("firebase-functions/v2/https");
const config_1 = require("./config");
const firebaseAdmin_1 = require("./firebaseAdmin");
const razorpayxService_1 = require("./razorpayxService");
/**
 * Future RazorpayX webhook endpoint for verified payout status reconciliation.
 * Safely disabled (returns 503) while RAZORPAYX_PAYOUTS_ENABLED=false.
 */
exports.razorpayxWebhook = (0, https_1.onRequest)({
    region: config_1.FUNCTIONS_REGION,
    secrets: [config_1.RAZORPAYX_WEBHOOK_SECRET],
    maxInstances: 10,
}, async (req, res) => {
    if (req.method !== "POST") {
        res.status(405).json({ error: "Method not allowed" });
        return;
    }
    if (!config_1.RAZORPAYX_PAYOUTS_ENABLED.value()) {
        res.status(503).json({
            status: "disabled",
            message: "RazorpayX webhook processing is not enabled yet.",
        });
        return;
    }
    const signature = req.header("x-razorpay-signature");
    const eventId = req.header("x-razorpay-event-id");
    const secret = config_1.RAZORPAYX_WEBHOOK_SECRET.value();
    if (!(0, razorpayxService_1.verifyRazorpayxWebhookSignature)(req.rawBody, signature, secret)) {
        firebase_functions_1.logger.warn("Rejected RazorpayX webhook with invalid HMAC signature.");
        res.status(401).json({ error: "Invalid signature" });
        return;
    }
    const body = (req.body ?? {});
    const eventType = String(body.event ?? "");
    const payout = body.payload?.payout?.entity;
    const withdrawalId = String(payout?.reference_id ?? "");
    const payoutId = String(payout?.id ?? "");
    if (!eventId || !withdrawalId || !eventType) {
        res.status(400).json({ error: "Missing required webhook fields" });
        return;
    }
    const targetStatus = eventType === "payout.processed"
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
    const eventRef = firebaseAdmin_1.db.collection("webhookEvents").doc(`rzpx_${eventId}`);
    const wdRef = firebaseAdmin_1.db.collection("withdrawals").doc(withdrawalId);
    try {
        await firebaseAdmin_1.db.runTransaction(async (tx) => {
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
                processedAt: firestore_1.FieldValue.serverTimestamp(),
            });
            if (currentStatus === "SUCCESS" || currentStatus === "REVERSED") {
                return;
            }
            const userId = String(wd.userId ?? "");
            const amountPaise = Number(wd.amountPaise ?? 0);
            const userRef = firebaseAdmin_1.db.collection("users").doc(userId);
            const userSnap = await tx.get(userRef);
            const user = userSnap.data() ?? {};
            const providerRefId = String(payout?.utr || payoutId);
            const note = String(payout?.failure_reason || `Webhook: ${eventType}`).slice(0, 200);
            tx.update(wdRef, {
                status: targetStatus,
                providerRefId,
                note,
                updatedAt: firestore_1.FieldValue.serverTimestamp(),
            });
            const currentAvailable = Number(user.availableBalancePaise ?? 0);
            const currentPending = Number(user.pendingBalancePaise ?? 0);
            const currentWithdrawn = Number(user.withdrawnTotalPaise ?? 0);
            if (targetStatus === "SUCCESS") {
                tx.update(userRef, {
                    pendingBalancePaise: Math.max(0, currentPending - amountPaise),
                    withdrawnTotalPaise: currentWithdrawn + amountPaise,
                    updatedAt: firestore_1.FieldValue.serverTimestamp(),
                });
            }
            else {
                tx.update(userRef, {
                    pendingBalancePaise: Math.max(0, currentPending - amountPaise),
                    availableBalancePaise: currentAvailable + amountPaise,
                    updatedAt: firestore_1.FieldValue.serverTimestamp(),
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
                    createdAt: firestore_1.FieldValue.serverTimestamp(),
                });
            }
        });
        res.status(200).json({ received: true });
    }
    catch (error) {
        firebase_functions_1.logger.error("Failed processing RazorpayX webhook", error);
        res.status(500).json({ error: "Webhook processing failed" });
    }
});
//# sourceMappingURL=webhooks.js.map