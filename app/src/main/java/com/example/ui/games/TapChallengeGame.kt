package com.example.ui.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.WarmAmber
import kotlinx.coroutines.delay

@Composable
fun TapChallengeGame(
    onFinish: (score: Int, level: Int, durationSec: Int) -> Unit
) {
    val duration = 10
    var started by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }
    var timeLeftMs by remember { mutableLongStateOf(duration * 1000L) }
    var pulse by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (pulse) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 700f),
        label = "tap_scale"
    )

    LaunchedEffect(pulse) {
        if (pulse) {
            delay(65)
            pulse = false
        }
    }

    LaunchedEffect(started) {
        if (started && !ended) {
            val endAt = System.currentTimeMillis() + duration * 1000L
            while (true) {
                val rem = (endAt - System.currentTimeMillis()).coerceAtLeast(0L)
                timeLeftMs = rem
                if (rem <= 0L) {
                    ended = true
                    onFinish(taps, 1, duration)
                    break
                }
                delay(50)
            }
        }
    }

    val elapsedSec = ((duration * 1000L - timeLeftMs) / 1000f).coerceAtLeast(0.1f)
    val cps = if (started) taps / elapsedSec else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GameHudChip("Taps", "$taps", Modifier.weight(1f))
            GameHudChip("Time", "${"%.1f".format(timeLeftMs / 1000f)}s", Modifier.weight(1f))
            GameHudChip("Speed", "${"%.1f".format(cps)}/s", Modifier.weight(1f))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (!started) "Tap as fast as you can!" else if (!ended) "KEEP TAPPING!" else "Time's up!",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(24.dp))

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(240.dp)) {
                CircularProgressIndicator(
                    progress = { timeLeftMs / (duration * 1000f) },
                    modifier = Modifier.size(240.dp),
                    strokeWidth = 10.dp,
                    color = SunsetOrange,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                if (started) listOf(WarmAmber, SunsetOrange, Color(0xFFD84315))
                                else listOf(RoyalBlue, DeepSapphire)
                            )
                        )
                        .clickable(
                            enabled = !ended,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!started) started = true
                            taps++
                            pulse = true
                        }
                        .testTag("tap_challenge_pad"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (started) "$taps" else "TAP",
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (started) "POINTS" else "TO START",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                if (!started) {
                    started = true
                } else if (!ended) {
                    ended = true
                    onFinish(taps, 1, ((duration * 1000L - timeLeftMs) / 1000L).toInt().coerceAtLeast(1))
                }
            },
            enabled = !ended,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(if (!started) "Start 10s Sprint" else "Finish Early")
        }
    }
}

@Composable
fun GameHudChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
