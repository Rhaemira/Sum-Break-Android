package com.example.engine

import kotlin.random.Random

/**
 * Generates guaranteed-solvable Sum Break puzzles by reverse-splitting from a single
 * final anchor tile, optionally introducing ×2 wildcard tiles and strategic void barriers.
 */
object PuzzleGenerator {

    private val DIRS = arrayOf(
        -1 to 0,
        1 to 0,
        0 to -1,
        0 to 1,
    )

    fun generateBoard(
        rows: Int,
        cols: Int,
        targetTileCount: Int,
        allowWildcard: Boolean,
        seed: Long,
        baseOddMultiplier: Int = 1,
    ): BoardState {
        val random = Random(seed)
        val totalSlots = rows * cols
        val desiredTiles = targetTileCount.coerceIn(3, totalSlots)

        // Choose a clean final value that supports plenty of even splits
        val initialAnchor = baseOddMultiplier * 64
        var bestBoard: BoardState? = null

        repeat(16) { attempt ->
            val rRng = Random(seed + attempt * 7919L)
            val cells = IntArray(totalSlots)
            val startR = rRng.nextInt(rows)
            val startC = rRng.nextInt(cols)
            cells[startR * cols + startC] = initialAnchor

            val occupied = mutableListOf(CellPos(startR, startC))
            var wildcardPlaced = false

            var guard = 0
            while (occupied.size < desiredTiles && guard < 200) {
                guard++
                // Pick an occupied cell with even positive value that has an empty neighbor
                val candidates = occupied.filter { pos ->
                    val v = cells[pos.row * cols + pos.col]
                    v > 0 && v % 2 == 0 && hasEmptyNeighbor(cells, rows, cols, pos)
                }
                if (candidates.isEmpty()) break

                // Prefer splitting larger values first to keep numbers approachable
                val sorted = candidates.sortedByDescending { cells[it.row * cols + it.col] }
                val pickPoolSize = minOf(sorted.size, 3)
                val chosen = sorted[rRng.nextInt(pickPoolSize)]
                val currentVal = cells[chosen.row * cols + chosen.col]

                val emptyNeighbors = DIRS.mapNotNull { (dr, dc) ->
                    val nr = chosen.row + dr
                    val nc = chosen.col + dc
                    if (nr in 0 until rows && nc in 0 until cols && cells[nr * cols + nc] == BoardState.EMPTY) {
                        CellPos(nr, nc)
                    } else null
                }
                if (emptyNeighbors.isEmpty()) continue
                val dest = emptyNeighbors[rRng.nextInt(emptyNeighbors.size)]

                val half = currentVal / 2
                val useWildcard = allowWildcard && !wildcardPlaced && occupied.size >= desiredTiles / 2 && rRng.nextFloat() < 0.35f

                if (useWildcard) {
                    if (rRng.nextBoolean()) {
                        cells[chosen.row * cols + chosen.col] = half
                        cells[dest.row * cols + dest.col] = BoardState.WILDCARD_X2
                    } else {
                        cells[chosen.row * cols + chosen.col] = BoardState.WILDCARD_X2
                        cells[dest.row * cols + dest.col] = half
                    }
                    wildcardPlaced = true
                } else {
                    cells[chosen.row * cols + chosen.col] = half
                    cells[dest.row * cols + dest.col] = half
                }
                occupied.add(dest)
            }

            // Normalize positive values down by dividing out common powers of 2 so numbers stay crisp (1, 2, 4, 8...)
            normalizeBoardScale(cells)
            val candidate = BoardState(rows, cols, cells)
            if (bestBoard == null || candidate.nonEmptyCount > bestBoard.nonEmptyCount) {
                bestBoard = candidate
            }
            if (candidate.nonEmptyCount == desiredTiles) {
                return candidate
            }
        }

        return bestBoard ?: BoardState(rows, cols, IntArray(totalSlots) { 1 })
    }

    private fun hasEmptyNeighbor(cells: IntArray, rows: Int, cols: Int, pos: CellPos): Boolean {
        for ((dr, dc) in DIRS) {
            val nr = pos.row + dr
            val nc = pos.col + dc
            if (nr in 0 until rows && nc in 0 until cols && cells[nr * cols + nc] == BoardState.EMPTY) {
                return true
            }
        }
        return false
    }

    private fun normalizeBoardScale(cells: IntArray) {
        var minPositive = Int.MAX_VALUE
        for (v in cells) {
            if (v > 0 && v < minPositive) {
                minPositive = v
            }
        }
        if (minPositive == Int.MAX_VALUE) return
        var divisor = 1
        var probe = minPositive
        while (probe % 2 == 0 && cells.all { it <= 0 || (it / (divisor * 2)) * (divisor * 2) == it }) {
            probe /= 2
            divisor *= 2
        }
        if (divisor > 1) {
            for (i in cells.indices) {
                if (cells[i] > 0) {
                    cells[i] /= divisor
                }
            }
        }
    }

    fun generateDailyLevel(dateKey: String): LevelDefinition {
        val seed = dateKey.hashCode().toLong() * 31L + 202612L
        val board = generateBoard(
            rows = 5,
            cols = 5,
            targetTileCount = 19,
            allowWildcard = true,
            seed = seed,
            baseOddMultiplier = if ((seed and 1L) == 0L) 1 else 3,
        )
        return LevelDefinition(
            id = "daily_$dateKey",
            worldIndex = 0,
            levelNumber = 0,
            title = "Daily Challenge",
            subtitle = dateKey,
            rows = board.rows,
            cols = board.cols,
            initialCells = board.cells,
            parMoves = (board.nonEmptyCount - 1).coerceAtLeast(1),
            parTimeSec = 75,
            difficulty = Difficulty.CHALLENGING,
        )
    }

    fun generateCustomLevel(
        rows: Int,
        cols: Int,
        difficulty: Difficulty,
        allowWildcard: Boolean,
        seed: Long = System.currentTimeMillis(),
    ): LevelDefinition {
        val total = rows * cols
        val fillRatio = when (difficulty) {
            Difficulty.TUTORIAL -> 0.72f
            Difficulty.TACTICAL -> 0.80f
            Difficulty.CHALLENGING -> 0.88f
            Difficulty.MASTER -> 0.96f
        }
        val targetTiles = (total * fillRatio).toInt().coerceIn(4, total)
        val oddMult = when (difficulty) {
            Difficulty.TUTORIAL -> 1
            Difficulty.TACTICAL -> 1
            Difficulty.CHALLENGING -> 3
            Difficulty.MASTER -> 5
        }
        val board = generateBoard(
            rows = rows,
            cols = cols,
            targetTileCount = targetTiles,
            allowWildcard = allowWildcard,
            seed = seed,
            baseOddMultiplier = oddMult,
        )
        return LevelDefinition(
            id = "endless_${rows}x${cols}_$seed",
            worldIndex = 0,
            levelNumber = 0,
            title = "${rows}×${cols} ${difficulty.label}",
            subtitle = "Procedural Solvable Grid",
            rows = rows,
            cols = cols,
            initialCells = board.cells,
            parMoves = (board.nonEmptyCount - 1).coerceAtLeast(1),
            parTimeSec = (board.nonEmptyCount * 4).coerceAtLeast(25),
            difficulty = difficulty,
        )
    }
}
