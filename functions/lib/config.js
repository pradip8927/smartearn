"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.CALLABLE_SECURITY_OPTIONS = exports.RAZORPAYX_WEBHOOK_SECRET = exports.RAZORPAYX_ACCOUNT_NUMBER = exports.RAZORPAYX_KEY_SECRET = exports.RAZORPAYX_KEY_ID = exports.RAZORPAYX_PAYOUTS_ENABLED = exports.RAZORPAYX_MODE = exports.ADMIN_EMAIL = exports.FUNCTIONS_REGION = exports.FIRESTORE_DATABASE_ID = exports.PROJECT_ID = void 0;
const params_1 = require("firebase-functions/params");
/**
 * Existing Smart Earn Firebase project identifiers.
 * MUST stay aligned with app/google-services.json and firebase_applet_config.xml.
 */
exports.PROJECT_ID = "gen-lang-client-0895952445";
exports.FIRESTORE_DATABASE_ID = "ai-studio-android-smartear-1001062f-c101-443a-922d-a276941792ff";
exports.FUNCTIONS_REGION = "asia-south1";
/**
 * Non-secret runtime parameters.
 */
exports.ADMIN_EMAIL = (0, params_1.defineString)("ADMIN_EMAIL", {
    default: "pradipdas04112003@gmail.com",
});
exports.RAZORPAYX_MODE = (0, params_1.defineString)("RAZORPAYX_MODE", {
    default: "SANDBOX",
});
/**
 * Safety kill-switch: live RazorpayX payouts remain OFF until merchant approval,
 * webhook URL registration, and Secret Manager keys are configured.
 */
exports.RAZORPAYX_PAYOUTS_ENABLED = (0, params_1.defineBoolean)("RAZORPAYX_PAYOUTS_ENABLED", {
    default: false,
});
/**
 * Firebase Secret Manager bindings (only needed when RAZORPAYX_PAYOUTS_ENABLED=true).
 * Set via:
 *   firebase functions:secrets:set RAZORPAYX_KEY_ID
 *   firebase functions:secrets:set RAZORPAYX_KEY_SECRET
 *   firebase functions:secrets:set RAZORPAYX_ACCOUNT_NUMBER
 *   firebase functions:secrets:set RAZORPAYX_WEBHOOK_SECRET
 */
exports.RAZORPAYX_KEY_ID = (0, params_1.defineSecret)("RAZORPAYX_KEY_ID");
exports.RAZORPAYX_KEY_SECRET = (0, params_1.defineSecret)("RAZORPAYX_KEY_SECRET");
exports.RAZORPAYX_ACCOUNT_NUMBER = (0, params_1.defineSecret)("RAZORPAYX_ACCOUNT_NUMBER");
exports.RAZORPAYX_WEBHOOK_SECRET = (0, params_1.defineSecret)("RAZORPAYX_WEBHOOK_SECRET");
/**
 * Shared App Check & callable configuration.
 * All client-callable wallet functions enforce App Check tokens in production.
 * Before live testing, register Play Integrity (release) and Debug token (debug)
 * in Firebase Console -> App Check.
 */
exports.CALLABLE_SECURITY_OPTIONS = {
    region: exports.FUNCTIONS_REGION,
    enforceAppCheck: true,
    consumeAppCheckToken: false,
};
//# sourceMappingURL=config.js.map