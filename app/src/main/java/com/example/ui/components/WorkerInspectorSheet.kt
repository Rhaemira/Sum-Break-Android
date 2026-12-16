package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.SolverTelemetry
import com.example.engine.WorkerStatus
import com.example.ui.theme.LocalSumBreakPalette
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerInspectorSheet(
    telemetry: SolverTelemetry,
    configuredWorkerCount: Int,
    onWorkerCountChanged: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalSumBreakPalette.current
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Explicitly Replicated Workers",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Parallel coroutine solver pool sharing work-splitting search queues",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfaceElevated,
                contentColor = palette.textPrimary,
                border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricBlock("Mode", telemetry.lastMode, palette.accent, palette.textMuted)
                    MetricBlock("Explored", telemetry.totalStatesExplored.toString(), palette.secondary, palette.textMuted)
                    MetricBlock("Pruned", telemetry.totalStatesPruned.toString(), palette.danger, palette.textMuted)
                    MetricBlock("Latency", "${telemetry.elapsedMs}ms", palette.success, palette.textMuted)
                }
            }

            // Smooth Tactile Worker Count Slider
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfaceElevated,
                contentColor = palette.textPrimary,
                border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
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
                            text = "Active Worker Replicas",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accent.copy(alpha = 0.16f),
                            contentColor = palette.accent,
                        ) {
                            Text(
                                text = "$configuredWorkerCount Workers",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Slider(
                        value = configuredWorkerCount.toFloat(),
                        onValueChange = { raw ->
                            val snapped = raw.roundToInt().coerceIn(1, 8)
                            if (snapped != configuredWorkerCount) {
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
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        (1..8).forEach { count ->
                            val active = configuredWorkerCount == count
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

            val maxExplored = telemetry.workers.maxOfOrNull { it.statesExplored }?.coerceAtLeast(1L) ?: 1L

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(telemetry.workers, key = { it.workerId }) { worker ->
                    val statusColor = when (worker.status) {
                        WorkerStatus.SOLVED -> palette.success
                        WorkerStatus.EXPLORING -> palette.accent
                        WorkerStatus.PRUNING -> palette.secondary
                        WorkerStatus.COMPLETED -> palette.textSecondary
                        WorkerStatus.IDLE -> palette.textMuted
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated,
                        contentColor = palette.textPrimary,
                        border = BorderStroke(
                            1.dp,
                            if (worker.status == WorkerStatus.SOLVED) palette.success else palette.outline.copy(alpha = 0.5f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                    Surface(
                                        shape = CircleShape,
                                        color = statusColor,
                                        modifier = Modifier.size(9.dp),
                                    ) {}
                                    Text(
                                        text = "Worker-${(worker.workerId + 1).toString().padStart(2, '0')}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    if (worker.status == WorkerStatus.SOLVED) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = palette.success,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    } else if (worker.status == WorkerStatus.EXPLORING) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Text(
                                        text = worker.status.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = statusColor,
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = {
                                    (worker.statesExplored.toFloat() / maxExplored.toFloat()).coerceIn(0.04f, 1f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = statusColor,
                                trackColor = palette.surfaceSubtle,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Explored: ${worker.statesExplored}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                                Text(
                                    text = "Pruned: ${worker.statesPruned}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                                Text(
                                    text = "Splits: ${worker.queuePushes}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MetricBlock(label: String, value: String, color: Color, labelColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
        )
    }
}
