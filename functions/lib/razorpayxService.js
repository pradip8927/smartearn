"use strict";
var __createBinding = (this && this.__createBinding) || (Object.create ? (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    var desc = Object.getOwnPropertyDescriptor(m, k);
    if (!desc || ("get" in desc ? !m.__esModule : desc.writable || desc.configurable)) {
      desc = { enumerable: true, get: function() { return m[k]; } };
    }
    Object.defineProperty(o, k2, desc);
}) : (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    o[k2] = m[k];
}));
var __setModuleDefault = (this && this.__setModuleDefault) || (Object.create ? (function(o, v) {
    Object.defineProperty(o, "default", { enumerable: true, value: v });
}) : function(o, v) {
    o["default"] = v;
});
var __importStar = (this && this.__importStar) || (function () {
    var ownKeys = function(o) {
        ownKeys = Object.getOwnPropertyNames || function (o) {
            var ar = [];
            for (var k in o) if (Object.prototype.hasOwnProperty.call(o, k)) ar[ar.length] = k;
            return ar;
        };
        return ownKeys(o);
    };
    return function (mod) {
        if (mod && mod.__esModule) return mod;
        var result = {};
        if (mod != null) for (var k = ownKeys(mod), i = 0; i < k.length; i++) if (k[i] !== "default") __createBinding(result, mod, k[i]);
        __setModuleDefault(result, mod);
        return result;
    };
})();
Object.defineProperty(exports, "__esModule", { value: true });
exports.dispatchPayoutIfEnabled = dispatchPayoutIfEnabled;
exports.verifyRazorpayxWebhookSignature = verifyRazorpayxWebhookSignature;
const crypto = __importStar(require("node:crypto"));
const firebase_functions_1 = require("firebase-functions");
const config_1 = require("./config");
/**
 * Safe payout dispatcher stub. Returns SANDBOX_PENDING_BACKEND while
 * RAZORPAYX_PAYOUTS_ENABLED is false so no real money movement occurs.
 */
async function dispatchPayoutIfEnabled(req) {
    if (!config_1.RAZORPAYX_PAYOUTS_ENABLED.value()) {
        firebase_functions_1.logger.info("RazorpayX payouts disabled; keeping withdrawal PENDING for manual review.", {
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
    const mode = config_1.RAZORPAYX_MODE.value().toUpperCase() === "LIVE"
        ? "RAZORPAYX_LIVE"
        : "RAZORPAYX_SANDBOX";
    firebase_functions_1.logger.warn("RAZORPAYX_PAYOUTS_ENABLED is true, but live dispatch client is not activated yet.", {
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
function verifyRazorpayxWebhookSignature(rawBody, signatureHeader, webhookSecret) {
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
//# sourceMappingURL=razorpayxService.js.map