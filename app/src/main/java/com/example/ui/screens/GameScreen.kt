package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundEffectsManager
import com.example.data.PlayerSettings
import com.example.engine.BoardState
import com.example.engine.SolverTelemetry
import com.example.live.LiveActivityManager
import com.example.ui.components.SumBreakBoard
import com.example.ui.components.WorkerInspectorSheet
import com.example.ui.theme.LocalSumBreakPalette
import com.example.ui.theme.contrastOn
import com.example.viewmodel.GameUiState
import java.util.Locale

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
    onDismissDeadEnd: () -> Unit,
    onRequestHint: () -> Unit,
    onApplyHint: () -> Unit,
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
    val palette = LocalSumBreakPalette.current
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
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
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
            // Top Navigation Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("game_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.level.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${state.level.rows}×${state.level.cols} • ${state.level.difficulty.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (settings.showWorkerBadge) {
                    Surface(
                        onClick = { showWorkerSheet = true },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface,
                        contentColor = if (state.isWorkerBusy) palette.secondary else palette.accent,
                        border = BorderStroke(
                            1.dp,
                            if (state.isWorkerBusy) palette.secondary else palette.outline,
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
                                    color = palette.secondary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = "Replicated Workers",
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = "${settings.workerCount}W",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.isWorkerBusy) palette.secondary else palette.accent,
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
                        contentDescription = if (pinnedUiState) "Unpin Live Activity" else "Pin Live Activity",
                        tint = if (pinnedUiState) palette.success else palette.textSecondary,
                    )
                }

                IconButton(
                    onClick = onOpenHowToPlay,
                    modifier = Modifier.testTag("game_help_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = stringResource(id = R.string.action_how_to_play),
                        tint = palette.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Apple-style Floating HUD Capsule
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surface,
                contentColor = palette.textPrimary,
                border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudMetric(
                        label = stringResource(id = R.string.label_remaining),
                        value = state.board.nonEmptyCount.toString(),
                        accent = if (state.board.nonEmptyCount <= 3) palette.success else palette.accent,
                        labelColor = palette.textMuted,
                        modifier = Modifier.weight(1f),
                    )
                    HudDivider(palette.outline.copy(alpha = 0.45f))
                    HudMetric(
                        label = stringResource(id = R.string.label_moves),
                        value = "${state.moves}/${state.level.parMoves}",
                        accent = palette.textPrimary,
                        labelColor = palette.textMuted,
                        modifier = Modifier.weight(1f),
                    )
                    HudDivider(palette.outline.copy(alpha = 0.45f))
                    HudMetric(
                        label = stringResource(id = R.string.label_score),
                        value = state.score.toString(),
                        accent = palette.secondary,
                        labelColor = palette.textMuted,
                        modifier = Modifier.weight(1f),
                    )
                    HudDivider(palette.outline.copy(alpha = 0.45f))
                    HudMetric(
                        label = stringResource(id = R.string.label_time),
                        value = formatDuration(state.elapsedSeconds),
                        accent = palette.textPrimary,
                        labelColor = palette.textMuted,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Unified Coach / Hint / Live Worker Scanning Banner
            // NOTE: When the Dead-End modal is open, we suppress redundant top banners so only ONE crisp surface speaks to the user!
            val showBanner = !state.isDeadEnd && (
                state.isWorkerBusy ||
                    (state.hintMessage != null) ||
                    (state.activeHint != null && state.solutionMoves == null)
                )

            AnimatedVisibility(visible = showBanner) {
                val isHintBanner = state.activeHint != null && state.solutionMoves == null && !state.isWorkerBusy
                val bannerTint = when {
                    state.isWorkerBusy -> palette.accent
                    isHintBanner -> palette.secondary
                    else -> palette.accent
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    contentColor = palette.textPrimary,
                    border = BorderStroke(1.dp, bannerTint.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.isWorkerBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = palette.accent,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = if (isHintBanner) Icons.Rounded.Lightbulb else Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = bannerTint,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        Text(
                            text = when {
                                state.isWorkerBusy -> {
                                    val explored = telemetry.totalStatesExplored
                                    if (explored > 0) "${state.workerBusyLabel} ($explored states)" else state.workerBusyLabel
                                }
                                else -> state.hintMessage ?: ""
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )

                        if (isHintBanner) {
                            FilledTonalButton(
                                onClick = onApplyHint,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = palette.secondary,
                                    contentColor = contrastOn(palette.secondary),
                                ),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("apply_hint_button"),
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Apply", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (!showBanner && state.deadEndDismissed && state.deadEndRewindSteps != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.danger.copy(alpha = 0.14f),
                    contentColor = palette.textPrimary,
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Locked — rewind ${state.deadEndRewindSteps} move(s) to recover",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = onRewindSolvable,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = palette.danger,
                                contentColor = contrastOn(palette.danger),
                            ),
                            modifier = Modifier.height(40.dp),
                        ) {
                            Text("Rewind ${state.deadEndRewindSteps}")
                        }
                    }
                }
            } else if (!showBanner) {
                Text(
                    text = state.level.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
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
                    onTileHoverSnapSound = { soundManager.playTileHoverSnap() },
                    modifier = Modifier.widthIn(max = 460.dp),
                )
            }

            // Sleek Apple-Music Style Solution Playback Deck
            AnimatedVisibility(visible = state.solutionMoves != null) {
                val moves = state.solutionMoves.orEmpty()
                val nextStep = moves.getOrNull(state.solutionStepIndex)
                val stepDesc = if (nextStep != null) {
                    val fV = state.board.get(nextStep.from)
                    val tV = state.board.get(nextStep.to)
                    val fStr = if (fV == BoardState.WILDCARD_X2) "×2" else fV.toString()
                    val tStr = if (tV == BoardState.WILDCARD_X2) "×2" else tV.toString()
                    "Step ${state.solutionStepIndex + 1}/${moves.size} • $fStr + $tStr → ${nextStep.resultValue}"
                } else {
                    "Complete (${moves.size}/${moves.size})"
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surface,
                    contentColor = palette.textPrimary,
                    border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stepDesc,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.violet,
                            )
                            IconButton(onClick = onExitSolutionMode) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close solution",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = {
                                if (moves.isEmpty()) 0f
                                else (state.solutionStepIndex.toFloat() / moves.size.toFloat()).coerceIn(0f, 1f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = palette.violet,
                            trackColor = palette.surfaceSubtle,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(
                                onClick = onStepSolutionBackward,
                                enabled = state.solutionStepIndex > 0,
                            ) {
                                Icon(
                                    Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous step",
                                    tint = if (state.solutionStepIndex > 0) palette.textPrimary else palette.textMuted,
                                )
                            }
                            Surface(
                                onClick = onToggleSolutionAutoPlay,
                                shape = RoundedCornerShape(999.dp),
                                color = palette.accent,
                                contentColor = palette.onAccent,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (state.isAutoPlayingSolution) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play or pause solution",
                                        tint = palette.onAccent,
                                    )
                                    Text(
                                        text = if (state.isAutoPlayingSolution) "Pause" else "Auto-Play",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.onAccent,
                                    )
                                }
                            }
                            IconButton(
                                onClick = onStepSolutionForward,
                                enabled = state.solutionStepIndex < moves.size,
                            ) {
                                Icon(
                                    Icons.Rounded.SkipNext,
                                    contentDescription = "Next step",
                                    tint = if (state.solutionStepIndex < moves.size) palette.textPrimary else palette.textMuted,
                                )
                            }
                            Surface(
                                onClick = onToggleSolutionSpeed,
                                shape = RoundedCornerShape(12.dp),
                                color = if (state.solutionFastMode) palette.secondary.copy(alpha = 0.22f) else palette.surfaceElevated,
                                contentColor = if (state.solutionFastMode) palette.secondary else palette.textSecondary,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.FastForward,
                                        contentDescription = "Playback speed",
                                        tint = if (state.solutionFastMode) palette.secondary else palette.textSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (state.solutionFastMode) "2×" else "1×",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (state.solutionFastMode) palette.secondary else palette.textSecondary,
                                    )
                                }
                            }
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
                    tint = palette.textPrimary,
                    surfaceColor = palette.surface,
                    disabledColor = palette.textMuted,
                    outlineColor = palette.outline,
                    onClick = onUndo,
                    modifier = Modifier.weight(1f).testTag("undo_button"),
                )
                ActionDockButton(
                    icon = Icons.Rounded.Refresh,
                    label = stringResource(id = R.string.action_restart),
                    enabled = (state.moves > 0 || state.solutionMoves != null) && !state.isAutoPlayingSolution,
                    tint = palette.danger,
                    surfaceColor = palette.surface,
                    disabledColor = palette.textMuted,
                    outlineColor = palette.outline,
                    onClick = onRestart,
                    modifier = Modifier.weight(1f).testTag("restart_button"),
                )
                ActionDockButton(
                    icon = Icons.Rounded.Lightbulb,
                    label = stringResource(id = R.string.action_hint),
                    enabled = !state.isWorkerBusy && state.victory == null && !state.isAutoPlayingSolution,
                    tint = palette.secondary,
                    surfaceColor = palette.surface,
                    disabledColor = palette.textMuted,
                    outlineColor = palette.outline,
                    onClick = onRequestHint,
                    modifier = Modifier.weight(1f).testTag("hint_button"),
                )
                ActionDockButton(
                    icon = Icons.Rounded.AutoFixHigh,
                    label = stringResource(id = R.string.action_solve),
                    enabled = !state.isWorkerBusy && state.victory == null,
                    tint = palette.accent,
                    surfaceColor = palette.surface,
                    disabledColor = palette.textMuted,
                    outlineColor = palette.outline,
                    onClick = onRequestSolution,
                    modifier = Modifier.weight(1f).testTag("solve_button"),
                )
            }
        }

        // Unified Clean Dead End Overlay
        AnimatedVisibility(
            visible = state.isDeadEnd && !state.deadEndDismissed && state.victory == null,
            enter = fadeIn() + scaleIn(initialScale = 0.93f),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgTop.copy(alpha = 0.56f)),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = palette.surface,
                    contentColor = palette.textPrimary,
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.55f)),
                    shadowElevation = 20.dp,
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 390.dp)
                        .fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Spacer(modifier = Modifier.size(48.dp))
                            Text(
                                text = stringResource(id = R.string.dead_end_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.danger,
                            )
                            IconButton(onClick = onDismissDeadEnd) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Inspect locked board",
                                    tint = palette.textSecondary,
                                )
                            }
                        }

                        Text(
                            text = stringResource(id = R.string.dead_end_subtitle, state.board.nonEmptyCount),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textSecondary,
                        )

                        if (state.isAnalyzingDeadEnd) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surfaceElevated,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = palette.accent,
                                        strokeWidth = 2.dp,
                                    )
                                    Text(
                                        text = "Workers finding nearest solvable state…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        } else if (state.deadEndRewindSteps != null) {
                            Button(
                                onClick = onRewindSolvable,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.danger,
                                    contentColor = contrastOn(palette.danger),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("rewind_solvable_button"),
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Rewind ${state.deadEndRewindSteps} Moves to Solvable",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onUndo,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text(stringResource(id = R.string.action_undo), color = palette.textPrimary)
                            }
                            OutlinedButton(
                                onClick = onRestart,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text(stringResource(id = R.string.action_restart), color = palette.danger)
                            }
                        }

                        FilledTonalButton(
                            onClick = onRequestSolution,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = palette.accent.copy(alpha = 0.16f),
                                contentColor = palette.accent,
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Solve From Start with Workers", style = MaterialTheme.typography.labelLarge)
                        }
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
                .background(palette.bgTop.copy(alpha = 0.72f)),
        ) {
            val summary = state.victory
            if (summary != null) {
                val starScales = remember(summary) { List(3) { Animatable(0f) } }
                LaunchedEffect(summary) {
                    starScales.forEach { it.snapTo(0f) }
                    for (i in 0..2) {
                        delay(if (i == 0) 90L else 110L)
                        starScales[i].animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                    }
                }
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = palette.surface,
                        contentColor = palette.textPrimary,
                        border = BorderStroke(1.dp, palette.success.copy(alpha = 0.6f)),
                        shadowElevation = 22.dp,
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
                                color = palette.success,
                            )
                            Text(
                                text = summary.level.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textSecondary,
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                for (starIdx in 1..3) {
                                    val s = starScales[starIdx - 1].value.coerceAtLeast(0.01f)
                                    val earned = starIdx <= summary.stars
                                    Icon(
                                        imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = null,
                                        tint = if (earned) palette.secondary else palette.textMuted,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .graphicsLayer {
                                                scaleX = s
                                                scaleY = s
                                                alpha = s.coerceIn(0f, 1f)
                                            },
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.surfaceElevated,
                                contentColor = palette.textPrimary,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    HudMetric("Score", summary.score.toString(), palette.secondary, palette.textMuted)
                                    HudMetric("Moves", summary.moves.toString(), palette.accent, palette.textMuted)
                                    HudMetric("Time", formatDuration(summary.timeSec), palette.success, palette.textMuted)
                                }
                            }

                            val nextId = summary.nextCampaignLevelId
                            if (nextId != null) {
                                Button(
                                    onClick = { onNextLevel(nextId) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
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
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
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
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text(stringResource(id = R.string.action_replay), color = palette.textPrimary)
                                }
                                OutlinedButton(
                                    onClick = onBack,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text(stringResource(id = R.string.action_back_to_levels), color = palette.textPrimary)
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

@Composable
private fun HudDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(color),
    )
}

@Composable
private fun HudMetric(
    label: String,
    value: String,
    accent: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontFeatureSettings = "tnum",
            ),
            color = accent,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun ActionDockButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color,
    surfaceColor: Color,
    disabledColor: Color,
    outlineColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dock_press",
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) surfaceColor else surfaceColor.copy(alpha = 0.45f),
        contentColor = if (enabled) tint else disabledColor,
        border = BorderStroke(
            1.dp,
            if (enabled) outlineColor else outlineColor.copy(alpha = 0.35f),
        ),
        modifier = modifier
            .height(60.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else disabledColor,
                modifier = Modifier.size(21.dp),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) tint else disabledColor,
                maxLines = 1,
            )
        }
    }
}

private fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(Locale.US, m, s)
}
