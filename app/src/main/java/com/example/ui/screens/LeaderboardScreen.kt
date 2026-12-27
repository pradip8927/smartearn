package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LeaderboardEntry
import com.example.data.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.BronzeMedal
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SilverMedal
import com.example.ui.theme.SunsetOrange

@Composable
fun LeaderboardScreen(
    entries: List<LeaderboardEntry>,
    currentUserId: String
) {
    val strings = LocalAppStrings.current
    val tabs = listOf(strings.daily, strings.weekly, strings.monthly, strings.allTime)
    var selectedTab by remember { mutableIntStateOf(0) }

    fun scoreOf(entry: LeaderboardEntry): Long = when (selectedTab) {
        0 -> entry.dailyPoints
        1 -> entry.weeklyPoints
        2 -> entry.monthlyPoints
        else -> entry.allTimePoints
    }

    val sorted = remember(entries, selectedTab) {
        entries.sortedByDescending { scoreOf(it) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.navLeaderboard,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent
                ) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            modifier = Modifier.testTag("leaderboard_tab_$idx"),
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }

        if (sorted.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No rankings yet",
                    subtitle = "Play mini-games and complete check-ins to claim the #1 spot."
                )
            }
        } else {
            // Top 3 Podium
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.verticalGradient(listOf(DeepSapphire, RoyalBlue)))
                        .padding(vertical = 20.dp, horizontal = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val second = sorted.getOrNull(1)
                        val first = sorted.getOrNull(0)
                        val third = sorted.getOrNull(2)
                        if (second != null) PodiumSpot(2, second, scoreOf(second), SilverMedal, 60.dp, strings.points)
                        if (first != null) PodiumSpot(1, first, scoreOf(first), GoldMedal, 80.dp, strings.points)
                        if (third != null) PodiumSpot(3, third, scoreOf(third), BronzeMedal, 54.dp, strings.points)
                    }
                }
            }

            itemsIndexed(sorted) { index, entry ->
                val rank = index + 1
                val isMe = entry.userId == currentUserId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isMe) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface,
                    tonalElevation = if (isMe) 2.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    when (rank) {
                                        1 -> GoldMedal.copy(alpha = 0.25f)
                                        2 -> SilverMedal.copy(alpha = 0.28f)
                                        3 -> BronzeMedal.copy(alpha = 0.25f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = when (rank) {
                                    1 -> Color(0xFFB45309)
                                    2 -> Color(0xFF475569)
                                    3 -> Color(0xFF9A3412)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        PlayerAvatar(entry.displayName, entry.photoUrl, 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Verified player",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${scoreOf(entry)} ${strings.points}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (rank <= 3) SunsetOrange else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumSpot(
    rank: Int,
    entry: LeaderboardEntry,
    points: Long,
    medalColor: Color,
    avatarSize: androidx.compose.ui.unit.Dp,
    pointsLabel: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(100.dp)
    ) {
        if (rank == 1) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = "First place",
                tint = GoldMedal,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(4.dp))
        }
        Box(
            modifier = Modifier
                .size(avatarSize + 6.dp)
                .clip(CircleShape)
                .background(medalColor),
            contentAlignment = Alignment.Center
        ) {
            PlayerAvatar(entry.displayName, entry.photoUrl, avatarSize)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.displayName,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$points $pointsLabel",
            style = MaterialTheme.typography.labelSmall,
            color = medalColor
        )
    }
}

@Composable
fun PlayerAvatar(name: String, photoUrl: String, size: androidx.compose.ui.unit.Dp) {
    if (photoUrl.isNotBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = "$name avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        val initials = name.trim().split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("").ifBlank { "P" }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(RoyalBlue, SunsetOrange))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}
