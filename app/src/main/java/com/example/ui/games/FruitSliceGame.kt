package com.example.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private data class FlyingTarget(
    val id: Long,
    val emoji: String,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val isBomb: Boolean,
    val color: Color
)

@Composable
fun FruitSliceGame(
    onFinish: (score: Int, level: Int, durationSec: Int) -> Unit
) {
    val fruits = remember {
        listOf(
            "O" to Color(0xFFFF6D00),
            "M" to Color(0xFFF59E0B),
            "W" to Color(0xFF10B981),
            "B" to Color(0xFF8B5CF6),
            "S" to Color(0xFFEC4899)
        )
    }
    val fruitNames = remember { mapOf("O" to "Orange", "M" to "Mango", "W" to "Melon", "B" to "Berry", "S" to "Slice") }
    val targets = remember { mutableStateListOf<FlyingTarget>() }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var timeLeft by remember { mutableIntStateOf(25) }
    var ended by remember { mutableStateOf(false) }
    var nextId by remember { mutableStateOf(1L) }

    val level = (score / 30) + 1

    LaunchedEffect(ended) {
        if (ended) return@LaunchedEffect
        var tick = 0
        while (!ended) {
            delay(40)
            tick++
            if (tick % 25 == 0) {
                timeLeft--
                if (timeLeft <= 0) {
                    ended = true
                    onFinish(score, level, 25)
                    break
                }
            }
            if (tick % 22 == 0 && targets.size < 6) {
                val bomb = Random.nextFloat() < 0.2f
                val (label, col) = fruits[Random.nextInt(fruits.size)]
                targets.add(
                    FlyingTarget(
                        id = nextId++,
                        emoji = if (bomb) "!" else label,
                        x = 0.15f + Random.nextFloat() * 0.7f,
                        y = 1.0f,
                        vx = (Random.nextFloat() - 0.5f) * 0.014f,
                        vy = -(0.044f + Random.nextFloat() * 0.012f),
                        isBomb = bomb,
                        color = if (bomb) Color(0xFF111827) else col
                    )
                )
            }
            val updated = targets.mapNotNull { t ->
                val nx = (t.x + t.vx).coerceIn(0.05f, 0.9f)
                val ny = t.y + t.vy
                val nvy = t.vy + 0.0014f
                if (ny > 1.15f && nvy > 0f) null else t.copy(x = nx, y = ny, vy = nvy)
            }
            targets.clear()
            targets.addAll(updated)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameHudChip("Score", "$score", Modifier.weight(1f))
            GameHudChip("Combo", "x$combo", Modifier.weight(1f))
            GameHudChip("Time", "${timeLeft}s", Modifier.weight(1f))
            GameHudChip("Lives", "♥".repeat(lives.coerceAtLeast(0)), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1E1B4B), Color(0xFF0F172A))))
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            targets.forEach { t ->
                val x = (t.x * wPx).roundToInt() - 32
                val y = (t.y * hPx).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x, y) }
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            if (t.isBomb) Brush.radialGradient(listOf(Color(0xFFEF4444), Color(0xFF111827)))
                            else Brush.radialGradient(listOf(Color.White.copy(alpha = 0.5f), t.color))
                        )
                        .clickable(enabled = !ended) {
                            targets.remove(t)
                            if (t.isBomb) {
                                combo = 0
                                lives--
                                if (lives <= 0) {
                                    ended = true
                                    onFinish(score, level, (25 - timeLeft).coerceAtLeast(1))
                                }
                            } else {
                                combo++
                                score += 3 + (combo / 4)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (t.isBomb) "BOMB" else fruitNames[t.emoji]?.take(3)?.uppercase() ?: "FRT",
                        color = Color.White,
                        fontSize = if (t.isBomb) 11.sp else 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = "Tap flying fruits quickly • Avoid bombs!",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
            )
        }
    }
}
