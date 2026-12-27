"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.adminAuth = exports.db = void 0;
const app_1 = require("firebase-admin/app");
const auth_1 = require("firebase-admin/auth");
const firestore_1 = require("firebase-admin/firestore");
const config_1 = require("./config");
/**
 * Initializes Firebase Admin SDK once using Application Default Credentials.
 * Never commit or embed service-account JSON private keys.
 */
const app = (0, app_1.getApps)().length > 0
    ? (0, app_1.getApps)()[0]
    : (0, app_1.initializeApp)({
        projectId: config_1.PROJECT_ID,
    });
/**
 * Connects specifically to Smart Earn's existing named Firestore database.
 */
exports.db = (0, firestore_1.getFirestore)(app, config_1.FIRESTORE_DATABASE_ID);
exports.adminAuth = (0, auth_1.getAuth)(app);
//# sourceMappingURL=firebaseAdmin.js.map