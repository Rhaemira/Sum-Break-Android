package com.example.viewmodel

import com.example.engine.BoardState
import com.example.engine.CellPos
import com.example.engine.LevelCatalog
import com.example.engine.LevelDefinition
import com.example.engine.Move

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameMode {
    CAMPAIGN,
    DAILY,
    ENDLESS,
}

data class BoardSnapshot(
    val board: BoardState,
    val score: Int,
    val moves: Int,
    val combo: Int,
)

data class MergeFeedbackEvent(
    val id: Long,
    val target: CellPos,
    val resultValue: Int,
    val pointsEarned: Int,
    val combo: Int,
    val isWildcard: Boolean,
)

data class VictorySummary(
    val level: LevelDefinition,
    val mode: GameMode,
    val score: Int,
    val moves: Int,
    val timeSec: Int,
    val stars: Int,
    val solvedCleanly: Boolean,
    val nextCampaignLevelId: String?,
)

data class GameUiState(
    val mode: GameMode = GameMode.CAMPAIGN,
    val level: LevelDefinition = LevelCatalog.levels.first(),
    val board: BoardState = LevelCatalog.levels.first().toInitialBoard(),
    val undoStack: List<BoardSnapshot> = emptyList(),
    val moves: Int = 0,
    val score: Int = 0,
    val combo: Int = 0,
    val elapsedSeconds: Int = 0,
    val selectedCell: CellPos? = null,
    val validTargets: List<CellPos> = emptyList(),
    val activeHint: Move? = null,
    val activeHintRemainingMoves: Int? = null,
    val hintMessage: String? = null,
    val deadEndRewindSteps: Int? = null,
    val deadEndDismissed: Boolean = false,
    val isAnalyzingDeadEnd: Boolean = false,
    val isWorkerBusy: Boolean = false,
    val workerBusyLabel: String = "",
    val solutionMoves: List<Move>? = null,
    val solutionStepIndex: Int = 0,
    val isAutoPlayingSolution: Boolean = false,
    val solutionFastMode: Boolean = false,
    val usedSolutionPlayback: Boolean = false,
    val hintsUsedInRun: Int = 0,
    val isDeadEnd: Boolean = false,
    val mergeFeedback: MergeFeedbackEvent? = null,
    val victory: VictorySummary? = null,
    val statusNotice: String? = null,
)
