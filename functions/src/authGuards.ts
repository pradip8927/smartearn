import { CallableRequest, HttpsError } from "firebase-functions/v2/https";
import { ADMIN_EMAIL } from "./config";
import { db } from "./firebaseAdmin";

export interface AuthenticatedContext {
  uid: string;
  email: string;
  emailVerified: boolean;
}

export function requireAuth(request: CallableRequest<unknown>): AuthenticatedContext {
  if (!request.auth || !request.auth.uid) {
    throw new HttpsError("unauthenticated", "Sign in with Google is required.");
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
export async function requireAdmin(
  request: CallableRequest<unknown>,
): Promise<AuthenticatedContext> {
  const ctx = requireAuth(request);
  const configuredAdminEmail = ADMIN_EMAIL.value().trim().toLowerCase();

  if (ctx.emailVerified && ctx.email.toLowerCase() === configuredAdminEmail) {
    return ctx;
  }

  const adminDoc = await db.collection("admins").doc(ctx.uid).get();
  if (adminDoc.exists) {
    return ctx;
  }

  throw new HttpsError("permission-denied", "Admin privileges are required.");
}

export function assertNotBlocked(userData: FirebaseFirestore.DocumentData): void {
  if (userData.blocked === true) {
    throw new HttpsError(
      "permission-denied",
      "Your account is currently restricted. Contact support.",
    );
  }
}

/**
 * Returns the current date in India Standard Time (Asia/Kolkata) as YYYY-MM-DD.
 */
export function todayIstKey(date: Date = new Date()): string {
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

export function istDayStartTimestamp(date: Date = new Date()): Date {
  return new Date(`${todayIstKey(date)}T00:00:00+05:30`);
}
