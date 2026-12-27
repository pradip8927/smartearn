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
exports.adminReviewKyc = exports.adminProcessWithdrawal = exports.requestWithdrawal = exports.submitGameReward = exports.creditDailyCheckIn = exports.getWalletSummary = void 0;
const crypto = __importStar(require("node:crypto"));
const firestore_1 = require("firebase-admin/firestore");
const https_1 = require("firebase-functions/v2/https");
const zod_1 = require("zod");
const authGuards_1 = require("./authGuards");
const config_1 = require("./config");
const firebaseAdmin_1 = require("./firebaseAdmin");
const razorpayxService_1 = require("./razorpayxService");
const GAME_RULES = {
    tap_challenge: { maxRewardPaise: 200, maxRatePerSec: 18.0 },
    memory_match: { maxRewardPaise: 250, maxRatePerSec: 50.0 },
    number_puzzle: { maxRewardPaise: 300, maxRatePerSec: 60.0 },
    bubble_pop: { maxRewardPaise: 220, maxRatePerSec: 45.0 },
    block_puzzle: { maxRewardPaise: 320, maxRatePerSec: 80.0 },
    color_match: { maxRewardPaise: 200, maxRatePerSec: 40.0 },
    catch_coin: { maxRewardPaise: 250, maxRatePerSec: 50.0 },
    fruit_slice: { maxRewardPaise: 260, maxRatePerSec: 55.0 },
};
const CHECK_IN_REWARDS_PAISE = [50, 75, 100, 125, 150, 200, 350];
function computeGameRewardPaise(gameId, score, durationSec, multiplier) {
    const rule = GAME_RULES[gameId];
    const safeDuration = Math.max(1, durationSec);
    const rate = score / safeDuration;
    if (rate > rule.maxRatePerSec) {
        return {
            rewardPaise: 0,
            flagReason: `Suspicious activity rate detected (${rate.toFixed(1)}/s)`,
        };
    }
    if (score <= 0) {
        return { rewardPaise: 0, flagReason: null };
    }
    let base = 0;
    switch (gameId) {
        case "memory_match":
        case "block_puzzle":
            base = Math.min(rule.maxRewardPaise, Math.max(15, score));
            break;
        case "number_puzzle":
            base = Math.min(rule.maxRewardPaise, Math.max(20, Math.floor(score / 2)));
            break;
        default:
            base = Math.min(rule.maxRewardPaise, Math.max(10, score * 2));
            break;
    }
    const clampedMult = Math.min(5, Math.max(1, Math.floor(multiplier)));
    return {
        rewardPaise: Math.min(500, base * clampedMult),
        flagReason: null,
    };
}
function deterministicId(prefix, input) {
    const hash = crypto.createHash("sha256").update(input).digest("hex").slice(0, 20);
    return `${prefix}_${hash}`;
}
/**
 * Returns authoritative server wallet balances and recent ledger entries.
 */
exports.getWalletSummary = (0, https_1.onCall)(config_1.CALLABLE_SECURITY_OPTIONS, async (request) => {
    const auth = (0, authGuards_1.requireAuth)(request);
    const userRef = firebaseAdmin_1.db.collection("users").doc(auth.uid);
    const [userSnap, txSnap] = await Promise.all([
        userRef.get(),
        userRef.collection("transactions").orderBy("createdAt", "desc").limit(25).get(),
    ]);
    if (!userSnap.exists) {
        throw new https_1.HttpsError("not-found", "User profile not found.");
    }
    const u = userSnap.data() ?? {};
    return {
        userId: auth.uid,
        kycStatus: String(u.kycStatus ?? "PENDING"),
        totalEarningsPaise: Number(u.totalEarningsPaise ?? 0),
        availableBalancePaise: Number(u.availableBalancePaise ?? 0),
        pendingBalancePaise: Number(u.pendingBalancePaise ?? 0),
        withdrawnTotalPaise: Number(u.withdrawnTotalPaise ?? 0),
        todayEarningsPaise: Number(u.todayEarningsPaise ?? 0),
        recentTransactions: txSnap.docs.map((doc) => ({ id: doc.id, ...doc.data() })),
    };
});
/**
 * Atomically claims the daily check-in reward once per IST calendar day.
 */
