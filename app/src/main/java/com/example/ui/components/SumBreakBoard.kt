package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.engine.BoardState
import com.example.engine.CellPos
import com.example.engine.Move
import com.example.ui.theme.ArcadeAbyss
import com.example.ui.theme.ArcadeNavy
import com.example.ui.theme.ArcadeOutline
import com.example.ui.theme.ArcadeSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.tilePaletteFor
import com.example.viewmodel.MergeFeedbackEvent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class SparkParticle(
    val angle: Float,
    val speed: Float,
    val radius: Float,
    val color: Color,
)

@Composable
fun SumBreakBoard(
    board: BoardState,
    selectedCell: CellPos?,
    validTargets: List<CellPos>,
    activeHint: Move?,
    mergeFeedback: MergeFeedbackEvent?,
    showValidTargets: Boolean,
    hapticsEnabled: Boolean,
    onCellTap: (CellPos) -> Unit,
    onDragMerge: (CellPos, CellPos) -> Boolean,
    onTilePickSound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )
    val arrowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "arrow_phase",
    )

    // Particle burst animation state
    val burstProgress = remember { Animatable(1f) }
    var burstCenterCell by remember { mutableStateOf<CellPos?>(null) }
    var burstParticles by remember { mutableStateOf<List<SparkParticle>>(emptyList()) }
    var burstColor by remember { mutableStateOf(ElectricCyan) }
    var lastPopupText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(mergeFeedback?.id) {
        val fb = mergeFeedback ?: return@LaunchedEffect
        val pal = tilePaletteFor(fb.resultValue, false)
        burstCenterCell = fb.target
        burstColor = pal.glowColor
        lastPopupText = buildString {
            append("+${fb.pointsEarned}")
            if (fb.combo >= 2) append("  ${fb.combo}×")
        }
        val rng = Random(fb.id * 9973L)
        burstParticles = List(18) { idx ->
            SparkParticle(
                angle = (idx / 18f) * (2f * PI.toFloat()) + rng.nextFloat() * 0.28f,
                speed = 0.55f + rng.nextFloat() * 0.75f,
                radius = 3.5f + rng.nextFloat() * 4.5f,
                color = if (idx % 3 == 0) WarmAmber else pal.borderColor,
            )
        }
        burstProgress.snapTo(0f)
        burstProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(board.cols.toFloat() / board.rows.toFloat())
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(ArcadeNavy, Color(0xFF0C1327))
                )
            )
            .border(1.5.dp, ArcadeOutline.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
            .padding(10.dp)
            .testTag("sum_break_board"),
    ) {
        val boardWidthPx = with(density) { maxWidth.toPx() }
        val boardHeightPx = with(density) { maxHeight.toPx() }
        val cellWidthPx = boardWidthPx / board.cols
        val cellHeightPx = boardHeightPx / board.rows
        val gapPx = with(density) { (if (board.cols >= 6) 5.dp else 7.dp).toPx() }

        var dragSource by remember(board) { mutableStateOf<CellPos?>(null) }
        var dragOffset by remember(board) { mutableStateOf(Offset.Zero) }
        var dragHoveredTarget by remember(board) { mutableStateOf<CellPos?>(null) }
        var dragValidTargets by remember(board) { mutableStateOf<List<CellPos>>(emptyList()) }

        fun cellAtOffset(pos: Offset): CellPos? {
            val c = (pos.x / cellWidthPx).toInt()
            val r = (pos.y / cellHeightPx).toInt()
            return if (board.inBounds(r, c)) CellPos(r, c) else null
        }

        fun resolveDragTarget(source: CellPos, offset: Offset): CellPos? {
            val threshold = minOf(cellWidthPx, cellHeightPx) * 0.28f
            val candidate = when {
                abs(offset.x) > abs(offset.y) && abs(offset.x) > threshold ->
                    CellPos(source.row, source.col + if (offset.x > 0) 1 else -1)
                abs(offset.y) >= abs(offset.x) && abs(offset.y) > threshold ->
                    CellPos(source.row + if (offset.y > 0) 1 else -1, source.col)
                else -> null
            }
            return candidate?.takeIf { board.canMerge(source, it) }
        }

        fun cellCenter(pos: CellPos): Offset = Offset(
            x = (pos.col + 0.5f) * cellWidthPx,
            y = (pos.row + 0.5f) * cellHeightPx,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(board) {
                    detectTapGestures { tapOffset ->
                        val cell = cellAtOffset(tapOffset) ?: return@detectTapGestures
                        if (hapticsEnabled && board.get(cell) != BoardState.EMPTY) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onCellTap(cell)
                    }
                }
                .pointerInput(board) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val cell = cellAtOffset(startOffset) ?: return@detectDragGestures
                            if (board.get(cell) == BoardState.EMPTY) return@detectDragGestures
                            dragSource = cell
                            dragOffset = Offset.Zero
                            dragValidTargets = board.validTargetsFor(cell)
                            dragHoveredTarget = null
                            onTilePickSound()
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            val source = dragSource ?: return@detectDragGestures
                            change.consume()
                            val nextOffset = dragOffset + dragAmount
                            // Clamp drag excursion to ~1.25 cells so visual feedback stays crisp
                            val maxX = cellWidthPx * 1.15f
                            val maxY = cellHeightPx * 1.15f
                            dragOffset = Offset(
                                x = nextOffset.x.coerceIn(-maxX, maxX),
                                y = nextOffset.y.coerceIn(-maxY, maxY),
                            )
                            val newTarget = resolveDragTarget(source, dragOffset)
                            if (newTarget != dragHoveredTarget && newTarget != null && hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            dragHoveredTarget = newTarget
                        },
                        onDragEnd = {
                            val source = dragSource
                            val target = dragHoveredTarget
                            if (source != null && target != null) {
                                val merged = onDragMerge(source, target)
                                if (merged && hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            }
                            dragSource = null
                            dragOffset = Offset.Zero
                            dragHoveredTarget = null
                            dragValidTargets = emptyList()
                        },
                        onDragCancel = {
                            dragSource = null
                            dragOffset = Offset.Zero
                            dragHoveredTarget = null
                            dragValidTargets = emptyList()
                        },
                    )
                },
        ) {
            // 1. Background socket layer (permanent voids & occupied sockets)
            for (r in 0 until board.rows) {
                for (c in 0 until board.cols) {
                    val leftDp = with(density) { (c * cellWidthPx + gapPx / 2f).toDp() }
                    val topDp = with(density) { (r * cellHeightPx + gapPx / 2f).toDp() }
                    val wDp = with(density) { (cellWidthPx - gapPx).toDp() }
                    val hDp = with(density) { (cellHeightPx - gapPx).toDp() }
                    val isEmpty = board.get(r, c) == BoardState.EMPTY

                    Box(
                        modifier = Modifier
                            .offset(x = leftDp, y = topDp)
                            .size(width = wDp, height = hDp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isEmpty) ArcadeAbyss.copy(alpha = 0.72f)
                                else ArcadeSlate.copy(alpha = 0.45f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isEmpty) ArcadeOutline.copy(alpha = 0.25f)
                                else ArcadeOutline.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp),
                            ),
                    )
                }
            }

            // 2. Non-empty Tiles
            val activeValidTargets = if (dragSource != null) dragValidTargets else validTargets

            for (r in 0 until board.rows) {
                for (c in 0 until board.cols) {
                    val value = board.get(r, c)
                    if (value == BoardState.EMPTY) continue
                    val pos = CellPos(r, c)
                    val isDraggingThis = dragSource == pos
                    val isSelected = selectedCell == pos
                    val isHoveredTarget = dragHoveredTarget == pos
                    val isValidTarget = showValidTargets && pos in activeValidTargets
                    val isHintSource = activeHint?.from == pos
                    val isHintTarget = activeHint?.to == pos

                    val baseX = c * cellWidthPx + gapPx / 2f
                    val baseY = r * cellHeightPx + gapPx / 2f
                    val tileW = cellWidthPx - gapPx
                    val tileH = cellHeightPx - gapPx

                    SumBreakTileView(
                        value = value,
                        gridSize = maxOf(board.rows, board.cols),
                        isDragging = isDraggingThis,
                        isSelected = isSelected,
                        isValidTarget = isValidTarget,
                        isHoveredTarget = isHoveredTarget,
                        isHintSource = isHintSource,
                        isHintTarget = isHintTarget,
                        pulseAlpha = pulseAlpha,
                        isBurstTarget = burstCenterCell == pos && burstProgress.value < 0.99f,
                        modifier = Modifier
                            .zIndex(
                                when {
                                    isDraggingThis -> 20f
                                    isHoveredTarget || isHintSource || isHintTarget -> 10f
                                    else -> 1f
                                }
                            )
                            .offset {
                                val dx = if (isDraggingThis) dragOffset.x else 0f
                                val dy = if (isDraggingThis) dragOffset.y else 0f
                                IntOffset((baseX + dx).roundToInt(), (baseY + dy).roundToInt())
                            }
                            .size(
                                width = with(density) { tileW.toDp() },
                                height = with(density) { tileH.toDp() },
                            ),
                    )
                }
            }

            // 3. Canvas overlay for Drag Energy Tether, Hint Arrow, and Particle Bursts
            Canvas(modifier = Modifier.fillMaxSize().zIndex(25f)) {
                // Dragging tether line
                val src = dragSource
                val tgt = dragHoveredTarget
                if (src != null && tgt != null) {
                    val p1 = cellCenter(src) + dragOffset * 0.35f
                    val p2 = cellCenter(tgt)
                    drawLine(
                        color = EmeraldMint.copy(alpha = 0.85f),
                        start = p1,
                        end = p2,
                        strokeWidth = 7f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = EmeraldMint.copy(alpha = 0.32f),
                        radius = minOf(cellWidthPx, cellHeightPx) * 0.44f,
                        center = p2,
                        style = Stroke(width = 5f),
                    )
                }

                // Hint / Solution directional arrow
                if (activeHint != null) {
                    val start = cellCenter(activeHint.from)
                    val end = cellCenter(activeHint.to)
                    val dx = end.x - start.x
                    val dy = end.y - start.y
                    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    val ux = dx / len
                    val uy = dy / len
                    val tip = Offset(end.x - ux * (cellWidthPx * 0.14f), end.y - uy * (cellHeightPx * 0.14f))
                    val tail = Offset(start.x + ux * (cellWidthPx * 0.12f), start.y + uy * (cellHeightPx * 0.12f))

                    drawLine(
                        color = WarmAmber.copy(alpha = 0.92f),
                        start = tail,
                        end = tip,
                        strokeWidth = 9f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), phase = -arrowPhase * 30f),
                    )

                    val perpX = -uy
                    val perpY = ux
                    val headSize = 18f
                    val arrowPath = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(tip.x - ux * headSize + perpX * (headSize * 0.65f), tip.y - uy * headSize + perpY * (headSize * 0.65f))
                        lineTo(tip.x - ux * headSize - perpX * (headSize * 0.65f), tip.y - uy * headSize - perpY * (headSize * 0.65f))
                        close()
                    }
                    drawPath(path = arrowPath, color = WarmAmber)
                }

                // Merge shockwave & particle sparks
                val bCell = burstCenterCell
                val p = burstProgress.value
                if (bCell != null && p < 1f) {
                    val center = cellCenter(bCell)
                    val maxRadius = minOf(cellWidthPx, cellHeightPx) * 0.85f
                    drawCircle(
                        color = burstColor.copy(alpha = (1f - p) * 0.65f),
                        radius = maxRadius * (0.25f + p * 0.85f),
                        center = center,
                        style = Stroke(width = (1f - p) * 8f),
                    )
                    for (spark in burstParticles) {
                        val dist = maxRadius * spark.speed * p
                        val sx = center.x + cos(spark.angle) * dist
                        val sy = center.y + sin(spark.angle) * dist
                        drawCircle(
                            color = spark.color.copy(alpha = (1f - p).coerceIn(0f, 1f)),
                            radius = spark.radius * (1f - p * 0.5f),
                            center = Offset(sx, sy),
                        )
                    }
                }
            }

            // 4. Live Merge Result Preview Pill when hovering a valid drop target
            if (dragSource != null && dragHoveredTarget != null) {
                val src = dragSource!!
                val tgt = dragHoveredTarget!!
                val result = board.mergedResult(board.get(src), board.get(tgt))
                val previewPos = cellCenter(tgt)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = EmeraldMint,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .zIndex(30f)
                        .offset {
                            IntOffset(
                                (previewPos.x - 36f).roundToInt(),
                                (previewPos.y - cellHeightPx * 0.62f).roundToInt().coerceAtLeast(4),
                            )
                        },
                ) {
                    Text(
                        text = "→ $result",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF042419),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // 5. Floating Score / Combo Popup
            val bCell = burstCenterCell
            val p = burstProgress.value
            val popup = lastPopupText
            if (bCell != null && popup != null && p < 0.96f) {
                val center = cellCenter(bCell)
                Text(
                    text = popup,
                    style = MaterialTheme.typography.labelLarge,
                    color = WarmAmber,
                    modifier = Modifier
                        .zIndex(31f)
                        .offset {
                            IntOffset(
                                (center.x - 45f).roundToInt(),
                                (center.y - 24f - p * 68f).roundToInt(),
                            )
                        }
                        .graphicsLayer { alpha = (1f - p * 0.9f).coerceIn(0f, 1f) },
                )
            }
        }
    }
}

