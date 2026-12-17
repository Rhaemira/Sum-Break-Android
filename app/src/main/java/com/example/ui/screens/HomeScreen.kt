package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyCompletion
import com.example.data.LevelProgress
import com.example.data.SumBreakRepository
import com.example.data.UserStats
import com.example.engine.Difficulty
import com.example.engine.LevelCatalog
import com.example.engine.LevelDefinition
import com.example.ui.theme.LocalSumBreakPalette
import com.example.viewmodel.UiState

@Composable
fun HomeScreen(
    displayName: String?,
    userStatsState: UiState<UserStats?>,
    levelProgressState: UiState<Map<String, LevelProgress>>,
    dailyCompletionsState: UiState<Map<String, DailyCompletion>>,
    onPlayCampaignLevel: (String) -> Unit,
    onPlayDailyChallenge: () -> Unit,
    onOpenHowToPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSumBreakPalette.current
    var selectedWorld by remember { mutableIntStateOf(1) }
    val todayKey = remember { SumBreakRepository.todayDateKey() }

    val stats = (userStatsState as? UiState.Success)?.data
    val progressMap = (levelProgressState as? UiState.Success)?.data ?: emptyMap()
    val dailyMap = (dailyCompletionsState as? UiState.Success)?.data ?: emptyMap()
    val todayCompleted = dailyMap[todayKey]

    val totalStarsEarned = progressMap.values.sumOf { it.stars.toInt() }
    val worldLevels = remember(selectedWorld) {
        LevelCatalog.levels.filter { it.worldIndex == selectedWorld }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sum Break",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Welcome back, ${displayName?.substringBefore(' ') ?: "Solver"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface,
                        contentColor = palette.secondary,
                        border = BorderStroke(1.dp, palette.outline),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = palette.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "$totalStarsEarned / ${LevelCatalog.levels.size * 3}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.secondary,
                            )
                        }
                    }

                    IconButton(onClick = onOpenHowToPlay) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "How to play",
                            tint = palette.accent,
                        )
                    }
                }
            }
        }

        // Daily Challenge Featured Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = palette.surface,
                contentColor = Color.White,
                border = BorderStroke(
                    1.dp,
                    if (todayCompleted != null) palette.success.copy(alpha = 0.65f)
                    else palette.outline,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_arcade_1797416501601),
                        contentDescription = "Daily Challenge Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(26.dp)),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(palette.heroOverlayStart, palette.heroOverlayEnd)
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = Color(0xFF7DD3FC),
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "DAILY CHALLENGE • $todayKey",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7DD3FC),
                                )
                            }
                            Text(
                                text = "5×5 Wildcard Lattice",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0x33FBBF24),
                                    contentColor = Color(0xFFFBBF24),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = Color(0xFFFBBF24),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "${stats?.dailyStreak ?: 0L}d streak",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFFBBF24),
                                        )
                                    }
                                }
                                if (todayCompleted != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF34D399),
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Cleared (${todayCompleted.score} pts)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF34D399),
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onPlayDailyChallenge,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (todayCompleted != null) palette.success else palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("daily_challenge_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (todayCompleted != null) "Replay" else "Play",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        // Firestore Sync Error Surface (if any)
        if (levelProgressState is UiState.Error) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.danger.copy(alpha = 0.14f),
                    contentColor = palette.danger,
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = levelProgressState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.danger,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        // Worlds Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Campaign Worlds",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(LevelCatalog.worlds, key = { it.index }) { world ->
                        val isSelected = world.index == selectedWorld
                        val worldCleared = LevelCatalog.levels
                            .filter { it.worldIndex == world.index }
                            .count { progressMap.containsKey(it.id) }
                        Surface(
                            onClick = { selectedWorld = world.index },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) palette.surfaceElevated else palette.surface,
                            contentColor = palette.textPrimary,
                            border = BorderStroke(
                                if (isSelected) 1.75.dp else 1.dp,
                                if (isSelected) palette.accent else palette.outline,
                            ),
                            modifier = Modifier.width(180.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "WORLD ${world.index}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) palette.accent else palette.textMuted,
                                    )
                                    Text(
                                        text = "$worldCleared/6",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (worldCleared == 6) palette.success else palette.textSecondary,
                                    )
                                }
                                Text(
                                    text = world.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = world.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.secondary,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.surfaceSubtle),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction = (worldCleared / 6f).coerceIn(0f, 1f))
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(if (worldCleared == 6) palette.success else palette.accent),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // World Subtitle
        item {
            val worldInfo = LevelCatalog.worlds.first { it.index == selectedWorld }
            Text(
                text = worldInfo.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }

        // Level Cards (2-column pairs)
        val rows = worldLevels.chunked(2)
        items(rows) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for (level in pair) {
                    LevelCard(
                        level = level,
                        progress = progressMap[level.id],
                        onClick = { onPlayCampaignLevel(level.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("level_card_${level.id}"),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun LevelCard(
    level: LevelDefinition,
    progress: LevelProgress?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSumBreakPalette.current
    val diffColor = when (level.difficulty) {
        Difficulty.TUTORIAL -> palette.accent
        Difficulty.TACTICAL -> palette.success
        Difficulty.CHALLENGING -> palette.secondary
        Difficulty.MASTER -> palette.danger
    }
    val hasWildcard = level.initialCells.any { it == com.example.engine.BoardState.WILDCARD_X2 }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        contentColor = palette.textPrimary,
        border = BorderStroke(
            1.dp,
            if (progress != null) palette.success.copy(alpha = 0.5f) else palette.outline,
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = diffColor.copy(alpha = 0.14f),
                    contentColor = diffColor,
                ) {
                    Text(
                        text = "#${level.levelNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = diffColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hasWildcard) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.violet.copy(alpha = 0.18f),
                            contentColor = palette.violet,
                        ) {
                            Text(
                                text = "×2",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.violet,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.surfaceSubtle,
                        contentColor = palette.textSecondary,
                    ) {
                        Text(
                            text = "${level.rows}×${level.cols}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Text(
                text = level.title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val stars = (progress?.stars ?: 0L).toInt()
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (i <= stars) palette.secondary else palette.textMuted,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
                if (progress != null) {
                    Text(
                        text = "${progress.bestScore}p",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.success,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