exports.creditDailyCheckIn = (0, https_1.onCall)(config_1.CALLABLE_SECURITY_OPTIONS, async (request) => {
    const auth = (0, authGuards_1.requireAuth)(request);
    const dateKey = (0, authGuards_1.todayIstKey)();
    const userRef = firebaseAdmin_1.db.collection("users").doc(auth.uid);
    const checkInRef = userRef.collection("checkIns").doc(dateKey);
    const txRef = userRef.collection("transactions").doc(`tx_ci_${dateKey}`);
    const lbRef = firebaseAdmin_1.db.collection("leaderboard").doc(auth.uid);
    return firebaseAdmin_1.db.runTransaction(async (tx) => {
        const [userSnap, existingCheckIn] = await Promise.all([tx.get(userRef), tx.get(checkInRef)]);
        if (!userSnap.exists) {
            throw new https_1.HttpsError("not-found", "User profile not found.");
        }
        if (existingCheckIn.exists) {
            throw new https_1.HttpsError("already-exists", "Daily check-in already claimed today.");
        }
        const user = userSnap.data() ?? {};
        (0, authGuards_1.assertNotBlocked)(user);
        const prevStreak = Number(user.checkInStreak ?? 0);
        const nextStreak = prevStreak >= 7 ? 1 : prevStreak + 1;
        const rewardPaise = CHECK_IN_REWARDS_PAISE[nextStreak - 1];
        const pointsEarned = 50;
        const todayEarningsPaise = user.todayDateKey === dateKey
            ? Number(user.todayEarningsPaise ?? 0) + rewardPaise
            : rewardPaise;
        const newVerifiedPoints = Number(user.verifiedPoints ?? 0) + pointsEarned;
        tx.set(checkInRef, {
            userId: auth.uid,
            dateKey,
            streakDay: nextStreak,
            rewardPaise,
            pointsEarned,
            createdAt: firestore_1.FieldValue.serverTimestamp(),
        });
        tx.update(userRef, {
            totalEarningsPaise: Number(user.totalEarningsPaise ?? 0) + rewardPaise,
            availableBalancePaise: Number(user.availableBalancePaise ?? 0) + rewardPaise,
            todayEarningsPaise,
            todayDateKey: dateKey,
            checkInStreak: nextStreak,
            lastCheckInDate: dateKey,
            verifiedPoints: newVerifiedPoints,
            updatedAt: firestore_1.FieldValue.serverTimestamp(),
        });
        tx.set(txRef, {
            userId: auth.uid,
            type: "CHECK_IN",
            title: `Day ${nextStreak} Check-In`,
            subtitle: `Daily streak bonus • +${pointsEarned} pts`,
            amountPaise: rewardPaise,
            credit: true,
            status: "SUCCESS",
            referenceId: dateKey,
            createdAt: firestore_1.FieldValue.serverTimestamp(),
        });
        tx.set(lbRef, {
            userId: auth.uid,
            displayName: String(user.displayName ?? "Player").slice(0, 60),
            photoUrl: String(user.photoUrl ?? "").slice(0, 500),
            dailyPoints: pointsEarned,
            weeklyPoints: newVerifiedPoints,
            monthlyPoints: newVerifiedPoints,
            allTimePoints: newVerifiedPoints,
            updatedAt: firestore_1.FieldValue.serverTimestamp(),
        }, { merge: true });
        return { dateKey, streakDay: nextStreak, rewardPaise, pointsEarned };
    });
});
const gameRewardSchema = zod_1.z.object({
    sessionId: zod_1.z.string().regex(/^[a-zA-Z0-9_-]{6,64}$/),
    gameId: zod_1.z.enum([
        "tap_challenge",
        "memory_match",
        "number_puzzle",
        "bubble_pop",
        "block_puzzle",
        "color_match",
        "catch_coin",
        "fruit_slice",
    ]),
    score: zod_1.z.number().int().min(0).max(100000),
    level: zod_1.z.number().int().min(1).max(50),
    durationSec: zod_1.z.number().int().min(1).max(600),
});
/**
 * Verifies mini-game score rate on the server and atomically credits the reward.
 * Uses sessionId for duplicate-claim idempotency.
 */
