package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.AuditLog
import com.example.data.CheckInRecord
import com.example.data.GameSession
import com.example.data.LeaderboardEntry
import com.example.data.MiniGameType
import com.example.data.ReferralRecord
import com.example.data.SmartEarnFormat
import com.example.data.SmartEarnRepository
import com.example.data.TaskClaim
import com.example.data.TaskDefinition
import com.example.data.UiState
import com.example.data.UserNotification
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SmartEarnViewModel(
    private val repository: SmartEarnRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String,
    val currentUserPhoto: String
) : ViewModel() {

    val isAdmin: Boolean =
        currentUserEmail.equals("pradipdas04112003@gmail.com", ignoreCase = true)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: "Unable to sync data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow()

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId).toUiStateFlow()

    val gameSessionsState: StateFlow<UiState<List<GameSession>>> =
        repository.observeGameSessions(currentUserId).toUiStateFlow()

    val checkInsState: StateFlow<UiState<List<CheckInRecord>>> =
        repository.observeCheckIns(currentUserId).toUiStateFlow()

    val taskClaimsState: StateFlow<UiState<List<TaskClaim>>> =
        repository.observeTaskClaims(currentUserId).toUiStateFlow()

    val notificationsState: StateFlow<UiState<List<UserNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow()

    val referralsState: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeReferrals(currentUserId).toUiStateFlow()

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeUserWithdrawals(currentUserId).toUiStateFlow()

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard().toUiStateFlow()

    val tasksState: StateFlow<UiState<List<TaskDefinition>>> =
        repository.observeTasks().toUiStateFlow()

    val appConfigState: StateFlow<UiState<AppConfig>> =
        repository.observeAppConfig().toUiStateFlow(UiState.Success(AppConfig()))

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        (if (isAdmin) repository.observeAllUsersAdmin() else flowOf(emptyList()))
            .toUiStateFlow(UiState.Success(emptyList()))

    val adminWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        (if (isAdmin) repository.observeAllWithdrawalsAdmin() else flowOf(emptyList()))
            .toUiStateFlow(UiState.Success(emptyList()))

    val adminAuditLogsState: StateFlow<UiState<List<AuditLog>>> =
        (if (isAdmin) repository.observeAuditLogsAdmin() else flowOf(emptyList()))
            .toUiStateFlow(UiState.Success(emptyList()))

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(
                userId = currentUserId,
                displayName = currentUserName,
                email = currentUserEmail,
                photoUrl = currentUserPhoto
            )
            res.onFailure { _toastMessage.value = it.message ?: "Failed to initialize profile." }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun postToast(message: String) {
        _toastMessage.value = message
    }

    private fun currentProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    private fun currentConfig(): AppConfig =
        (appConfigState.value as? UiState.Success)?.data ?: AppConfig()

    fun claimDailyCheckIn() {
        val profile = currentProfile() ?: return
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            repository.claimDailyCheckIn(currentUserId, profile)
                .onSuccess { reward ->
                    _toastMessage.value = "Daily bonus claimed: ${SmartEarnFormat.formatInr(reward)}"
                }
                .onFailure { _toastMessage.value = it.message ?: "Could not claim check-in." }
            _busy.value = false
        }
    }

    fun recordGameResult(
        game: MiniGameType,
        score: Int,
        level: Int,
        durationSec: Int,
        onComplete: (GameSession?) -> Unit
    ) {
        val profile = currentProfile() ?: run {
            onComplete(null)
            return
        }
        val config = currentConfig()
        viewModelScope.launch {
            repository.recordGameSession(
                userId = currentUserId,
                profile = profile,
                game = game,
                score = score,
                level = level,
                durationSec = durationSec,
                multiplier = config.gameRewardMultiplier
            ).onSuccess { session ->
                onComplete(session)
            }.onFailure {
                _toastMessage.value = it.message ?: "Could not save game score."
                onComplete(null)
            }
        }
    }

    fun submitWithdrawal(
        amountText: String,
        method: String,
        holderName: String,
        upiId: String,
        bankAccount: String,
        bankIfsc: String,
        onSuccess: () -> Unit
    ) {
        val profile = currentProfile() ?: return
        val amountRupees = amountText.trim().toDoubleOrNull()
        if (amountRupees == null || amountRupees <= 0.0) {
            _toastMessage.value = "Enter a valid INR amount."
            return
        }
        val amountPaise = Math.round(amountRupees * 100.0)
        viewModelScope.launch {
            _busy.value = true
            repository.requestWithdrawal(
                userId = currentUserId,
                profile = profile,
                config = currentConfig(),
                amountPaise = amountPaise,
                method = method,
                holderName = holderName,
                upiId = upiId,
                bankAccount = bankAccount,
                bankIfsc = bankIfsc
            ).onSuccess {
                _toastMessage.value = "Withdrawal submitted as PENDING. Awaiting verification."
                onSuccess()
            }.onFailure {
                _toastMessage.value = it.message ?: "Withdrawal request failed."
            }
            _busy.value = false
        }
    }

    fun submitTaskClaim(task: TaskDefinition, proofText: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            repository.submitTaskClaim(currentUserId, task, proofText)
                .onSuccess {
                    _toastMessage.value = "Task submitted for verification."
                    onSuccess()
                }
                .onFailure { _toastMessage.value = it.message ?: "Task submission failed." }
            _busy.value = false
        }
    }

    fun updateProfileAndKyc(
        displayName: String,
        mobileNumber: String,
        mobileVerified: Boolean,
        upiId: String,
        upiHolderName: String,
        bankHolderName: String,
        bankAccountNumber: String,
        bankIfsc: String,
        submitKyc: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.updateProfileAndKyc(
                userId = currentUserId,
                displayName = displayName,
                mobileNumber = mobileNumber,
                mobileVerified = mobileVerified,
                upiId = upiId,
                upiHolderName = upiHolderName,
                bankHolderName = bankHolderName,
                bankAccountNumber = bankAccountNumber,
                bankIfsc = bankIfsc,
                submitKyc = submitKyc
            ).onSuccess {
                _toastMessage.value = if (submitKyc) "Profile & KYC submitted." else "Profile saved."
                onSuccess()
            }.onFailure { _toastMessage.value = it.message ?: "Save failed." }
            _busy.value = false
        }
    }

    fun applyReferralCode(code: String) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            _busy.value = true
            repository.applyReferralCode(currentUserId, profile.referralCode, code)
                .onSuccess { _toastMessage.value = "Referral code submitted for verification." }
                .onFailure { _toastMessage.value = it.message ?: "Could not apply referral code." }
            _busy.value = false
        }
    }

    fun submitKycDocuments(
        aadhaarNumber: String,
        panNumber: String,
        aadhaarUploaded: Boolean,
        panUploaded: Boolean,
        faceCaptured: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.submitKycDocuments(
                userId = currentUserId,
                aadhaarNumber = aadhaarNumber,
                panNumber = panNumber,
                aadhaarUploaded = aadhaarUploaded,
                panUploaded = panUploaded,
                faceCaptured = faceCaptured
            ).onSuccess {
                _toastMessage.value = "KYC documents submitted! Pending Admin review."
                onSuccess()
            }.onFailure {
                _toastMessage.value = it.message ?: "Could not submit KYC."
            }
            _busy.value = false
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notifId)
        }
    }

    fun deleteAccountData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            repository.deleteAccountData(currentUserId)
                .onSuccess { onDeleted() }
                .onFailure { _toastMessage.value = it.message ?: "Could not delete account data." }
            _busy.value = false
        }
    }

    // --- Admin Actions ---

    fun adminToggleBlock(targetUserId: String, block: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.adminSetUserBlocked(targetUserId, block)
                .onSuccess { _toastMessage.value = if (block) "User blocked." else "User unblocked." }
                .onFailure { _toastMessage.value = it.message ?: "Action failed." }
        }
    }

    fun adminSetKycStatus(targetUserId: String, status: String, reason: String = "") {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.adminVerifyUserKyc(targetUserId, status, reason)
                .onSuccess { _toastMessage.value = "KYC status set to $status." }
                .onFailure { _toastMessage.value = it.message ?: "KYC update failed." }
        }
    }

    fun adminUpdateWithdrawal(request: WithdrawalRequest, status: String, refId: String, note: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.adminUpdateWithdrawal(request, status, refId, note)
                .onSuccess { _toastMessage.value = "Withdrawal updated to $status." }
                .onFailure { _toastMessage.value = it.message ?: "Withdrawal update failed." }
        }
    }

    fun adminSaveConfig(config: AppConfig) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.adminSaveAppConfig(config)
                .onSuccess { _toastMessage.value = "App settings saved." }
                .onFailure { _toastMessage.value = it.message ?: "Failed to save settings." }
        }
    }

    fun adminCreateTask(
        title: String,
        titleBn: String,
        description: String,
        descriptionBn: String,
        category: String,
        rewardRupees: Double,
        deadlineLabel: String
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.adminCreateTask(
                title = title,
                titleBn = titleBn,
                description = description,
                descriptionBn = descriptionBn,
                category = category,
                rewardPaise = Math.round(rewardRupees * 100.0).coerceIn(0L, 5000L),
                deadlineLabel = deadlineLabel
            ).onSuccess { _toastMessage.value = "Task created." }
                .onFailure { _toastMessage.value = it.message ?: "Failed to create task." }
        }
    }

    fun adminDeleteTask(taskId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.adminDeleteTask(taskId)
                .onSuccess { _toastMessage.value = "Task removed." }
                .onFailure { _toastMessage.value = it.message ?: "Delete failed." }
        }
    }
}
