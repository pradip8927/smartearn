package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.LocalAppStrings
import com.example.data.MiniGameType
import com.example.data.SmartEarnFormat
import com.example.data.TaskDefinition
import com.example.data.UserNotification
import com.example.data.UserProfile
import com.example.ui.components.DailyStreakStrip
import com.example.ui.components.SectionHeader
import com.example.ui.components.gameGradient
import com.example.ui.components.gameIcon
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.WarmAmber
import com.example.ui.components.WalletBalanceHeroCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfile?,
    config: AppConfig,
    tasks: List<TaskDefinition>,
    notifications: List<UserNotification>,
    isBengali: Boolean,
    busy: Boolean,
    onClaimCheckIn: () -> Unit,
    onOpenGame: (MiniGameType) -> Unit,
    onNavigateGames: () -> Unit,
    onNavigateWallet: () -> Unit,
    onNavigateTasks: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onCopyToast: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    var showNotifications by remember { mutableStateOf(false) }

    val unreadCount = remember(notifications) { notifications.count { !it.readFlag } }
    val todayKey = SmartEarnFormat.todayKey()
    val claimedToday = profile?.lastCheckInDate == todayKey
    val todayEarned = if (profile?.todayDateKey == todayKey) profile.todayEarningsPaise else 0L
    val totalBalance = (profile?.availableBalancePaise ?: 0L) + (profile?.pendingBalancePaise ?: 0L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header greeting + notification bell
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Hi, ${profile?.displayName?.ifBlank { "Player" } ?: "Player"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = { showNotifications = true },
                    modifier = Modifier.testTag("notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(containerColor = SunsetOrange) {
                                    Text("$unreadCount", color = Color.White)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = strings.notifications,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Maintenance / Announcement Banner
        if (config.maintenanceMode || config.announcement.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (config.maintenanceMode) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = if (config.maintenanceMode) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (config.maintenanceMode) strings.maintenanceBanner else config.announcement,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (config.maintenanceMode) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Wallet Balance Hero Card
        item {
            WalletBalanceHeroCard(
                label = strings.totalBalance,
                balancePaise = totalBalance,
                availablePaise = profile?.availableBalancePaise ?: 0L,
                pendingPaise = profile?.pendingBalancePaise ?: 0L,
                todayPaise = todayEarned,
                availableLabel = strings.availableBalance,
                pendingLabel = strings.pendingBalance,
                todayLabel = strings.todayEarnings,
                modifier = Modifier
                    .clickable(onClick = onNavigateWallet)
                    .testTag("home_wallet_hero")
            )
        }

        // Quick Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RoyalBlue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SportsEsports, null, tint = RoyalBlue, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${profile?.totalGamesPlayed ?: 0L}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.gamesPlayed,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SunsetOrange.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Stars, null, tint = SunsetOrange, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${profile?.verifiedPoints ?: 0L}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Verified ${strings.points}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Daily Check-in 7-day cycle card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.dailyCheckIn,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Day ${profile?.checkInStreak ?: 0L}/7 streak",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onClaimCheckIn,
                            enabled = !claimedToday && !busy && profile != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (claimedToday) EmeraldSuccess else SunsetOrange,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("daily_checkin_button")
                        ) {
                            Text(if (claimedToday) strings.claimedToday else strings.claimNow)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    DailyStreakStrip(
                        currentStreak = (profile?.checkInStreak ?: 0L).toInt(),
                        claimedToday = claimedToday
                    )
                }
            }
        }

        // Mini Games horizontal carousel
        item {
            SectionHeader(
                title = strings.miniGames,
                actionLabel = strings.seeAll,
                onActionClick = onNavigateGames
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(MiniGameType.entries) { game ->
                    val disabled = game.id in config.disabledGames
                    val colors = gameGradient(game)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .width(152.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !disabled) { onOpenGame(game) }
                            .testTag("home_game_${game.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Brush.linearGradient(colors))
                                .padding(14.dp)
                        ) {
                            Column {
                                Surface(
                                    color = Color.White.copy(alpha = 0.22f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(gameIcon(game), game.titleEn, tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = if (isBengali) game.titleBn else game.titleEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (disabled) "Paused" else "Up to ${SmartEarnFormat.formatInr(game.maxRewardPaise)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Available Tasks preview
        item {
            SectionHeader(
                title = strings.availableTasks,
                actionLabel = strings.seeAll,
                onActionClick = onNavigateTasks
            )
            Spacer(Modifier.height(8.dp))
            val activeTasks = tasks.filter { it.active }.take(3)
            if (activeTasks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateTasks)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RoyalBlue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.TaskAlt, null, tint = RoyalBlue)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Open Task Center", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Verified engagement offers & partner campaigns appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeTasks.forEach { task ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onNavigateTasks)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SunsetOrange.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.TaskAlt, null, tint = SunsetOrange)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBengali && task.titleBn.isNotBlank()) task.titleBn else task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = task.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = SmartEarnFormat.formatInr(task.rewardPaise),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldSuccess
                                )
                            }
                        }
                    }
                }
            }
        }

        // Referral Rewards Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(RoyalBlue, Color(0xFF1E40AF), SunsetOrange)))
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = CircleShape,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CardGiftcard, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.referralRewards,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Earn ${SmartEarnFormat.formatInr(config.referralRewardPaise)} per verified friend",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Code: ${profile?.referralCode ?: "---"}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = WarmAmber
                        )
                    }
                    IconButton(
                        onClick = {
                            val code = profile?.referralCode.orEmpty()
                            if (code.isNotBlank()) {
                                clipboard.setText(AnnotatedString(code))
                                onCopyToast("Referral code copied: $code")
                            }
                        },
                        modifier = Modifier.testTag("copy_referral_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, strings.copyCode, tint = Color.White)
                    }
                }
            }
        }
    }

    if (showNotifications) {
        ModalBottomSheet(onDismissRequest = { showNotifications = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(strings.notifications, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(12.dp))
                if (notifications.isEmpty()) {
                    Text(
                        "No notifications yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    notifications.take(15).forEach { notif ->
                        Surface(
                            color = if (notif.readFlag) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onMarkNotificationRead(notif.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        notif.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    notif.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
