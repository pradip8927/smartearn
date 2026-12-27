package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SmartEarnRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val err = firestoreError ?: (error as? Exception)
        if (err != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(err, op, path)
        }
    }

    // --- PROFILE ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String,
        photoUrl: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = db.collection("users").document(userId)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val shortCode = userId.take(6).uppercase()
            val cleanName = displayName.ifBlank { email.substringBefore("@").ifBlank { "Player" } }.take(60)
            val payload = mutableMapOf<String, Any>(
                "userId" to userId,
                "displayName" to cleanName,
                "email" to email.take(120),
                "userCode" to "SE-$shortCode",
                "referralCode" to "SM$shortCode",
                "kycStatus" to "PENDING",
                "totalEarningsPaise" to 0L,
                "availableBalancePaise" to 0L,
                "pendingBalancePaise" to 0L,
                "withdrawnTotalPaise" to 0L,
                "totalGamesPlayed" to 0L,
                "todayEarningsPaise" to 0L,
                "todayDateKey" to SmartEarnFormat.todayKey(),
                "checkInStreak" to 0L,
                "verifiedPoints" to 0L,
                "referralCount" to 0L,
                "referralEarningsPaise" to 0L,
                "blocked" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl.isNotBlank()) payload["photoUrl"] = photoUrl.take(500)
            docRef.set(payload).await()

            val lbPayload = mutableMapOf<String, Any>(
                "userId" to userId,
                "displayName" to cleanName,
                "dailyPoints" to 0L,
                "weeklyPoints" to 0L,
                "monthlyPoints" to 0L,
                "allTimePoints" to 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl.isNotBlank()) lbPayload["photoUrl"] = photoUrl.take(500)
            db.collection("leaderboard").document(userId).set(lbPayload).await()

            addNotificationInternal(
                userId = userId,
                title = "Welcome to Smart Earn!",
                body = "Claim your Day 1 check-in bonus and try any of our 8 skill mini-games.",
                category = "ANNOUNCEMENT"
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId")
        Result.failure(e)
    }

    suspend fun updateProfileAndKyc(
        userId: String,
        displayName: String,
        mobileNumber: String,
        mobileVerified: Boolean,
        upiId: String,
        upiHolderName: String,
        bankHolderName: String,
        bankAccountNumber: String,
        bankIfsc: String,
        submitKyc: Boolean
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val updates = mutableMapOf<String, Any>(
            "displayName" to displayName.trim().ifBlank { "Player" }.take(60),
            "mobileNumber" to mobileNumber.trim().take(20),
            "mobileVerified" to mobileVerified,
            "upiId" to upiId.trim().take(100),
            "upiHolderName" to upiHolderName.trim().take(80),
            "bankHolderName" to bankHolderName.trim().take(80),
            "bankAccountNumber" to bankAccountNumber.trim().take(30),
            "bankIfsc" to bankIfsc.trim().uppercase().take(20),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (submitKyc) {
            updates["kycStatus"] = "SUBMITTED"
        }
        db.collection("users").document(userId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
        Result.failure(e)
    }

    suspend fun submitKycDocuments(
        userId: String,
        aadhaarNumber: String,
        panNumber: String,
        aadhaarUploaded: Boolean,
        panUploaded: Boolean,
        faceCaptured: Boolean
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val cleanAadhaar = aadhaarNumber.filter(Char::isDigit)
        val cleanPan = panNumber.trim().uppercase()
        require(cleanAadhaar.length == 12) { "Aadhaar must be 12 digits." }
        require(Regex("^[A-Z]{5}[0-9]{4}[A-Z]$").matches(cleanPan)) { "Enter a valid 10-character PAN." }
        require(aadhaarUploaded && panUploaded && faceCaptured) { "Upload Aadhaar, PAN, and live selfie." }

        val maskedPan = "${cleanPan.take(5)}****${cleanPan.takeLast(1)}"
        val last4 = cleanAadhaar.takeLast(4)

        db.collection("users").document(userId).update(
            mapOf(
                "aadhaarLast4" to last4,
                "aadhaarUploaded" to true,
                "panMasked" to maskedPan,
                "panUploaded" to true,
                "faceCaptured" to true,
                "kycStatus" to "SUBMITTED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        addNotificationInternal(
            userId = userId,
            title = "KYC Submitted for Review",
            body = "Aadhaar (XXXX-$last4), PAN ($maskedPan), and selfie received. Awaiting Admin approval.",
            category = "ANNOUNCEMENT"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
        Result.failure(e)
    }

    suspend fun applyReferralCode(
        userId: String,
        ownReferralCode: String,
        enteredCode: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val normalized = enteredCode.trim().uppercase()
        require(normalized.length in 4..20) { "Enter a valid referral code (4-20 characters)." }
        require(normalized != ownReferralCode.uppercase()) { "Self-referral is not permitted." }

        val userRef = db.collection("users").document(userId)
        val refDoc = userRef.collection("referrals").document("applied_$normalized")
        val batch = db.batch()
        batch.update(
            userRef,
            mapOf(
                "referredByCode" to normalized,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            refDoc,
            mapOf(
                "userId" to userId,
                "referredCode" to normalized,
                "referredName" to "Pending verification",
                "status" to "PENDING",
                "rewardPaise" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        addNotificationInternal(
            userId,
            "Referral Code Submitted",
            "Code $normalized has been recorded and awaits anti-fraud verification.",
            "REFERRAL"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
        Result.failure(e)
    }

    // --- STREAMS ---

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeGameSessions(userId: String): Flow<List<GameSession>> = flow {
        val path = "users/$userId/gameSessions"
        emitAll(
            db.collection("users").document(userId).collection("gameSessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(GameSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeCheckIns(userId: String): Flow<List<CheckInRecord>> = flow {
        val path = "users/$userId/checkIns"
        emitAll(
            db.collection("users").document(userId).collection("checkIns")
                .snapshots()
                .map { snap -> snap.toObjects(CheckInRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeTaskClaims(userId: String): Flow<List<TaskClaim>> = flow {
        val path = "users/$userId/taskClaims"
        emitAll(
            db.collection("users").document(userId).collection("taskClaims")
                .snapshots()
                .map { snap -> snap.toObjects(TaskClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<UserNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap -> snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeReferrals(userId: String): Flow<List<ReferralRecord>> = flow {
        val path = "users/$userId/referrals"
        emitAll(
            db.collection("users").document(userId).collection("referrals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, null)
                    throw error
                }
        )
    }

    fun observeTasks(): Flow<List<TaskDefinition>> = flow {
        val path = "tasks"
        emitAll(
            db.collection("tasks")
                .snapshots()
                .map { snap -> snap.toObjects(TaskDefinition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, null)
                    throw error
                }
        )
    }

    fun observeAppConfig(): Flow<AppConfig> = flow {
        val path = "appConfig/global"
        emitAll(
            db.collection("appConfig").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppConfig()
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, null)
                    throw error
                }
        )
    }

    // --- GAME & CHECK-IN REWARDS ---

    suspend fun recordGameSession(
        userId: String,
        profile: UserProfile,
        game: MiniGameType,
        score: Int,
        level: Int,
        durationSec: Int,
        multiplier: Long
    ): Result<GameSession> = try {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val (rewardPaise, flagReason) = SmartEarnFormat.computeRewardPaise(game, score, durationSec, multiplier)
        val flagged = flagReason != null
        val pointsEarned = if (flagged) 0L else (score.coerceAtLeast(0).toLong() * 3L).coerceAtMost(5000L)
        val today = SmartEarnFormat.todayKey()
        val newTodayEarnings = if (profile.todayDateKey == today) {
            profile.todayEarningsPaise + rewardPaise
        } else {
            rewardPaise
        }

        val sessionId = "gs_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val userRef = db.collection("users").document(userId)
        val sessionRef = userRef.collection("gameSessions").document(sessionId)

        val sessionPayload = mutableMapOf<String, Any>(
            "userId" to userId,
            "gameId" to game.id,
            "score" to score.toLong().coerceIn(0L, 100000L),
            "level" to level.toLong().coerceIn(1L, 50L),
            "durationSec" to durationSec.toLong().coerceIn(1L, 600L),
            "rewardPaise" to rewardPaise.coerceIn(0L, 500L),
            "pointsEarned" to pointsEarned,
            "flagged" to flagged,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (!flagReason.isNullOrBlank()) sessionPayload["flagReason"] = flagReason.take(160)

        val batch = db.batch()
        batch.set(sessionRef, sessionPayload)

        if (!flagged && (rewardPaise > 0L || pointsEarned > 0L)) {
            batch.update(
                userRef,
                mapOf(
                    "totalEarningsPaise" to (profile.totalEarningsPaise + rewardPaise),
                    "availableBalancePaise" to (profile.availableBalancePaise + rewardPaise),
                    "todayEarningsPaise" to newTodayEarnings,
                    "todayDateKey" to today,
                    "totalGamesPlayed" to (profile.totalGamesPlayed + 1L),
                    "verifiedPoints" to (profile.verifiedPoints + pointsEarned),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            batch.set(
                userRef.collection("transactions").document(txId),
                mapOf(
                    "userId" to userId,
                    "type" to "GAME_REWARD",
                    "title" to game.titleEn,
                    "subtitle" to "Score $score • Lv $level • +$pointsEarned pts",
                    "amountPaise" to rewardPaise,
                    "credit" to true,
                    "status" to "SUCCESS",
                    "referenceId" to sessionId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val lbRef = db.collection("leaderboard").document(userId)
            val newTotal = profile.verifiedPoints + pointsEarned
            val lbMap = mutableMapOf<String, Any>(
                "userId" to userId,
                "displayName" to profile.displayName.ifBlank { "Player" }.take(60),
                "dailyPoints" to pointsEarned.coerceAtMost(1000000L),
                "weeklyPoints" to newTotal,
                "monthlyPoints" to newTotal,
                "allTimePoints" to newTotal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profile.photoUrl.isNotBlank()) lbMap["photoUrl"] = profile.photoUrl.take(500)
            batch.set(lbRef, lbMap)
        }
        batch.commit().await()

        if (!flagged && rewardPaise > 0L) {
            addNotificationInternal(
                userId,
                "Game Reward Credited",
                "${game.titleEn}: Score $score earned ${SmartEarnFormat.formatInr(rewardPaise)} (+$pointsEarned pts).",
                "GAME"
            )
        }

        Result.success(
            GameSession(
                id = sessionId,
                userId = userId,
                gameId = game.id,
                score = score.toLong(),
                level = level.toLong(),
                durationSec = durationSec.toLong(),
                rewardPaise = rewardPaise,
                pointsEarned = pointsEarned,
                flagged = flagged,
                flagReason = flagReason.orEmpty()
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId/gameSessions")
        Result.failure(e)
    }

    suspend fun claimDailyCheckIn(
        userId: String,
        profile: UserProfile
    ): Result<Long> = try {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val today = SmartEarnFormat.todayKey()
        check(profile.lastCheckInDate != today) { "Daily check-in already claimed today." }

        val nextStreak = if (profile.checkInStreak in 1..6) profile.checkInStreak + 1L else 1L
        val rewardPaise = SmartEarnFormat.checkInRewardsPaise[(nextStreak.toInt() - 1).coerceIn(0, 6)]
        val pointsEarned = 50L * nextStreak
        val newTodayEarnings = if (profile.todayDateKey == today) {
            profile.todayEarningsPaise + rewardPaise
        } else {
            rewardPaise
        }

        val userRef = db.collection("users").document(userId)
        val checkInRef = userRef.collection("checkIns").document(today)
        val txId = "chk_${today.replace("-", "")}"

        val batch = db.batch()
        batch.set(
            checkInRef,
            mapOf(
                "userId" to userId,
                "dateKey" to today,
                "streakDay" to nextStreak,
                "rewardPaise" to rewardPaise,
                "pointsEarned" to pointsEarned,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            userRef,
            mapOf(
                "totalEarningsPaise" to (profile.totalEarningsPaise + rewardPaise),
                "availableBalancePaise" to (profile.availableBalancePaise + rewardPaise),
                "todayEarningsPaise" to newTodayEarnings,
                "todayDateKey" to today,
                "checkInStreak" to nextStreak,
                "lastCheckInDate" to today,
                "verifiedPoints" to (profile.verifiedPoints + pointsEarned),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            userRef.collection("transactions").document(txId),
            mapOf(
                "userId" to userId,
                "type" to "CHECK_IN",
                "title" to "Day $nextStreak Check-In",
                "subtitle" to "Daily streak bonus • +$pointsEarned pts",
                "amountPaise" to rewardPaise,
                "credit" to true,
                "status" to "SUCCESS",
                "referenceId" to today,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        val lbRef = db.collection("leaderboard").document(userId)
        val newTotal = profile.verifiedPoints + pointsEarned
        val lbMap = mutableMapOf<String, Any>(
            "userId" to userId,
            "displayName" to profile.displayName.ifBlank { "Player" }.take(60),
            "dailyPoints" to pointsEarned,
            "weeklyPoints" to newTotal,
            "monthlyPoints" to newTotal,
            "allTimePoints" to newTotal,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (profile.photoUrl.isNotBlank()) lbMap["photoUrl"] = profile.photoUrl.take(500)
        batch.set(lbRef, lbMap)

        batch.commit().await()
        addNotificationInternal(
            userId,
            "Day $nextStreak Bonus Claimed!",
            "You earned ${SmartEarnFormat.formatInr(rewardPaise)} from your daily check-in.",
            "DAILY"
        )
        Result.success(rewardPaise)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId/checkIns")
        Result.failure(e)
    }

    // --- WITHDRAWAL REQUEST ---

    suspend fun requestWithdrawal(
        userId: String,
        profile: UserProfile,
        config: AppConfig,
        amountPaise: Long,
        method: String,
        holderName: String,
        upiId: String,
        bankAccount: String,
        bankIfsc: String
    ): Result<String> = try {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        require(!profile.blocked) { "Account is restricted. Contact support." }
        require(profile.kycStatus == "VERIFIED") {
            "Complete KYC verification (Aadhaar, PAN & Selfie) and wait for Admin approval before withdrawing."
        }
        require(amountPaise >= config.minWithdrawalPaise) {
            "Minimum withdrawal is ${SmartEarnFormat.formatInr(config.minWithdrawalPaise)}"
        }
        require(amountPaise <= config.maxWithdrawalPaise) {
            "Maximum withdrawal is ${SmartEarnFormat.formatInr(config.maxWithdrawalPaise)}"
        }
        require(amountPaise <= profile.availableBalancePaise) {
            "Insufficient available balance."
        }
        require(holderName.trim().length >= 2) { "Enter account holder name." }
        if (method == "UPI") {
            require(upiId.contains("@") && upiId.trim().length >= 5) { "Enter a valid UPI ID (e.g. name@okaxis)." }
        } else {
            require(bankAccount.trim().length >= 9) { "Enter a valid bank account number." }
            require(bankIfsc.trim().length == 11) { "IFSC code must be 11 characters." }
        }

        val withdrawalId = "wd_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val userRef = db.collection("users").document(userId)
        val wdRef = db.collection("withdrawals").document(withdrawalId)

        val wdPayload = mutableMapOf<String, Any>(
            "userId" to userId,
            "userDisplayName" to profile.displayName.ifBlank { "Player" }.take(60),
            "amountPaise" to amountPaise,
            "method" to method,
            "accountHolderName" to holderName.trim().take(80),
            "status" to "PENDING",
            "providerMode" to "SANDBOX_PENDING_BACKEND",
            "note" to "Reserved in wallet. Awaiting payout provider/admin verification.",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (method == "UPI") {
            wdPayload["upiId"] = upiId.trim().take(100)
        } else {
            wdPayload["bankAccountNumber"] = bankAccount.trim().take(30)
            wdPayload["bankIfsc"] = bankIfsc.trim().uppercase().take(20)
        }

        val batch = db.batch()
        batch.set(wdRef, wdPayload)
        batch.update(
            userRef,
            mapOf(
                "availableBalancePaise" to (profile.availableBalancePaise - amountPaise),
                "pendingBalancePaise" to (profile.pendingBalancePaise + amountPaise),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            userRef.collection("transactions").document("tx_$withdrawalId"),
            mapOf(
                "userId" to userId,
                "type" to "WITHDRAWAL_REQUEST",
                "title" to if (method == "UPI") "UPI Withdrawal" else "Bank Withdrawal",
                "subtitle" to if (method == "UPI") upiId.trim() else "IFSC ${bankIfsc.trim().uppercase()}",
                "amountPaise" to amountPaise,
                "credit" to false,
                "status" to "PENDING",
                "referenceId" to withdrawalId,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()

        addNotificationInternal(
            userId,
            "Withdrawal Request Submitted",
            "${SmartEarnFormat.formatInr(amountPaise)} via $method is PENDING verification.",
            "WITHDRAWAL"
        )
        Result.success(withdrawalId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "withdrawals")
        Result.failure(e)
    }

    // --- TASKS & NOTIFICATIONS ---

    suspend fun submitTaskClaim(
        userId: String,
        task: TaskDefinition,
        proofText: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        require(task.id.isNotBlank()) { "Invalid task" }
        require(proofText.trim().length >= 3) { "Provide short verification details." }

        val userRef = db.collection("users").document(userId)
        val batch = db.batch()
        batch.set(
            userRef.collection("taskClaims").document(task.id),
            mapOf(
                "userId" to userId,
                "taskId" to task.id,
                "taskTitle" to task.title.take(100),
                "rewardPaise" to task.rewardPaise.coerceIn(0L, 5000L),
                "proofText" to proofText.trim().take(300),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            userRef.collection("transactions").document("tx_task_${task.id}"),
            mapOf(
                "userId" to userId,
                "type" to "TASK_REWARD",
                "title" to task.title.take(100),
                "subtitle" to "Awaiting verification",
                "amountPaise" to task.rewardPaise.coerceIn(0L, 5000L),
                "credit" to true,
                "status" to "PENDING",
                "referenceId" to task.id,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId/taskClaims/${task.id}")
        Result.failure(e)
    }

    suspend fun markNotificationRead(userId: String, notifId: String): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId)
        db.collection("users").document(userId).collection("notifications").document(notifId)
            .update(mapOf("readFlag" to true)).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId/notifications/$notifId")
        Result.failure(e)
    }

    suspend fun deleteAccountData(userId: String): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId)
        db.collection("leaderboard").document(userId).delete().await()
        db.collection("users").document(userId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$userId")
        Result.failure(e)
    }

    private suspend fun addNotificationInternal(
        userId: String,
        title: String,
        body: String,
        category: String
    ) {
        try {
            val id = "nt_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            db.collection("users").document(userId).collection("notifications").document(id)
                .set(
                    mapOf(
                        "userId" to userId,
                        "title" to title.take(100),
                        "body" to body.take(300),
                        "category" to category,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (_: Exception) {
            // Non-fatal notification write
        }
    }

    // --- ADMIN OPERATIONS (Role-gated in firestore.rules) ---

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        emitAll(
            db.collection("users").limit(100).snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, "users", null)
                    throw error
                }
        )
    }

    fun observeAllWithdrawalsAdmin(): Flow<List<WithdrawalRequest>> = flow {
        emitAll(
            db.collection("withdrawals").limit(100).snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, "withdrawals", null)
                    throw error
                }
        )
    }

    fun observeAuditLogsAdmin(): Flow<List<AuditLog>> = flow {
        emitAll(
            db.collection("auditLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, "auditLogs", null)
                    throw error
                }
        )
    }

    suspend fun adminSetUserBlocked(targetUserId: String, blocked: Boolean): Result<Unit> = try {
        val adminUid = requireUserId()
        val batch = db.batch()
        batch.update(
            db.collection("users").document(targetUserId),
            mapOf("blocked" to blocked, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.set(
            db.collection("auditLogs").document("log_${UUID.randomUUID().toString().replace("-", "").take(12)}"),
            mapOf(
                "adminUid" to adminUid,
                "action" to if (blocked) "BLOCK_USER" else "UNBLOCK_USER",
                "targetId" to targetUserId,
                "details" to "Updated blocked=$blocked",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
        Result.failure(e)
    }

    suspend fun adminVerifyUserKyc(
        targetUserId: String,
        status: String,
        rejectionReason: String = ""
    ): Result<Unit> = try {
        val adminUid = requireUserId()
        val batch = db.batch()
        batch.update(
            db.collection("users").document(targetUserId),
            mapOf(
                "kycStatus" to status,
                "kycRejectionReason" to rejectionReason.trim().take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("auditLogs").document("log_${UUID.randomUUID().toString().replace("-", "").take(12)}"),
            mapOf(
                "adminUid" to adminUid,
                "action" to "KYC_$status",
                "targetId" to targetUserId,
                "details" to "Set kycStatus=$status ${rejectionReason.take(80)}",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        addNotificationInternal(
            targetUserId,
            if (status == "VERIFIED") "KYC Verified (Success)!" else "KYC Update: $status",
            if (status == "VERIFIED") "Your identity is approved. Withdrawals are now unlocked."
            else rejectionReason.ifBlank { "Please re-submit clear Aadhaar, PAN & selfie documents." },
            "ANNOUNCEMENT"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
        Result.failure(e)
    }

    suspend fun adminUpdateWithdrawal(
        request: WithdrawalRequest,
        newStatus: String,
        providerRef: String,
        note: String
    ): Result<Unit> = try {
        val adminUid = requireUserId()
        val userRef = db.collection("users").document(request.userId)
        val userSnap = userRef.get().await()
        val currentAvailable = userSnap.getLong("availableBalancePaise") ?: 0L
        val currentPending = userSnap.getLong("pendingBalancePaise") ?: 0L
        val currentWithdrawn = userSnap.getLong("withdrawnTotalPaise") ?: 0L

        val batch = db.batch()
        batch.update(
            db.collection("withdrawals").document(request.id),
            mapOf(
                "status" to newStatus,
                "providerRefId" to providerRef.trim().take(100),
                "note" to note.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        if (newStatus == "FAILED" || newStatus == "REVERSED") {
            batch.update(
                userRef,
                mapOf(
                    "pendingBalancePaise" to (currentPending - request.amountPaise).coerceAtLeast(0L),
                    "availableBalancePaise" to (currentAvailable + request.amountPaise),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("transactions").document("rev_${request.id}"),
                mapOf(
                    "userId" to request.userId,
                    "type" to "WITHDRAWAL_REVERSAL",
                    "title" to "Withdrawal $newStatus",
                    "subtitle" to note.ifBlank { "Balance restored to wallet" }.take(160),
                    "amountPaise" to request.amountPaise,
                    "credit" to true,
                    "status" to newStatus,
                    "referenceId" to request.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        } else if (newStatus == "SUCCESS") {
            batch.update(
                userRef,
                mapOf(
                    "pendingBalancePaise" to (currentPending - request.amountPaise).coerceAtLeast(0L),
                    "withdrawnTotalPaise" to (currentWithdrawn + request.amountPaise),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.set(
            db.collection("auditLogs").document("log_${UUID.randomUUID().toString().replace("-", "").take(12)}"),
            mapOf(
                "adminUid" to adminUid,
                "action" to "WITHDRAWAL_$newStatus",
                "targetId" to request.id,
                "details" to "Ref=$providerRef Amount=${request.amountPaise}",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "withdrawals/${request.id}")
        Result.failure(e)
    }

    suspend fun adminSaveAppConfig(config: AppConfig): Result<Unit> = try {
        val adminUid = requireUserId()
        val batch = db.batch()
        batch.set(
            db.collection("appConfig").document("global"),
            mapOf(
                "minWithdrawalPaise" to config.minWithdrawalPaise,
                "maxWithdrawalPaise" to config.maxWithdrawalPaise,
                "dailyWithdrawalLimitPaise" to config.dailyWithdrawalLimitPaise,
                "referralRewardPaise" to config.referralRewardPaise,
                "maintenanceMode" to config.maintenanceMode,
                "payoutMode" to config.payoutMode,
                "disabledGames" to config.disabledGames.take(20),
                "gameRewardMultiplier" to config.gameRewardMultiplier.coerceIn(1L, 5L),
                "announcement" to config.announcement.take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("auditLogs").document("log_${UUID.randomUUID().toString().replace("-", "").take(12)}"),
            mapOf(
                "adminUid" to adminUid,
                "action" to "UPDATE_CONFIG",
                "targetId" to "global",
                "details" to "Multiplier=${config.gameRewardMultiplier}x Maint=${config.maintenanceMode}",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "appConfig/global")
        Result.failure(e)
    }

    suspend fun adminCreateTask(
        title: String,
        titleBn: String,
        description: String,
        descriptionBn: String,
        category: String,
        rewardPaise: Long,
        deadlineLabel: String
    ): Result<Unit> = try {
        val adminUid = requireUserId()
        val taskId = "task_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val batch = db.batch()
        batch.set(
            db.collection("tasks").document(taskId),
            mapOf(
                "title" to title.trim().take(100),
                "titleBn" to titleBn.trim().take(100),
                "description" to description.trim().take(300),
                "descriptionBn" to descriptionBn.trim().take(300),
                "category" to category,
                "rewardPaise" to rewardPaise.coerceIn(0L, 5000L),
                "deadlineLabel" to deadlineLabel.trim().ifBlank { "Ongoing" }.take(40),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("auditLogs").document("log_${UUID.randomUUID().toString().replace("-", "").take(12)}"),
            mapOf(
                "adminUid" to adminUid,
                "action" to "CREATE_TASK",
                "targetId" to taskId,
                "details" to "Title=${title.take(60)}",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "tasks")
        Result.failure(e)
    }

    suspend fun adminDeleteTask(taskId: String): Result<Unit> = try {
        requireUserId()
        db.collection("tasks").document(taskId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "tasks/$taskId")
        Result.failure(e)
    }
}
