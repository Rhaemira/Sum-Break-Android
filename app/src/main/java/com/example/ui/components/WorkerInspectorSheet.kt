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
import androidx.compose.ui.unit.dp
import com.example.engine.SolverTelemetry
import com.example.engine.WorkerStatus
import com.example.ui.theme.ArcadeNavy
import com.example.ui.theme.ArcadeSlate
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerInspectorSheet(
    telemetry: SolverTelemetry,
    configuredWorkerCount: Int,
    onWorkerCountChanged: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ArcadeNavy,
        contentColor = MaterialTheme.colorScheme.onSurface,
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElectricCyan.copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Explicitly Replicated Workers",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Parallel coroutine solver pool with shared work-splitting channel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            // Aggregate metrics bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ArcadeSlate,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricBlock("Mode", telemetry.lastMode, ElectricCyan)
                    MetricBlock("Explored", telemetry.totalStatesExplored.toString(), WarmAmber)
                    MetricBlock("Pruned", telemetry.totalStatesPruned.toString(), CoralPulse)
                    MetricBlock("Time", "${telemetry.elapsedMs}ms", EmeraldMint)
                }
            }

            // Explicit worker replication slider
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ArcadeSlate,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Replicated Worker Count",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ElectricCyan.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = "$configuredWorkerCount Workers",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Slider(
                        value = configuredWorkerCount.toFloat(),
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

            val maxExplored = telemetry.workers.maxOfOrNull { it.statesExplored }?.coerceAtLeast(1L) ?: 1L

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(telemetry.workers, key = { it.workerId }) { worker ->
                    val statusColor = when (worker.status) {
                        WorkerStatus.SOLVED -> EmeraldMint
                        WorkerStatus.EXPLORING -> ElectricCyan
                        WorkerStatus.PRUNING -> WarmAmber
                        WorkerStatus.COMPLETED -> TextSecondary
                        WorkerStatus.IDLE -> TextMuted
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArcadeSlate,
                        border = BorderStroke(
                            1.dp,
                            if (worker.status == WorkerStatus.SOLVED) EmeraldMint else Color.Transparent,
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
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (worker.status == WorkerStatus.SOLVED) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldMint,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    } else if (worker.status == WorkerStatus.EXPLORING) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = ElectricCyan,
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
                                trackColor = ArcadeNavy,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Explored: ${worker.statesExplored}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = "Pruned: ${worker.statesPruned}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = "Splits: ${worker.queuePushes}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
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
private fun MetricBlock(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
    }
}