exports.submitGameReward = (0, https_1.onCall)(config_1.CALLABLE_SECURITY_OPTIONS, async (request) => {
    const auth = (0, authGuards_1.requireAuth)(request);
    const parsed = gameRewardSchema.safeParse(request.data);
    if (!parsed.success) {
        throw new https_1.HttpsError("invalid-argument", "Invalid game session payload.");
    }
    const { sessionId, gameId, score, level, durationSec } = parsed.data;
    const dateKey = (0, authGuards_1.todayIstKey)();
    const userRef = firebaseAdmin_1.db.collection("users").doc(auth.uid);
    const sessionRef = userRef.collection("gameSessions").doc(sessionId);
    const configRef = firebaseAdmin_1.db.collection("appConfig").doc("global");
    const lbRef = firebaseAdmin_1.db.collection("leaderboard").doc(auth.uid);
    return firebaseAdmin_1.db.runTransaction(async (tx) => {
        const [userSnap, existingSession, configSnap] = await Promise.all([
            tx.get(userRef),
            tx.get(sessionRef),
            tx.get(configRef),
        ]);
        if (!userSnap.exists) {
            throw new https_1.HttpsError("not-found", "User profile not found.");
        }
        if (existingSession.exists) {
            throw new https_1.HttpsError("already-exists", "Reward already recorded for this game session.");
        }
        const user = userSnap.data() ?? {};
        (0, authGuards_1.assertNotBlocked)(user);
        const config = configSnap.data() ?? {};
        if (config.maintenanceMode === true) {
            throw new https_1.HttpsError("unavailable", "App is temporarily under maintenance.");
        }
        const disabledGames = Array.isArray(config.disabledGames) ? config.disabledGames : [];
        if (disabledGames.includes(gameId)) {
            throw new https_1.HttpsError("failed-precondition", "This game is currently disabled by admin.");
        }
        const multiplier = Number(config.gameRewardMultiplier ?? 1);
        const { rewardPaise, flagReason } = computeGameRewardPaise(gameId, score, durationSec, multiplier);
        const flagged = flagReason !== null;
        const pointsEarned = flagged ? 0 : Math.min(5000, score * 3);
        tx.set(sessionRef, {
            userId: auth.uid,
            gameId,
            score,
            level,
            durationSec,
            rewardPaise,
            pointsEarned,
            flagged,
            ...(flagReason ? { flagReason } : {}),
            createdAt: firestore_1.FieldValue.serverTimestamp(),
        });
        if (!flagged && (rewardPaise > 0 || pointsEarned > 0)) {
            const todayEarningsPaise = user.todayDateKey === dateKey
                ? Number(user.todayEarningsPaise ?? 0) + rewardPaise
                : rewardPaise;
            const newVerifiedPoints = Number(user.verifiedPoints ?? 0) + pointsEarned;
            tx.update(userRef, {
                totalEarningsPaise: Number(user.totalEarningsPaise ?? 0) + rewardPaise,
                availableBalancePaise: Number(user.availableBalancePaise ?? 0) + rewardPaise,
                todayEarningsPaise,
                todayDateKey: dateKey,
                totalGamesPlayed: Number(user.totalGamesPlayed ?? 0) + 1,
                verifiedPoints: newVerifiedPoints,
                updatedAt: firestore_1.FieldValue.serverTimestamp(),
            });
            tx.set(userRef.collection("transactions").doc(`tx_${sessionId}`), {
                userId: auth.uid,
                type: "GAME_REWARD",
                title: gameId.replace(/_/g, " ").replace(/\b\w/g, (c) => c.toUpperCase()),
                subtitle: `Score ${score} • +${pointsEarned} pts`,
                amountPaise: rewardPaise,
                credit: true,
                status: "SUCCESS",
                referenceId: sessionId,
                createdAt: firestore_1.FieldValue.serverTimestamp(),
            });
            tx.set(lbRef, {
                userId: auth.uid,
                displayName: String(user.displayName ?? "Player").slice(0, 60),
                photoUrl: String(user.photoUrl ?? "").slice(0, 500),
                dailyPoints: firestore_1.FieldValue.increment(pointsEarned),
                weeklyPoints: newVerifiedPoints,
                monthlyPoints: newVerifiedPoints,
                allTimePoints: newVerifiedPoints,
                updatedAt: firestore_1.FieldValue.serverTimestamp(),
            }, { merge: true });
        }
        return { sessionId, rewardPaise, pointsEarned, flagged, flagReason };
    });
});
const withdrawalRequestSchema = zod_1.z
    .object({
    idempotencyKey: zod_1.z.string().min(8).max(64).regex(/^[a-zA-Z0-9_-]+$/),
    amountPaise: zod_1.z.number().int().min(1000).max(5000000),
    method: zod_1.z.enum(["UPI", "BANK"]),
    accountHolderName: zod_1.z.string().trim().min(2).max(80),
    upiId: zod_1.z.string().trim().max(100).optional(),
    bankAccountNumber: zod_1.z.string().trim().max(30).optional(),
    bankIfsc: zod_1.z.string().trim().max(20).optional(),
})
    .superRefine((val, ctx) => {
    if (val.method === "UPI") {
        if (!val.upiId || !/^[\w.-]{2,}@[\w]{2,}$/.test(val.upiId)) {
            ctx.addIssue({
                code: "custom",
                message: "Enter a valid UPI ID (e.g. name@okaxis).",
                path: ["upiId"],
            });
        }
    }
    else {
        if (!val.bankAccountNumber || !/^\d{9,18}$/.test(val.bankAccountNumber)) {
            ctx.addIssue({
                code: "custom",
                message: "Enter a valid 9-18 digit bank account number.",
                path: ["bankAccountNumber"],
            });
        }
        if (!val.bankIfsc || !/^[A-Z]{4}0[A-Z0-9]{6}$/i.test(val.bankIfsc)) {
            ctx.addIssue({
                code: "custom",
                message: "Enter a valid 11-character IFSC code.",
                path: ["bankIfsc"],
            });
        }
    }
});
/**
 * Atomically validates KYC, balance, limits, and idempotency, then reserves funds
 * as PENDING. Live RazorpayX dispatch remains safely disabled until enabled.
 */
