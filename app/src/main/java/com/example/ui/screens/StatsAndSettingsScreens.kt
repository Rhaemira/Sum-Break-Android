package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyCompletion
import com.example.data.LevelProgress
import com.example.data.PlayerSettings
import com.example.data.UserStats
import com.example.engine.LevelCatalog
import com.example.live.LiveActivityManager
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
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    userStatsState: UiState<UserStats?>,
    levelProgressState: UiState<Map<String, LevelProgress>>,
    dailyCompletionsState: UiState<Map<String, DailyCompletion>>,
    modifier: Modifier = Modifier,
) {
    val stats = (userStatsState as? UiState.Success)?.data
    val progressMap = (levelProgressState as? UiState.Success)?.data ?: emptyMap()
    val dailyList = ((dailyCompletionsState as? UiState.Success)?.data?.values?.toList() ?: emptyList())
        .sortedByDescending { it.dateKey }

    val totalStars = progressMap.values.sumOf { it.stars.toInt() }
    val maxStars = LevelCatalog.levels.size * 3
    val cleanClears = progressMap.values.count { it.solvedWithoutSolution }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Player Statistics", style = MaterialTheme.typography.headlineMedium)

        if (userStatsState is UiState.Loading) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else if (userStatsState is UiState.Error) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CoralPulse.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = userStatsState.message,
                    color = CoralPulse,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        // Mastery Progress Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ArcadeSlate,
            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Campaign Star Mastery", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$totalStars / $maxStars ★",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmAmber,
                    )
                }
                LinearProgressIndicator(
                    progress = { (totalStars.toFloat() / maxStars.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = WarmAmber,
                    trackColor = ArcadeNavy,
                )
                Text(
                    text = "${progressMap.size}/${LevelCatalog.levels.size} campaign boards cleared • $cleanClears without full solution",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        // 2x2 Stat Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatTileCard(
                icon = Icons.Rounded.EmojiEvents,
                label = "Total Score",
                value = (stats?.totalScore ?: 0L).toString(),
                tint = WarmAmber,
                modifier = Modifier.weight(1f),
            )
            StatTileCard(
                icon = Icons.Rounded.MergeType,
                label = "Total Merges",
                value = (stats?.totalMerges ?: 0L).toString(),
                tint = ElectricCyan,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatTileCard(
                icon = Icons.Rounded.LocalFireDepartment,
                label = "Daily Streak",
                value = "${stats?.dailyStreak ?: 0L} days",
                tint = CoralPulse,
                modifier = Modifier.weight(1f),
            )
            StatTileCard(
                icon = Icons.Rounded.Star,
                label = "Worker Hints",
                value = (stats?.hintsUsed ?: 0L).toString(),
                tint = VioletPrism,
                modifier = Modifier.weight(1f),
            )
        }

        // Daily Completions History
        Text("Recent Daily Challenges", style = MaterialTheme.typography.titleLarge)
        if (dailyList.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ArcadeSlate,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = TextMuted, modifier = Modifier.size(30.dp))
                    Text(
                        text = "No daily challenges cleared yet — tackle today's 5×5 grid from Worlds!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            dailyList.take(10).forEach { daily ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ArcadeSlate,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(daily.dateKey, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${daily.moves} moves • ${daily.timeSec}s",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = "${daily.score} pts • ${daily.stars}★",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldMint,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTileCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArcadeSlate,
        border = BorderStroke(1.dp, ArcadeOutline.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
fun SettingsScreen(
    settings: PlayerSettings,
    userEmail: String?,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleValidTargets: () -> Unit,
    onToggleWorkerBadge: () -> Unit,
    onSetLiveActivityEnabled: (Boolean) -> Unit,
    onWorkerCountChanged: (Int) -> Unit,
    onOpenHowToPlay: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onSetLiveActivityEnabled(granted)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        SettingsToggleRow(
            title = "Sound Effects",
            subtitle = "Synthesized musical chimes, combo pitches & victory fanfare",
            checked = settings.soundEnabled,
            onToggle = onToggleSound,
        )
        SettingsToggleRow(
            title = "Haptic Feedback",
            subtitle = "Tactile vibration on tile pick, hover snap & merge",
            checked = settings.hapticsEnabled,
            onToggle = onToggleHaptics,
        )
        SettingsToggleRow(
            title = "Highlight Valid Targets",
            subtitle = "Pulse adjacent mergeable tiles while dragging or selecting",
            checked = settings.showValidTargets,
            onToggle = onToggleValidTargets,
        )
        SettingsToggleRow(
            title = "Worker Pool Telemetry Badge",
            subtitle = "Show live Replicated Workers inspector button in game",
            checked = settings.showWorkerBadge,
            onToggle = onToggleWorkerBadge,
        )
        SettingsToggleRow(
            title = "Live Activities (Live Updates)",
            subtitle = "Track active puzzle progress, remaining tiles, and elapsed time on your lock screen & status chip",
            checked = settings.liveActivityEnabled,
            onToggle = {
                val target = !settings.liveActivityEnabled
                if (target &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !LiveActivityManager.hasNotificationPermission(context)
                ) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onSetLiveActivityEnabled(target)
                }
            },
        )

        if (Build.VERSION.SDK_INT >= 36 &&
            settings.liveActivityEnabled &&
            !LiveActivityManager.canPostPromotedLiveUpdates(context)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ElectricCyan.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ElectricCyan)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Promote Live Updates", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Allow promoted status-bar chips in Android Settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val promotedIntent = Intent("android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS").apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            val fallbackIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            val targetIntent = if (promotedIntent.resolveActivity(context.packageManager) != null) {
                                promotedIntent
                            } else {
                                fallbackIntent
                            }
                            context.startActivity(targetIntent)
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Enable")
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ArcadeSlate,
            border = BorderStroke(1.dp, ArcadeOutline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = ElectricCyan)
                        Text("Replicated Workers Pool", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${settings.workerCount} workers",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan,
                    )
                }
                Text(
                    text = "Number of explicit parallel coroutine workers competing on the shared search queue for hints and full solutions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Slider(
                    value = settings.workerCount.toFloat(),
                    onValueChange = { onWorkerCountChanged(it.roundToInt().coerceIn(1, 8)) },
                    valueRange = 1f..8f,
                    steps = 6,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                    ),
                )
            }
        }

        OutlinedButton(
            onClick = onOpenHowToPlay,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Icon(Icons.Rounded.HelpOutline, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(id = R.string.action_how_to_play))
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ArcadeSlate,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cloud Sync Account", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = userEmail ?: "Google Account Connected",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralPulse.copy(alpha = 0.2f),
                        contentColor = CoralPulse,
                    ),
                    modifier = Modifier.height(48.dp).testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(id = R.string.sign_out))
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        color = ArcadeSlate,
        border = BorderStroke(1.dp, ArcadeOutline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ElectricCyan,
                ),
            )
        }
    }
}

