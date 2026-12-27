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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material3.Icon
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
import com.example.ui.theme.DeepSapphire
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private data class Bubble(
    val id: Long,
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Int,
    val color: Color,
    val speed: Float,
    val isBomb: Boolean,
    val value: Int
)

@Composable
fun BubblePopGame(
    onFinish: (score: Int, level: Int, durationSec: Int) -> Unit
) {
    val palette = remember {
        listOf(Color(0xFFFF6D00), Color(0xFF2196F3), Color(0xFF10B981), Color(0xFFEC4899), Color(0xFFFFC107))
    }
    val bubbles = remember { mutableStateListOf<Bubble>() }
    var score by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(25) }
    var lives by remember { mutableIntStateOf(3) }
    var ended by remember { mutableStateOf(false) }
    var nextId by remember { mutableStateOf(1L) }

    val level = (score / 25) + 1

    LaunchedEffect(ended) {
        if (ended) return@LaunchedEffect
        var tick = 0
        while (!ended) {
            delay(50)
            tick++
            if (tick % 20 == 0) {
                timeLeft--
                if (timeLeft <= 0) {
                    ended = true
                    onFinish(score, level, 25)
                    break
                }
            }
            if (tick % (10 - level.coerceAtMost(5)) == 0 && bubbles.size < 10) {
                val bomb = Random.nextFloat() < 0.16f
                bubbles.add(
                    Bubble(
                        id = nextId++,
                        xFraction = 0.08f + Random.nextFloat() * 0.78f,
                        yFraction = 1.05f,
                        radiusDp = if (bomb) 56 else Random.nextInt(54, 72),
                        color = if (bomb) Color(0xFF1F2937) else palette[Random.nextInt(palette.size)],
                        speed = 0.014f + (level * 0.002f) + Random.nextFloat() * 0.01f,
                        isBomb = bomb,
                        value = if (Random.nextFloat() < 0.25f) 3 else 1
                    )
                )
            }
            val updated = bubbles.mapNotNull { b ->
                val ny = b.yFraction - b.speed
                if (ny < -0.15f) null else b.copy(yFraction = ny)
            }
            bubbles.clear()
            bubbles.addAll(updated)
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
                .background(Brush.verticalGradient(listOf(DeepSapphire, Color(0xFF1565C0))))
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()
            bubbles.forEach { b ->
                val x = (b.xFraction * widthPx).roundToInt()
                val y = (b.yFraction * heightPx).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x, y) }
                        .size(b.radiusDp.dp)
                        .clip(CircleShape)
                        .background(
                            if (b.isBomb) Brush.radialGradient(listOf(Color(0xFFEF4444), Color(0xFF111827)))
                            else Brush.radialGradient(listOf(Color.White.copy(alpha = 0.75f), b.color))
                        )
                        .clickable(enabled = !ended) {
                            bubbles.remove(b)
                            if (b.isBomb) {
                                lives--
                                if (lives <= 0) {
                                    ended = true
                                    onFinish(score, level, (25 - timeLeft).coerceAtLeast(1))
                                }
                            } else {
                                score += b.value
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (b.isBomb) {
                        Icon(Icons.Rounded.Dangerous, "Hazard", tint = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("+${b.value}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(
                text = "Tap bubbles • Avoid dark bombs!",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
            )
        }
    }
}
