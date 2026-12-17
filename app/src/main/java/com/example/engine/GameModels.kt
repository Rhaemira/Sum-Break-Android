package com.example.engine

import kotlin.math.abs

/**
 * Represents a coordinate on the Sum Break grid.
 */
data class CellPos(val row: Int, val col: Int)

/**
 * Represents a single tile merge move: dragging/tapping [from] onto adjacent [to].
 * [from] becomes empty (0) and [to] takes [resultValue].
 */
data class Move(
    val from: CellPos,
    val to: CellPos,
    val resultValue: Int,
    val wasWildcard: Boolean,
)

enum class Difficulty(val label: String) {
    TUTORIAL("Origin"),
    TACTICAL("Tactical"),
    CHALLENGING("Challenging"),
    MASTER("Master"),
}

data class LevelDefinition(
    val id: String,
    val worldIndex: Int,
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val rows: Int,
    val cols: Int,
    val initialCells: IntArray,
    val parMoves: Int,
    val parTimeSec: Int,
    val difficulty: Difficulty,
) {
    fun toInitialBoard(): BoardState = BoardState(rows = rows, cols = cols, cells = initialCells.copyOf())
}

/**
 * Immutable-style compact board representation backed by a flat [IntArray].
 * Value conventions:
 * - 0 = empty void (barrier, never slides)
 * - -2 = ×2 wildcard multiplier tile
 * - > 0 = positive numeric tile value
 */
