package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.runtime.rememberCoroutineScope
import com.example.BuildConfig
import com.example.R
import com.example.data.AppUpdateConfig
import com.example.data.DailyCompletion
import com.example.data.LevelProgress
import com.example.data.PlayerSettings
import com.example.data.UserStats
import com.example.engine.LevelCatalog
import com.example.live.LiveActivityManager
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.LocalSumBreakPalette
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.contrastOn
import com.example.ui.theme.paletteForTheme
import com.example.viewmodel.UiState
import com.example.widget.WidgetThemeRenderer
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    userStatsState: UiState<UserStats?>,
    levelProgressState: UiState<Map<String, LevelProgress>>,
    dailyCompletionsState: UiState<Map<String, DailyCompletion>>,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSumBreakPalette.current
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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Player Statistics",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary,
        )

        if (userStatsState is UiState.Loading) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent)
            }
        } else if (userStatsState is UiState.Error) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.danger.copy(alpha = 0.14f),
                contentColor = palette.danger,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = userStatsState.message,
                    color = palette.danger,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        // Mastery Progress Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, palette.outline),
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
                    Text(
                        text = "Campaign Star Mastery",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "$totalStars / $maxStars ★",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.secondary,
                    )
                }
                LinearProgressIndicator(
                    progress = { (totalStars.toFloat() / maxStars.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = palette.secondary,
                    trackColor = palette.surfaceSubtle,
                )
                Text(
                    text = "${progressMap.size}/${LevelCatalog.levels.size} campaign boards cleared • $cleanClears without full solution",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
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
                tint = palette.secondary,
                modifier = Modifier.weight(1f),
            )
            StatTileCard(
                icon = Icons.AutoMirrored.Rounded.MergeType,
                label = "Total Merges",
                value = (stats?.totalMerges ?: 0L).toString(),
                tint = palette.accent,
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
                tint = palette.danger,
                modifier = Modifier.weight(1f),
            )
            StatTileCard(
                icon = Icons.Rounded.Star,
                label = "Worker Hints",
                value = (stats?.hintsUsed ?: 0L).toString(),
                tint = palette.violet,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = "Recent Daily Challenges",
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary,
        )

        if (dailyList.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                contentColor = palette.textPrimary,
                border = BorderStroke(1.dp, palette.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(30.dp))
                    Text(
                        text = "No daily challenges cleared yet — tackle today's 5×5 grid from Worlds!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }
        } else {
            dailyList.take(10).forEach { daily ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    contentColor = palette.textPrimary,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(daily.dateKey, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                "${daily.moves} moves • ${daily.timeSec}s",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                        }
                        Text(
                            text = "${daily.score} pts • ${daily.stars}★",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.success,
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
    val palette = LocalSumBreakPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        contentColor = palette.textPrimary,
        border = BorderStroke(1.dp, palette.outline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
    }
}

@Composable
fun SettingsScreen(
    settings: PlayerSettings,
    userEmail: String?,
    isAccountActionBusy: Boolean,
    accountStatusMessage: String?,
    onDismissAccountStatus: () -> Unit,
    onSelectTheme: (AppThemeOption) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectIconTheme: (AppThemeOption) -> Unit,
    onSetSyncIconWithTheme: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleValidTargets: () -> Unit,
    onToggleWorkerBadge: () -> Unit,
    onSetLiveActivityEnabled: (Boolean) -> Unit,
    onWorkerCountChanged: (Int) -> Unit,
    onOpenHowToPlay: () -> Unit,
    onResetAllProgress: () -> Unit,
    onDeleteAccountAndData: () -> Unit,
    onSignOut: () -> Unit,
    updateAvailableConfig: AppUpdateConfig? = null,
    onCheckForUpdates: (suspend () -> String?)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSumBreakPalette.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()
    val previewDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var updateCheckMessage by remember { mutableStateOf<String?>(null) }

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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary,
        )

        AnimatedVisibility(visible = accountStatusMessage != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.accent.copy(alpha = 0.14f),
                contentColor = palette.textPrimary,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = accountStatusMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismissAccountStatus) {
                        Text("OK", color = palette.accent)
                    }
                }
            }
        }

        // Appearance Mode (System / Light / Dark) & 8 Color Themes
        SectionHeader("Appearance & Themes")
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, palette.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (palette.isLight) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text("Brightness Mode", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    Text(
                        text = if (previewDark) "Dark" else "Light",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted,
                    )
                }

                // Segmented 3-way pill selector: System / Light / Dark
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceSubtle,
                    border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            val icon = when (mode) {
                                ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                            }
                            Surface(
                                onClick = { onSelectThemeMode(mode) },
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) palette.accent else Color.Transparent,
                                contentColor = if (selected) palette.onAccent else palette.textSecondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("theme_mode_${mode.id}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) palette.onAccent else palette.textSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) palette.onAccent else palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Text("Color Theme", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }

                AppThemeOption.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { option ->
                            val selected = settings.themeOption == option
                            val preview = remember(option, previewDark) {
                                paletteForTheme(option, darkTheme = previewDark)
                            }
                            Surface(
                                onClick = { onSelectTheme(option) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) palette.accent.copy(alpha = 0.14f) else palette.surfaceSubtle,
                                contentColor = palette.textPrimary,
                                border = BorderStroke(
                                    if (selected) 1.75.dp else 1.dp,
                                    if (selected) palette.accent else palette.outline.copy(alpha = 0.65f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_option_${option.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(preview.bgTop, preview.accent)))
                                            .border(1.5.dp, preview.secondary, CircleShape),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary,
                                        )
                                        Text(
                                            text = option.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // App Icon & Widget Style Picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Column {
                            Text("App Icon & Widget Badge", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = if (settings.syncIconWithTheme) "Synced automatically to Color Theme" else "Custom launcher & widget icon: ${settings.iconThemeOption.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                    Switch(
                        checked = settings.syncIconWithTheme,
                        onCheckedChange = { onSetSyncIconWithTheme(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onAccent,
                            checkedTrackColor = palette.accent,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.surfaceSubtle,
                        ),
                        modifier = Modifier.testTag("sync_icon_theme_switch"),
                    )
                }

                AppThemeOption.entries.chunked(4).forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowIcons.forEach { iconOpt ->
                            val selected = settings.iconThemeOption == iconOpt
                            val spec = remember(iconOpt) { WidgetThemeRenderer.iconVisualSpec(iconOpt) }
                            Surface(
                                onClick = { onSelectIconTheme(iconOpt) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) palette.accent.copy(alpha = 0.14f) else palette.surfaceSubtle,
                                border = BorderStroke(
                                    if (selected) 1.75.dp else 1.dp,
                                    if (selected) palette.accent else palette.outline.copy(alpha = 0.65f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("icon_option_${iconOpt.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(spec.bgStartArgb), Color(spec.bgEndArgb))
                                                )
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = Color.White.copy(alpha = 0.22f),
                                                shape = RoundedCornerShape(10.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(RoundedCornerShape(2.5.dp))
                                                        .background(Color(spec.tileTopLeftArgb)),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(RoundedCornerShape(2.5.dp))
                                                        .background(Color(spec.tileTopRightArgb)),
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(RoundedCornerShape(2.5.dp))
                                                        .background(Color(spec.tileBottomLeftArgb)),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(RoundedCornerShape(2.5.dp))
                                                        .background(Color(spec.tileBottomRightArgb)),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = iconOpt.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) palette.accent else palette.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gameplay & Audio
        SectionHeader("Audio & Gameplay")
        SettingsToggleRow(
            title = "Sound Effects",
            subtitle = "Warm marimba & glass chimes with combo harmonies",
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
                color = palette.accent.copy(alpha = 0.12f),
                contentColor = palette.textPrimary,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = palette.accent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Promote Live Updates", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text(
                            text = "Allow promoted status-bar chips in Android Settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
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
                        Text("Enable", color = palette.accent)
                    }
                }
            }
        }

        // Replicated Workers Count (Tactile Slider)
        SectionHeader("Solver Engine")
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, palette.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = palette.accent)
                        Text("Replicated Workers Pool", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent.copy(alpha = 0.14f),
                        contentColor = palette.accent,
                    ) {
                        Text(
                            text = "${settings.workerCount} workers",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    text = "Explicit parallel coroutine workers running 100% locally on-device (no internet required) to find hints and complete solutions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                Slider(
                    value = settings.workerCount.toFloat(),
                    onValueChange = { raw ->
                        val snapped = raw.roundToInt().coerceIn(1, 8)
                        if (snapped != settings.workerCount) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onWorkerCountChanged(snapped)
                        }
                    },
                    valueRange = 1f..8f,
                    steps = 6,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.surfaceSubtle,
                        activeTickColor = palette.onAccent.copy(alpha = 0.65f),
                        inactiveTickColor = palette.outline,
                    ),
                    modifier = Modifier.testTag("worker_count_slider"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    (1..8).forEach { count ->
                        val active = settings.workerCount == count
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) palette.accent else palette.textMuted,
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onOpenHowToPlay,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.outline),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = palette.accent)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(id = R.string.action_how_to_play), color = palette.textPrimary)
        }

        // Account & Cloud Data
        SectionHeader("Account & Cloud Data")
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, palette.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cloud Sync Account", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            text = userEmail ?: "Google Account Connected",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                    Button(
                        onClick = onSignOut,
                        enabled = !isAccountActionBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceElevated,
                            contentColor = palette.textPrimary,
                        ),
                        modifier = Modifier.height(48.dp).testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(id = R.string.sign_out))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        enabled = !isAccountActionBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("reset_progress_button"),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Progress", color = palette.secondary)
                    }

                    Button(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isAccountActionBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.danger.copy(alpha = 0.16f),
                            contentColor = palette.danger,
                        ),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("delete_account_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Data")
                    }
                }
            }
        }
        if (onCheckForUpdates != null) {
            val hasPendingUpdate = updateAvailableConfig?.isUpdateAvailableFor(
                BuildConfig.VERSION_CODE,
                BuildConfig.VERSION_NAME,
            ) == true
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                contentColor = palette.textPrimary,
                border = BorderStroke(
                    width = if (hasPendingUpdate) 1.5.dp else 1.dp,
                    color = if (hasPendingUpdate) palette.accent.copy(alpha = 0.65f) else palette.outline,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = if (hasPendingUpdate) palette.accent else palette.textSecondary,
                            )
                            Column {
                                Text(
                                    text = if (hasPendingUpdate) {
                                        "Update Available"
                                    } else {
                                        "App Version"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = if (hasPendingUpdate) {
                                        val latest = updateAvailableConfig?.latestVersionName?.ifBlank {
                                            "Build ${updateAvailableConfig.latestVersionCode}"
                                        } ?: ""
                                        "v${BuildConfig.VERSION_NAME} → v${latest.removePrefix("v")}"
                                    } else {
                                        "v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (hasPendingUpdate) palette.accent else palette.textSecondary,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                if (!isCheckingUpdates) {
                                    scope.launch {
                                        isCheckingUpdates = true
                                        updateCheckMessage = null
                                        updateCheckMessage = onCheckForUpdates.invoke()
                                        isCheckingUpdates = false
                                    }
                                }
                            },
                            enabled = !isCheckingUpdates,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (hasPendingUpdate) palette.accent else palette.outline,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("check_updates_button"),
                        ) {
                            Text(
                                text = when {
                                    isCheckingUpdates -> stringResource(R.string.settings_updates_checking)
                                    hasPendingUpdate -> stringResource(R.string.update_action_now)
                                    else -> stringResource(R.string.settings_check_updates)
                                },
                                color = if (hasPendingUpdate) palette.accent else palette.textPrimary,
                            )
                        }
                    }
                    AnimatedVisibility(visible = updateCheckMessage != null) {
                        Text(
                            text = updateCheckMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }

        Text(
            text = "Sum Break v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.labelMedium,
            color = palette.textMuted,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 8.dp),
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Reset Cloud Progress?") },
            text = {
                Text("This permanently clears all your campaign stars, best scores, and daily challenge streaks from Cloud Firestore and this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAllProgress()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.secondary,
                        contentColor = contrastOn(palette.secondary),
                    ),
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = palette.textPrimary)
                }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Delete Account & Data?") },
            text = {
                Text("This wipes all your Cloud Firestore progress, clears offline cache, and deletes your Sum Break account session. Signing in again will start completely fresh.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountAndData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.danger,
                        contentColor = contrastOn(palette.danger),
                    ),
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = palette.textPrimary)
                }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    val palette = LocalSumBreakPalette.current
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = palette.textMuted,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val palette = LocalSumBreakPalette.current
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        contentColor = palette.textPrimary,
        border = BorderStroke(1.dp, palette.outline),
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
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccent,
                    checkedTrackColor = palette.accent,
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.surfaceSubtle,
                ),
            )
        }
    }
}

