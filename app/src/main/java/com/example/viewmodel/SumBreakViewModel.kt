package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsManager
import com.example.auth.clearLocalSessionArtifacts
import com.example.data.AccountDeletionOutcome
import com.example.data.DailyCompletion
import com.example.data.LevelProgress
import com.example.data.PlayerSettings
import com.example.data.SettingsRepository
import com.example.data.SumBreakRepository
import com.example.data.UserStats
import com.example.engine.BoardState
import com.example.engine.CellPos
import com.example.engine.Difficulty
import com.example.engine.HintEvaluation
import com.example.engine.LevelCatalog
import com.example.engine.LevelDefinition
import com.example.engine.Move
import com.example.engine.PuzzleGenerator
import com.example.engine.ReplicatedWorkerPool
import com.example.engine.SolveResult
import com.example.engine.SolverTelemetry
import com.example.live.LiveActivityManager
import com.example.ui.theme.AppIconManager
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.ThemeMode
import com.example.widget.SumBreakWidgetUpdater
import com.example.widget.WidgetStateStore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SumBreakViewModel(
    private val appContext: Context,
    private val repository: SumBreakRepository,
    private val settingsRepository: SettingsRepository,
    private val workerPool: ReplicatedWorkerPool,
    private val soundManager: SoundEffectsManager,
    private val currentUserId: String,
    private val currentDisplayName: String?,
) : ViewModel() {

    val userStats: StateFlow<UiState<UserStats?>> = repository.observeUserStats(currentUserId)
        .map<UserStats?, UiState<UserStats?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing user stats", root)
            emit(UiState.Error(root.message ?: "Unable to load profile stats"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val levelProgressMap: StateFlow<UiState<Map<String, LevelProgress>>> =
        repository.observeLevelProgress(currentUserId)
            .map<List<LevelProgress>, UiState<Map<String, LevelProgress>>> { list ->
                UiState.Success(list.associateBy { it.levelKey })
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing level progress", root)
                emit(UiState.Error(root.message ?: "Unable to load level progress"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val dailyCompletionsMap: StateFlow<UiState<Map<String, DailyCompletion>>> =
        repository.observeDailyCompletions(currentUserId)
            .map<List<DailyCompletion>, UiState<Map<String, DailyCompletion>>> { list ->
                UiState.Success(list.associateBy { it.dateKey })
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing daily completions", root)
                emit(UiState.Error(root.message ?: "Unable to load daily records"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val settings: StateFlow<PlayerSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = PlayerSettings(),
        )

    val solverTelemetry: StateFlow<SolverTelemetry> = workerPool.telemetry

    private val _gameState = MutableStateFlow(GameUiState())
    val gameState: StateFlow<GameUiState> = _gameState.asStateFlow()

    private val _accountStatusMessage = MutableStateFlow<String?>(null)
    val accountStatusMessage: StateFlow<String?> = _accountStatusMessage.asStateFlow()

    private val _isAccountActionBusy = MutableStateFlow(false)
    val isAccountActionBusy: StateFlow<Boolean> = _isAccountActionBusy.asStateFlow()

    private var timerJob: Job? = null
    private var solverJob: Job? = null
    private var autoPlayJob: Job? = null
    private var deadEndCheckJob: Job? = null
    private var iconSwitchJob: Job? = null
    private var lastAppliedIconTheme: AppThemeOption? = null
    private var feedbackCounter = 0L
    private var runCounter = 0L
    private var currentRunId = "run_0"
    private var hasLoadedAnyBoard = false
    private var isInGameScreen = false

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, currentDisplayName)
        }
        viewModelScope.launch {
            settings.collect { s ->
                soundManager.isEnabled = s.soundEnabled
                WidgetStateStore.updateAppearance(
                    context = appContext,
                    themeOption = s.themeOption,
                    themeMode = s.themeMode,
                    iconThemeOption = s.iconThemeOption,
                )
                SumBreakWidgetUpdater.updateAllWidgets(appContext)
                if (lastAppliedIconTheme != s.iconThemeOption) {
                    scheduleIconThemeUpdate(s.iconThemeOption)
                }
                if (hasLoadedAnyBoard) {
                    syncLiveActivityAndWidget()
                }
            }
        }
        viewModelScope.launch {
            combine(
                userStats,
                levelProgressMap,
                dailyCompletionsMap,
            ) { statsUi, progressUi, dailyUi ->
                Triple(statsUi, progressUi, dailyUi)
            }.collect { (statsUi, progressUi, dailyUi) ->
                val stats = (statsUi as? UiState.Success)?.data
                val progressMap = (progressUi as? UiState.Success)?.data
                val dailyMap = (dailyUi as? UiState.Success)?.data
                if (stats != null || progressMap != null || dailyMap != null) {
                    val todayKey = SumBreakRepository.todayDateKey()
                    val clearedToday = dailyMap?.containsKey(todayKey) == true
                    val totalStars = progressMap?.values?.sumOf { it.stars.toInt() } ?: 0
                    val levelsDone = progressMap?.size ?: 0
                    WidgetStateStore.updateStats(
                        context = appContext,
                        dailyClearedDateKey = if (clearedToday) todayKey else null,
                        dailyStreak = (stats?.dailyStreak ?: 0L).toInt(),
                        totalStars = totalStars,
                        levelsCompleted = levelsDone,
                        totalScore = stats?.totalScore ?: 0L,
                    )
                    SumBreakWidgetUpdater.updateAllWidgets(appContext)
                }
            }
        }
        startTimerLoop()
    }

    private fun scheduleIconThemeUpdate(option: AppThemeOption) {
        val immediate = lastAppliedIconTheme == null
        iconSwitchJob?.cancel()
        iconSwitchJob = viewModelScope.launch {
            if (!immediate) {
                delay(450L)
            }
            lastAppliedIconTheme = option
            AppIconManager.applyIconTheme(appContext, option)
        }
    }

    fun hasActiveBoard(): Boolean = hasLoadedAnyBoard

    fun setInGameScreen(active: Boolean) {
        isInGameScreen = active
        if (!active) {
            autoPlayJob?.cancel()
            if (_gameState.value.isAutoPlayingSolution) {
                _gameState.update { it.copy(isAutoPlayingSolution = false) }
            }
            if (_gameState.value.victory != null) {
                LiveActivityManager.cancel(appContext)
            }
        } else if (hasLoadedAnyBoard) {
            syncLiveActivityAndWidget()
        }
    }

    fun startCampaignLevel(levelId: String) {
        val level = LevelCatalog.byId(levelId) ?: LevelCatalog.levels.first()
        loadBoard(level, GameMode.CAMPAIGN)
    }

    fun startDailyChallenge() {
        val dateKey = SumBreakRepository.todayDateKey()
        val level = PuzzleGenerator.generateDailyLevel(dateKey)
        loadBoard(level, GameMode.DAILY)
    }

    fun startEndlessPuzzle(
        rows: Int,
        cols: Int,
        difficulty: Difficulty,
        allowWildcard: Boolean,
    ) {
        val level = PuzzleGenerator.generateCustomLevel(rows, cols, difficulty, allowWildcard)
        loadBoard(level, GameMode.ENDLESS)
    }

    private fun loadBoard(level: LevelDefinition, mode: GameMode) {
        solverJob?.cancel()
        autoPlayJob?.cancel()
        deadEndCheckJob?.cancel()
        runCounter++
        currentRunId = "run_${runCounter}_${level.id}"
        hasLoadedAnyBoard = true
        LiveActivityManager.clearDismissal(appContext)
        val board = level.toInitialBoard()
        _gameState.value = GameUiState(
            mode = mode,
            level = level,
            board = board,
            isDeadEnd = board.isDeadEnd(),
        )
        startTimerLoop()
        syncLiveActivityAndWidget()
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _gameState.value
                if (isInGameScreen && current.victory == null && !current.isDeadEnd && !current.isAutoPlayingSolution) {
                    _gameState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    fun onCellTapped(pos: CellPos) {
        val state = _gameState.value
        if (state.victory != null || state.isAutoPlayingSolution) return
        val cellVal = state.board.get(pos)
        if (cellVal == BoardState.EMPTY) {
            _gameState.update { it.copy(selectedCell = null, validTargets = emptyList()) }
            return
        }

        val currentlySelected = state.selectedCell
        if (currentlySelected == null) {
            val targets = state.board.validTargetsFor(pos)
            soundManager.playTilePickup()
            _gameState.update {
                it.copy(selectedCell = pos, validTargets = targets)
            }
        } else if (currentlySelected == pos) {
            _gameState.update { it.copy(selectedCell = null, validTargets = emptyList()) }
        } else if (state.board.canMerge(currentlySelected, pos)) {
            performMerge(currentlySelected, pos)
        } else {
            val targets = state.board.validTargetsFor(pos)
            soundManager.playTilePickup()
            _gameState.update {
                it.copy(selectedCell = pos, validTargets = targets)
            }
        }
    }

    fun attemptDragMerge(from: CellPos, to: CellPos): Boolean {
        val state = _gameState.value
        if (state.victory != null || state.isAutoPlayingSolution) return false
        return if (state.board.canMerge(from, to)) {
            performMerge(from, to)
            true
        } else {
            soundManager.playInvalidDrop()
            _gameState.update { it.copy(selectedCell = null, validTargets = emptyList()) }
            false
        }
    }

    fun applyActiveHint() {
        val hint = _gameState.value.activeHint ?: return
        if (_gameState.value.victory != null || _gameState.value.isAutoPlayingSolution) return
        if (_gameState.value.board.canMerge(hint.from, hint.to)) {
            performMerge(hint.from, hint.to)
        }
    }

    fun dismissDeadEndModal() {
        _gameState.update { it.copy(deadEndDismissed = true) }
    }

    private fun performMerge(from: CellPos, to: CellPos, fromSolutionPlayback: Boolean = false) {
        val state = _gameState.value
        if (!state.board.canMerge(from, to)) return

        deadEndCheckJob?.cancel()

        val fromVal = state.board.get(from)
        val toVal = state.board.get(to)
        val resultVal = state.board.mergedResult(fromVal, toVal)
        val isWildcard = (fromVal == BoardState.WILDCARD_X2 || toVal == BoardState.WILDCARD_X2)
        val move = Move(from = from, to = to, resultValue = resultVal, wasWildcard = isWildcard)

        val nextBoard = state.board.applyMove(move)
        val nextCombo = state.combo + 1
        val pointsEarned = (resultVal * 15 + nextCombo * 20) * (if (isWildcard) 2 else 1)
        val nextScore = state.score + pointsEarned
        val nextMoves = state.moves + 1
        val snapshot = BoardSnapshot(state.board, state.score, state.moves, state.combo)

        feedbackCounter++
        val feedback = MergeFeedbackEvent(
            id = feedbackCounter,
            target = to,
            resultValue = resultVal,
            pointsEarned = pointsEarned,
            combo = nextCombo,
            isWildcard = isWildcard,
        )

        val solvedNow = nextBoard.isSolved()
        val deadEndNow = !solvedNow && nextBoard.isDeadEnd()

        if (solvedNow) {
            soundManager.playVictoryFanfare()
        } else {
            soundManager.playMerge(resultVal, nextCombo, isWildcard)
            if (deadEndNow) {
                soundManager.playDeadEnd()
            }
        }

        val updatedSolutionIndex = if (fromSolutionPlayback) {
            state.solutionStepIndex + 1
        } else {
            0
        }
        val clearedSolutions = if (fromSolutionPlayback) state.solutionMoves else null

        val victorySummary = if (solvedNow) {
            val clean = !state.usedSolutionPlayback && !fromSolutionPlayback
            val stars = computeStars(
                level = state.level,
                moves = nextMoves,
                timeSec = state.elapsedSeconds,
                hintsUsed = state.hintsUsedInRun,
                solvedCleanly = clean,
            )
            val nextId = if (state.mode == GameMode.CAMPAIGN) {
                LevelCatalog.nextLevelAfter(state.level.id)?.id
            } else null

            VictorySummary(
                level = state.level,
                mode = state.mode,
                score = nextScore,
                moves = nextMoves,
                timeSec = state.elapsedSeconds,
                stars = stars,
                solvedCleanly = clean,
                nextCampaignLevelId = nextId,
            )
        } else null

        val updatedUndoStack = state.undoStack + snapshot

        _gameState.update {
            it.copy(
                board = nextBoard,
                undoStack = updatedUndoStack,
                moves = nextMoves,
                score = nextScore,
                combo = nextCombo,
                selectedCell = null,
                validTargets = emptyList(),
                activeHint = null,
                activeHintRemainingMoves = null,
                hintMessage = null,
                deadEndRewindSteps = null,
                deadEndDismissed = false,
                isAnalyzingDeadEnd = deadEndNow,
                solutionMoves = clearedSolutions,
                solutionStepIndex = updatedSolutionIndex,
                isAutoPlayingSolution = if (solvedNow) false else it.isAutoPlayingSolution,
                isDeadEnd = deadEndNow,
                mergeFeedback = feedback,
                victory = victorySummary,
            )
        }

        if (deadEndNow && !fromSolutionPlayback) {
            analyzeDeadEndRewindAsync(nextBoard, updatedUndoStack.map { it.board })
        }
        if (victorySummary != null) {
            persistVictory(victorySummary)
        }
        syncLiveActivityAndWidget()
    }

    private fun analyzeDeadEndRewindAsync(deadBoard: BoardState, historyBoards: List<BoardState>) {
        deadEndCheckJob?.cancel()
        deadEndCheckJob = viewModelScope.launch {
            val workers = settings.value.workerCount
            val eval = workerPool.evaluateHint(deadBoard, historyBoards, workers)
            _gameState.update { current ->
                if (!current.isDeadEnd) return@update current
                when (eval) {
                    is HintEvaluation.DeadEndUndoAdvice -> current.copy(
                        isAnalyzingDeadEnd = false,
                        deadEndRewindSteps = eval.undoStepsNeeded,
                    )
                    else -> current.copy(isAnalyzingDeadEnd = false)
                }
            }
        }
    }

    private fun computeStars(
        level: LevelDefinition,
        moves: Int,
        timeSec: Int,
        hintsUsed: Int,
        solvedCleanly: Boolean,
    ): Int {
        if (!solvedCleanly) return 1
        return when {
            hintsUsed == 0 && timeSec <= level.parTimeSec && moves <= level.parMoves + 1 -> 3
            hintsUsed <= 2 -> 2
            else -> 1
        }
    }

    private fun persistVictory(summary: VictorySummary) {
        viewModelScope.launch {
            val result = when (summary.mode) {
                GameMode.CAMPAIGN -> repository.recordCampaignVictory(
                    userId = currentUserId,
                    displayName = currentDisplayName,
                    levelKey = summary.level.id,
                    stars = summary.stars,
                    score = summary.score,
                    moves = summary.moves,
                    timeSec = summary.timeSec,
                    solvedWithoutSolution = summary.solvedCleanly,
                )
                GameMode.DAILY -> repository.recordDailyVictory(
                    userId = currentUserId,
                    displayName = currentDisplayName,
                    dateKey = SumBreakRepository.todayDateKey(),
                    stars = summary.stars,
                    score = summary.score,
                    moves = summary.moves,
                    timeSec = summary.timeSec,
                )
                GameMode.ENDLESS -> repository.recordArcadeVictory(
                    userId = currentUserId,
                    displayName = currentDisplayName,
                    score = summary.score,
                    moves = summary.moves,
                )
            }
            if (result.isFailure) {
                _gameState.update {
                    it.copy(statusNotice = "Progress saved locally; cloud sync queued.")
                }
            }
        }
    }

    fun undo() {
        val state = _gameState.value
        val last = state.undoStack.lastOrNull() ?: return
        autoPlayJob?.cancel()
        deadEndCheckJob?.cancel()
        soundManager.playUndo()
        _gameState.update {
            it.copy(
                board = last.board,
                undoStack = it.undoStack.dropLast(1),
                score = last.score,
                moves = last.moves,
                combo = 0,
                selectedCell = null,
                validTargets = emptyList(),
                activeHint = null,
                activeHintRemainingMoves = null,
                hintMessage = null,
                deadEndRewindSteps = null,
                deadEndDismissed = false,
                isAnalyzingDeadEnd = false,
                solutionMoves = null,
                solutionStepIndex = 0,
                isAutoPlayingSolution = false,
                isDeadEnd = last.board.isDeadEnd(),
                victory = null,
            )
        }
        syncLiveActivityAndWidget()
    }

    fun restartLevel() {
        loadBoard(_gameState.value.level, _gameState.value.mode)
    }

    fun rewindToSolvableState() {
        val state = _gameState.value
        val steps = state.deadEndRewindSteps ?: return
        if (steps <= 0 || steps > state.undoStack.size) return
        solverJob?.cancel()
        autoPlayJob?.cancel()
        deadEndCheckJob?.cancel()
        val targetIdx = state.undoStack.size - steps
        val targetSnap = state.undoStack[targetIdx]
        soundManager.playUndo()
        _gameState.update {
            it.copy(
                board = targetSnap.board,
                undoStack = it.undoStack.take(targetIdx),
                score = targetSnap.score,
                moves = targetSnap.moves,
                combo = 0,
                selectedCell = null,
                validTargets = emptyList(),
                activeHint = null,
                activeHintRemainingMoves = null,
                hintMessage = "Rewound $steps move(s) back to a solvable board.",
                deadEndRewindSteps = null,
                deadEndDismissed = false,
                isAnalyzingDeadEnd = false,
                solutionMoves = null,
                solutionStepIndex = 0,
                isAutoPlayingSolution = false,
                isDeadEnd = targetSnap.board.isDeadEnd(),
            )
        }
        syncLiveActivityAndWidget()
    }

    fun requestHint() {
        val state = _gameState.value
        if (state.victory != null || state.isWorkerBusy) return
        solverJob?.cancel()
        deadEndCheckJob?.cancel()
        val workers = settings.value.workerCount

        solverJob = viewModelScope.launch {
            _gameState.update {
                it.copy(
                    isWorkerBusy = true,
                    workerBusyLabel = "$workers workers scanning…",
                    hintMessage = null,
                    activeHintRemainingMoves = null,
                )
            }
            syncLiveActivityAndWidget()
            val historyBoards = state.undoStack.map { it.board }
            val evaluation = workerPool.evaluateHint(state.board, historyBoards, workers)

            when (evaluation) {
                is HintEvaluation.MoveHint -> {
                    soundManager.playHintPing()
                    val move = evaluation.move
                    val fromV = state.board.get(move.from)
                    val toV = state.board.get(move.to)
                    val fromLabel = if (fromV == BoardState.WILDCARD_X2) "×2" else fromV.toString()
                    val toLabel = if (toV == BoardState.WILDCARD_X2) "×2" else toV.toString()
                    val summary = "Merge $fromLabel + $toLabel → ${move.resultValue} • ${evaluation.remainingMoves} moves to clear"
                    _gameState.update {
                        it.copy(
                            isWorkerBusy = false,
                            activeHint = move,
                            activeHintRemainingMoves = evaluation.remainingMoves,
                            hintsUsedInRun = it.hintsUsedInRun + 1,
                            hintMessage = summary,
                        )
                    }
                    viewModelScope.launch {
                        repository.recordHintUsed(currentUserId)
                    }
                }
                is HintEvaluation.DeadEndUndoAdvice -> {
                    soundManager.playDeadEnd()
                    _gameState.update {
                        it.copy(
                            isWorkerBusy = false,
                            activeHint = null,
                            activeHintRemainingMoves = null,
                            isAnalyzingDeadEnd = false,
                            deadEndDismissed = false,
                            deadEndRewindSteps = evaluation.undoStepsNeeded,
                            hintMessage = if (it.isDeadEnd) null else "Board is unsolvable from here. Rewind ${evaluation.undoStepsNeeded} move(s).",
                        )
                    }
                }
                is HintEvaluation.NoSolutionFound -> {
                    _gameState.update {
                        it.copy(
                            isWorkerBusy = false,
                            activeHint = null,
                            activeHintRemainingMoves = null,
                            isAnalyzingDeadEnd = false,
                            hintMessage = if (it.isDeadEnd) null else "No winning path found from here — tap Solution to reset & watch.",
                        )
                    }
                }
            }
            syncLiveActivityAndWidget()
        }
    }

    fun requestFullSolution() {
        val state = _gameState.value
        if (state.victory != null || state.isWorkerBusy) return
        solverJob?.cancel()
        autoPlayJob?.cancel()
        deadEndCheckJob?.cancel()
        val workers = settings.value.workerCount

        solverJob = viewModelScope.launch {
            _gameState.update {
                it.copy(
                    isWorkerBusy = true,
                    workerBusyLabel = "$workers workers solving level…",
                    hintMessage = null,
                    activeHint = null,
                    activeHintRemainingMoves = null,
                    deadEndRewindSteps = null,
                    deadEndDismissed = false,
                )
            }

            var solveFromScratch = false
            var result = workerPool.solveParallel(
                initialBoard = state.board,
                workerCount = workers,
                modeLabel = "Full Solution",
                maxStates = 750_000,
            )
            if (result !is SolveResult.Solved && state.undoStack.isNotEmpty()) {
                solveFromScratch = true
                result = workerPool.solveParallel(
                    initialBoard = state.level.toInitialBoard(),
                    workerCount = workers,
                    modeLabel = "Initial Solution",
                    maxStates = 750_000,
                )
            }

            when (result) {
                is SolveResult.Solved -> {
                    soundManager.playSolutionFound()
                    val baseBoard = if (solveFromScratch) state.level.toInitialBoard() else state.board
                    _gameState.update {
                        it.copy(
                            isWorkerBusy = false,
                            board = baseBoard,
                            undoStack = if (solveFromScratch) emptyList() else it.undoStack,
                            moves = if (solveFromScratch) 0 else it.moves,
                            score = if (solveFromScratch) 0 else it.score,
                            combo = 0,
                            isDeadEnd = false,
                            isAnalyzingDeadEnd = false,
                            deadEndDismissed = false,
                            solutionMoves = result.moves,
                            solutionStepIndex = 0,
                            usedSolutionPlayback = true,
                            activeHint = result.moves.firstOrNull(),
                            activeHintRemainingMoves = result.moves.size,
                            hintMessage = "Worker #${(result.telemetry.solvedByWorkerId ?: 0) + 1} solved in ${result.telemetry.elapsedMs}ms (${result.moves.size} steps).",
                        )
                    }
                }
                else -> {
                    _gameState.update {
                        it.copy(
                            isWorkerBusy = false,
                            hintMessage = "Search budget reached (${result.telemetry.totalStatesExplored} states). Try restarting the board.",
                        )
                    }
                }
            }
            syncLiveActivityAndWidget()
        }
    }

    fun stepSolutionForward() {
        val state = _gameState.value
        val moves = state.solutionMoves ?: return
        val idx = state.solutionStepIndex
        if (idx >= moves.size) return
        val move = moves[idx]
        performMerge(move.from, move.to, fromSolutionPlayback = true)
        val nextState = _gameState.value
        val nextMove = nextState.solutionMoves?.getOrNull(nextState.solutionStepIndex)
        val remaining = (nextState.solutionMoves?.size ?: 0) - nextState.solutionStepIndex
        _gameState.update {
            it.copy(
                activeHint = nextMove,
                activeHintRemainingMoves = if (nextMove != null) remaining else null,
            )
        }
    }

    fun stepSolutionBackward() {
        val state = _gameState.value
        if (state.solutionStepIndex <= 0 || state.undoStack.isEmpty()) return
        val last = state.undoStack.last()
        val prevIdx = state.solutionStepIndex - 1
        soundManager.playUndo()
        _gameState.update {
            it.copy(
                board = last.board,
                undoStack = it.undoStack.dropLast(1),
                moves = last.moves,
                score = last.score,
                combo = 0,
                solutionStepIndex = prevIdx,
                activeHint = it.solutionMoves?.getOrNull(prevIdx),
                activeHintRemainingMoves = (it.solutionMoves?.size ?: 0) - prevIdx,
                isDeadEnd = false,
                victory = null,
            )
        }
        syncLiveActivityAndWidget()
    }

    fun toggleSolutionAutoPlay() {
        val state = _gameState.value
        if (state.solutionMoves == null) return
        if (state.isAutoPlayingSolution) {
            autoPlayJob?.cancel()
            _gameState.update { it.copy(isAutoPlayingSolution = false) }
        } else {
            _gameState.update { it.copy(isAutoPlayingSolution = true) }
            autoPlayJob?.cancel()
            autoPlayJob = viewModelScope.launch {
                while (isActive) {
                    val cur = _gameState.value
                    val moves = cur.solutionMoves
                    if (!cur.isAutoPlayingSolution || moves == null || cur.solutionStepIndex >= moves.size || cur.victory != null) {
                        _gameState.update { it.copy(isAutoPlayingSolution = false) }
                        break
                    }
                    stepSolutionForward()
                    delay(if (_gameState.value.solutionFastMode) 320L else 680L)
                }
            }
        }
    }

    fun toggleSolutionSpeed() {
        _gameState.update { it.copy(solutionFastMode = !it.solutionFastMode) }
    }

    fun exitSolutionMode() {
        autoPlayJob?.cancel()
        _gameState.update {
            it.copy(
                solutionMoves = null,
                solutionStepIndex = 0,
                isAutoPlayingSolution = false,
                activeHint = null,
                activeHintRemainingMoves = null,
                hintMessage = null,
            )
        }
        syncLiveActivityAndWidget()
    }

    fun dismissStatusNotice() {
        _gameState.update { it.copy(statusNotice = null) }
    }

    fun dismissAccountStatusMessage() {
        _accountStatusMessage.value = null
    }

    fun resetAllProgress() {
        if (_isAccountActionBusy.value) return
        viewModelScope.launch {
            _isAccountActionBusy.value = true
            _accountStatusMessage.value = null
            val res = repository.resetUserProgress(currentUserId, currentDisplayName)
            if (res.isSuccess) {
                WidgetStateStore.clearStatsAndBoard(appContext)
                SumBreakWidgetUpdater.updateAllWidgets(appContext)
                LiveActivityManager.cancel(appContext)
                hasLoadedAnyBoard = false
                _accountStatusMessage.value = "All campaign stars, scores & streaks have been reset."
            } else {
                _accountStatusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to reset cloud progress."
            }
            _isAccountActionBusy.value = false
        }
    }

    fun deleteAccountAndData(
        context: Context,
        credentialManager: CredentialManager,
    ) {
        if (_isAccountActionBusy.value) return
        viewModelScope.launch {
            _isAccountActionBusy.value = true
            _accountStatusMessage.value = null
            val res = repository.deleteUserAccountAndData(currentUserId)
            res.onSuccess { outcome ->
                withContext(NonCancellable) {
                    runCatching {
                        credentialManager.clearCredentialState(
                            androidx.credentials.ClearCredentialStateRequest()
                        )
                    }
                    Firebase.auth.signOut()
                    delay(150L)
                    clearLocalSessionArtifacts(context)
                }
                if (outcome is AccountDeletionOutcome.CloudDataClearedNeedsReauth) {
                    _accountStatusMessage.value = "Cloud data deleted and signed out."
                }
            }.onFailure { err ->
                _accountStatusMessage.value = err.localizedMessage ?: "Unable to delete account data."
            }
            _isAccountActionBusy.value = false
        }
    }

    fun toggleSound() {
        viewModelScope.launch {
            settingsRepository.setSoundEnabled(!settings.value.soundEnabled)
        }
    }

    fun toggleHaptics() {
        viewModelScope.launch {
            settingsRepository.setHapticsEnabled(!settings.value.hapticsEnabled)
        }
    }

    fun toggleValidTargets() {
        viewModelScope.launch {
            settingsRepository.setShowValidTargets(!settings.value.showValidTargets)
        }
    }

    fun toggleWorkerBadge() {
        viewModelScope.launch {
            settingsRepository.setShowWorkerBadge(!settings.value.showWorkerBadge)
        }
    }

    fun setThemeOption(option: AppThemeOption) {
        viewModelScope.launch {
            settingsRepository.setThemeOption(option)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setIconThemeOption(option: AppThemeOption) {
        viewModelScope.launch {
            settingsRepository.setIconThemeOption(option)
        }
    }

    fun setSyncIconWithTheme(sync: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSyncIconWithTheme(sync, settings.value.themeOption)
        }
    }

    fun toggleLiveActivity() {
        val next = !settings.value.liveActivityEnabled
        viewModelScope.launch {
            settingsRepository.setLiveActivityEnabled(next)
            if (next) {
                LiveActivityManager.clearDismissal(appContext)
                if (hasLoadedAnyBoard) {
                    syncLiveActivityAndWidget()
                }
            } else {
                LiveActivityManager.cancel(appContext)
            }
        }
    }

    fun setLiveActivityEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setLiveActivityEnabled(enabled)
            if (enabled) {
                LiveActivityManager.clearDismissal(appContext)
                if (hasLoadedAnyBoard) {
                    syncLiveActivityAndWidget()
                }
            } else {
                LiveActivityManager.cancel(appContext)
            }
        }
    }

    fun pinOrUnpinLiveActivity() {
        if (!hasLoadedAnyBoard) return
        val s = settings.value
        if (!s.liveActivityEnabled) {
            setLiveActivityEnabled(true)
            return
        }
        if (LiveActivityManager.isRunDismissed(appContext, currentRunId)) {
            LiveActivityManager.clearDismissal(appContext)
            syncLiveActivityAndWidget()
        } else {
            LiveActivityManager.onUserDismissedLiveActivity(appContext, currentRunId)
        }
    }

    fun isLiveActivityPinnedForCurrentRun(): Boolean {
        return settings.value.liveActivityEnabled &&
            LiveActivityManager.hasNotificationPermission(appContext) &&
            !LiveActivityManager.isRunDismissed(appContext, currentRunId)
    }

    private fun syncLiveActivityAndWidget() {
        val current = _gameState.value
        val activeInProgress = hasLoadedAnyBoard && current.victory == null
        WidgetStateStore.updateActiveBoard(
            context = appContext,
            inProgress = activeInProgress,
            levelTitle = current.level.title,
            gridLabel = "${current.level.rows}×${current.level.cols}",
            remainingTiles = current.board.nonEmptyCount,
            rows = current.board.rows,
            cols = current.board.cols,
            cellsCsv = current.board.cells.joinToString(","),
            moves = current.moves,
        )
        SumBreakWidgetUpdater.updateAllWidgets(appContext)

        if (hasLoadedAnyBoard) {
            LiveActivityManager.updateForGame(
                context = appContext,
                state = current,
                runId = currentRunId,
                enabledByUser = settings.value.liveActivityEnabled,
                workerCount = settings.value.workerCount,
            )
        }
    }

    fun setWorkerCount(count: Int) {
        viewModelScope.launch {
            settingsRepository.setWorkerCount(count)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        solverJob?.cancel()
        autoPlayJob?.cancel()
        deadEndCheckJob?.cancel()
        iconSwitchJob?.cancel()
    }

    private companion object {
        const val TAG = "SumBreakVM"
    }
}
