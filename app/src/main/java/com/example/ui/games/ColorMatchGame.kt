package com.example.ui.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun ColorMatchGame(
    onFinish: (score: Int, level: Int, durationSec: Int) -> Unit
) {
    val colors = remember {
        listOf(
            "BLUE" to Color(0xFF2196F3),
            "ORANGE" to Color(0xFFFF6D00),
            "GREEN" to Color(0xFF10B981),
            "RED" to Color(0xFFEF4444),
            "PURPLE" to Color(0xFF8B5CF6)
        )
    }

    fun nextRound(): Triple<String, Color, Boolean> {
        val wordIdx = Random.nextInt(colors.size)
        val shouldMatch = Random.nextBoolean()
        val inkIdx = if (shouldMatch) wordIdx else (wordIdx + Random.nextInt(1, colors.size)) % colors.size
        return Triple(colors[wordIdx].first, colors[inkIdx].second, shouldMatch)
    }

    var round by remember { mutableStateOf(nextRound()) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(20) }
    var ended by remember { mutableStateOf(false) }

    LaunchedEffect(ended) {
        while (!ended) {
            delay(1000)
            timeLeft--
            if (timeLeft <= 0) {
                ended = true
                onFinish(score, (score / 25) + 1, 20)
            }
        }
    }

    fun answer(userSaysMatch: Boolean) {
        if (ended) return
        if (userSaysMatch == round.third) {
            streak++
            score += 4 + (streak / 3)
        } else {
            streak = 0
            score = (score - 2).coerceAtLeast(0)
        }
        round = nextRound()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameHudChip("Score", "$score", Modifier.weight(1f))
            GameHudChip("Streak", "x$streak", Modifier.weight(1f))
            GameHudChip("Time", "${timeLeft}s", Modifier.weight(1f))
        }

        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Does the WORD match the INK color?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    text = round.first,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = round.second
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Button(
                onClick = { answer(false) },
                enabled = !ended,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                modifier = Modifier.weight(1f).height(64.dp)
            ) {
                Text("NO", style = MaterialTheme.typography.titleLarge)
            }
            Button(
                onClick = { answer(true) },
                enabled = !ended,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                modifier = Modifier.weight(1f).height(64.dp)
            ) {
                Text("MATCH", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
