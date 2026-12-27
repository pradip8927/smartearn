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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun NumberPuzzleGame(
    onFinish: (score: Int, level: Int, durationSec: Int) -> Unit
) {
    var gridSize by remember { mutableIntStateOf(3) } // 3x3 or 4x4

    fun generateSolvableBoard(size: Int): List<Int> {
        val board = ((1 until size * size).toList() + 0).toMutableList()
        var emptyIdx = size * size - 1
        val steps = if (size == 3) 45 else 90
        var prevEmpty = -1
        repeat(steps) {
            val r = emptyIdx / size
            val c = emptyIdx % size
            val neighbors = mutableListOf<Int>()
            if (r > 0) neighbors.add((r - 1) * size + c)
            if (r < size - 1) neighbors.add((r + 1) * size + c)
            if (c > 0) neighbors.add(r * size + (c - 1))
            if (c < size - 1) neighbors.add(r * size + (c + 1))
            val candidates = neighbors.filter { it != prevEmpty }.ifEmpty { neighbors }
            val next = candidates[Random.nextInt(candidates.size)]
            board[emptyIdx] = board[next]
            board[next] = 0
            prevEmpty = emptyIdx
            emptyIdx = next
        }
        return board
    }

    var board by remember(gridSize) { mutableStateOf(generateSolvableBoard(gridSize)) }
    var moves by remember(gridSize) { mutableIntStateOf(0) }
    var elapsedSec by remember(gridSize) { mutableIntStateOf(0) }
    var solved by remember(gridSize) { mutableStateOf(false) }

    val target = remember(gridSize) { (1 until gridSize * gridSize).toList() + 0 }

    LaunchedEffect(gridSize, solved) {
        while (!solved) {
            delay(1000)
            elapsedSec++
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = gridSize == 3, onClick = { gridSize = 3 }, label = { Text("3×3 Easy") })
            FilterChip(selected = gridSize == 4, onClick = { gridSize = 4 }, label = { Text("4×4 Pro") })
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameHudChip("Moves", "$moves", Modifier.weight(1f))
            GameHudChip("Time", "${elapsedSec}s", Modifier.weight(1f))
            GameHudChip("Level", if (gridSize == 3) "1" else "2", Modifier.weight(1f))
        }
        Spacer(Modifier.height(22.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until gridSize) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until gridSize) {
                            val idx = r * gridSize + c
                            val value = board[idx]
                            val correctPos = value != 0 && value == idx + 1
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            value == 0 -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                            correctPos -> Brush.linearGradient(listOf(EmeraldSuccess, Color(0xFF059669)))
                                            else -> Brush.linearGradient(listOf(RoyalBlue, DeepSapphire))
                                        }
                                    )
                                    .clickable(enabled = value != 0 && !solved) {
                                        val emptyIdx = board.indexOf(0)
                                        val er = emptyIdx / gridSize
                                        val ec = emptyIdx % gridSize
                                        val isAdjacent = (kotlin.math.abs(r - er) + kotlin.math.abs(c - ec)) == 1
                                        if (isAdjacent) {
                                            val updated = board.toMutableList()
                                            updated[emptyIdx] = value
                                            updated[idx] = 0
                                            board = updated
                                            moves++
                                            if (updated == target) {
                                                solved = true
                                                val base = if (gridSize == 3) 200 else 450
                                                val score = (base + (150 - moves - elapsedSec).coerceAtLeast(20))
                                                onFinish(score, if (gridSize == 3) 1 else 2, elapsedSec.coerceAtLeast(2))
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (value != 0) {
                                    Text(
                                        text = "$value",
                                        fontSize = if (gridSize == 3) 32.sp else 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "Arrange numbers in order from 1 to ${gridSize * gridSize - 1}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                board = generateSolvableBoard(gridSize)
                moves = 0
                elapsedSec = 0
                solved = false
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Shuffle Board")
        }
    }
}