@Composable
fun HowToPlayScreen(
    onBack: () -> Unit,
) {
    val palette = LocalSumBreakPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary,
                    )
                }
                Text(
                    text = "How to Play Sum Break",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
            }

            RuleCard(
                icon = Icons.Rounded.GridView,
                tint = palette.accent,
                title = "1. Merge Adjacent Equals",
                body = "Drag or tap a tile onto a directly adjacent tile (Up, Down, Left, or Right — no diagonals) with the exact same number. They fuse into their sum (1+1→2, 2+2→4, 3+3→6).",
            )
            RuleCard(
                icon = Icons.Rounded.Block,
                tint = palette.danger,
                title = "2. Zero Gravity & Void Barriers",
                body = "The tile you drag FROM becomes a permanent empty gap, while the sum stays on the tile you dropped ONTO. Tiles never slide or fall! Never cut the board into isolated islands.",
            )
            RuleCard(
                icon = Icons.Rounded.AutoFixHigh,
                tint = palette.violet,
                title = "3. Wildcard ×2 Multiplier",
                body = "Special ×2 tiles can merge with ANY adjacent numbered tile (in either direction) to double its value instantly. Save them for stubborn odd-tier bridges!",
            )
            RuleCard(
                icon = Icons.Rounded.Memory,
                tint = palette.secondary,
                title = "4. Replicated Workers Hints & Solutions",
                body = "Stuck on a 5×5 or 6×6 Master board? Tap Hint to have our explicit pool of parallel Replicated Workers highlight and preview your next winning move (or pinpoint how many moves to rewind!), or tap Solution to step through a full winning path.",
            )

            Button(
                onClick = onBack,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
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
    val palette = LocalSumBreakPalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surface,
        contentColor = palette.textPrimary,
        border = BorderStroke(1.dp, palette.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tint.copy(alpha = 0.14f),
                modifier = Modifier.size(42.dp),
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(9.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = tint)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
        }
    }
}
