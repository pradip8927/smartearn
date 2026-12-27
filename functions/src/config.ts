import { defineBoolean, defineSecret, defineString } from "firebase-functions/params";

/**
 * Existing Smart Earn Firebase project identifiers.
 * MUST stay aligned with app/google-services.json and firebase_applet_config.xml.
 */
export const PROJECT_ID = "gen-lang-client-0895952445";
export const FIRESTORE_DATABASE_ID =
  "ai-studio-android-smartear-1001062f-c101-443a-922d-a276941792ff";
export const FUNCTIONS_REGION = "asia-south1";

/**
 * Non-secret runtime parameters.
 */
export const ADMIN_EMAIL = defineString("ADMIN_EMAIL", {
  default: "pradipdas04112003@gmail.com",
});

export const RAZORPAYX_MODE = defineString("RAZORPAYX_MODE", {
  default: "SANDBOX",
});

/**
 * Safety kill-switch: live RazorpayX payouts remain OFF until merchant approval,
 * webhook URL registration, and Secret Manager keys are configured.
 */
export const RAZORPAYX_PAYOUTS_ENABLED = defineBoolean("RAZORPAYX_PAYOUTS_ENABLED", {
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
export const RAZORPAYX_KEY_ID = defineSecret("RAZORPAYX_KEY_ID");
export const RAZORPAYX_KEY_SECRET = defineSecret("RAZORPAYX_KEY_SECRET");
export const RAZORPAYX_ACCOUNT_NUMBER = defineSecret("RAZORPAYX_ACCOUNT_NUMBER");
export const RAZORPAYX_WEBHOOK_SECRET = defineSecret("RAZORPAYX_WEBHOOK_SECRET");

/**
 * Shared App Check & callable configuration.
 * All client-callable wallet functions enforce App Check tokens in production.
 * Before live testing, register Play Integrity (release) and Debug token (debug)
 * in Firebase Console -> App Check.
 */
export const CALLABLE_SECURITY_OPTIONS = {
  region: FUNCTIONS_REGION,
  enforceAppCheck: true,
  consumeAppCheckToken: false,
} as const;
