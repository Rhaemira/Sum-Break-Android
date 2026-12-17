package com.example.engine

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

enum class WorkerStatus(val label: String) {
    IDLE("Idle"),
    EXPLORING("Exploring"),
    PRUNING("Pruning"),
    SOLVED("Solved!"),
    COMPLETED("Done"),
}

data class WorkerNodeMetrics(
    val workerId: Int,
    val status: WorkerStatus,
    val statesExplored: Long,
    val statesPruned: Long,
    val queuePushes: Long,
)

data class SolverTelemetry(
    val isRunning: Boolean = false,
    val workerCount: Int = defaultWorkerCount(),
    val totalStatesExplored: Long = 0L,
    val totalStatesPruned: Long = 0L,
    val queueDepth: Int = 0,
    val elapsedMs: Long = 0L,
    val solvedByWorkerId: Int? = null,
    val solutionLength: Int? = null,
    val lastMode: String = "Ready",
    val workers: List<WorkerNodeMetrics> = emptyList(),
) {
    companion object {
        fun defaultWorkerCount(): Int =
            Runtime.getRuntime().availableProcessors().coerceIn(2, 6)
    }
}

sealed interface SolveResult {
    val telemetry: SolverTelemetry

    data class Solved(
        val moves: List<Move>,
        override val telemetry: SolverTelemetry,
    ) : SolveResult

    data class Unsolvable(
        override val telemetry: SolverTelemetry,
    ) : SolveResult

    data class BudgetExceeded(
        override val telemetry: SolverTelemetry,
    ) : SolveResult
}

sealed interface HintEvaluation {
    val telemetry: SolverTelemetry

    data class MoveHint(
        val move: Move,
        val remainingMoves: Int,
        override val telemetry: SolverTelemetry,
    ) : HintEvaluation

    data class DeadEndUndoAdvice(
        val undoStepsNeeded: Int,
        override val telemetry: SolverTelemetry,
    ) : HintEvaluation

    data class NoSolutionFound(
        override val telemetry: SolverTelemetry,
    ) : HintEvaluation
}

/**
 * Explicitly Replicated Workers parallel puzzle solver.
 *
 * Uses memory-lean parent-linked [SearchNode]s, zero-allocation bitwise island pruning,
 * algebraic tier-parity pruning, and an explicit pool of [workerCount] replicated workers
 * pulling and splitting tasks via a shared [Channel].
 */
