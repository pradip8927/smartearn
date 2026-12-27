const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Aarav Sen",
    email: "aarav@example.com",
    userCode: "SE-123456",
    referralCode: "SMART123",
    kycStatus: "PENDING",
    totalEarningsPaise: 0,
    availableBalancePaise: 0,
    pendingBalancePaise: 0,
    withdrawnTotalPaise: 0,
    totalGamesPlayed: 0,
    todayEarningsPaise: 0,
    todayDateKey: "2026-12-25",
    checkInStreak: 0,
    verifiedPoints: 0,
    referralCount: 0,
    referralEarningsPaise: 0,
    blocked: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write user profiles or withdrawals", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("withdrawals").get());
  await assertFails(unauth.collection("leaderboard").get());
});

test("User profile create enforces zero initial balances, valid schema, and PII isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "aarav@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Reject inflated initial balance
  await assertFails(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, { availableBalancePaise: 50000 })));
  // Reject @DocumentId `id` field
  await assertFails(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, { id: ALICE_UID })));
  // Reject future timestamp
  await assertFails(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })));

  // Valid create succeeds
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Cross-user read & write denied (PII isolation)
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 1000) }));

  // Owner cannot self-verify KYC to VERIFIED or unblock self
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ kycStatus: "VERIFIED", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ blocked: true, updatedAt: new Date(Date.now() - 1000) }));

  // Owner can submit KYC details + masked Aadhaar/PAN/selfie metadata
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({
    upiId: "aarav@okaxis",
    upiHolderName: "Aarav Sen",
    aadhaarLast4: "4321",
    aadhaarUploaded: true,
    panMasked: "ABCDE****F",
    panUploaded: true,
    faceCaptured: true,
    kycStatus: "SUBMITTED",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Owner still cannot set kycRejectionReason or self-approve to VERIFIED
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    kycStatus: "VERIFIED",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    kycRejectionReason: "spoof",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Verified admin can approve KYC to VERIFIED
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: "pradipdas04112003@gmail.com", email_verified: true }).firestore();
  await assertSucceeds(admin.collection("users").doc(ALICE_UID).update({
    kycStatus: "VERIFIED",
    kycRejectionReason: "",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Bounded reward update succeeds; huge jump fails
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({
    totalEarningsPaise: 200,
    availableBalancePaise: 200,
    todayEarningsPaise: 200,
    totalGamesPlayed: 1,
    verifiedPoints: 120,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    totalEarningsPaise: 500000,
    availableBalancePaise: 500000,
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Game sessions, check-ins, and transactions enforce ownership and duplicate guards", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("gameSessions").doc("sess_1").set({
    userId: ALICE_UID,
    gameId: "tap_challenge",
    score: 52,
    level: 1,
    durationSec: 10,
    rewardPaise: 150,
    pointsEarned: 156,
    flagged: false,
    createdAt: now,
  }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("gameSessions").get());

  // Check-in keyed by dateKey prevents duplicates
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("checkIns").doc("2026-12-25").set({
    userId: ALICE_UID,
    dateKey: "2026-12-25",
    streakDay: 1,
    rewardPaise: 100,
    pointsEarned: 50,
    createdAt: now,
  }));
  await assertFails(alice.collection("users").doc(ALICE_UID).collection("checkIns").doc("2026-12-25").set({
    userId: ALICE_UID,
    dateKey: "2026-12-25",
    streakDay: 1,
    rewardPaise: 100,
    pointsEarned: 50,
    createdAt: now,
  }));

  // Transaction cannot fake ADMIN_ADJUSTMENT or SUCCESS withdrawal
  await assertFails(alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set({
    userId: ALICE_UID,
    type: "ADMIN_ADJUSTMENT",
    title: "Fake Credit",
    amountPaise: 10000,
    credit: true,
    status: "SUCCESS",
    referenceId: "ref_1",
    createdAt: now,
  }));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
    userId: ALICE_UID,
    type: "GAME_REWARD",
    title: "Tap Challenge",
    subtitle: "Score 52",
    amountPaise: 150,
    credit: true,
    status: "SUCCESS",
    referenceId: "sess_1",
    createdAt: now,
  }));
});

