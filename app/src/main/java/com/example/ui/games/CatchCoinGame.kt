package com.example.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GoldMedal
import com.example.ui.theme.SunsetOrange
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private data class FallingItem(
    val id: Long,
    val xFraction: Float,
    val yFraction: Float,
    val isBomb: Boolean,
    val speed: Float
)

@Composable
fun CatchCoinGame(
    onFinish: (score: Int, level: Int, durationSec: Int) -> Unit
) {
    val items = remember { mutableStateListOf<FallingItem>() }
    var basketX by remember { mutableFloatStateOf(0.5f) }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var timeLeft by remember { mutableIntStateOf(25) }
    var ended by remember { mutableStateOf(false) }
    var nextId by remember { mutableStateOf(1L) }

    val level = (score / 25) + 1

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
            if (tick % (14 - level.coerceAtMost(7)) == 0 && items.size < 8) {
                items.add(
                    FallingItem(
                        id = nextId++,
                        xFraction = 0.08f + Random.nextFloat() * 0.84f,
                        yFraction = -0.05f,
                        isBomb = Random.nextFloat() < 0.22f,
                        speed = 0.018f + level * 0.002f + Random.nextFloat() * 0.008f
                    )
                )
            }
            val next = mutableListOf<FallingItem>()
            for (item in items) {
                val ny = item.yFraction + item.speed
                if (ny in 0.78f..0.90f && abs(item.xFraction - basketX) < 0.13f) {
                    if (item.isBomb) {
                        lives--
                        if (lives <= 0) {
                            ended = true
                            onFinish(score, level, (25 - timeLeft).coerceAtLeast(1))
                            return@LaunchedEffect
                        }
                    } else {
                        score += 5
                    }
                } else if (ny < 1.05f) {
                    next.add(item.copy(yFraction = ny))
                }
            }
            items.clear()
            items.addAll(next)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameHudChip("Score", "$score", Modifier.weight(1f))
            GameHudChip("Level", "$level", Modifier.weight(1f))
            GameHudChip("Time", "${timeLeft}s", Modifier.weight(1f))
            GameHudChip("Lives", "♥".repeat(lives.coerceAtLeast(0)), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(DeepSapphire, Color(0xFF0F172A))))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        basketX = (basketX + dragAmount / size.width.toFloat()).coerceIn(0.1f, 0.9f)
                    }
                }
        ) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            items.forEach { item ->
                val x = (item.xFraction * wPx).roundToInt() - 28
                val y = (item.yFraction * hPx).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x, y) }
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (item.isBomb) Color(0xFFEF4444) else GoldMedal),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.isBomb) Icons.Rounded.Dangerous else Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Player Basket
            val bx = (basketX * wPx).roundToInt() - 60
            val by = (0.83f * hPx).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(bx, by) }
                    .size(width = 96.dp, height = 44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SunsetOrange),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ShoppingBasket, "Catcher", tint = Color.White, modifier = Modifier.size(26.dp))
            }

            Text(
                text = "Drag left or right to catch coins",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp)
            )
        }
    }
}
