package com.example

import com.example.engine.BoardState
import com.example.engine.CellPos
import com.example.engine.Difficulty
import com.example.engine.HintEvaluation
import com.example.engine.LevelCatalog
import com.example.engine.PuzzleGenerator
import com.example.engine.ReplicatedWorkerPool
import com.example.engine.SolveResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SumBreakEngineTest {

    @Test
    fun all24CampaignLevelsAreSolvableByReplicatedWorkers() = runBlocking {
        val pool = ReplicatedWorkerPool()
        for (level in LevelCatalog.levels) {
            val board = level.toInitialBoard()
            val result = pool.solveParallel(
                initialBoard = board,
                workerCount = 4,
                modeLabel = "Test ${level.id}",
                maxStates = 400_000,
            )
            assertTrue(
                "Expected ${level.id} (${level.title}) to be solved, got $result",
                result is SolveResult.Solved,
            )
            val solved = result as SolveResult.Solved
            var sim = board
            for (move in solved.moves) {
                assertTrue("Invalid move $move in ${level.id}", sim.canMerge(move.from, move.to))
                sim = sim.applyMove(move)
            }
            assertTrue("Final board for ${level.id} must have 1 tile", sim.isSolved())
        }
    }

    @Test
    fun dailyAndEndlessGeneratedBoardsAreSolvable() = runBlocking {
        val pool = ReplicatedWorkerPool()
        val daily = PuzzleGenerator.generateDailyLevel("2026-12-16")
        val dailyResult = pool.solveParallel(daily.toInitialBoard(), workerCount = 4)
        assertTrue("Daily board must be solvable", dailyResult is SolveResult.Solved)

        val endless = PuzzleGenerator.generateCustomLevel(
            rows = 5,
            cols = 5,
            difficulty = Difficulty.CHALLENGING,
            allowWildcard = true,
            seed = 98765L,
        )
        val endlessResult = pool.solveParallel(endless.toInitialBoard(), workerCount = 4)
        assertTrue("Endless board must be solvable", endlessResult is SolveResult.Solved)
    }

    @Test
    fun hintEvaluationDetectsDeadEndAndRecommendsRewind() = runBlocking {
        val pool = ReplicatedWorkerPool()
        val initial = BoardState(
            rows = 3,
            cols = 3,
            cells = intArrayOf(
                1, 1, 2,
                0, 0, 4,
                0, 0, 0,
            ),
        )
        // Bad move: merge (0,1)->(0,0) leaving (0,0)=2, (0,2)=2 separated by empty (0,1)!
        val badMove = initial.validMoves().first {
            it.from == CellPos(0, 1) && it.to == CellPos(0, 0)
        }
        val deadBoard = initial.applyMove(badMove)
        assertTrue(deadBoard.hasDisconnectedIslands())

        val hint = pool.evaluateHint(deadBoard, listOf(initial), workerCount = 2)
        assertTrue("Expected DeadEndUndoAdvice, got $hint", hint is HintEvaluation.DeadEndUndoAdvice)
        assertEquals(1, (hint as HintEvaluation.DeadEndUndoAdvice).undoStepsNeeded)
    }

    @Test
    fun wildcardMergeDoublesTargetAndRejectsDiagonal() {
        val board = BoardState(
            rows = 2,
            cols = 2,
            cells = intArrayOf(
                BoardState.WILDCARD_X2, 3,
                5, 0,
            ),
        )
        assertTrue(board.canMerge(CellPos(0, 0), CellPos(0, 1)))
        assertTrue(board.canMerge(CellPos(0, 1), CellPos(0, 0)))
        assertFalse(board.canMerge(CellPos(0, 1), CellPos(1, 0))) // diagonal forbidden
        assertEquals(6, board.mergedResult(BoardState.WILDCARD_X2, 3))
    }

    @Test
    fun liveActivityProgressAndChipFormatAreAccurate() {
        assertEquals(0, com.example.live.LiveActivityProgressCalculator.computeProgressPercent(9, 9))
        assertEquals(50, com.example.live.LiveActivityProgressCalculator.computeProgressPercent(9, 5))
        assertEquals(100, com.example.live.LiveActivityProgressCalculator.computeProgressPercent(9, 1))

        assertEquals(
            "CLEAR!",
            com.example.live.LiveActivityProgressCalculator.formatStatusChip(1, false, false, true),
        )
        assertEquals(
            "SOLVING",
            com.example.live.LiveActivityProgressCalculator.formatStatusChip(5, true, false, false),
        )
        assertEquals(
            "LOCKED",
            com.example.live.LiveActivityProgressCalculator.formatStatusChip(4, false, true, false),
        )
        assertEquals(
            "7 left",
            com.example.live.LiveActivityProgressCalculator.formatStatusChip(7, false, false, false),
        )
    }

    @Test
    fun spatialMinValueParityDetectsOddIsolatedGroupAsDeadEnd() {
        // Two '1' tiles on opposite ends blocked by '2's: total count of '1's is even (2),
        // yet each spatial connected component of '1's has size 1 (odd) and there is no wildcard!
        val deadBoard = BoardState(
            rows = 3,
            cols = 3,
            cells = intArrayOf(
                1, 2, 1,
                0, 4, 0,
                0, 0, 0,
            ),
        )
        assertTrue(
            "Board with odd spatial component of minimum positive tile should be pruned as dead end",
            deadBoard.hasParityOrMinimumDeadEnd(),
        )
    }

    @Test
    fun appUpdateConfigEvaluatesVersionCodeVersionNameMandatoryAndUrls() {
        val disabled = com.example.data.AppUpdateConfig(
            enabled = false,
            latestVersionCode = 99,
            latestVersionName = "9.9.9",
        )
        assertFalse(disabled.isUpdateAvailableFor(6, "1.0.5"))
        assertFalse(disabled.isMandatoryFor(6))

        val byCode = com.example.data.AppUpdateConfig(
            enabled = true,
            latestVersionCode = 7,
            latestVersionName = "1.0.6",
            downloadUrl = "https://github.com/example/sumbreak/releases/latest",
        )
        assertTrue(byCode.isUpdateAvailableFor(6, "1.0.5"))
        assertFalse(byCode.isUpdateAvailableFor(7, "1.0.6"))
        assertFalse(byCode.isMandatoryFor(6))
        assertEquals(
            "https://github.com/example/sumbreak/releases/latest",
            byCode.sanitizedDownloadUrl(),
        )

        val byNameOnly = com.example.data.AppUpdateConfig(
            enabled = true,
            latestVersionCode = 0,
            latestVersionName = "v1.0.10",
            downloadUrl = "javascript:alert(1)",
        )
        assertTrue(byNameOnly.isUpdateAvailableFor(6, "1.0.5"))
        assertFalse(byNameOnly.isUpdateAvailableFor(6, "1.0.10"))
        assertEquals(null, byNameOnly.sanitizedDownloadUrl())

        val forced = com.example.data.AppUpdateConfig(
            enabled = true,
            latestVersionCode = 7,
            minSupportedVersionCode = 7,
            forceUpdate = false,
        )
        assertTrue(forced.isMandatoryFor(6))
        assertFalse(forced.isMandatoryFor(7))
    }

    @Test
    fun appIconManagerAndRendererProduceDistinctThemeSpecs() {
        assertTrue(
            com.example.ui.theme.AppIconManager.isAliasEffectivelyEnabled(
                "com.example.LauncherObsidian",
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            )
        )
        assertFalse(
            com.example.ui.theme.AppIconManager.isAliasEffectivelyEnabled(
                "com.example.LauncherCrimson",
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            )
        )
        assertTrue(
            com.example.ui.theme.AppIconManager.isAliasEffectivelyEnabled(
                "com.example.LauncherCrimson",
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            )
        )

        val specs = com.example.ui.theme.AppThemeOption.entries.map {
            com.example.widget.WidgetThemeRenderer.iconVisualSpec(it)
        }
        assertEquals(8, specs.toSet().size)
    }
}
