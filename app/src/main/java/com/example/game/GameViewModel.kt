package com.example.game

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val feedback = GameFeedbackManager(application)
    private val eventIdGen = AtomicLong(1L)
    private val undoStack = ArrayDeque<UndoSnapshot>()
    private var lastMoveElapsedMs = 0L
    private var pendingMoveJob: Job? = null
    private var pendingToolJob: Job? = null
    private var lastCalloutText: String? = null

    private val initialBoardSize = BoardSizeOption.fromDimension(
        prefs.getInt(KEY_BOARD_SIZE, GameConstants.DEFAULT_BOARD_SIZE),
    )
    private val initialSoundEnabled = GamePersistence.readSoundEnabled(prefs)
    private val initialHapticsEnabled = GamePersistence.readHapticsEnabled(prefs)
    private val initialSavedGame = GamePersistence.loadGame(prefs, initialBoardSize)
    private val initialBoardState =
        initialSavedGame?.boardState ?: GameReducer.startFreshGame(initialBoardSize.dimension)

    private val initialStatsMap: MutableMap<BoardSizeOption, BoardStats> = BoardSizeOption.entries
        .associateWith { option ->
            val legacyBest = readBestScore(option)
            GamePersistence.loadStats(prefs, option, legacyBest)
        }
        .toMutableMap()

    private val _uiState: MutableStateFlow<GameUiState>

    init {
        feedback.updateSettings(initialSoundEnabled, initialHapticsEnabled)

        val restoredUndo = GamePersistence.loadUndoStack(prefs, initialBoardSize, MAX_UNDO_HISTORY)
        undoStack.addAll(restoredUndo)

        val baseStats = initialStatsMap[initialBoardSize] ?: BoardStats()
        val boardHigh = initialBoardState.tiles.values.maxOfOrNull { it.value } ?: 0
        val syncedBest = maxOf(baseStats.bestScore, readBestScore(initialBoardSize), initialBoardState.score)
        val syncedStats = baseStats.copy(
            bestScore = syncedBest,
            highestTile = maxOf(baseStats.highestTile, boardHigh),
        )
        initialStatsMap[initialBoardSize] = syncedStats
        GamePersistence.saveStats(prefs, initialBoardSize, syncedStats)

        _uiState = MutableStateFlow(
            GameUiState(
                boardSize = initialBoardSize,
                boardState = initialBoardState,
                bestScore = syncedBest,
                coins = prefs.getInt(KEY_COINS, GameConstants.STARTER_COINS),
                canUndo = undoStack.isNotEmpty(),
                undoCount = undoStack.size,
                hasContinuedAfterWin = initialSavedGame?.hasContinuedAfterWin ?: false,
                soundEnabled = initialSoundEnabled,
                hapticsEnabled = initialHapticsEnabled,
                currentMoves = syncedStats.currentMoves,
                allStats = initialStatsMap.toMap(),
            ),
        )
    }

    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        GamePersistence.saveSoundEnabled(prefs, next)
        feedback.updateSettings(next, _uiState.value.hapticsEnabled)
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) {
            feedback.playMerge(topMergeValue = 8, comboCount = 1)
        }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        GamePersistence.saveHapticsEnabled(prefs, next)
        feedback.updateSettings(_uiState.value.soundEnabled, next)
        _uiState.update { it.copy(hapticsEnabled = next) }
        if (next) {
            feedback.playButtonTap()
        }
    }

    fun openStatsDialog() {
        feedback.playButtonTap()
        _uiState.update { it.copy(showStatsDialog = true) }
    }

    fun dismissStatsDialog() {
        _uiState.update { it.copy(showStatsDialog = false) }
    }

    fun move(direction: MoveDirection) {
        val current = _uiState.value
        if (current.isAnimatingTool || current.boardState.hasChanged) return
        if (current.boardState.status != GameStatus.ONGOING &&
            !(current.boardState.status == GameStatus.WON && current.hasContinuedAfterWin)
        ) {
            return
        }

        val now = SystemClock.elapsedRealtime()
        if (now - lastMoveElapsedMs < (GameConstants.MERGE_ANIMATION_MS * 1.05).toLong()) {
            return
        }

        val preSnapshot = GameReducer.snapshot(current.boardState, moveCount = current.currentMoves)
        val outcome = GameReducer.move(current.boardState, direction) { eventIdGen.incrementAndGet() }
        if (!outcome.nextState.hasChanged) return

        lastMoveElapsedMs = now
        undoStack.addLast(preSnapshot)
        if (undoStack.size > MAX_UNDO_HISTORY) undoStack.removeFirst()

        val prevStats = current.allStats[current.boardSize] ?: BoardStats(bestScore = current.bestScore)
        val isFirstMoveOfGame = current.currentMoves == 0
        val newCurrentMoves = current.currentMoves + 1
        val newTotalMoves = prevStats.totalMoves + 1
        val newGamesPlayed = if (isFirstMoveOfGame) prevStats.gamesPlayed + 1 else prevStats.gamesPlayed

        val newScore = outcome.nextState.score
        val newBest = maxOf(current.bestScore, newScore)
        val newCoins = current.coins + outcome.coinsEarned
        val boardHigh = outcome.nextState.tiles.values.maxOfOrNull { it.value } ?: 0
        val newHighestTile = maxOf(prevStats.highestTile, boardHigh)
        val updatedStats = prevStats.copy(
            gamesPlayed = newGamesPlayed,
            totalMoves = newTotalMoves,
            currentMoves = newCurrentMoves,
            highestTile = newHighestTile,
            bestScore = newBest,
        )

        if (newBest > current.bestScore) saveBestScore(current.boardSize, newBest)
        if (outcome.coinsEarned > 0) saveCoins(newCoins)
        GamePersistence.saveStats(prefs, current.boardSize, updatedStats)
        saveUndoStack(current.boardSize)

        val topMergeValue = outcome.merges.maxOfOrNull { it.newValue } ?: 0
        val hitMilestoneFanfare = topMergeValue >= 512 && topMergeValue > prevStats.highestTile
        if (outcome.merges.isNotEmpty()) {
            if (hitMilestoneFanfare) {
                feedback.playFanfare()
            } else {
                feedback.playMerge(topMergeValue, outcome.merges.size)
            }
        } else {
            feedback.playSlide()
        }

        val callout = if (outcome.merges.isNotEmpty()) {
            val topMerge = outcome.merges.maxBy { it.newValue }
            val text = pickCelebrationText(outcome.merges.size, topMerge.newValue)
            MergeCallout(
                id = eventIdGen.incrementAndGet(),
                text = text,
                isCombo = outcome.merges.size >= 2 || topMerge.newValue >= 64,
                position = topMerge.position,
            )
        } else {
            null
        }

        val shouldShake = outcome.merges.any { it.newValue >= 64 } || outcome.merges.size >= 2

        _uiState.update { state ->
            state.copy(
                boardState = outcome.nextState,
                bestScore = newBest,
                coins = newCoins,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = undoStack.isNotEmpty(),
                undoCount = undoStack.size,
                currentMoves = newCurrentMoves,
                allStats = state.allStats + (current.boardSize to updatedStats),
                scoreBumpToken = if (newScore > current.boardState.score) eventIdGen.incrementAndGet() else state.scoreBumpToken,
                shakeToken = if (shouldShake) eventIdGen.incrementAndGet() else state.shakeToken,
                slideTrails = outcome.trails,
                mergeBursts = outcome.merges,
                mergeCallout = callout ?: state.mergeCallout,
            )
        }

        val trailsIds = outcome.trails.map { it.id }.toSet()
        val burstIds = outcome.merges.map { it.id }.toSet()
        val calloutId = callout?.id

        // Persist immediately in case OS kills app during the short merge animation
        saveGameState(current.boardSize, GameReducer.cleanUp(outcome.nextState), current.hasContinuedAfterWin)

        pendingMoveJob?.cancel()
        pendingMoveJob = viewModelScope.launch {
            delay(GameConstants.MERGE_ANIMATION_MS)
            var stateToSave: GameUiState? = null
            var prevStatus = GameStatus.ONGOING
            _uiState.update { state ->
                if (!state.boardState.hasChanged) return@update state
                prevStatus = state.boardState.status
                val cleaned = GameReducer.cleanUp(state.boardState)
                val spawned = GameReducer.appendRandomTile(cleaned)
                val status = GameReducer.evaluateStatus(spawned, state.hasContinuedAfterWin)
                val spawnedHigh = spawned.tiles.values.maxOfOrNull { it.value } ?: 0
                val curStats = state.allStats[state.boardSize] ?: BoardStats(bestScore = state.bestScore)
                val finalStats = if (spawnedHigh > curStats.highestTile) {
                    curStats.copy(highestTile = spawnedHigh).also {
                        GamePersistence.saveStats(prefs, state.boardSize, it)
                    }
                } else {
                    curStats
                }
                val updated = state.copy(
                    boardState = spawned.copy(status = status),
                    allStats = state.allStats + (state.boardSize to finalStats),
                )
                stateToSave = updated
                updated
            }
            stateToSave?.let { saved ->
                saveGameState(saved.boardSize, saved.boardState, saved.hasContinuedAfterWin)
                if (prevStatus == GameStatus.ONGOING && saved.boardState.status == GameStatus.WON) {
                    feedback.playFanfare()
                } else if (prevStatus == GameStatus.ONGOING && saved.boardState.status == GameStatus.LOST) {
                    feedback.playGameOver()
                }
            }
        }

        viewModelScope.launch {
            delay(TRAIL_DURATION_MS)
            _uiState.update { state ->
                state.copy(slideTrails = state.slideTrails.filterNot { it.id in trailsIds })
            }
        }

        if (burstIds.isNotEmpty()) {
            viewModelScope.launch {
                delay(BURST_DURATION_MS)
                _uiState.update { state ->
                    state.copy(mergeBursts = state.mergeBursts.filterNot { it.id in burstIds })
                }
            }
        }

        if (calloutId != null) {
            viewModelScope.launch {
                delay(CALLOUT_DURATION_MS)
                _uiState.update { state ->
                    if (state.mergeCallout?.id == calloutId) {
                        state.copy(mergeCallout = null)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun toggleTool(tool: ActiveTool) {
        val current = _uiState.value
        if (current.isAnimatingTool) return
        if (current.activeTool == tool) {
            feedback.playButtonTap()
            _uiState.update { it.copy(activeTool = ActiveTool.NONE, swapSelection = null) }
            return
        }
        val cost = when (tool) {
            ActiveTool.HAMMER -> GameConstants.HAMMER_COST
            ActiveTool.SWAP -> GameConstants.SWAP_COST
            ActiveTool.NONE -> 0
        }
        if (current.coins < cost) {
            _uiState.update { it.copy(coinToastId = eventIdGen.incrementAndGet()) }
            return
        }
        if (tool == ActiveTool.SWAP && GameReducer.tileCount(current.boardState) < 2) return
        if (tool == ActiveTool.HAMMER && GameReducer.tileCount(current.boardState) <= 1) return

        feedback.playButtonTap()
        _uiState.update { it.copy(activeTool = tool, swapSelection = null) }
    }

    fun cancelTool() {
        feedback.playButtonTap()
        _uiState.update { it.copy(activeTool = ActiveTool.NONE, swapSelection = null) }
    }

    fun onTileTapped(pos: GridPos) {
        val current = _uiState.value
        if (current.isAnimatingTool) return
        val tileId = current.boardState.board.getOrNull(pos.y)?.getOrNull(pos.x) ?: return
        val tile = current.boardState.tiles[tileId] ?: return

        when (current.activeTool) {
            ActiveTool.NONE -> Unit
            ActiveTool.HAMMER -> triggerHammerSmash(pos, tile.value)
            ActiveTool.SWAP -> {
                val first = current.swapSelection
                if (first == null) {
                    feedback.playButtonTap()
                    _uiState.update { it.copy(swapSelection = pos) }
                } else if (first == pos) {
                    feedback.playButtonTap()
                    _uiState.update { it.copy(swapSelection = null) }
                } else {
                    val firstId = current.boardState.board.getOrNull(first.y)?.getOrNull(first.x) ?: return
                    val firstTile = current.boardState.tiles[firstId] ?: return
                    triggerSwapAnimation(first, pos, firstTile.value, tile.value)
                }
            }
        }
    }

    private fun triggerHammerSmash(target: GridPos, tileValue: Int) {
        val current = _uiState.value
        if (current.coins < GameConstants.HAMMER_COST) {
            _uiState.update {
                it.copy(
                    activeTool = ActiveTool.NONE,
                    coinToastId = eventIdGen.incrementAndGet(),
                )
            }
            return
        }
        val preSnapshot = GameReducer.snapshot(current.boardState, moveCount = current.currentMoves)
        undoStack.addLast(preSnapshot)
        if (undoStack.size > MAX_UNDO_HISTORY) undoStack.removeFirst()
        saveUndoStack(current.boardSize)

        val effectId = eventIdGen.incrementAndGet()
        val newCoins = current.coins - GameConstants.HAMMER_COST
        saveCoins(newCoins)

        _uiState.update {
            it.copy(
                coins = newCoins,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = undoStack.isNotEmpty(),
                undoCount = undoStack.size,
                isAnimatingTool = true,
                hammerEffect = HammerEffect(
                    id = effectId,
                    target = target,
                    tileValue = tileValue,
                    impacted = false,
                ),
            )
        }

        pendingToolJob?.cancel()
        pendingToolJob = viewModelScope.launch {
            delay(HAMMER_IMPACT_DELAY_MS)
            feedback.playHammerSmash()
            var stateToSave: GameUiState? = null
            _uiState.update { state ->
                val updatedBoard = GameReducer.removeTileAt(state.boardState, target)
                val nextStatus = GameReducer.evaluateStatus(updatedBoard, state.hasContinuedAfterWin)
                val updated = state.copy(
                    boardState = updatedBoard.copy(status = nextStatus),
                    shakeToken = eventIdGen.incrementAndGet(),
                    hammerEffect = state.hammerEffect?.copy(impacted = true),
                )
                stateToSave = updated
                updated
            }
            stateToSave?.let {
                saveGameState(it.boardSize, it.boardState, it.hasContinuedAfterWin)
            }
            delay(HAMMER_SHATTER_TAIL_MS)
            _uiState.update { state ->
                state.copy(
                    isAnimatingTool = false,
                    hammerEffect = if (state.hammerEffect?.id == effectId) null else state.hammerEffect,
                )
            }
        }
    }

    private fun triggerSwapAnimation(
        first: GridPos,
        second: GridPos,
        firstValue: Int,
        secondValue: Int,
    ) {
        val current = _uiState.value
        if (current.coins < GameConstants.SWAP_COST) {
            _uiState.update {
                it.copy(
                    activeTool = ActiveTool.NONE,
                    swapSelection = null,
                    coinToastId = eventIdGen.incrementAndGet(),
                )
            }
            return
        }
        val preSnapshot = GameReducer.snapshot(current.boardState, moveCount = current.currentMoves)
        undoStack.addLast(preSnapshot)
        if (undoStack.size > MAX_UNDO_HISTORY) undoStack.removeFirst()
        saveUndoStack(current.boardSize)

        val effectId = eventIdGen.incrementAndGet()
        val newCoins = current.coins - GameConstants.SWAP_COST
        saveCoins(newCoins)
        feedback.playSwap()

        _uiState.update {
            it.copy(
                coins = newCoins,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = undoStack.isNotEmpty(),
                undoCount = undoStack.size,
                isAnimatingTool = true,
                swapEffect = SwapEffect(
                    id = effectId,
                    first = first,
                    second = second,
                    firstValue = firstValue,
                    secondValue = secondValue,
                ),
            )
        }

        pendingToolJob?.cancel()
        pendingToolJob = viewModelScope.launch {
            delay(SWAP_COMMIT_DELAY_MS)
            var stateToSave: GameUiState? = null
            _uiState.update { state ->
                val swapped = GameReducer.swapTiles(state.boardState, first, second)
                val nextStatus = GameReducer.evaluateStatus(swapped, state.hasContinuedAfterWin)
                val updated = state.copy(
                    boardState = swapped.copy(status = nextStatus),
                )
                stateToSave = updated
                updated
            }
            stateToSave?.let {
                saveGameState(it.boardSize, it.boardState, it.hasContinuedAfterWin)
            }
            delay(SWAP_END_TAIL_MS)
            _uiState.update { state ->
                state.copy(
                    isAnimatingTool = false,
                    swapEffect = if (state.swapEffect?.id == effectId) null else state.swapEffect,
                )
            }
        }
    }

    fun undo() {
        val current = _uiState.value
        if (current.isAnimatingTool || undoStack.isEmpty()) return
        if (current.coins < GameConstants.UNDO_COST) {
            _uiState.update { it.copy(coinToastId = eventIdGen.incrementAndGet()) }
            return
        }
        val snapshot = undoStack.removeLast()
        pendingMoveJob?.cancel()
        pendingMoveJob = null
        pendingToolJob?.cancel()
        pendingToolJob = null
        val newCoins = current.coins - GameConstants.UNDO_COST
        saveCoins(newCoins)
        feedback.playUndo()

        val restoredMoves = snapshot.moveCount.coerceAtLeast(0)
        val curStats = current.allStats[current.boardSize] ?: BoardStats(bestScore = current.bestScore)
        val updatedStats = curStats.copy(currentMoves = restoredMoves)
        GamePersistence.saveStats(prefs, current.boardSize, updatedStats)

        val restored = BoardState(
            size = snapshot.size,
            board = snapshot.board,
            tiles = snapshot.tiles,
            tilesByIds = snapshot.tilesByIds,
            hasChanged = false,
            score = snapshot.score,
            status = GameStatus.ONGOING,
        )
        _uiState.update {
            it.copy(
                boardState = restored,
                coins = newCoins,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = undoStack.isNotEmpty(),
                undoCount = undoStack.size,
                currentMoves = restoredMoves,
                allStats = it.allStats + (current.boardSize to updatedStats),
                slideTrails = emptyList(),
                mergeBursts = emptyList(),
                mergeCallout = null,
            )
        }
        saveGameState(current.boardSize, restored, current.hasContinuedAfterWin)
        saveUndoStack(current.boardSize)
    }

    fun continueAfterWin() {
        feedback.playButtonTap()
        var updatedState: GameUiState? = null
        _uiState.update {
            val next = it.copy(
                hasContinuedAfterWin = true,
                boardState = it.boardState.copy(status = GameStatus.ONGOING),
            )
            updatedState = next
            next
        }
        updatedState?.let {
            saveGameState(it.boardSize, it.boardState, it.hasContinuedAfterWin)
        }
    }

    fun requestRestart() {
        feedback.playButtonTap()
        _uiState.update { it.copy(showRestartDialog = true) }
    }

    fun dismissRestartDialog() {
        _uiState.update { it.copy(showRestartDialog = false) }
    }

    fun selectBoardSize(option: BoardSizeOption) {
        val current = _uiState.value
        if (option == current.boardSize) return
        feedback.playButtonTap()

        // Save the game and undo stack we're leaving so switching back resumes seamlessly
        saveGameState(current.boardSize, GameReducer.cleanUp(current.boardState), current.hasContinuedAfterWin)
        saveUndoStack(current.boardSize)

        pendingMoveJob?.cancel()
        pendingMoveJob = null
        pendingToolJob?.cancel()
        pendingToolJob = null
        undoStack.clear()
        prefs.edit { putInt(KEY_BOARD_SIZE, option.dimension) }

        val saved = GamePersistence.loadGame(prefs, option)
        val restoredOrFresh = saved?.boardState ?: GameReducer.startFreshGame(option.dimension)
        val continued = saved?.hasContinuedAfterWin ?: false
        if (saved == null) {
            saveGameState(option, restoredOrFresh, false)
        }

        val restoredUndo = if (saved != null) {
            GamePersistence.loadUndoStack(prefs, option, MAX_UNDO_HISTORY)
        } else {
            emptyList()
        }
        undoStack.addAll(restoredUndo)
        if (saved == null) {
            saveUndoStack(option)
        }

        val baseStats = current.allStats[option]
            ?: GamePersistence.loadStats(prefs, option, readBestScore(option))
        val boardHigh = restoredOrFresh.tiles.values.maxOfOrNull { it.value } ?: 0
        val syncedBest = maxOf(baseStats.bestScore, readBestScore(option), restoredOrFresh.score)
        val syncedMoves = if (saved != null) baseStats.currentMoves else 0
        val syncedStats = baseStats.copy(
            bestScore = syncedBest,
            highestTile = maxOf(baseStats.highestTile, boardHigh),
            currentMoves = syncedMoves,
        )
        GamePersistence.saveStats(prefs, option, syncedStats)

        _uiState.update { state ->
            state.copy(
                boardSize = option,
                boardState = restoredOrFresh,
                bestScore = syncedBest,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = undoStack.isNotEmpty(),
                undoCount = undoStack.size,
                currentMoves = syncedMoves,
                allStats = state.allStats + (option to syncedStats),
                hasContinuedAfterWin = continued,
                showRestartDialog = false,
                slideTrails = emptyList(),
                mergeBursts = emptyList(),
                mergeCallout = null,
                hammerEffect = null,
                swapEffect = null,
                isAnimatingTool = false,
            )
        }
    }

    fun startNewGame() {
        feedback.playButtonTap()
        pendingMoveJob?.cancel()
        pendingMoveJob = null
        pendingToolJob?.cancel()
        pendingToolJob = null
        undoStack.clear()
        val current = _uiState.value
        val sizeOption = current.boardSize
        val fresh = GameReducer.startFreshGame(sizeOption.dimension)
        saveGameState(sizeOption, fresh, false)
        saveUndoStack(sizeOption)

        val curStats = current.allStats[sizeOption] ?: BoardStats(bestScore = current.bestScore)
        val updatedStats = curStats.copy(currentMoves = 0)
        GamePersistence.saveStats(prefs, sizeOption, updatedStats)

        _uiState.update { state ->
            state.copy(
                boardState = fresh,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = false,
                undoCount = 0,
                currentMoves = 0,
                allStats = state.allStats + (sizeOption to updatedStats),
                hasContinuedAfterWin = false,
                showRestartDialog = false,
                slideTrails = emptyList(),
                mergeBursts = emptyList(),
                mergeCallout = null,
                hammerEffect = null,
                swapEffect = null,
                isAnimatingTool = false,
            )
        }
    }

    fun persistCurrentGame() {
        val current = _uiState.value
        saveGameState(current.boardSize, GameReducer.cleanUp(current.boardState), current.hasContinuedAfterWin)
        saveUndoStack(current.boardSize)
        current.allStats[current.boardSize]?.let {
            GamePersistence.saveStats(prefs, current.boardSize, it)
        }
    }

    override fun onCleared() {
        feedback.release()
        super.onCleared()
    }

    private fun saveGameState(
        sizeOption: BoardSizeOption,
        boardState: BoardState,
        hasContinuedAfterWin: Boolean,
    ) {
        GamePersistence.saveGame(prefs, sizeOption, boardState, hasContinuedAfterWin)
    }

    private fun saveUndoStack(sizeOption: BoardSizeOption) {
        GamePersistence.saveUndoStack(prefs, sizeOption, undoStack.toList())
    }

    private fun pickCelebrationText(mergeCount: Int, topValue: Int): String {
        val chosen = when {
            mergeCount >= 4 -> "UNSTOPPABLE!"
            mergeCount == 3 -> "TRIPLE!"
            mergeCount == 2 -> "DOUBLE!"
            topValue >= 2048 -> "CROWNED!"
            topValue >= 512 -> "LEGEND!"
            topValue >= 128 -> "EPIC!"
            topValue >= 64 -> "AWESOME!"
            else -> {
                val options = BASIC_CALLOUTS.filter { it != lastCalloutText }
                options.random()
            }
        }
        lastCalloutText = chosen
        return chosen
    }

    private fun bestScoreKey(option: BoardSizeOption): String =
        if (option == BoardSizeOption.CLASSIC) KEY_BEST_SCORE else "${KEY_BEST_SCORE}_${option.dimension}"

    private fun readBestScore(option: BoardSizeOption): Int =
        prefs.getInt(bestScoreKey(option), 0)

    private fun saveBestScore(option: BoardSizeOption, score: Int) {
        prefs.edit { putInt(bestScoreKey(option), score) }
    }

    private fun saveCoins(coins: Int) {
        prefs.edit { putInt(KEY_COINS, coins) }
    }

    companion object {
        private const val PREFS_NAME = "game_2048_prefs"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_BOARD_SIZE = "board_size"
        private const val KEY_COINS = "coins"
        private const val MAX_UNDO_HISTORY = 10

        private val BASIC_CALLOUTS = listOf("NICE!", "BOOM!", "SWEET!", "SNAP!", "ZAP!", "YES!")

        private const val TRAIL_DURATION_MS = 280L
        private const val BURST_DURATION_MS = 650L
        private const val CALLOUT_DURATION_MS = 780L
        private const val HAMMER_IMPACT_DELAY_MS = 280L
        private const val HAMMER_SHATTER_TAIL_MS = 460L
        private const val SWAP_COMMIT_DELAY_MS = 220L
        private const val SWAP_END_TAIL_MS = 380L
    }
}
