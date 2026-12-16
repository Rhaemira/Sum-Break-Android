package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.live.LiveActivityManager
import com.example.audio.SoundEffectsManager
import com.example.data.PlayerSettings
import com.example.engine.SolverTelemetry
import com.example.ui.components.SumBreakBoard
import com.example.ui.components.WorkerInspectorSheet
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
import com.example.viewmodel.GameUiState

@Composable
fun GameScreen(
    state: GameUiState,
    settings: PlayerSettings,
    telemetry: SolverTelemetry,
    soundManager: SoundEffectsManager,
    onBack: () -> Unit,
    onOpenHowToPlay: () -> Unit,
    onCellTap: (com.example.engine.CellPos) -> Unit,
    onDragMerge: (com.example.engine.CellPos, com.example.engine.CellPos) -> Boolean,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onRewindSolvable: () -> Unit,
    onRequestHint: () -> Unit,
    onRequestSolution: () -> Unit,
    onStepSolutionForward: () -> Unit,
    onStepSolutionBackward: () -> Unit,
    onToggleSolutionAutoPlay: () -> Unit,
    onToggleSolutionSpeed: () -> Unit,
    onExitSolutionMode: () -> Unit,
    onNextLevel: (String) -> Unit,
    onNewEndlessBoard: () -> Unit,
    onWorkerCountChanged: (Int) -> Unit,
    onPinLiveActivity: () -> Unit,
    isLiveActivityPinned: () -> Boolean,
    onScreenVisibilityChanged: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var showWorkerSheet by remember { mutableStateOf(false) }
    var pinnedUiState by remember(state.level.id, state.moves, settings.liveActivityEnabled) {
        mutableStateOf(isLiveActivityPinned())
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onPinLiveActivity()
            pinnedUiState = isLiveActivityPinned()
        }
    }

    DisposableEffect(Unit) {
        onScreenVisibilityChanged(true)
        onDispose { onScreenVisibilityChanged(false) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ArcadeAbyss, ArcadeNavy, Color(0xFF0A1023))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("game_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.level.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${state.level.rows}×${state.level.cols} • ${state.level.difficulty.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (settings.showWorkerBadge) {
                    Surface(
                        onClick = { showWorkerSheet = true },
                        shape = RoundedCornerShape(999.dp),
                        color = ArcadeSlate,
                        border = BorderStroke(
                            1.dp,
                            if (state.isWorkerBusy) WarmAmber else ElectricCyan.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier.testTag("worker_inspector_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (state.isWorkerBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = WarmAmber,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = "${settings.workerCount}W",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.isWorkerBusy) WarmAmber else ElectricCyan,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !LiveActivityManager.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onPinLiveActivity()
                            pinnedUiState = isLiveActivityPinned()
                        }
                    },
                    modifier = Modifier.testTag("live_activity_button"),
                ) {
                    Icon(
                        imageVector = if (pinnedUiState) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Outlined.Notifications
                        },
                        contentDescription = if (pinnedUiState) {
                            "Unpin Live Activity"
                        } else {
                            "Pin Live Activity"
                        },
                        tint = if (pinnedUiState) EmeraldMint else TextSecondary,
                    )
                }

                IconButton(
                    onClick = onOpenHowToPlay,
                    modifier = Modifier.testTag("game_help_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = stringResource(id = R.string.action_how_to_play),
                        tint = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // HUD Metrics Bar
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ArcadeSlate.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, ArcadeOutline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudMetric(
                        label = stringResource(id = R.string.label_remaining),
                        value = state.board.nonEmptyCount.toString(),
                        accent = if (state.board.nonEmptyCount <= 3) EmeraldMint else ElectricCyan,
                    )
                    HudMetric(
                        label = stringResource(id = R.string.label_moves),
                        value = "${state.moves}/${state.level.parMoves}",
                        accent = TextSecondary,
                    )
                    HudMetric(
                        label = stringResource(id = R.string.label_score),
                        value = state.score.toString(),
                        accent = WarmAmber,
                    )
                    HudMetric(
                        label = stringResource(id = R.string.label_time),
                        value = formatDuration(state.elapsedSeconds),
                        accent = TextSecondary,
                    )
                }
            }

            // Subtitle or Worker Hint Banner
            Spacer(modifier = Modifier.height(8.dp))
            AnimatedVisibility(visible = state.hintMessage != null || state.isWorkerBusy) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (state.deadEndRewindSteps != null) CoralPulse.copy(alpha = 0.16f)
                    else ElectricCyan.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (state.deadEndRewindSteps != null) CoralPulse.copy(alpha = 0.5f)
                        else ElectricCyan.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (state.isWorkerBusy) state.workerBusyLabel else (state.hintMessage ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.deadEndRewindSteps != null) {
                            FilledTonalButton(
                                onClick = onRewindSolvable,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CoralPulse,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.testTag("rewind_solvable_button"),
                            ) {
                                Text("Rewind ${state.deadEndRewindSteps}")
                            }
                        }
                    }
                }
            }

            if (state.hintMessage == null && !state.isWorkerBusy) {
                Text(
                    text = state.level.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Main Board
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                SumBreakBoard(
                    board = state.board,
                    selectedCell = state.selectedCell,
                    validTargets = state.validTargets,
                    activeHint = state.activeHint,
                    mergeFeedback = state.mergeFeedback,
                    showValidTargets = settings.showValidTargets,
                    hapticsEnabled = settings.hapticsEnabled,
                    onCellTap = onCellTap,
                    onDragMerge = onDragMerge,
                    onTilePickSound = { soundManager.playTilePickup() },
                    modifier = Modifier.widthIn(max = 460.dp),
                )
            }

            // Solution Playback Bar (if active)
            AnimatedVisibility(visible = state.solutionMoves != null) {
                val moves = state.solutionMoves.orEmpty()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArcadeSlate,
                    border = BorderStroke(1.dp, VioletPrism.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = onStepSolutionBackward,
                            enabled = state.solutionStepIndex > 0,
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous step")
                        }
                        IconButton(onClick = onToggleSolutionAutoPlay) {
                            Icon(
                                imageVector = if (state.isAutoPlayingSolution) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play or pause solution",
                                tint = ElectricCyan,
                            )
                        }
                        IconButton(
                            onClick = onStepSolutionForward,
                            enabled = state.solutionStepIndex < moves.size,
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next step")
                        }
                        Surface(
                            onClick = onToggleSolutionSpeed,
                            shape = RoundedCornerShape(10.dp),
                            color = if (state.solutionFastMode) WarmAmber.copy(alpha = 0.22f) else ArcadeNavy,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.FastForward,
                                    contentDescription = "Playback speed",
                                    tint = if (state.solutionFastMode) WarmAmber else TextSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (state.solutionFastMode) "2×" else "1×",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.solutionFastMode) WarmAmber else TextSecondary,
                                )
                            }
                        }
                        Text(
                            text = "${state.solutionStepIndex}/${moves.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VioletPrism,
                        )
                        IconButton(onClick = onExitSolutionMode) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close solution")
                        }
                    }
                }
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionDockButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = stringResource(id = R.string.action_undo),
                    enabled = state.undoStack.isNotEmpty() && !state.isAutoPlayingSolution,
                    tint = TextPrimaryColorFallback,
                    onClick = onUndo,
                    modifier = Modifier.weight(1f).testTag("undo_button"),
                )
                ActionDockButton(
                    icon = Icons.Rounded.Refresh,
                    label = stringResource(id = R.string.action_restart),
                    enabled = (state.moves > 0 || state.solutionMoves != null) && !state.isAutoPlayingSolution,
                    tint = CoralPulse,
                    onClick = onRestart,
                    modifier = Modifier.weight(1f).testTag("restart_button"),
                )
                ActionDockButton(
                    icon = Icons.Rounded.Lightbulb,
                    label = stringResource(id = R.string.action_hint),
                    enabled = !state.isWorkerBusy && state.victory == null && !state.isAutoPlayingSolution,
                    tint = WarmAmber,
                    onClick = onRequestHint,
                    modifier = Modifier.weight(1f).testTag("hint_button"),
                )
                ActionDockButton(
                    icon = Icons.Rounded.AutoFixHigh,
                    label = stringResource(id = R.string.action_solve),
                    enabled = !state.isWorkerBusy && state.victory == null,
                    tint = ElectricCyan,
                    onClick = onRequestSolution,
                    modifier = Modifier.weight(1f).testTag("solve_button"),
                )
            }
        }

        // Dead End Overlay
        AnimatedVisibility(
            visible = state.isDeadEnd && state.victory == null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = ArcadeSlate,
                border = BorderStroke(1.5.dp, CoralPulse.copy(alpha = 0.65f)),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.dead_end_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CoralPulse,
                    )
                    Text(
                        text = stringResource(id = R.string.dead_end_subtitle, state.board.nonEmptyCount),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onUndo,
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(stringResource(id = R.string.action_undo))
                        }
                        Button(
                            onClick = onRestart,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPulse),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(stringResource(id = R.string.action_restart))
                        }
                    }
                    OutlinedButton(
                        onClick = onRequestHint,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Find Last Solvable Move")
                    }
                }
            }
        }

        // Victory Celebration Overlay
        AnimatedVisibility(
            visible = state.victory != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .background(ArcadeAbyss.copy(alpha = 0.78f)),
        ) {
            val summary = state.victory
            if (summary != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = ArcadeSlate,
                        border = BorderStroke(1.5.dp, EmeraldMint.copy(alpha = 0.65f)),
                        shadowElevation = 20.dp,
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 400.dp)
                            .fillMaxWidth()
                            .testTag("victory_dialog"),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.level_cleared_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = EmeraldMint,
                            )
                            Text(
                                text = summary.level.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                for (starIdx in 1..3) {
                                    Icon(
                                        imageVector = if (starIdx <= summary.stars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = null,
                                        tint = if (starIdx <= summary.stars) WarmAmber else TextMuted,
                                        modifier = Modifier.size(44.dp),
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ArcadeNavy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    HudMetric("Score", summary.score.toString(), WarmAmber)
                                    HudMetric("Moves", summary.moves.toString(), ElectricCyan)
                                    HudMetric("Time", formatDuration(summary.timeSec), EmeraldMint)
                                }
                            }

                            val nextId = summary.nextCampaignLevelId
                            if (nextId != null) {
                                Button(
                                    onClick = { onNextLevel(nextId) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = Color(0xFF041C24),
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("next_level_button"),
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.action_next_level),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            } else if (summary.mode == com.example.viewmodel.GameMode.ENDLESS) {
                                Button(
                                    onClick = onNewEndlessBoard,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = Color(0xFF041C24),
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                ) {
                                    Text("Generate Next Grid", style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onRestart,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text(stringResource(id = R.string.action_replay))
                                }
                                OutlinedButton(
                                    onClick = onBack,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text(stringResource(id = R.string.action_back_to_levels))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWorkerSheet) {
        WorkerInspectorSheet(
            telemetry = telemetry,
            configuredWorkerCount = settings.workerCount,
            onWorkerCountChanged = onWorkerCountChanged,
            onDismiss = { showWorkerSheet = false },
        )
    }
}

private val TextPrimaryColorFallback = Color(0xFFF8FAFC)

@Composable
private fun HudMetric(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
    }
}

@Composable
private fun ActionDockButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) ArcadeSlate else ArcadeSlate.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (enabled) tint.copy(alpha = 0.35f) else ArcadeOutline.copy(alpha = 0.25f),
        ),
        modifier = modifier.height(58.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else TextMuted,
                modifier = Modifier.size(21.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) tint else TextMuted,
                maxLines = 1,
            )
        }
    }
}

private fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}
