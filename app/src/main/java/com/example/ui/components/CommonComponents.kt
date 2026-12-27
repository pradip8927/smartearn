package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MiniGameType
import com.example.data.SmartEarnFormat
import com.example.ui.theme.AmberPending
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.WarmAmber

fun gameIcon(type: MiniGameType): ImageVector = when (type) {
    MiniGameType.TAP_CHALLENGE -> Icons.Rounded.TouchApp
    MiniGameType.MEMORY_MATCH -> Icons.Rounded.GridView
    MiniGameType.NUMBER_PUZZLE -> Icons.Rounded.ViewModule
    MiniGameType.BUBBLE_POP -> Icons.Rounded.Bolt
    MiniGameType.BLOCK_PUZZLE -> Icons.Rounded.Extension
    MiniGameType.COLOR_MATCH -> Icons.Rounded.Palette
    MiniGameType.CATCH_COIN -> Icons.Rounded.Savings
    MiniGameType.FRUIT_SLICE -> Icons.Rounded.Spa
}

fun gameGradient(type: MiniGameType): List<Color> = when (type) {
    MiniGameType.TAP_CHALLENGE -> listOf(Color(0xFFFF6D00), Color(0xFFFF9800))
    MiniGameType.MEMORY_MATCH -> listOf(Color(0xFF0F52BA), Color(0xFF2196F3))
    MiniGameType.NUMBER_PUZZLE -> listOf(Color(0xFF1565C0), Color(0xFF00ACC1))
    MiniGameType.BUBBLE_POP -> listOf(Color(0xFFE65100), Color(0xFFFF5252))
    MiniGameType.BLOCK_PUZZLE -> listOf(Color(0xFF1E3A8A), Color(0xFF6366F1))
    MiniGameType.COLOR_MATCH -> listOf(Color(0xFF0284C7), Color(0xFF10B981))
    MiniGameType.CATCH_COIN -> listOf(Color(0xFFD97706), Color(0xFFFBBF24))
    MiniGameType.FRUIT_SLICE -> listOf(Color(0xFFEA580C), Color(0xFFEC4899))
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun StatusPill(status: String, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status.uppercase()) {
        "SUCCESS", "APPROVED", "VERIFIED" -> EmeraldSuccess.copy(alpha = 0.16f) to EmeraldSuccess
        "PENDING", "SUBMITTED" -> AmberPending.copy(alpha = 0.18f) to Color(0xFFD97706)
        "PROCESSING" -> RoyalBlue.copy(alpha = 0.16f) to RoyalBlue
        "FAILED", "REJECTED", "FLAGGED" -> RoseError.copy(alpha = 0.16f) to RoseError
        "REVERSED" -> Color(0xFF64748B).copy(alpha = 0.18f) to Color(0xFF64748B)
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(color = bg, shape = RoundedCornerShape(999.dp), modifier = modifier) {
        Text(
            text = status.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun HeroBannerImage(
    drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    AsyncImage(
        model = drawableRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Inbox,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun WalletBalanceHeroCard(
    label: String,
    balancePaise: Long,
    availablePaise: Long,
    pendingPaise: Long,
    todayPaise: Long,
    availableLabel: String,
    pendingLabel: String,
    todayLabel: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
    ) {
        HeroBannerImage(
            drawableRes = R.drawable.img_wallet_banner,
            contentDescription = "Wallet background",
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xCC0A2463),
                            Color(0x990F52BA),
                            Color(0xAAFF6D00)
                        )
                    )
                )
        )
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = SmartEarnFormat.formatInr(balancePaise),
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroMiniStat(availableLabel, SmartEarnFormat.formatInr(availablePaise), Modifier.weight(1f))
                HeroMiniStat(pendingLabel, SmartEarnFormat.formatInr(pendingPaise), Modifier.weight(1f))
                HeroMiniStat(todayLabel, SmartEarnFormat.formatInr(todayPaise), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DailyStreakStrip(
    currentStreak: Int,
    claimedToday: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SmartEarnFormat.checkInRewardsPaise.forEachIndexed { idx, reward ->
            val day = idx + 1
            val isCompleted = day <= currentStreak
            val isTodayNext = !claimedToday && day == ((currentStreak % 7) + 1)
            val bgBrush = when {
                isCompleted -> Brush.verticalGradient(listOf(EmeraldSuccess, Color(0xFF059669)))
                isTodayNext -> Brush.verticalGradient(listOf(SunsetOrange, WarmAmber))
                else -> Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
            val textColor = if (isCompleted || isTodayNext) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgBrush)
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "D$day",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = textColor
                    )
                    Spacer(Modifier.height(2.dp))
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Day $day claimed",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = "₹${reward / 100.0}".removeSuffix(".0"),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiniGameTile(
    game: MiniGameType,
    isBengali: Boolean,
    disabled: Boolean,
    playLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = gameGradient(game)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = !disabled, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(colors)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = gameIcon(game),
                        contentDescription = game.titleEn,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Surface(
                    color = if (disabled) MaterialTheme.colorScheme.surfaceVariant else SunsetOrange.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (disabled) "Paused" else "Up to ${SmartEarnFormat.formatInr(game.maxRewardPaise)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (disabled) MaterialTheme.colorScheme.onSurfaceVariant else SunsetOrange,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (isBengali) game.titleBn else game.titleEn,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = if (isBengali) game.subtitleBn else game.subtitleEn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (disabled) MaterialTheme.colorScheme.surfaceVariant
                        else RoyalBlue.copy(alpha = 0.12f)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (disabled) "Disabled" else playLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (disabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
