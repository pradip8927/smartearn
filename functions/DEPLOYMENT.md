# Smart Earn — Firebase Cloud Functions Deployment Guide

## 1. Existing Firebase Project (No New Project Needed)
- **Project ID:** `gen-lang-client-0895952445` (configured in `.firebaserc`)
- **Firestore Database ID:** `ai-studio-android-smartear-1001062f-c101-443a-922d-a276941792ff`
- **Functions Region:** `asia-south1` (Mumbai)
- **Runtime:** Node.js 22 + TypeScript (`firebase-functions` v7 Gen 2)

## 2. Billing Plan Requirement (Blaze Required)
Cloud Functions (Node.js Gen 2) **cannot** be deployed on the free **Spark** plan.
Before deploying:
1. Open Firebase Console for `gen-lang-client-0895952445`.
2. Click **Upgrade** (bottom-left) and switch to the **Blaze (pay-as-you-go)** plan.
   - Blaze includes a generous monthly free tier (e.g., 2M invocations/month), and outbound calls to external APIs like RazorpayX require Blaze.
3. Set a **Google Cloud Billing Budget Alert** (e.g., ₹200 / $5) to avoid unexpected charges.

## 3. Enable Firebase App Check (Recommended Before Live Testing)
All callable functions enforce `enforceAppCheck: true`.
1. Open **Firebase Console -> App Check**.
2. Register the Android app (`com.aistudio.smartearn.kqrxzm`) with **Play Integrity** (release builds) and add a **Debug Token** for local/debug builds.
3. Later, enable `firebase-appcheck` inside the Android app before switching Android calls to `Firebase.functions("asia-south1").getHttpsCallable(...)`.

## 4. Build & Deploy Steps (From Your Local Machine / Authenticated CLI)
```bash
# 1. Authenticate with Firebase CLI (use pradipdas04112003@gmail.com)
firebase login

# 2. Confirm active project is gen-lang-client-0895952445
firebase use default

# 3. Install dependencies and build TypeScript
cd functions
npm install
npm run build
cd ..

# 4. (Optional) Test locally with emulators
firebase emulators:start --only auth,firestore,functions

# 5. Deploy Cloud Functions ONLY (keeps existing Firestore data & rules intact)
firebase deploy --only functions
```

## 5. Future RazorpayX Payout Setup (Currently Disabled)
Live payouts are safely blocked by `RAZORPAYX_PAYOUTS_ENABLED=false`.
When RazorpayX merchant onboarding is approved:
```bash
firebase functions:secrets:set RAZORPAYX_KEY_ID
firebase functions:secrets:set RAZORPAYX_KEY_SECRET
firebase functions:secrets:set RAZORPAYX_ACCOUNT_NUMBER
firebase functions:secrets:set RAZORPAYX_WEBHOOK_SECRET
```
Register the deployed webhook URL:
`https://asia-south1-gen-lang-client-0895952445.cloudfunctions.net/razorpayxWebhook`
for `payout.processed`, `payout.failed`, and `payout.reversed`.

## 6. Post-Deployment Security Hardening
Once the Android app is updated to call these Cloud Functions directly for rewards, check-ins, and withdrawals, lock down `firestore.rules` so clients can no longer directly update wallet balance fields.