@Composable
fun HowToPlayScreen(
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ArcadeAbyss, ArcadeNavy)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("How to Play Sum Break", style = MaterialTheme.typography.headlineMedium)
            }

            RuleCard(
                icon = Icons.Rounded.GridView,
                tint = ElectricCyan,
                title = "1. Merge Adjacent Equals",
                body = "Drag or tap a tile onto a directly adjacent tile (Up, Down, Left, or Right — no diagonals) with the exact same number. They fuse into their sum (1+1→2, 2+2→4, 3+3→6).",
            )
            RuleCard(
                icon = Icons.Rounded.Block,
                tint = CoralPulse,
                title = "2. Zero Gravity & Void Barriers",
                body = "The tile you drag FROM becomes a permanent empty gap, while the sum stays on the tile you dropped ONTO. Tiles never slide or fall! Never cut the board into isolated islands.",
            )
            RuleCard(
                icon = Icons.Rounded.AutoFixHigh,
                tint = VioletPrism,
                title = "3. Wildcard ×2 Multiplier",
                body = "Special ×2 tiles can merge with ANY adjacent numbered tile (in either direction) to double its value instantly. Save them for stubborn odd-tier bridges!",
            )
            RuleCard(
                icon = Icons.Rounded.Memory,
                tint = WarmAmber,
                title = "4. Replicated Workers Hints & Solutions",
                body = "Stuck on a 5×5 or 6×6 Master board? Tap Hint to have our explicit pool of parallel Replicated Workers find your next winning move (or tell you how far to rewind!), or tap Solution to step through a full winning path.",
            )

            Button(
                onClick = onBack,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = Color(0xFF041C24),
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Got It — Let's Play", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RuleCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArcadeSlate,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tint.copy(alpha = 0.16f),
                modifier = Modifier.size(42.dp),
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(9.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = tint)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}