exports.requestWithdrawal = (0, https_1.onCall)(config_1.CALLABLE_SECURITY_OPTIONS, async (request) => {
    const auth = (0, authGuards_1.requireAuth)(request);
    const parsed = withdrawalRequestSchema.safeParse(request.data);
    if (!parsed.success) {
        throw new https_1.HttpsError("invalid-argument", parsed.error.issues[0]?.message ?? "Invalid withdrawal request.");
    }
    const input = parsed.data;
    const withdrawalId = deterministicId("wd", `${auth.uid}:${input.idempotencyKey}`);
    const userRef = firebaseAdmin_1.db.collection("users").doc(auth.uid);
    const wdRef = firebaseAdmin_1.db.collection("withdrawals").doc(withdrawalId);
    const configRef = firebaseAdmin_1.db.collection("appConfig").doc("global");
    const dayStart = firestore_1.Timestamp.fromDate((0, authGuards_1.istDayStartTimestamp)());
    const result = await firebaseAdmin_1.db.runTransaction(async (tx) => {
        const [userSnap, existingWd, configSnap, todayWdSnap] = await Promise.all([
            tx.get(userRef),
            tx.get(wdRef),
            tx.get(configRef),
            tx.get(firebaseAdmin_1.db
                .collection("withdrawals")
                .where("userId", "==", auth.uid)
                .where("createdAt", ">=", dayStart)),
        ]);
        if (existingWd.exists) {
            const existing = existingWd.data() ?? {};
            return {
                withdrawalId,
                status: String(existing.status ?? "PENDING"),
                providerMode: String(existing.providerMode ?? "SANDBOX_PENDING_BACKEND"),
                duplicate: true,
            };
        }
        if (!userSnap.exists) {
            throw new https_1.HttpsError("not-found", "User profile not found.");
        }
        const user = userSnap.data() ?? {};
        (0, authGuards_1.assertNotBlocked)(user);
        if (user.kycStatus !== "VERIFIED") {
            throw new https_1.HttpsError("failed-precondition", "Complete Aadhaar, PAN & Selfie KYC and await Admin approval before withdrawing.");
        }
        const cfg = configSnap.data() ?? {};
        const minPaise = Number(cfg.minWithdrawalPaise ?? 5000);
        const maxPaise = Number(cfg.maxWithdrawalPaise ?? 500000);
        const dailyLimitPaise = Number(cfg.dailyWithdrawalLimitPaise ?? 1000000);
        if (input.amountPaise < minPaise || input.amountPaise > maxPaise) {
            throw new https_1.HttpsError("invalid-argument", `Withdrawal must be between ₹${(minPaise / 100).toFixed(2)} and ₹${(maxPaise / 100).toFixed(2)}.`);
        }
        const usedTodayPaise = todayWdSnap.docs.reduce((sum, doc) => {
            const s = String(doc.data().status ?? "");
            if (s === "FAILED" || s === "REVERSED")
                return sum;
            return sum + Number(doc.data().amountPaise ?? 0);
        }, 0);
        if (usedTodayPaise + input.amountPaise > dailyLimitPaise) {
            throw new https_1.HttpsError("resource-exhausted", "Daily withdrawal limit exceeded. Please try again tomorrow.");
        }
        const available = Number(user.availableBalancePaise ?? 0);
        const pending = Number(user.pendingBalancePaise ?? 0);
        if (available < input.amountPaise) {
            throw new https_1.HttpsError("failed-precondition", "Insufficient available balance.");
        }
        tx.set(wdRef, {
            userId: auth.uid,
            userDisplayName: String(user.displayName ?? "Player").slice(0, 60),
            amountPaise: input.amountPaise,
            method: input.method,
            ...(input.method === "UPI"
                ? { upiId: input.upiId }
                : {
                    bankAccountNumber: input.bankAccountNumber,
                    bankIfsc: input.bankIfsc?.toUpperCase(),
                }),
            accountHolderName: input.accountHolderName,
            status: "PENDING",
            providerMode: "SANDBOX_PENDING_BACKEND",
            note: "Reserved by Cloud Functions. Awaiting payout verification.",
            createdAt: firestore_1.FieldValue.serverTimestamp(),
            updatedAt: firestore_1.FieldValue.serverTimestamp(),
        });
        tx.update(userRef, {
            availableBalancePaise: available - input.amountPaise,
            pendingBalancePaise: pending + input.amountPaise,
            updatedAt: firestore_1.FieldValue.serverTimestamp(),
        });
        tx.set(userRef.collection("transactions").doc(`tx_${withdrawalId}`), {
            userId: auth.uid,
            type: "WITHDRAWAL_REQUEST",
            title: input.method === "UPI" ? "UPI Withdrawal" : "Bank Withdrawal",
            subtitle: input.method === "UPI"
                ? String(input.upiId ?? "")
                : `IFSC ${String(input.bankIfsc ?? "").toUpperCase()}`,
            amountPaise: input.amountPaise,
            credit: false,
            status: "PENDING",
            referenceId: withdrawalId,
            createdAt: firestore_1.FieldValue.serverTimestamp(),
        });
        return {
            withdrawalId,
            status: "PENDING",
            providerMode: "SANDBOX_PENDING_BACKEND",
            duplicate: false,
        };
    });
    if (!result.duplicate) {
        // Future hook for RazorpayX payout dispatch (safely no-ops while disabled)
        await (0, razorpayxService_1.dispatchPayoutIfEnabled)({
            withdrawalId,
            userId: auth.uid,
            accountHolderName: input.accountHolderName,
            amountPaise: input.amountPaise,
            method: input.method,
            upiId: input.upiId,
            bankAccountNumber: input.bankAccountNumber,
            bankIfsc: input.bankIfsc?.toUpperCase(),
        });
    }
    return result;
});
const adminWithdrawalSchema = zod_1.z.object({
    withdrawalId: zod_1.z.string().regex(/^[a-zA-Z0-9_-]{4,128}$/),
    newStatus: zod_1.z.enum(["PROCESSING", "SUCCESS", "FAILED", "REVERSED"]),
    providerRefId: zod_1.z.string().trim().max(100).default(""),
    note: zod_1.z.string().trim().max(200).default(""),
});
/**
 * Admin-only atomic withdrawal status transition with automatic balance reconciliation
 * on FAILED/REVERSED and immutable audit logging.
 */
