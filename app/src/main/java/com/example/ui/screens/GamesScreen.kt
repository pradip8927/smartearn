package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppConfig
import com.example.data.GameSession
import com.example.data.LocalAppStrings
import com.example.data.MiniGameType
import com.example.data.SmartEarnFormat
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroBannerImage
import com.example.ui.components.MiniGameTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SunsetOrange

@Composable
fun GamesScreen(
    config: AppConfig,
    sessions: List<GameSession>,
    isBengali: Boolean,
    onOpenGame: (MiniGameType) -> Unit
) {
    val strings = LocalAppStrings.current
    val categories = listOf("All", "Reflex", "Brain", "Logic", "Arcade")
    var selectedCategory by remember { mutableStateOf("All") }

    val filteredGames = remember(selectedCategory) {
        if (selectedCategory == "All") MiniGameType.entries
        else MiniGameType.entries.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Arcade Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                HeroBannerImage(
                    drawableRes = R.drawable.img_games_banner,
                    contentDescription = "Mini Games Arcade",
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xDD0A2463), Color(0x660F52BA), Color.Transparent)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(20.dp)
                ) {
                    Text(
                        text = if (config.gameRewardMultiplier > 1) "${config.gameRewardMultiplier}x BONUS ACTIVE" else "8 SKILL GAMES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFFFD54F)
                    )
                    Text(
                        text = strings.miniGames,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Play honestly • Verified scores",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Category Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                        modifier = Modifier.testTag("game_cat_$category"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SunsetOrange,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // 2-Column Mini Games Grid
        val rows = filteredGames.chunked(2)
        items(rows) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { game ->
                    MiniGameTile(
                        game = game,
                        isBengali = isBengali,
                        disabled = game.id in config.disabledGames,
                        playLabel = strings.playNow,
                        onClick = { onOpenGame(game) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_card_${game.id}")
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // Recent Play History
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(title = "Recent Sessions")
        }

        if (sessions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No game rounds yet",
                    subtitle = "Pick any of the 8 mini-games above to earn verified points and INR rewards."
                )
            }
        } else {
            items(sessions.take(10)) { sess ->
                val info = MiniGameType.fromId(sess.gameId)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = info?.let { if (isBengali) it.titleBn else it.titleEn } ?: sess.gameId,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Score ${sess.score} • Lv ${sess.level} • ${sess.durationSec}s",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (sess.flagged) {
                                StatusPill("FLAGGED")
                            } else {
                                Text(
                                    text = "+${SmartEarnFormat.formatInr(sess.rewardPaise)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldSuccess
                                )
                                Text(
                                    text = "+${sess.pointsEarned} pts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
