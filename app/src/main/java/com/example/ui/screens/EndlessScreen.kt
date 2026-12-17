package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.Difficulty
import com.example.ui.theme.LocalSumBreakPalette
import com.example.ui.theme.contrastOn

@Composable
fun EndlessScreen(
    onLaunchEndless: (rows: Int, cols: Int, difficulty: Difficulty, allowWildcard: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalSumBreakPalette.current
    var gridSize by remember { mutableIntStateOf(5) }
    var difficulty by remember { mutableStateOf(Difficulty.CHALLENGING) }
    var allowWildcard by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.violet.copy(alpha = 0.16f),
                modifier = Modifier.size(46.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.violet,
                    modifier = Modifier.padding(11.dp),
                )
            }
            Column {
                Text(
                    text = "Endless Arcade",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Reverse-split generator • 100% solvable boards",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
            }
        }

        // Segmented Grid Size Picker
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.GridOn, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Text("Grid Dimensions", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(3, 4, 5, 6).forEach { size ->
                        val selected = gridSize == size
                        Surface(
                            onClick = { gridSize = size },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) palette.accent else palette.surfaceSubtle,
                            contentColor = if (selected) palette.onAccent else palette.textSecondary,
                            border = BorderStroke(
                                1.dp,
                                if (selected) palette.accent else palette.outline.copy(alpha = 0.7f),
                            ),
                            modifier = Modifier.weight(1f).height(50.dp),
                        ) {
                            CenteredLabel(
                                text = "${size}×${size}",
                                color = if (selected) palette.onAccent else palette.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Difficulty Picker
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
                Text("Board Density & Complexity", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Difficulty.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { item ->
                                val selected = difficulty == item
                                val color = when (item) {
                                    Difficulty.TUTORIAL -> palette.accent
                                    Difficulty.TACTICAL -> palette.success
                                    Difficulty.CHALLENGING -> palette.secondary
                                    Difficulty.MASTER -> palette.danger
                                }
                                Surface(
                                    onClick = { difficulty = item },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) color.copy(alpha = 0.16f) else palette.surfaceSubtle,
                                    contentColor = if (selected) color else palette.textPrimary,
                                    border = BorderStroke(
                                        if (selected) 1.75.dp else 1.dp,
                                        if (selected) color else palette.outline.copy(alpha = 0.7f),
                                    ),
                                    modifier = Modifier.weight(1f).height(52.dp),
                                ) {
                                    CenteredLabel(
                                        text = item.label,
                                        color = if (selected) color else palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Wildcard Toggle
        Surface(
            onClick = { allowWildcard = !allowWildcard },
            shape = RoundedCornerShape(22.dp),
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
                    Text(
                        text = "Include ×2 Wildcard Multiplier",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Doubles any adjacent number on merge",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
                Switch(
                    checked = allowWildcard,
                    onCheckedChange = { allowWildcard = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = contrastOn(palette.violet),
                        checkedTrackColor = palette.violet,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.surfaceSubtle,
                    ),
                )
            }
        }

        Button(
            onClick = { onLaunchEndless(gridSize, gridSize, difficulty, allowWildcard) },
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.onAccent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("launch_endless_button"),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Generate & Play ${gridSize}×${gridSize} Puzzle",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun CenteredLabel(text: String, color: Color) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}