exports.adminProcessWithdrawal = (0, https_1.onCall)(config_1.CALLABLE_SECURITY_OPTIONS, async (request) => {
    const admin = await (0, authGuards_1.requireAdmin)(request);
    const parsed = adminWithdrawalSchema.safeParse(request.data);
    if (!parsed.success) {
        throw new https_1.HttpsError("invalid-argument", "Invalid withdrawal update payload.");
    }
    const { withdrawalId, newStatus, providerRefId, note } = parsed.data;
    if (newStatus === "SUCCESS" && providerRefId.length < 4) {
        throw new https_1.HttpsError("invalid-argument", "A verified UTR / payout reference ID is required before marking SUCCESS.");
    }
    const wdRef = firebaseAdmin_1.db.collection("withdrawals").doc(withdrawalId);
    const auditRef = firebaseAdmin_1.db.collection("auditLogs").doc(deterministicId("log", `${withdrawalId}:${newStatus}:${Date.now()}`));
    return firebaseAdmin_1.db.runTransaction(async (tx) => {
        const wdSnap = await tx.get(wdRef);
        if (!wdSnap.exists) {
            throw new https_1.HttpsError("not-found", "Withdrawal request not found.");
        }
        const wd = wdSnap.data() ?? {};
        const currentStatus = String(wd.status ?? "PENDING");
        if (currentStatus === "SUCCESS" || currentStatus === "REVERSED") {
            throw new https_1.HttpsError("failed-precondition", `Withdrawal is already finalized as ${currentStatus}.`);
        }
        const userId = String(wd.userId ?? "");
        const amountPaise = Number(wd.amountPaise ?? 0);
        const userRef = firebaseAdmin_1.db.collection("users").doc(userId);
        const userSnap = await tx.get(userRef);
        const user = userSnap.data() ?? {};
        const currentAvailable = Number(user.availableBalancePaise ?? 0);
        const currentPending = Number(user.pendingBalancePaise ?? 0);
        const currentWithdrawn = Number(user.withdrawnTotalPaise ?? 0);
        tx.update(wdRef, {
            status: newStatus,
            providerRefId,
            note,
            updatedAt: firestore_1.FieldValue.serverTimestamp(),
        });
        if (newStatus === "FAILED" || newStatus === "REVERSED") {
            tx.update(userRef, {
                pendingBalancePaise: Math.max(0, currentPending - amountPaise),
                availableBalancePaise: currentAvailable + amountPaise,
                updatedAt: firestore_1.FieldValue.serverTimestamp(),
            });
            tx.set(userRef.collection("transactions").doc(`rev_${withdrawalId}`), {
                userId,
                type: "WITHDRAWAL_REVERSAL",
                title: `Withdrawal ${newStatus}`,
                subtitle: note || "Balance restored to wallet",
                amountPaise,
                credit: true,
                status: newStatus,
                referenceId: withdrawalId,
                createdAt: firestore_1.FieldValue.serverTimestamp(),
            });
        }
        else if (newStatus === "SUCCESS") {
            tx.update(userRef, {
                pendingBalancePaise: Math.max(0, currentPending - amountPaise),
                withdrawnTotalPaise: currentWithdrawn + amountPaise,
                updatedAt: firestore_1.FieldValue.serverTimestamp(),
            });
        }
        tx.set(auditRef, {
            adminUid: admin.uid,
            action: `WITHDRAWAL_${newStatus}`,
            targetId: withdrawalId,
            details: `Ref=${providerRefId} Amount=${amountPaise}`,
            createdAt: firestore_1.FieldValue.serverTimestamp(),
        });
        return { withdrawalId, status: newStatus };
    });
});
const adminKycSchema = zod_1.z.object({
    targetUserId: zod_1.z.string().regex(/^[a-zA-Z0-9_-]{4,128}$/),
    status: zod_1.z.enum(["VERIFIED", "REJECTED", "PENDING"]),
    rejectionReason: zod_1.z.string().trim().max(160).default(""),
});
/**
 * Admin-only KYC review endpoint (approval or rejection with reason & audit log).
 */
