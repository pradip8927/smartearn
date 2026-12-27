package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.GameSession
import com.example.data.LocalAppStrings
import com.example.data.MiniGameType
import com.example.data.SmartEarnFormat
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.SunsetOrange

@Composable
fun GameHostScreen(
    game: MiniGameType,
    isBengali: Boolean,
    onSaveResult: (score: Int, level: Int, durationSec: Int, onComplete: (GameSession?) -> Unit) -> Unit,
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)
    val strings = LocalAppStrings.current
    var roundKey by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var finishedSession by remember { mutableStateOf<GameSession?>(null) }
    var lastScore by remember { mutableIntStateOf(0) }

    val handleFinish: (Int, Int, Int) -> Unit = { score, level, duration ->
        if (!saving && finishedSession == null) {
            lastScore = score
            saving = true
            onSaveResult(score, level, duration.coerceAtLeast(1)) { sess ->
                saving = false
                finishedSession = sess ?: GameSession(
                    gameId = game.id,
                    score = score.toLong(),
                    level = level.toLong(),
                    durationSec = duration.toLong()
                )
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Shared Top Header
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExit) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.exitGame)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBengali) game.titleBn else game.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Up to ${SmartEarnFormat.formatInr(game.maxRewardPaise)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SunsetOrange
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            androidx.compose.runtime.key(roundKey) {
                when (game) {
                    MiniGameType.TAP_CHALLENGE -> TapChallengeGame(onFinish = handleFinish)
                    MiniGameType.MEMORY_MATCH -> MemoryMatchGame(onFinish = handleFinish)
                    MiniGameType.NUMBER_PUZZLE -> NumberPuzzleGame(onFinish = handleFinish)
                    MiniGameType.BUBBLE_POP -> BubblePopGame(onFinish = handleFinish)
                    MiniGameType.BLOCK_PUZZLE -> BlockPuzzleGame(onFinish = handleFinish)
                    MiniGameType.COLOR_MATCH -> ColorMatchGame(onFinish = handleFinish)
                    MiniGameType.CATCH_COIN -> CatchCoinGame(onFinish = handleFinish)
                    MiniGameType.FRUIT_SLICE -> FruitSliceGame(onFinish = handleFinish)
                }
            }

            if (saving) {
                Surface(color = Color.Black.copy(alpha = 0.4f), modifier = Modifier.fillMaxSize()) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SunsetOrange)
                    }
                }
            }
        }
    }

    finishedSession?.let { sess ->
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = if (sess.flagged) Icons.Rounded.Warning else Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (sess.flagged) RoseError else AmberPending
                )
            },
            title = {
                Text(
                    text = if (sess.flagged) "Session Flagged" else strings.gameOver,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${strings.score}: $lastScore",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (sess.flagged) {
                        Text(
                            text = sess.flagReason.ifBlank { "Abnormal play rate detected. No reward credited." },
                            style = MaterialTheme.typography.bodySmall,
                            color = RoseError,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Surface(
                            color = EmeraldSuccess.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "+${SmartEarnFormat.formatInr(sess.rewardPaise)}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldSuccess
                                )
                                Text(
                                    text = "+${sess.pointsEarned} verified ${strings.points}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        finishedSession = null
                        onExit()
                    }
                ) {
                    Text(strings.exitGame)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        finishedSession = null
                        roundKey++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange)
                ) {
                    Text(strings.playAgain)
                }
            }
        )
    }
}