class ReplicatedWorkerPool(
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private class SearchNode(
        val board: BoardState,
        val move: Move?,
        val parent: SearchNode?,
    ) {
        fun reconstructPath(): List<Move> {
            val reversed = ArrayList<Move>(32)
            var cur: SearchNode? = this
            while (cur != null) {
                val m = cur.move
                if (m != null) reversed.add(m)
                cur = cur.parent
            }
            reversed.reverse()
            return reversed
        }
    }

    private class MutableWorkerCounters(val workerId: Int) {
        @Volatile var status: WorkerStatus = WorkerStatus.IDLE
        val explored = AtomicLong(0L)
        val pruned = AtomicLong(0L)
        val pushes = AtomicLong(0L)

        fun snapshot(): WorkerNodeMetrics = WorkerNodeMetrics(
            workerId = workerId,
            status = status,
            statesExplored = explored.get(),
            statesPruned = pruned.get(),
            queuePushes = pushes.get(),
        )
    }

    private val _telemetry = MutableStateFlow(
        SolverTelemetry(
            workers = (0 until SolverTelemetry.defaultWorkerCount()).map {
                WorkerNodeMetrics(it, WorkerStatus.IDLE, 0L, 0L, 0L)
            }
        )
    )
    val telemetry: StateFlow<SolverTelemetry> = _telemetry.asStateFlow()

    suspend fun solveParallel(
        initialBoard: BoardState,
        workerCount: Int = SolverTelemetry.defaultWorkerCount(),
        modeLabel: String = "Parallel Solver",
        maxStates: Int = 550_000,
    ): SolveResult = coroutineScope {
        val clampedWorkers = workerCount.coerceIn(1, 8)
        val startTimeNs = System.nanoTime()
        val counters = Array(clampedWorkers) { MutableWorkerCounters(it) }

        fun buildTelemetry(
            running: Boolean,
            queueDepth: Int,
            solvedBy: Int?,
            solutionLen: Int?,
        ): SolverTelemetry {
            var exploredSum = 0L
            var prunedSum = 0L
            val list = ArrayList<WorkerNodeMetrics>(clampedWorkers)
            for (c in counters) {
                val snap = c.snapshot()
                exploredSum += snap.statesExplored
                prunedSum += snap.statesPruned
                list.add(snap)
            }
            return SolverTelemetry(
                isRunning = running,
                workerCount = clampedWorkers,
                totalStatesExplored = exploredSum,
                totalStatesPruned = prunedSum,
                queueDepth = queueDepth,
                elapsedMs = ((System.nanoTime() - startTimeNs) / 1_000_000L).coerceAtLeast(1L),
                solvedByWorkerId = solvedBy,
                solutionLength = solutionLen,
                lastMode = modeLabel,
                workers = list,
            )
        }

        if (initialBoard.isSolved()) {
            counters[0].status = WorkerStatus.SOLVED
            val t = buildTelemetry(running = false, queueDepth = 0, solvedBy = 0, solutionLen = 0)
            _telemetry.value = t
            return@coroutineScope SolveResult.Solved(emptyList(), t)
        }

        if (initialBoard.isObviouslyUnsolvable()) {
            counters[0].pruned.incrementAndGet()
            counters[0].status = WorkerStatus.PRUNING
            val t = buildTelemetry(running = false, queueDepth = 0, solvedBy = null, solutionLen = null)
            _telemetry.value = t
            return@coroutineScope SolveResult.Unsolvable(t)
        }

        val taskChannel = Channel<SearchNode>(Channel.UNLIMITED)
        val visited = ConcurrentHashMap.newKeySet<Long>(4096)
        val solutionFound = AtomicBoolean(false)
        val budgetExceeded = AtomicBoolean(false)
        val globalExplored = AtomicInteger(0)
        val activeTasks = AtomicInteger(0)
        val solutionRef = AtomicReference<List<Move>?>(null)
        val solvedByWorker = AtomicInteger(-1)

        val rootNode = SearchNode(initialBoard, null, null)
        val rootMoves = orderedMoves(initialBoard)
        if (rootMoves.isEmpty()) {
            val t = buildTelemetry(running = false, queueDepth = 0, solvedBy = null, solutionLen = null)
            _telemetry.value = t
            return@coroutineScope SolveResult.Unsolvable(t)
        }

        visited.add(initialBoard.stateHash())
        for (move in rootMoves) {
            val nextBoard = initialBoard.applyMove(move)
            val child = SearchNode(nextBoard, move, rootNode)
            if (nextBoard.isSolved()) {
                counters[0].explored.incrementAndGet()
                counters[0].status = WorkerStatus.SOLVED
                val path = child.reconstructPath()
                val t = buildTelemetry(running = false, queueDepth = 0, solvedBy = 0, solutionLen = path.size)
                _telemetry.value = t
                return@coroutineScope SolveResult.Solved(path, t)
            }
            if (!nextBoard.isObviouslyUnsolvable() && visited.add(nextBoard.stateHash())) {
                activeTasks.incrementAndGet()
                taskChannel.trySend(child)
            } else {
                counters[0].pruned.incrementAndGet()
            }
        }

        if (activeTasks.get() == 0) {
            val t = buildTelemetry(running = false, queueDepth = 0, solvedBy = null, solutionLen = null)
            _telemetry.value = t
            return@coroutineScope SolveResult.Unsolvable(t)
        }

        val telemetryJob: Job = launch {
            while (isActive && !solutionFound.get()) {
                _telemetry.value = buildTelemetry(
                    running = true,
                    queueDepth = activeTasks.get(),
                    solvedBy = null,
                    solutionLen = null,
                )
                delay(45L)
            }
        }

        val workerJobs = List(clampedWorkers) { workerId ->
            launch(workerDispatcher) {
                val workerCounter = counters[workerId]
                val localStack = ArrayDeque<SearchNode>(64)

                for (task in taskChannel) {
                    if (solutionFound.get() || budgetExceeded.get() || !isActive) {
                        if (activeTasks.decrementAndGet() <= 0) {
                            taskChannel.close()
                        }
                        break
                    }

                    workerCounter.status = WorkerStatus.EXPLORING
                    localStack.clear()
                    localStack.addLast(task)
                    var burstSteps = 0

                    while (localStack.isNotEmpty() && !solutionFound.get() && !budgetExceeded.get() && isActive) {
                        val current = localStack.removeLast()
                        val totalCount = globalExplored.incrementAndGet()
                        workerCounter.explored.incrementAndGet()
                        burstSteps++

                        if (totalCount > maxStates) {
                            budgetExceeded.set(true)
                            taskChannel.close()
                            break
                        }

                        val moves = orderedMoves(current.board)
                        for (i in moves.indices.reversed()) {
                            val move = moves[i]
                            val nextBoard = current.board.applyMove(move)
                            val child = SearchNode(nextBoard, move, current)

                            if (nextBoard.isSolved()) {
                                val path = child.reconstructPath()
                                if (solutionRef.compareAndSet(null, path)) {
                                    solvedByWorker.set(workerId)
                                    workerCounter.status = WorkerStatus.SOLVED
                                    solutionFound.set(true)
                                    taskChannel.close()
                                }
                                break
                            }

                            if (nextBoard.isObviouslyUnsolvable()) {
                                workerCounter.status = WorkerStatus.PRUNING
                                workerCounter.pruned.incrementAndGet()
                                continue
                            }

                            if (!visited.add(nextBoard.stateHash())) {
                                workerCounter.pruned.incrementAndGet()
                                continue
                            }

                            if (i > 0 && (activeTasks.get() < clampedWorkers * 4 || burstSteps >= 24)) {
                                activeTasks.incrementAndGet()
                                workerCounter.pushes.incrementAndGet()
                                taskChannel.trySend(child)
                            } else {
                                localStack.addLast(child)
                            }
                        }
                    }

                    if (activeTasks.decrementAndGet() <= 0 || solutionFound.get() || budgetExceeded.get()) {
                        taskChannel.close()
                    }
                    if (workerCounter.status != WorkerStatus.SOLVED) {
                        workerCounter.status = WorkerStatus.IDLE
                    }
                }

                if (workerCounter.status != WorkerStatus.SOLVED) {
                    workerCounter.status = WorkerStatus.COMPLETED
                }
            }
        }

        workerJobs.forEach { it.join() }
        telemetryJob.cancel()
        visited.clear()

        val foundPath = solutionRef.get()
        val winnerId = solvedByWorker.get().takeIf { it >= 0 }
        val finalTelemetry = buildTelemetry(
            running = false,
            queueDepth = 0,
            solvedBy = winnerId,
            solutionLen = foundPath?.size,
        )
        _telemetry.value = finalTelemetry

        return@coroutineScope when {
            foundPath != null -> SolveResult.Solved(foundPath, finalTelemetry)
            budgetExceeded.get() -> SolveResult.BudgetExceeded(finalTelemetry)
            else -> SolveResult.Unsolvable(finalTelemetry)
        }
    }

    suspend fun evaluateHint(
        currentBoard: BoardState,
        history: List<BoardState>,
        workerCount: Int = SolverTelemetry.defaultWorkerCount(),
    ): HintEvaluation {
        return when (val currentResult = solveParallel(currentBoard, workerCount, "Hint Search", maxStates = 450_000)) {
            is SolveResult.Solved -> {
                val firstMove = currentResult.moves.firstOrNull()
                if (firstMove != null) {
                    HintEvaluation.MoveHint(
                        move = firstMove,
                        remainingMoves = currentResult.moves.size,
                        telemetry = currentResult.telemetry,
                    )
                } else {
                    HintEvaluation.NoSolutionFound(currentResult.telemetry)
                }
            }
            else -> {
                var latestTelemetry = currentResult.telemetry
                val maxRewindChecks = minOf(history.size, 8)
                for (stepsBack in 1..maxRewindChecks) {
                    val prevBoard = history[history.size - stepsBack]
                    val prevResult = solveParallel(
                        prevBoard,
                        workerCount,
                        "Rewind Check (-$stepsBack)",
                        maxStates = 200_000,
                    )
                    latestTelemetry = prevResult.telemetry
                    if (prevResult is SolveResult.Solved) {
                        return HintEvaluation.DeadEndUndoAdvice(
                            undoStepsNeeded = stepsBack,
                            telemetry = prevResult.telemetry,
                        )
                    }
                }
                HintEvaluation.NoSolutionFound(latestTelemetry)
            }
        }
    }

    /**
     * Heuristic move ordering:
     * 1. Prefer merging smaller values early (especially leaf nodes with degree == 1!).
     * 2. Prefer dropping onto higher-degree interior cells (prevents splitting into islands).
     * 3. Save ×2 wildcards for higher-value merges or odd-parity fixes unless needed immediately.
     */
    private fun orderedMoves(board: BoardState): List<Move> {
        val raw = board.validMoves()
        if (raw.size <= 1) return raw
        var minPositive = Int.MAX_VALUE
        for (v in board.cells) {
            if (v > 0 && v < minPositive) minPositive = v
        }
        return raw.sortedByDescending { move ->
            val fromVal = board.get(move.from)
            val toVal = board.get(move.to)
            val fromNeighbors = countOccupiedNeighbors(board, move.from, excluding = move.to)
            val toNeighbors = countOccupiedNeighbors(board, move.to, excluding = move.from)
            val leafBonus = if (fromNeighbors == 0) 360 else 0
            val minTierBonus = if (!move.wasWildcard && fromVal == minPositive) 220 else 0
            val avoidBreakingBridgePenalty = if (fromNeighbors >= 2) -90 else 0
            val smallValueScore = if (move.wasWildcard) -160 else (1400 - minOf(fromVal, toVal) * 28)
            val degreeBonus = toNeighbors * 60
            val centerBonus = (10 - (abs(move.to.row * 2 - (board.rows - 1)) +
                abs(move.to.col * 2 - (board.cols - 1)))) * 6
            leafBonus + minTierBonus + avoidBreakingBridgePenalty + smallValueScore + degreeBonus + centerBonus
        }
    }

    private fun countOccupiedNeighbors(board: BoardState, pos: CellPos, excluding: CellPos): Int {
        var count = 0
        val r = pos.row
        val c = pos.col
        if (r > 0 && !(r - 1 == excluding.row && c == excluding.col) && board.get(r - 1, c) != BoardState.EMPTY) count++
        if (r + 1 < board.rows && !(r + 1 == excluding.row && c == excluding.col) && board.get(r + 1, c) != BoardState.EMPTY) count++
        if (c > 0 && !(r == excluding.row && c - 1 == excluding.col) && board.get(r, c - 1) != BoardState.EMPTY) count++
        if (c + 1 < board.cols && !(r == excluding.row && c + 1 == excluding.col) && board.get(r, c + 1) != BoardState.EMPTY) count++
        return count
    }
}
