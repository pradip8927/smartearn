package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppConfig
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.AppThemeMode
import com.example.data.BengaliStrings
import com.example.data.EnglishStrings
import com.example.data.LocalAppStrings
import com.example.data.MiniGameType
import com.example.data.SmartEarnRepository
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.games.GameHostScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KycVerificationScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.SmartEarnTheme
import com.example.ui.viewmodel.SmartEarnViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartEarnRoot()
        }
    }
}

private enum class BottomNavTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    GAMES(Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_games"),
    WALLET(Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
    LEADERBOARD(Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_leaderboard"),
    PROFILE(Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data class PlayGame(val game: MiniGameType) : OverlayRoute
    data object Tasks : OverlayRoute
    data object Kyc : OverlayRoute
    data object Admin : OverlayRoute
}

@Composable
private fun SmartEarnRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { AppPreferences(context.applicationContext) }
    val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
    val language by prefs.language.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)

    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val strings = if (language == AppLanguage.BN) BengaliStrings else EnglishStrings

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    SmartEarnTheme(darkTheme = isDark, isBengali = language == AppLanguage.BN) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        language = language,
                        onLanguageChange = { scope.launch { prefs.setLanguage(it) } },
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                } else {
                    val uid = user.uid
                    key(uid) {
                        SmartEarnAuthenticatedApp(
                            userId = uid,
                            userEmail = user.email.orEmpty(),
                            userName = user.displayName.orEmpty(),
                            userPhoto = user.photoUrl?.toString().orEmpty(),
                            themeMode = themeMode,
                            language = language,
                            onThemeChange = { scope.launch { prefs.setThemeMode(it) } },
                            onLanguageChange = { scope.launch { prefs.setLanguage(it) } },
                            onSignOut = {
                                signOutFromGoogle(context, scope) {
                                    currentUser = null
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartEarnAuthenticatedApp(
    userId: String,
    userEmail: String,
    userName: String,
    userPhoto: String,
    themeMode: AppThemeMode,
    language: AppLanguage,
    onThemeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val vm: SmartEarnViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SmartEarnViewModel(
                    repository = SmartEarnRepository(db),
                    currentUserId = userId,
                    currentUserEmail = userEmail,
                    currentUserName = userName,
                    currentUserPhoto = userPhoto
                )
            }
        }
    )

    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    val profile = (vm.profileState.collectAsStateWithLifecycle().value as? UiState.Success)?.data
    val config = (vm.appConfigState.collectAsStateWithLifecycle().value as? UiState.Success)?.data ?: AppConfig()
    val transactions = (vm.transactionsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val gameSessions = (vm.gameSessionsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val notifications = (vm.notificationsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val referrals = (vm.referralsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val withdrawals = (vm.withdrawalsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val leaderboard = (vm.leaderboardState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val tasks = (vm.tasksState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val taskClaims = (vm.taskClaimsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()

    val adminUsers = (vm.adminUsersState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val adminWithdrawals = (vm.adminWithdrawalsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()
    val adminAuditLogs = (vm.adminAuditLogsState.collectAsStateWithLifecycle().value as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val navLabels = listOf(
        strings.navHome,
        strings.navGames,
        strings.navWallet,
        strings.navLeaderboard,
        strings.navProfile
    )
    val isBengali = language == AppLanguage.BN

    when (val currentOverlay = overlay) {
        is OverlayRoute.PlayGame -> {
            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                GameHostScreen(
                    game = currentOverlay.game,
                    isBengali = isBengali,
                    onSaveResult = { score, level, duration, done ->
                        vm.recordGameResult(currentOverlay.game, score, level, duration, done)
                    },
                    onExit = { overlay = OverlayRoute.None }
                )
            }
            return
        }
        OverlayRoute.Tasks -> {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { inner ->
                Box(Modifier.padding(inner)) {
                    TasksScreen(
                        tasks = tasks,
                        claims = taskClaims,
                        isBengali = isBengali,
                        busy = busy,
                        onSubmitClaim = vm::submitTaskClaim,
                        onBack = { overlay = OverlayRoute.None }
                    )
                }
            }
            return
        }
        OverlayRoute.Kyc -> {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { inner ->
                Box(Modifier.padding(inner)) {
                    KycVerificationScreen(
                        profile = profile,
                        busy = busy,
                        onSubmitKyc = vm::submitKycDocuments,
                        onBack = { overlay = OverlayRoute.None }
                    )
                }
            }
            return
        }
        OverlayRoute.Admin -> {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { inner ->
                Box(Modifier.padding(inner)) {
                    AdminScreen(
                        users = adminUsers,
                        withdrawals = adminWithdrawals,
                        tasks = tasks,
                        config = config,
                        auditLogs = adminAuditLogs,
                        onToggleBlock = vm::adminToggleBlock,
                        onSetKyc = vm::adminSetKycStatus,
                        onUpdateWithdrawal = vm::adminUpdateWithdrawal,
                        onSaveConfig = vm::adminSaveConfig,
                        onCreateTask = vm::adminCreateTask,
                        onDeleteTask = vm::adminDeleteTask,
                        onBack = { overlay = OverlayRoute.None }
                    )
                }
            }
            return
        }
        OverlayRoute.None -> Unit
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val content: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod) {
                if (vm.isAdmin) {
                    val pendingKycCount = adminUsers.count { it.kycStatus == "SUBMITTED" }
                    val pendingWithdrawCount = adminWithdrawals.count { it.status == "PENDING" || it.status == "PROCESSING" }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Admin Control",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isBengali) {
                                        "অ্যাডমিন কন্ট্রোল • KYC: $pendingKycCount • পেআউট: $pendingWithdrawCount"
                                    } else {
                                        "Admin Control • KYC: $pendingKycCount • Payouts: $pendingWithdrawCount"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            TextButton(
                                onClick = { overlay = OverlayRoute.Admin },
                                modifier = Modifier.testTag("admin_topbar_open_button")
                            ) {
                                Text(
                                    text = if (isBengali) "কনসোল" else "Console",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (selectedTab) {
                    0 -> HomeScreen(
                        profile = profile,
                        config = config,
                        tasks = tasks,
                        notifications = notifications,
                        isBengali = isBengali,
                        busy = busy,
                        onClaimCheckIn = vm::claimDailyCheckIn,
                        onOpenGame = { overlay = OverlayRoute.PlayGame(it) },
                        onNavigateGames = { selectedTab = 1 },
                        onNavigateWallet = { selectedTab = 2 },
                        onNavigateTasks = { overlay = OverlayRoute.Tasks },
                        onMarkNotificationRead = vm::markNotificationRead,
                        onCopyToast = vm::postToast
                    )
                    1 -> GamesScreen(
                        config = config,
                        sessions = gameSessions,
                        isBengali = isBengali,
                        onOpenGame = { overlay = OverlayRoute.PlayGame(it) }
                    )
                    2 -> WalletScreen(
                        profile = profile,
                        config = config,
                        transactions = transactions,
                        withdrawals = withdrawals,
                        busy = busy,
                        onOpenKyc = { overlay = OverlayRoute.Kyc },
                        onSubmitWithdrawal = vm::submitWithdrawal
                    )
                    3 -> LeaderboardScreen(
                        entries = leaderboard,
                        currentUserId = userId
                    )
                    4 -> ProfileScreen(
                        profile = profile,
                        referrals = referrals,
                        isAdmin = vm.isAdmin,
                        themeMode = themeMode,
                        language = language,
                        busy = busy,
                        onThemeChange = onThemeChange,
                        onLanguageChange = onLanguageChange,
                        onSaveProfileKyc = vm::updateProfileAndKyc,
                        onApplyReferral = vm::applyReferralCode,
                        onOpenKyc = { overlay = OverlayRoute.Kyc },
                        onOpenTasks = { overlay = OverlayRoute.Tasks },
                        onOpenAdmin = { overlay = OverlayRoute.Admin },
                        onDeleteAccount = { vm.deleteAccountData { onSignOut() } },
                        onSignOut = onSignOut
                    )
                    }
                }
            }
        }

        if (useRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { inner ->
                Row(modifier = Modifier.fillMaxSize().padding(inner)) {
                    NavigationRail {
                        BottomNavTab.entries.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = navLabels[idx]
                                    )
                                },
                                label = { Text(navLabels[idx]) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    content(Modifier.weight(1f).fillMaxSize())
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(tonalElevation = 3.dp) {
                        BottomNavTab.entries.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == idx) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = navLabels[idx]
                                    )
                                },
                                label = { Text(navLabels[idx], maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            ) { inner ->
                content(Modifier.padding(inner).fillMaxSize())
            }
        }
    }
}
