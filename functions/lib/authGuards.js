"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.requireAuth = requireAuth;
exports.requireAdmin = requireAdmin;
exports.assertNotBlocked = assertNotBlocked;
exports.todayIstKey = todayIstKey;
exports.istDayStartTimestamp = istDayStartTimestamp;
const https_1 = require("firebase-functions/v2/https");
const config_1 = require("./config");
const firebaseAdmin_1 = require("./firebaseAdmin");
function requireAuth(request) {
    if (!request.auth || !request.auth.uid) {
        throw new https_1.HttpsError("unauthenticated", "Sign in with Google is required.");
    }
    return {
        uid: request.auth.uid,
        email: typeof request.auth.token.email === "string" ? request.auth.token.email : "",
        emailVerified: request.auth.token.email_verified === true,
    };
}
/**
 * Mirrors firestore.rules isAdmin(): allows either a UID present in /admins/{uid}
 * or the configured admin email with email_verified == true.
 */
async function requireAdmin(request) {
    const ctx = requireAuth(request);
    const configuredAdminEmail = config_1.ADMIN_EMAIL.value().trim().toLowerCase();
    if (ctx.emailVerified && ctx.email.toLowerCase() === configuredAdminEmail) {
        return ctx;
    }
    const adminDoc = await firebaseAdmin_1.db.collection("admins").doc(ctx.uid).get();
    if (adminDoc.exists) {
        return ctx;
    }
    throw new https_1.HttpsError("permission-denied", "Admin privileges are required.");
}
function assertNotBlocked(userData) {
    if (userData.blocked === true) {
        throw new https_1.HttpsError("permission-denied", "Your account is currently restricted. Contact support.");
    }
}
/**
 * Returns the current date in India Standard Time (Asia/Kolkata) as YYYY-MM-DD.
 */
function todayIstKey(date = new Date()) {
    const parts = new Intl.DateTimeFormat("en-CA", {
        timeZone: "Asia/Kolkata",
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
    }).formatToParts(date);
    const year = parts.find((p) => p.type === "year")?.value ?? "1970";
    const month = parts.find((p) => p.type === "month")?.value ?? "01";
    const day = parts.find((p) => p.type === "day")?.value ?? "01";
    return `${year}-${month}-${day}`;
}
function istDayStartTimestamp(date = new Date()) {
    return new Date(`${todayIstKey(date)}T00:00:00+05:30`);
}
//# sourceMappingURL=authGuards.js.map