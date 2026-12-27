package com.example.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange
import kotlin.random.Random

private data class BlockShape(val cells: List<Pair<Int, Int>>, val color: Color)

private val blockPalette = listOf(
    BlockShape(listOf(0 to 0), Color(0xFFFF6D00)),
    BlockShape(listOf(0 to 0, 0 to 1), Color(0xFF2196F3)),
    BlockShape(listOf(0 to 0, 1 to 0), Color(0xFF10B981)),
    BlockShape(listOf(0 to 0, 0 to 1, 0 to 2), Color(0xFF0F52BA)),
    BlockShape(listOf(0 to 0, 1 to 0, 2 to 0), Color(0xFFEC4899)),
    BlockShape(listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1), Color(0xFFF59E0B)),
    BlockShape(listOf(0 to 0, 1 to 0, 1 to 1), Color(0xFF8B5CF6)),
    BlockShape(listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1), Color(0xFF06B6D4))
)

@Composable
fun BlockPuzzleGame(
    onFinish: (score: Int, level: Int, durationSec: Int) -> Unit
) {
    val size = 8
    val startTime = remember { System.currentTimeMillis() }
    var grid by remember { mutableStateOf(List(size) { List<Color?>(size) { null } }) }
    var tray by remember { mutableStateOf(List(3) { blockPalette[Random.nextInt(blockPalette.size)] as BlockShape? }) }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var linesCleared by remember { mutableIntStateOf(0) }
    var ended by remember { mutableStateOf(false) }

    fun canPlace(board: List<List<Color?>>, shape: BlockShape, r0: Int, c0: Int): Boolean {
        return shape.cells.all { (dr, dc) ->
            val r = r0 + dr
            val c = c0 + dc
            r in 0 until size && c in 0 until size && board[r][c] == null
        }
    }

    fun anyMoveLeft(board: List<List<Color?>>, pieces: List<BlockShape?>): Boolean {
        val active = pieces.filterNotNull()
        if (active.isEmpty()) return true
        return active.any { shape ->
            (0 until size).any { r -> (0 until size).any { c -> canPlace(board, shape, r, c) } }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameHudChip("Score", "$score", Modifier.weight(1f))
            GameHudChip("Lines", "$linesCleared", Modifier.weight(1f))
            GameHudChip("Level", "${(linesCleared / 3) + 1}", Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
                for (r in 0 until size) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until size) {
                            val cellColor = grid[r][c]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cellColor ?: MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                    .clickable(enabled = !ended) {
                                        val piece = tray.getOrNull(selectedIdx) ?: return@clickable
                                        if (!canPlace(grid, piece, r, c)) return@clickable

                                        val mutable = grid.map { it.toMutableList() }
                                        piece.cells.forEach { (dr, dc) ->
                                            mutable[r + dr][c + dc] = piece.color
                                        }
                                        val fullRows = (0 until size).filter { row -> mutable[row].all { it != null } }
                                        val fullCols = (0 until size).filter { col -> (0 until size).all { row -> mutable[row][col] != null } }
                                        fullRows.forEach { row -> for (col in 0 until size) mutable[row][col] = null }
                                        fullCols.forEach { col -> for (row in 0 until size) mutable[row][col] = null }

                                        val cleared = fullRows.size + fullCols.size
                                        linesCleared += cleared
                                        score += piece.cells.size * 5 + cleared * 40
                                        grid = mutable.map { it.toList() }

                                        val newTray = tray.toMutableList()
                                        newTray[selectedIdx] = null
                                        val refill = if (newTray.all { it == null }) {
                                            List(3) { blockPalette[Random.nextInt(blockPalette.size)] as BlockShape? }
                                        } else newTray
                                        tray = refill
                                        val nextSel = refill.indexOfFirst { it != null }
                                        if (nextSel >= 0) selectedIdx = nextSel

                                        if (!anyMoveLeft(grid, refill)) {
                                            ended = true
                                            val dur = ((System.currentTimeMillis() - startTime) / 1000L).toInt().coerceAtLeast(3)
                                            onFinish(score, (linesCleared / 3) + 1, dur)
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Select a block, then tap a grid cell to place it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            tray.forEachIndexed { idx, piece ->
                val selected = idx == selectedIdx && piece != null
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) SunsetOrange else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable(enabled = piece != null && !ended) { selectedIdx = idx }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (piece != null) {
                            MiniShapePreview(piece)
                        } else {
                            Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                if (!ended) {
                    ended = true
                    val dur = ((System.currentTimeMillis() - startTime) / 1000L).toInt().coerceAtLeast(3)
                    onFinish(score, (linesCleared / 3) + 1, dur)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Finish & Save Score")
        }
    }
}

@Composable
private fun MiniShapePreview(shape: BlockShape) {
    val maxR = shape.cells.maxOf { it.first }
    val maxC = shape.cells.maxOf { it.second }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for (r in 0..maxR) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (c in 0..maxC) {
                    val filled = (r to c) in shape.cells
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (filled) shape.color else Color.Transparent)
                    )
                }
            }
        }
    }
}