exports.adminReviewKyc = (0, https_1.onCall)(config_1.CALLABLE_SECURITY_OPTIONS, async (request) => {
    const admin = await (0, authGuards_1.requireAdmin)(request);
    const parsed = adminKycSchema.safeParse(request.data);
    if (!parsed.success) {
        throw new https_1.HttpsError("invalid-argument", "Invalid KYC review payload.");
    }
    const { targetUserId, status, rejectionReason } = parsed.data;
    const userRef = firebaseAdmin_1.db.collection("users").doc(targetUserId);
    const notifRef = userRef.collection("notifications").doc(deterministicId("nt", `${targetUserId}:${status}:${Date.now()}`));
    const auditRef = firebaseAdmin_1.db.collection("auditLogs").doc(deterministicId("log", `kyc:${targetUserId}:${status}:${Date.now()}`));
    const batch = firebaseAdmin_1.db.batch();
    batch.update(userRef, {
        kycStatus: status,
        kycRejectionReason: status === "REJECTED" ? rejectionReason : "",
        updatedAt: firestore_1.FieldValue.serverTimestamp(),
    });
    batch.set(notifRef, {
        userId: targetUserId,
        title: status === "VERIFIED" ? "KYC Verified (Success)!" : `KYC Update: ${status}`,
        body: status === "VERIFIED"
            ? "Your identity is approved. Withdrawals are now unlocked."
            : rejectionReason || "Please re-submit clear Aadhaar, PAN & selfie documents.",
        category: "ANNOUNCEMENT",
        readFlag: false,
        createdAt: firestore_1.FieldValue.serverTimestamp(),
    });
    batch.set(auditRef, {
        adminUid: admin.uid,
        action: `KYC_${status}`,
        targetId: targetUserId,
        details: `Set kycStatus=${status} ${rejectionReason.slice(0, 80)}`,
        createdAt: firestore_1.FieldValue.serverTimestamp(),
    });
    await batch.commit();
    return { targetUserId, status };
});
//# sourceMappingURL=walletFunctions.js.map