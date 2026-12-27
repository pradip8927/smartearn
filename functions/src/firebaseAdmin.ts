import { getApps, initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { FIRESTORE_DATABASE_ID, PROJECT_ID } from "./config";

/**
 * Initializes Firebase Admin SDK once using Application Default Credentials.
 * Never commit or embed service-account JSON private keys.
 */
const app =
  getApps().length > 0
    ? getApps()[0]
    : initializeApp({
        projectId: PROJECT_ID,
      });

/**
 * Connects specifically to Smart Earn's existing named Firestore database.
 */
export const db = getFirestore(app, FIRESTORE_DATABASE_ID);
export const adminAuth = getAuth(app);