class BoardState(
    val rows: Int,
    val cols: Int,
    val cells: IntArray,
) {
    companion object {
        const val EMPTY = 0
        const val WILDCARD_X2 = -2

        private val DIRS = arrayOf(
            intArrayOf(-1, 0),
            intArrayOf(1, 0),
            intArrayOf(0, -1),
            intArrayOf(0, 1),
        )
    }

    init {
        require(cells.size == rows * cols) {
            "Expected ${rows * cols} cells, got ${cells.size}"
        }
    }

    fun index(row: Int, col: Int): Int = row * cols + col

    fun inBounds(row: Int, col: Int): Boolean = row in 0 until rows && col in 0 until cols

    fun get(row: Int, col: Int): Int = cells[row * cols + col]

    fun get(pos: CellPos): Int = cells[pos.row * cols + pos.col]

    val nonEmptyCount: Int by lazy(LazyThreadSafetyMode.NONE) {
        var count = 0
        for (v in cells) {
            if (v != EMPTY) count++
        }
        count
    }

    fun isSolved(): Boolean = nonEmptyCount == 1

    fun canMerge(from: CellPos, to: CellPos): Boolean {
        if (!inBounds(from.row, from.col) || !inBounds(to.row, to.col)) return false
        if (abs(from.row - to.row) + abs(from.col - to.col) != 1) return false
        val a = get(from)
        val b = get(to)
        if (a == EMPTY || b == EMPTY) return false
        if (a == WILDCARD_X2 && b == WILDCARD_X2) return false
        if (a == WILDCARD_X2 || b == WILDCARD_X2) return true
        return a == b
    }

    fun mergedResult(fromValue: Int, toValue: Int): Int {
        return when {
            fromValue == WILDCARD_X2 -> toValue * 2
            toValue == WILDCARD_X2 -> fromValue * 2
            else -> fromValue + toValue
        }
    }

    fun applyMove(move: Move): BoardState {
        val next = cells.copyOf()
        next[move.from.row * cols + move.from.col] = EMPTY
        next[move.to.row * cols + move.to.col] = move.resultValue
        return BoardState(rows, cols, next)
    }

    fun validMoves(): List<Move> {
        val moves = ArrayList<Move>(16)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val a = cells[r * cols + c]
                if (a == EMPTY) continue
                for (d in DIRS) {
                    val nr = r + d[0]
                    val nc = c + d[1]
                    if (nr !in 0 until rows || nc !in 0 until cols) continue
                    val b = cells[nr * cols + nc]
                    if (b == EMPTY) continue
                    if (a == WILDCARD_X2 && b == WILDCARD_X2) continue
                    if (a == WILDCARD_X2 || b == WILDCARD_X2 || a == b) {
                        val result = mergedResult(a, b)
                        moves.add(
                            Move(
                                from = CellPos(r, c),
                                to = CellPos(nr, nc),
                                resultValue = result,
                                wasWildcard = (a == WILDCARD_X2 || b == WILDCARD_X2),
                            )
                        )
                    }
                }
            }
        }
        return moves
    }

    fun validTargetsFor(from: CellPos): List<CellPos> {
        if (!inBounds(from.row, from.col)) return emptyList()
        val a = get(from)
        if (a == EMPTY) return emptyList()
        val targets = ArrayList<CellPos>(4)
        for (d in DIRS) {
            val nr = from.row + d[0]
            val nc = from.col + d[1]
            val target = CellPos(nr, nc)
            if (canMerge(from, target)) {
                targets.add(target)
            }
        }
        return targets
    }

    fun isDeadEnd(): Boolean = nonEmptyCount > 1 && validMoves().isEmpty()

    /**
     * Zero-allocation bitwise connectivity check for grids up to 64 cells (up to 8x8).
     * If non-empty tiles form >1 disconnected components, the board is impossible to solve.
     */
    fun hasDisconnectedIslands(): Boolean {
        val n = cells.size
        if (n <= 64) {
            var occupiedMask = 0L
            for (i in 0 until n) {
                if (cells[i] != EMPTY) {
                    occupiedMask = occupiedMask or (1L shl i)
                }
            }
            if (java.lang.Long.bitCount(occupiedMask) <= 1) return false

            var leftEdgeMask = 0L
            var rightEdgeMask = 0L
            for (r in 0 until rows) {
                leftEdgeMask = leftEdgeMask or (1L shl (r * cols))
                rightEdgeMask = rightEdgeMask or (1L shl (r * cols + cols - 1))
            }
            val notLeftEdge = leftEdgeMask.inv()
            val notRightEdge = rightEdgeMask.inv()

            var reached = java.lang.Long.lowestOneBit(occupiedMask)
            while (true) {
                val up = reached ushr cols
                val down = reached shl cols
                val left = (reached and notLeftEdge) ushr 1
                val right = (reached and notRightEdge) shl 1
                val next = (reached or up or down or left or right) and occupiedMask
                if (next == reached) break
                reached = next
            }
            return reached != occupiedMask
        }

        val total = nonEmptyCount
        if (total <= 1) return false
        var startIdx = -1
        for (i in cells.indices) {
            if (cells[i] != EMPTY) {
                startIdx = i
                break
            }
        }
        if (startIdx == -1) return false
        val visited = BooleanArray(n)
        val queue = IntArray(n)
        var head = 0
        var tail = 0
        visited[startIdx] = true
        queue[tail++] = startIdx
        while (head < tail) {
            val cur = queue[head++]
            val r = cur / cols
            val c = cur % cols
            if (r > 0) {
                val up = (r - 1) * cols + c
                if (!visited[up] && cells[up] != EMPTY) { visited[up] = true; queue[tail++] = up }
            }
            if (r + 1 < rows) {
                val down = (r + 1) * cols + c
                if (!visited[down] && cells[down] != EMPTY) { visited[down] = true; queue[tail++] = down }
            }
            if (c > 0) {
                val left = r * cols + (c - 1)
                if (!visited[left] && cells[left] != EMPTY) { visited[left] = true; queue[tail++] = left }
            }
            if (c + 1 < cols) {
                val right = r * cols + (c + 1)
                if (!visited[right] && cells[right] != EMPTY) { visited[right] = true; queue[tail++] = right }
            }
        }
        return tail != total
    }

    /**
     * Exact algebraic parity & odd-factor invariant pruning:
     * - Every positive tile must share the exact same odd base (v / lowestOneBit(v)),
     *   because neither equal-merge (2v) nor ×2 wildcard can change the odd factor.
     * - When 0 wildcards remain, totalSum / base MUST be a power of 2, AND
     *   tier counts cascading upward must stay even until the final target tier!
     */
    fun hasParityOrMinimumDeadEnd(): Boolean {
        if (nonEmptyCount <= 1) return false
        var wildcardCount = 0
        var commonOddBase = -1
        var sum = 0L
        var minVal = Int.MAX_VALUE
        var minCount = 0

        for (v in cells) {
            if (v == EMPTY) continue
            if (v == WILDCARD_X2) {
                wildcardCount++
                continue
            }
            val oddBase = v / Integer.lowestOneBit(v)
            if (commonOddBase == -1) {
                commonOddBase = oddBase
            } else if (oddBase != commonOddBase) {
                return true
            }
            sum += v.toLong()
            if (v < minVal) {
                minVal = v
                minCount = 1
            } else if (v == minVal) {
                minCount++
            }
        }

        if (commonOddBase <= 0) return true

        if (wildcardCount == 0) {
            if (minCount % 2 != 0) return true
            val ratio = sum / commonOddBase.toLong()
            if (ratio <= 0L || (ratio and (ratio - 1L)) != 0L) return true
            if (hasOddMinValueComponent(minVal)) return true
        }
        return false
    }

    /**
     * When no wildcards remain, minimum-value tiles can never move or be produced
     * by other merges; they can only pair off within their own connected component
     * of equal min-value tiles. Therefore any odd-sized minVal component is unsolvable.
     */
    private fun hasOddMinValueComponent(minVal: Int): Boolean {
        val n = cells.size
        if (n <= 64) {
            var remainingMinMask = 0L
            for (i in 0 until n) {
                if (cells[i] == minVal) {
                    remainingMinMask = remainingMinMask or (1L shl i)
                }
            }
            if (remainingMinMask == 0L) return false
            var leftEdgeMask = 0L
            var rightEdgeMask = 0L
            for (r in 0 until rows) {
                leftEdgeMask = leftEdgeMask or (1L shl (r * cols))
                rightEdgeMask = rightEdgeMask or (1L shl (r * cols + cols - 1))
            }
            val notLeftEdge = leftEdgeMask.inv()
            val notRightEdge = rightEdgeMask.inv()

            while (remainingMinMask != 0L) {
                var component = java.lang.Long.lowestOneBit(remainingMinMask)
                while (true) {
                    val up = component ushr cols
                    val down = component shl cols
                    val left = (component and notLeftEdge) ushr 1
                    val right = (component and notRightEdge) shl 1
                    val next = (component or up or down or left or right) and remainingMinMask
                    if (next == component) break
                    component = next
                }
                if ((java.lang.Long.bitCount(component) and 1) != 0) {
                    return true
                }
                remainingMinMask = remainingMinMask and component.inv()
            }
            return false
        }

        val visited = BooleanArray(n)
        val queue = IntArray(n)
        for (start in 0 until n) {
            if (cells[start] != minVal || visited[start]) continue
            var head = 0
            var tail = 0
            visited[start] = true
            queue[tail++] = start
            while (head < tail) {
                val cur = queue[head++]
                val r = cur / cols
                val c = cur % cols
                if (r > 0) {
                    val u = (r - 1) * cols + c
                    if (!visited[u] && cells[u] == minVal) { visited[u] = true; queue[tail++] = u }
                }
                if (r + 1 < rows) {
                    val d = (r + 1) * cols + c
                    if (!visited[d] && cells[d] == minVal) { visited[d] = true; queue[tail++] = d }
                }
                if (c > 0) {
                    val l = r * cols + (c - 1)
                    if (!visited[l] && cells[l] == minVal) { visited[l] = true; queue[tail++] = l }
                }
                if (c + 1 < cols) {
                    val ri = r * cols + (c + 1)
                    if (!visited[ri] && cells[ri] == minVal) { visited[ri] = true; queue[tail++] = ri }
                }
            }
            if ((tail and 1) != 0) return true
        }
        return false
    }

    fun isObviouslyUnsolvable(): Boolean =
        hasDisconnectedIslands() || hasParityOrMinimumDeadEnd()

    /**
     * Fast 64-bit FNV-1a style hash for lock-free visited-state deduplication.
     */
    fun stateHash(): Long {
        var hash = -3750763034362895579L
        hash = (hash xor rows.toLong()) * 1099511628211L
        hash = (hash xor cols.toLong()) * 1099511628211L
        for (v in cells) {
            hash = (hash xor (v.toLong() + 31L)) * 1099511628211L
        }
        return hash
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BoardState) return false
        return rows == other.rows && cols == other.cols && cells.contentEquals(other.cells)
    }

    override fun hashCode(): Int {
        var result = rows
        result = 31 * result + cols
        result = 31 * result + cells.contentHashCode()
        return result
    }
}
