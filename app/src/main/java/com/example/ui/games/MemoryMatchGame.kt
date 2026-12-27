package com.example.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange
import kotlinx.coroutines.delay

private data class MemoryCard(
    val id: Int,
    val pairId: Int,
    val icon: ImageVector,
    val color: Color,
    val flipped: Boolean = false,
    val matched: Boolean = false
)

@Composable
fun MemoryMatchGame(
    onFinish: (score: Int, level: Int, durationSec: Int) -> Unit
) {
    val iconPool = remember {
        listOf(
            Icons.Rounded.Star to Color(0xFFFFB300),
            Icons.Rounded.Favorite to Color(0xFFEF4444),
            Icons.Rounded.Bolt to Color(0xFFF59E0B),
            Icons.Rounded.Diamond to Color(0xFF06B6D4),
            Icons.Rounded.LocalFireDepartment to Color(0xFFFF6D00),
            Icons.Rounded.AcUnit to Color(0xFF3B82F6),
            Icons.Rounded.Pets to Color(0xFF10B981),
            Icons.Rounded.RocketLaunch to Color(0xFF8B5CF6),
            Icons.Rounded.WbSunny to Color(0xFFEAB308),
            Icons.Rounded.MusicNote to Color(0xFFEC4899)
        )
    }

    var difficulty by remember { mutableIntStateOf(1) } // 1=4x3 (6), 2=4x4 (8), 3=5x4 (10)
    val pairsCount = when (difficulty) {
        1 -> 6
        2 -> 8
        else -> 10
    }
    val cols = 4

    fun createDeck(pairs: Int): List<MemoryCard> {
        val chosen = iconPool.take(pairs)
        var idx = 0
        return (chosen + chosen).shuffled().mapIndexed { index, (icon, color) ->
            val pairIndex = chosen.indexOfFirst { it.first == icon }
            MemoryCard(id = idx++, pairId = pairIndex, icon = icon, color = color)
        }
    }

    var cards by remember(difficulty) { mutableStateOf(createDeck(pairsCount)) }
    var firstIdx by remember(difficulty) { mutableStateOf<Int?>(null) }
    var secondIdx by remember(difficulty) { mutableStateOf<Int?>(null) }
    var lockBoard by remember(difficulty) { mutableStateOf(false) }
    var moves by remember(difficulty) { mutableIntStateOf(0) }
    var elapsedSec by remember(difficulty) { mutableIntStateOf(0) }
    var finished by remember(difficulty) { mutableStateOf(false) }

    LaunchedEffect(difficulty, finished) {
        while (!finished) {
            delay(1000)
            elapsedSec++
        }
    }

    LaunchedEffect(secondIdx) {
        val a = firstIdx
        val b = secondIdx
        if (a != null && b != null) {
            lockBoard = true
            delay(550)
            cards = if (cards[a].pairId == cards[b].pairId) {
                cards.mapIndexed { i, c -> if (i == a || i == b) c.copy(matched = true) else c }
            } else {
                cards.mapIndexed { i, c -> if (i == a || i == b) c.copy(flipped = false) else c }
            }
            firstIdx = null
            secondIdx = null
            lockBoard = false
            if (cards.all { it.matched } && !finished) {
                finished = true
                val base = difficulty * 100
                val bonus = (120 - moves * 3 - elapsedSec).coerceAtLeast(10)
                onFinish(base + bonus, difficulty, elapsedSec.coerceAtLeast(2))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1 to "Easy", 2 to "Medium", 3 to "Hard").forEach { (lv, lbl) ->
                FilterChip(
                    selected = difficulty == lv,
                    onClick = { difficulty = lv },
                    label = { Text(lbl) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameHudChip("Moves", "$moves", Modifier.weight(1f))
            GameHudChip("Matched", "${cards.count { it.matched } / 2}/$pairsCount", Modifier.weight(1f))
            GameHudChip("Time", "${elapsedSec}s", Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))

        val rows = cards.chunked(cols)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { rIdx, rowCards ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    rowCards.forEachIndexed { cIdx, card ->
                        val flatIdx = rIdx * cols + cIdx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.9f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    when {
                                        card.matched -> Brush.linearGradient(listOf(EmeraldSuccess.copy(alpha = 0.25f), EmeraldSuccess.copy(alpha = 0.15f)))
                                        card.flipped -> Brush.linearGradient(listOf(Color.White, Color(0xFFF1F5F9)))
                                        else -> Brush.linearGradient(listOf(RoyalBlue, DeepSapphire))
                                    }
                                )
                                .clickable(enabled = !lockBoard && !card.flipped && !card.matched && !finished) {
                                    cards = cards.mapIndexed { i, c -> if (i == flatIdx) c.copy(flipped = true) else c }
                                    if (firstIdx == null) {
                                        firstIdx = flatIdx
                                    } else {
                                        secondIdx = flatIdx
                                        moves++
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (card.flipped || card.matched) {
                                Icon(
                                    imageVector = card.icon,
                                    contentDescription = "Card ${card.pairId}",
                                    tint = card.color,
                                    modifier = Modifier.size(34.dp)
                                )
                            } else {
                                Text("?", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = SunsetOrange)
                            }
                        }
                    }
                }
            }
        }
    }
}