test("Withdrawals enforce PENDING status, owner filtering, and admin approval", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "aarav@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: "pradipdas04112003@gmail.com", email_verified: true }).firestore();
  const spoofAdmin = testEnv.authenticatedContext(BOB_UID, { email: "pradipdas04112003@gmail.com", email_verified: false }).firestore();
  const now = new Date(Date.now() - 1000);

  // User cannot create SUCCESS withdrawal
  await assertFails(alice.collection("withdrawals").doc("wd_bad").set({
    userId: ALICE_UID,
    userDisplayName: "Aarav Sen",
    amountPaise: 5000,
    method: "UPI",
    upiId: "aarav@okaxis",
    accountHolderName: "Aarav Sen",
    status: "SUCCESS",
    providerMode: "SANDBOX_PENDING_BACKEND",
    createdAt: now,
    updatedAt: now,
  }));

  // Valid PENDING withdrawal succeeds
  await assertSucceeds(alice.collection("withdrawals").doc("wd_1").set({
    userId: ALICE_UID,
    userDisplayName: "Aarav Sen",
    amountPaise: 5000,
    method: "UPI",
    upiId: "aarav@okaxis",
    accountHolderName: "Aarav Sen",
    status: "PENDING",
    providerMode: "SANDBOX_PENDING_BACKEND",
    createdAt: now,
    updatedAt: now,
  }));

  // Owner filtered query succeeds; unfiltered query fails for non-admin
  await assertSucceeds(alice.collection("withdrawals").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collection("withdrawals").get());
  await assertFails(bob.collection("withdrawals").doc("wd_1").get());

  // Unverified email spoof CANNOT act as admin
  await assertFails(spoofAdmin.collection("withdrawals").get());

  // Verified admin can list and update withdrawal status
  await assertSucceeds(admin.collection("withdrawals").get());
  await assertSucceeds(admin.collection("withdrawals").doc("wd_1").update({
    status: "PROCESSING",
    providerRefId: "rzpx_test_123",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Leaderboard, tasks, and appConfig enforce role-based access", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "aarav@example.com", email_verified: true }).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: "pradipdas04112003@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(alice.collection("leaderboard").doc(ALICE_UID).set({
    userId: ALICE_UID,
    displayName: "Aarav Sen",
    dailyPoints: 100,
    weeklyPoints: 100,
    monthlyPoints: 100,
    allTimePoints: 100,
    updatedAt: now,
  }));
  await assertSucceeds(alice.collection("leaderboard").get());

  // Non-admin cannot create task or mutate appConfig
  await assertFails(alice.collection("tasks").doc("task_1").set({
    title: "Evil Task",
    description: "Desc",
    category: "ENGAGEMENT",
    rewardPaise: 500,
    deadlineLabel: "7 days",
    active: true,
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(admin.collection("tasks").doc("task_1").set({
    title: "Complete Profile KYC",
    titleBn: "প্রোফাইল কেওয়াইসি সম্পূর্ণ করুন",
    description: "Verify your mobile and payout method inside Smart Earn.",
    descriptionBn: "স্মার্ট আর্ন-এ আপনার মোবাইল ও পেআউট তথ্য যাচাই করুন।",
    category: "ENGAGEMENT",
    rewardPaise: 500,
    deadlineLabel: "Ongoing",
    active: true,
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(alice.collection("tasks").get());

  await assertSucceeds(admin.collection("appConfig").doc("global").set({
    minWithdrawalPaise: 5000,
    maxWithdrawalPaise: 500000,
    dailyWithdrawalLimitPaise: 1000000,
    referralRewardPaise: 500,
    maintenanceMode: false,
    payoutMode: "MANUAL",
    disabledGames: [],
    gameRewardMultiplier: 1,
    announcement: "Welcome to Smart Earn!",
    updatedAt: now,
  }));
  await assertSucceeds(alice.collection("appConfig").doc("global").get());
  await assertFails(alice.collection("appConfig").doc("global").update({ referralRewardPaise: 5000, updatedAt: now }));
});
