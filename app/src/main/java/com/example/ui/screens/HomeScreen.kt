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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HelpOutline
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
import com.example.ui.theme.ArcadeAbyss
import com.example.ui.theme.ArcadeNavy
import com.example.ui.theme.ArcadeOutline
import com.example.ui.theme.ArcadeSlate
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrism
import com.example.ui.theme.WarmAmber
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header + Hero Card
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
                        color = Color.White,
                    )
                    Text(
                        text = "Welcome back, ${displayName?.substringBefore(' ') ?: "Solver"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ArcadeSlate,
                        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = WarmAmber,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "$totalStarsEarned / ${LevelCatalog.levels.size * 3}",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmAmber,
                            )
                        }
                    }

                    IconButton(onClick = onOpenHowToPlay) {
                        Icon(
                            imageVector = Icons.Rounded.HelpOutline,
                            contentDescription = "How to play",
                            tint = ElectricCyan,
                        )
                    }
                }
            }
        }

        // Daily Challenge Featured Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ArcadeSlate,
                border = BorderStroke(
                    1.dp,
                    if (todayCompleted != null) EmeraldMint.copy(alpha = 0.55f)
                    else ElectricCyan.copy(alpha = 0.45f),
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
                            .clip(RoundedCornerShape(24.dp)),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ArcadeAbyss.copy(alpha = 0.94f),
                                        ArcadeNavy.copy(alpha = 0.78f),
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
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
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "DAILY CHALLENGE • $todayKey",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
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
                                    color = WarmAmber.copy(alpha = 0.18f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = WarmAmber,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "${stats?.dailyStreak ?: 0L}d streak",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmAmber,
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
                                            tint = EmeraldMint,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Cleared (${todayCompleted.score} pts)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldMint,
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onPlayDailyChallenge,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (todayCompleted != null) EmeraldMint else ElectricCyan,
                                contentColor = Color(0xFF041C24),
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
                    shape = RoundedCornerShape(14.dp),
                    color = CoralPulse.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CoralPulse.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = levelProgressState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoralPulse,
                        modifier = Modifier.padding(12.dp),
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
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) ElectricCyan.copy(alpha = 0.16f) else ArcadeSlate,
                            border = BorderStroke(
                                1.5.dp,
                                if (isSelected) ElectricCyan else ArcadeOutline.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier.width(175.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "WORLD ${world.index}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) ElectricCyan else TextMuted,
                                    )
                                    Text(
                                        text = "$worldCleared/6",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (worldCleared == 6) EmeraldMint else TextSecondary,
                                    )
                                }
                                Text(
                                    text = world.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = world.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmAmber,
                                )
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
                color = TextSecondary,
            )
        }

        // Level Cards (2-column pairs for clean adaptive grid without nested scrollables)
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
    val diffColor = when (level.difficulty) {
        Difficulty.TUTORIAL -> ElectricCyan
        Difficulty.TACTICAL -> EmeraldMint
        Difficulty.CHALLENGING -> WarmAmber
        Difficulty.MASTER -> CoralPulse
    }
    val hasWildcard = level.initialCells.any { it == com.example.engine.BoardState.WILDCARD_X2 }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = ArcadeSlate,
        border = BorderStroke(
            1.dp,
            if (progress != null) EmeraldMint.copy(alpha = 0.45f) else ArcadeOutline.copy(alpha = 0.55f),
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
                    color = diffColor.copy(alpha = 0.16f),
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
                            color = VioletPrism.copy(alpha = 0.2f),
                        ) {
                            Text(
                                text = "×2",
                                style = MaterialTheme.typography.labelSmall,
                                color = VioletPrism,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ArcadeNavy,
                    ) {
                        Text(
                            text = "${level.rows}×${level.cols}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Text(
                text = level.title,
                style = MaterialTheme.typography.titleMedium,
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
                            tint = if (i <= stars) WarmAmber else TextMuted,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
                if (progress != null) {
                    Text(
                        text = "${progress.bestScore}p",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldMint,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
