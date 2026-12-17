package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.engine.BoardState
import com.example.engine.CellPos
import com.example.engine.Move
import com.example.ui.theme.LocalSumBreakPalette
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.contrastOn
import com.example.ui.theme.tilePaletteFor
import com.example.viewmodel.MergeFeedbackEvent
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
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
    onTileHoverSnapSound: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalSumBreakPalette.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.48f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )
    val arrowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "arrow_phase",
    )
    val hintFloatOffset by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(780, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hint_float",
    )

    // Particle burst animation state
    val burstProgress = remember { Animatable(1f) }
    var burstCenterCell by remember { mutableStateOf<CellPos?>(null) }
    var burstParticles by remember { mutableStateOf<List<SparkParticle>>(emptyList()) }
    var burstColor by remember { mutableStateOf(palette.accent) }
    var lastPopupText by remember { mutableStateOf<String?>(null) }
    var cellMergeIds by remember(board.rows, board.cols) {
        mutableStateOf<Map<CellPos, Long>>(emptyMap())
    }

    LaunchedEffect(board) {
        val cleaned = cellMergeIds.filterKeys { board.get(it) != BoardState.EMPTY }
        if (cleaned.size != cellMergeIds.size) {
            cellMergeIds = cleaned
        }
    }

    LaunchedEffect(mergeFeedback?.id) {
        val fb = mergeFeedback
        if (fb == null) {
            cellMergeIds = emptyMap()
            return@LaunchedEffect
        }
        cellMergeIds = cellMergeIds + (fb.target to fb.id)
        val pal = tilePaletteFor(fb.resultValue, false)
        burstCenterCell = fb.target
        burstColor = pal.glowColor
        lastPopupText = buildString {
            append("+${fb.pointsEarned}")
            if (fb.combo >= 2) append(" • ${fb.combo}×")
        }
        val rng = Random(fb.id * 9973L)
        burstParticles = List(20) { idx ->
            SparkParticle(
                angle = (idx / 20f) * (2f * PI.toFloat()) + rng.nextFloat() * 0.25f,
                speed = 0.52f + rng.nextFloat() * 0.78f,
                radius = 3.2f + rng.nextFloat() * 4.2f,
                color = if (idx % 3 == 0) palette.secondary else pal.borderColor,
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
            .shadow(
                elevation = if (palette.isLight) 12.dp else 20.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = palette.accent.copy(alpha = 0.16f),
                spotColor = Color.Black.copy(alpha = 0.35f),
            )
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(palette.boardSurfaceTop, palette.boardSurfaceBottom)
                )
            )
            .border(1.dp, palette.outline.copy(alpha = 0.85f), RoundedCornerShape(28.dp))
            .padding(11.dp)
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

        var previewPillWidthPx by remember { mutableIntStateOf(80) }
        var popupPillWidthPx by remember { mutableIntStateOf(96) }

        fun cellAtOffset(pos: Offset): CellPos? {
            val c = (pos.x / cellWidthPx).toInt()
            val r = (pos.y / cellHeightPx).toInt()
            return if (board.inBounds(r, c)) CellPos(r, c) else null
        }

        fun resolveDragTarget(source: CellPos, offset: Offset): CellPos? {
            val threshold = minOf(cellWidthPx, cellHeightPx) * 0.24f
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

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
                            val maxX = cellWidthPx * 1.15f
                            val maxY = cellHeightPx * 1.15f
                            dragOffset = Offset(
                                x = nextOffset.x.coerceIn(-maxX, maxX),
                                y = nextOffset.y.coerceIn(-maxY, maxY),
                            )
                            val newTarget = resolveDragTarget(source, dragOffset)
                            if (newTarget != dragHoveredTarget && newTarget != null) {
                                onTileHoverSnapSound()
                                if (hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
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
            // 1. Architectural Recessed Socket Grid
            for (r in 0 until board.rows) {
                for (c in 0 until board.cols) {
                    val leftDp = with(density) { (c * cellWidthPx + gapPx / 2f).toDp() }
                    val topDp = with(density) { (r * cellHeightPx + gapPx / 2f).toDp() }
                    val wDp = with(density) { (cellWidthPx - gapPx).toDp() }
                    val hDp = with(density) { (cellHeightPx - gapPx).toDp() }
                    val isEmpty = board.get(r, c) == BoardState.EMPTY

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .absoluteOffset(x = leftDp, y = topDp)
                            .size(width = wDp, height = hDp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                if (isEmpty) palette.emptySocket.copy(alpha = 0.85f)
                                else palette.occupiedSocket.copy(alpha = 0.55f)
                            )
                            .border(
                                width = 1.dp,
                                color = palette.socketBorder.copy(alpha = if (isEmpty) 0.40f else 0.55f),
                                shape = RoundedCornerShape(15.dp),
                            ),
                    ) {
                        if (isEmpty) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.socketBorder.copy(alpha = 0.35f))
                            )
                        }
                    }
                }
            }

            // 2. Non-empty Tiles
            val activeValidTargets = if (dragSource != null) dragValidTargets else validTargets

            for (r in 0 until board.rows) {
                for (c in 0 until board.cols) {
                    val value = board.get(r, c)
                    if (value == BoardState.EMPTY) continue
                    key(r, c) {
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
                        val dragTilt = if (isDraggingThis) {
                            (dragOffset.x / cellWidthPx * 4.5f).coerceIn(-5f, 5f)
                        } else {
                            0f
                        }
                        val isBurstTarget = burstCenterCell == pos && burstProgress.value < 0.99f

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
                            dragTiltDeg = dragTilt,
                            burstProgress = if (isBurstTarget) burstProgress.value else 1f,
                            mergeFeedbackId = cellMergeIds[pos],
                            accentColor = palette.accent,
                            hintColor = palette.secondary,
                            successColor = palette.success,
                            modifier = Modifier
                                .zIndex(
                                    when {
                                        isDraggingThis -> 20f
                                        isHoveredTarget || isHintSource || isHintTarget -> 10f
                                        else -> 1f
                                    }
                                )
                                .absoluteOffset {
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
            }

            // 3. Canvas Overlay: Drag Tether, Luminous Hint Arrow, Shockwaves & Sparks
            Canvas(modifier = Modifier.fillMaxSize().zIndex(25f)) {
                val src = dragSource
                val tgt = dragHoveredTarget
                if (src != null && tgt != null) {
                    val p1 = cellCenter(src) + dragOffset * 0.35f
                    val p2 = cellCenter(tgt)
                    drawLine(
                        color = palette.success.copy(alpha = 0.35f),
                        start = p1,
                        end = p2,
                        strokeWidth = 18f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = palette.success.copy(alpha = 0.94f),
                        start = p1,
                        end = p2,
                        strokeWidth = 7f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = palette.success.copy(alpha = 0.45f),
                        radius = minOf(cellWidthPx, cellHeightPx) * 0.46f,
                        center = p2,
                        style = Stroke(width = 5f),
                    )
                }

                // Luminous Hint / Solution directional arrow
                if (activeHint != null) {
                    val start = cellCenter(activeHint.from)
                    val end = cellCenter(activeHint.to)
                    val dx = end.x - start.x
                    val dy = end.y - start.y
                    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    val ux = dx / len
                    val uy = dy / len
                    val tip = Offset(end.x - ux * (cellWidthPx * 0.13f), end.y - uy * (cellHeightPx * 0.13f))
                    val tail = Offset(start.x + ux * (cellWidthPx * 0.10f), start.y + uy * (cellHeightPx * 0.10f))

                    // Soft target beacon ring
                    drawCircle(
                        color = palette.secondary.copy(alpha = 0.28f * pulseAlpha),
                        radius = minOf(cellWidthPx, cellHeightPx) * 0.44f,
                        center = end,
                        style = Stroke(width = 4f),
                    )

                    // Soft outer glow under arrow
                    drawLine(
                        color = palette.secondary.copy(alpha = 0.36f * pulseAlpha),
                        start = tail,
                        end = tip,
                        strokeWidth = 22f,
                        cap = StrokeCap.Round,
                    )
                    // Animated flowing dashed beam
                    drawLine(
                        color = palette.secondary,
                        start = tail,
                        end = tip,
                        strokeWidth = 9f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 12f), phase = -arrowPhase * 32f),
                    )
                    drawCircle(
                        color = palette.secondary,
                        radius = 7f,
                        center = tail,
                    )

                    val perpX = -uy
                    val perpY = ux
                    val headSize = 20f
                    val arrowPath = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(tip.x - ux * headSize + perpX * (headSize * 0.68f), tip.y - uy * headSize + perpY * (headSize * 0.68f))
                        lineTo(tip.x - ux * headSize - perpX * (headSize * 0.68f), tip.y - uy * headSize - perpY * (headSize * 0.68f))
                        close()
                    }
                    drawPath(path = arrowPath, color = palette.secondary)
                }

                // Double Shockwave & Particle Sparks
                val bCell = burstCenterCell
                val p = burstProgress.value
                if (bCell != null && p < 1f) {
                    val center = cellCenter(bCell)
                    val maxRadius = minOf(cellWidthPx, cellHeightPx) * 0.94f
                    drawCircle(
                        color = burstColor.copy(alpha = (1f - p) * 0.65f),
                        radius = maxRadius * (0.24f + p * 0.85f),
                        center = center,
                        style = Stroke(width = (1f - p) * 8f),
                    )
                    if (p > 0.10f) {
                        val p2 = ((p - 0.10f) / 0.90f).coerceIn(0f, 1f)
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - p2) * 0.48f),
                            radius = maxRadius * (0.18f + p2 * 0.64f),
                            center = center,
                            style = Stroke(width = (1f - p2) * 4f),
                        )
                    }
                    for (spark in burstParticles) {
                        val dist = maxRadius * spark.speed * p
                        val sx = center.x + cos(spark.angle) * dist
                        val sy = center.y + sin(spark.angle) * dist
                        drawCircle(
                            color = spark.color.copy(alpha = (1f - p).coerceIn(0f, 1f)),
                            radius = spark.radius * (1f - p * 0.45f),
                            center = Offset(sx, sy),
                        )
                    }
                }
            }

            // 4. Live Merge Result Preview Pill (dead-center over target tile)
            val previewMoveTarget = when {
                dragSource != null && dragHoveredTarget != null -> {
                    val s = dragSource!!
                    val t = dragHoveredTarget!!
                    Triple(t, board.mergedResult(board.get(s), board.get(t)), palette.success)
                }
                activeHint != null -> {
                    Triple(activeHint.to, activeHint.resultValue, palette.secondary)
                }
                else -> null
            }
            if (previewMoveTarget != null) {
                val (tgt, result, pillColor) = previewMoveTarget
                val pillContentColor = contrastOn(pillColor)
                val previewPos = cellCenter(tgt)
                val floatY = if (dragHoveredTarget == null) hintFloatOffset else 0f
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pillColor,
                    contentColor = pillContentColor,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .zIndex(30f)
                        .onSizeChanged { previewPillWidthPx = it.width }
                        .absoluteOffset {
                            IntOffset(
                                (previewPos.x - previewPillWidthPx / 2f).roundToInt(),
                                (previewPos.y - cellHeightPx * 0.56f + floatY).roundToInt().coerceAtLeast(2),
                            )
                        },
                ) {
                    Text(
                        text = "→ $result",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = pillContentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // 5. Centered Floating Score / Combo Popup
            val bCell = burstCenterCell
            val p = burstProgress.value
            val popup = lastPopupText
            if (bCell != null && popup != null && p < 0.96f) {
                val center = cellCenter(bCell)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xDD090D1A),
                    contentColor = Color(0xFFFBBF24),
                    modifier = Modifier
                        .zIndex(31f)
                        .onSizeChanged { popupPillWidthPx = it.width }
                        .absoluteOffset {
                            IntOffset(
                                (center.x - popupPillWidthPx / 2f).roundToInt(),
                                (center.y - 26f - p * 74f).roundToInt(),
                            )
                        }
                        .graphicsLayer {
                            val popScale = 0.85f + 0.25f * sin(p * PI.toFloat())
                            scaleX = popScale
                            scaleY = popScale
                            alpha = (1f - p * 0.85f).coerceIn(0f, 1f)
                        },
                ) {
                    Text(
                        text = popup,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFBBF24),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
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
    dragTiltDeg: Float,
    burstProgress: Float,
    mergeFeedbackId: Long?,
    accentColor: Color,
    hintColor: Color,
    successColor: Color,
    modifier: Modifier = Modifier,
) {
    val isWildcard = value == BoardState.WILDCARD_X2
    val palette = tilePaletteFor(value, isWildcard)

    val popScale = remember { Animatable(1f) }
    LaunchedEffect(mergeFeedbackId) {
        if (mergeFeedbackId != null) {
            try {
                popScale.snapTo(1.22f)
                popScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            } finally {
                withContext(NonCancellable) {
                    if (popScale.value != 1f) {
                        popScale.snapTo(1f)
                    }
                }
            }
        }
    }

    val stateScale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.13f
            isHoveredTarget -> 1.08f
            isSelected -> 1.06f
            isHintSource || isHintTarget -> 1.03f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tile_scale",
    )

    val tiltAnim by animateFloatAsState(
        targetValue = dragTiltDeg,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "tile_tilt",
    )

    val combinedScale = stateScale * popScale.value

    val borderColor = when {
        isHoveredTarget -> successColor
        isHintSource || isHintTarget -> hintColor.copy(alpha = pulseAlpha)
        isSelected -> Color.White
        isValidTarget -> accentColor.copy(alpha = pulseAlpha)
        else -> palette.borderColor.copy(alpha = 0.72f)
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

    val shape = RoundedCornerShape(16.dp)
    val flashAlpha = if (burstProgress < 0.45f) (1f - burstProgress / 0.45f) * 0.42f else 0f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = combinedScale
                scaleY = combinedScale
                rotationZ = tiltAnim
            }
            .shadow(
                elevation = if (isDragging) 18.dp else 6.dp,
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
        if (flashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha)),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 3.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.24f))
                    .size(width = 48.dp, height = 4.dp),
            )
        }

        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (scaleIn(initialScale = 0.72f, animationSpec = tween(180)) + fadeIn(tween(150)))
                    .togetherWith(scaleOut(targetScale = 1.18f, animationSpec = tween(120)) + fadeOut(tween(120)))
            },
            label = "tile_value_pop",
        ) { displayVal ->
            val wild = displayVal == BoardState.WILDCARD_X2
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (wild) "×2" else displayVal.toString(),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    color = palette.contentColor,
                )
                if (wild) {
                    Text(
                        text = "WILD",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
        }
    }
}
