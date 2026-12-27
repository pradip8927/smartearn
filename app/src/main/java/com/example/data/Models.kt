package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val mobileNumber: String = "",
    val mobileVerified: Boolean = false,
    val userCode: String = "",
    val referralCode: String = "",
    val referredByCode: String = "",
    val kycStatus: String = "PENDING",
    val upiId: String = "",
    val upiHolderName: String = "",
    val bankHolderName: String = "",
    val bankAccountNumber: String = "",
    val bankIfsc: String = "",
    val aadhaarLast4: String = "",
    val aadhaarUploaded: Boolean = false,
    val panMasked: String = "",
    val panUploaded: Boolean = false,
    val faceCaptured: Boolean = false,
    val kycRejectionReason: String = "",
    val totalEarningsPaise: Long = 0L,
    val availableBalancePaise: Long = 0L,
    val pendingBalancePaise: Long = 0L,
    val withdrawnTotalPaise: Long = 0L,
    val totalGamesPlayed: Long = 0L,
    val todayEarningsPaise: Long = 0L,
    val todayDateKey: String = "",
    val checkInStreak: Long = 0L,
    val lastCheckInDate: String = "",
    val verifiedPoints: Long = 0L,
    val referralCount: Long = 0L,
    val referralEarningsPaise: Long = 0L,
    val blocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "GAME_REWARD",
    val title: String = "",
    val subtitle: String = "",
    val amountPaise: Long = 0L,
    val credit: Boolean = true,
    val status: String = "PENDING",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameId: String = "",
    val score: Long = 0L,
    val level: Long = 1L,
    val durationSec: Long = 10L,
    val rewardPaise: Long = 0L,
    val pointsEarned: Long = 0L,
    val flagged: Boolean = false,
    val flagReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CheckInRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val streakDay: Long = 1L,
    val rewardPaise: Long = 0L,
    val pointsEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val rewardPaise: Long = 0L,
    val proofText: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "ANNOUNCEMENT",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referredCode: String = "",
    val referredName: String = "",
    val status: String = "PENDING",
    val rewardPaise: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val amountPaise: Long = 0L,
    val method: String = "UPI",
    val upiId: String = "",
    val accountHolderName: String = "",
    val bankAccountNumber: String = "",
    val bankIfsc: String = "",
    val status: String = "PENDING",
    val providerMode: String = "SANDBOX_PENDING_BACKEND",
    val providerRefId: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val dailyPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val monthlyPoints: Long = 0L,
    val allTimePoints: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskDefinition(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleBn: String = "",
    val description: String = "",
    val descriptionBn: String = "",
    val category: String = "ENGAGEMENT",
    val rewardPaise: Long = 0L,
    val deadlineLabel: String = "Ongoing",
    val verificationHint: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val minWithdrawalPaise: Long = 5000L,
    val maxWithdrawalPaise: Long = 500000L,
    val dailyWithdrawalLimitPaise: Long = 1000000L,
    val referralRewardPaise: Long = 500L,
    val maintenanceMode: Boolean = false,
    val payoutMode: String = "MANUAL",
    val disabledGames: List<String> = emptyList(),
    val gameRewardMultiplier: Long = 1L,
    val announcement: String = "Welcome to Smart Earn! Play daily skill games to climb the leaderboard.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class MiniGameType(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val subtitleEn: String,
    val subtitleBn: String,
    val category: String,
    val maxRewardPaise: Long,
    val maxCpsOrScorePerSec: Double
) {
    TAP_CHALLENGE(
        id = "tap_challenge",
        titleEn = "Tap Challenge",
        titleBn = "ট্যাপ চ্যালেঞ্জ",
        subtitleEn = "10-sec rapid tap sprint",
        subtitleBn = "১০ সেকেন্ডে দ্রুত ট্যাপ করুন",
        category = "Reflex",
        maxRewardPaise = 200L,
        maxCpsOrScorePerSec = 18.0
    ),
    MEMORY_MATCH(
        id = "memory_match",
        titleEn = "Memory Match",
        titleBn = "মেমরি ম্যাচ",
        subtitleEn = "Flip & pair identical cards",
        subtitleBn = "একই কার্ড খুঁজে মেলান",
        category = "Brain",
        maxRewardPaise = 250L,
        maxCpsOrScorePerSec = 50.0
    ),
    NUMBER_PUZZLE(
        id = "number_puzzle",
        titleEn = "Number Puzzle",
        titleBn = "নাম্বার পাজল",
        subtitleEn = "Slide tiles into order",
        subtitleBn = "সংখ্যাগুলো ক্রম অনুযায়ী সাজান",
        category = "Logic",
        maxRewardPaise = 300L,
        maxCpsOrScorePerSec = 60.0
    ),
    BUBBLE_POP(
        id = "bubble_pop",
        titleEn = "Bubble Pop",
        titleBn = "বাবল পপ",
        subtitleEn = "Pop rising bubbles, skip bombs",
        subtitleBn = "রঙিন বাবল ফাটান",
        category = "Arcade",
        maxRewardPaise = 220L,
        maxCpsOrScorePerSec = 45.0
    ),
    BLOCK_PUZZLE(
        id = "block_puzzle",
        titleEn = "Block Puzzle",
        titleBn = "ব্লক পাজল",
        subtitleEn = "Place shapes & clear lines",
        subtitleBn = "ব্লক বসিয়ে লাইন পরিষ্কার করুন",
        category = "Logic",
        maxRewardPaise = 320L,
        maxCpsOrScorePerSec = 80.0
    ),
    COLOR_MATCH(
        id = "color_match",
        titleEn = "Color Match",
        titleBn = "কালার ম্যাচ",
        subtitleEn = "Beat the Stroop ink trap",
        subtitleBn = "সঠিক রঙ শনাক্ত করুন",
        category = "Brain",
        maxRewardPaise = 200L,
        maxCpsOrScorePerSec = 40.0
    ),
    CATCH_COIN(
        id = "catch_coin",
        titleEn = "Catch The Coin",
        titleBn = "কয়েন ধরুন",
        subtitleEn = "Catch gold, dodge hazards",
        subtitleBn = "সোনা ধরুন, বোমা এড়িয়ে চলুন",
        category = "Arcade",
        maxRewardPaise = 250L,
        maxCpsOrScorePerSec = 50.0
    ),
    FRUIT_SLICE(
        id = "fruit_slice",
        titleEn = "Fruit Slice",
        titleBn = "ফ্রুট স্লাইস",
        subtitleEn = "Slice flying fruits in combo",
        subtitleBn = "উড়ন্ত ফল কাটুন",
        category = "Reflex",
        maxRewardPaise = 260L,
        maxCpsOrScorePerSec = 55.0
    );

    companion object {
        fun fromId(id: String): MiniGameType? = entries.firstOrNull { it.id == id }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object SmartEarnFormat {
    private val inrFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }

    private val dateKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    private val shortDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)

    val checkInRewardsPaise = listOf(50L, 75L, 100L, 125L, 150L, 200L, 350L)

    fun formatInr(paise: Long): String = inrFormat.format(paise / 100.0)

    fun todayKey(): String = dateKeyFormat.format(Date())

    fun formatDateTime(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "Just now"
        return displayDateFormat.format(date)
    }

    fun formatShortDate(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "Today"
        return shortDateFormat.format(date)
    }

    fun computeRewardPaise(
        game: MiniGameType,
        score: Int,
        durationSec: Int,
        multiplier: Long
    ): Pair<Long, String?> {
        val safeDuration = durationSec.coerceAtLeast(1)
        val rate = score.toDouble() / safeDuration.toDouble()
        if (rate > game.maxCpsOrScorePerSec) {
            return 0L to "Suspicious activity rate detected (${"%.1f".format(rate)}/s)"
        }
        val base = when (game) {
            MiniGameType.TAP_CHALLENGE -> (score * 2L).coerceIn(10L, game.maxRewardPaise)
            MiniGameType.MEMORY_MATCH -> (score * 1L).coerceIn(15L, game.maxRewardPaise)
            MiniGameType.NUMBER_PUZZLE -> (score / 2L).coerceIn(20L, game.maxRewardPaise)
            MiniGameType.BUBBLE_POP -> (score * 2L).coerceIn(10L, game.maxRewardPaise)
            MiniGameType.BLOCK_PUZZLE -> (score * 1L).coerceIn(15L, game.maxRewardPaise)
            MiniGameType.COLOR_MATCH -> (score * 2L).coerceIn(10L, game.maxRewardPaise)
            MiniGameType.CATCH_COIN -> (score * 2L).coerceIn(10L, game.maxRewardPaise)
            MiniGameType.FRUIT_SLICE -> (score * 2L).coerceIn(10L, game.maxRewardPaise)
        }
        val capped = (base * multiplier.coerceIn(1L, 5L)).coerceAtMost(500L)
        return (if (score <= 0) 0L else capped) to null
    }
}