@Composable
private fun SumBreakTileView(
    value: Int,
    gridSize: Int,
    isDragging: Boolean,
    isSelected: Boolean,
    isValidTarget: Boolean,
    isHoveredTarget: Boolean,
    isHintSource: Boolean,
    isHintTarget: Boolean,
    pulseAlpha: Float,
    isBurstTarget: Boolean,
    modifier: Modifier = Modifier,
) {
    val isWildcard = value == BoardState.WILDCARD_X2
    val palette = tilePaletteFor(value, isWildcard)

    val popScale = remember { Animatable(1f) }
    LaunchedEffect(value, isBurstTarget) {
        if (isBurstTarget) {
            popScale.snapTo(1.22f)
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val targetScale = when {
        isDragging -> 1.12f
        isHoveredTarget -> 1.07f
        isSelected -> 1.05f
        else -> 1f
    } * popScale.value

    val borderColor = when {
        isHoveredTarget -> EmeraldMint
        isHintSource || isHintTarget -> WarmAmber.copy(alpha = pulseAlpha)
        isSelected -> Color.White
        isValidTarget -> ElectricCyan.copy(alpha = pulseAlpha)
        else -> palette.borderColor.copy(alpha = 0.65f)
    }

    val borderWidth = when {
        isHoveredTarget || isSelected || isHintSource || isHintTarget -> 3.dp
        isValidTarget -> 2.5.dp
        else -> 1.5.dp
    }

    val fontSize = when {
        gridSize >= 6 && value >= 100 -> 15.sp
        gridSize >= 6 -> 19.sp
        gridSize == 5 && value >= 100 -> 18.sp
        gridSize == 5 -> 22.sp
        gridSize == 4 && value >= 100 -> 20.sp
        gridSize == 4 -> 26.sp
        else -> 32.sp
    }

    val shape = RoundedCornerShape(15.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = targetScale
                scaleY = targetScale
            }
            .shadow(
                elevation = if (isDragging) 14.dp else 5.dp,
                shape = shape,
                ambientColor = palette.glowColor,
                spotColor = palette.glowColor,
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(palette.topColor, palette.bottomColor)
                )
            )
            .border(borderWidth, borderColor, shape),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle glossy upper highlight strip for tactile 3D ceramic block feel
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 3.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .size(width = 48.dp, height = 4.dp),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isWildcard) "×2" else value.toString(),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                color = palette.contentColor,
            )
            if (isWildcard) {
                Text(
                    text = "WILD",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
    }
}
