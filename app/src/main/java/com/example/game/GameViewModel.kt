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
    private val eventIdGen = AtomicLong(1L)
    private val undoStack = ArrayDeque<UndoSnapshot>()
    private var lastMoveElapsedMs = 0L
    private var pendingMoveJob: Job? = null
    private var pendingToolJob: Job? = null
    private var lastCalloutText: String? = null

    private val initialBoardSize = BoardSizeOption.fromDimension(
        prefs.getInt(KEY_BOARD_SIZE, GameConstants.DEFAULT_BOARD_SIZE),
    )

    private val _uiState = MutableStateFlow(
        GameUiState(
            boardSize = initialBoardSize,
            boardState = GameReducer.startFreshGame(initialBoardSize.dimension),
            bestScore = readBestScore(initialBoardSize),
            coins = prefs.getInt(KEY_COINS, GameConstants.STARTER_COINS),
        ),
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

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

        // Cancel any pending tool mode when player swipes
        val preSnapshot = GameReducer.snapshot(current.boardState)
        val outcome = GameReducer.move(current.boardState, direction) { eventIdGen.incrementAndGet() }
        if (!outcome.nextState.hasChanged) return

        lastMoveElapsedMs = now
        undoStack.addLast(preSnapshot)
        if (undoStack.size > MAX_UNDO_HISTORY) undoStack.removeFirst()

        val newScore = outcome.nextState.score
        val newBest = maxOf(current.bestScore, newScore)
        val newCoins = current.coins + outcome.coinsEarned
        if (newBest > current.bestScore) saveBestScore(current.boardSize, newBest)
        if (outcome.coinsEarned > 0) saveCoins(newCoins)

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

        pendingMoveJob?.cancel()
        pendingMoveJob = viewModelScope.launch {
            delay(GameConstants.MERGE_ANIMATION_MS)
            _uiState.update { state ->
                if (!state.boardState.hasChanged) return@update state
                val cleaned = GameReducer.cleanUp(state.boardState)
                val spawned = GameReducer.appendRandomTile(cleaned)
                val status = GameReducer.evaluateStatus(spawned, state.hasContinuedAfterWin)
                state.copy(
                    boardState = spawned.copy(status = status),
                )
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

        _uiState.update { it.copy(activeTool = tool, swapSelection = null) }
    }

    fun cancelTool() {
        _uiState.update { it.copy(activeTool = ActiveTool.NONE, swapSelection = null) }
    }

    fun onTileTapped(pos: GridPos) {
        val current = _uiState.value
        if (current.isAnimatingTool) return
        val tileId = current.boardState.board[pos.y][pos.x] ?: return
        val tile = current.boardState.tiles[tileId] ?: return

        when (current.activeTool) {
            ActiveTool.NONE -> Unit
            ActiveTool.HAMMER -> triggerHammerSmash(pos, tile.value)
            ActiveTool.SWAP -> {
                val first = current.swapSelection
                if (first == null) {
                    _uiState.update { it.copy(swapSelection = pos) }
                } else if (first == pos) {
                    _uiState.update { it.copy(swapSelection = null) }
                } else {
                    val firstId = current.boardState.board[first.y][first.x] ?: return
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
        val preSnapshot = GameReducer.snapshot(current.boardState)
        undoStack.addLast(preSnapshot)
        if (undoStack.size > MAX_UNDO_HISTORY) undoStack.removeFirst()

        val effectId = eventIdGen.incrementAndGet()
        val newCoins = current.coins - GameConstants.HAMMER_COST
        saveCoins(newCoins)

        _uiState.update {
            it.copy(
                coins = newCoins,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = undoStack.isNotEmpty(),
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
            _uiState.update { state ->
                val updatedBoard = GameReducer.removeTileAt(state.boardState, target)
                val nextStatus = GameReducer.evaluateStatus(updatedBoard, state.hasContinuedAfterWin)
                state.copy(
                    boardState = updatedBoard.copy(status = nextStatus),
                    shakeToken = eventIdGen.incrementAndGet(),
                    hammerEffect = state.hammerEffect?.copy(impacted = true),
                )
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
        val preSnapshot = GameReducer.snapshot(current.boardState)
        undoStack.addLast(preSnapshot)
        if (undoStack.size > MAX_UNDO_HISTORY) undoStack.removeFirst()

        val effectId = eventIdGen.incrementAndGet()
        val newCoins = current.coins - GameConstants.SWAP_COST
        saveCoins(newCoins)

        _uiState.update {
            it.copy(
                coins = newCoins,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = undoStack.isNotEmpty(),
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
            _uiState.update { state ->
                val swapped = GameReducer.swapTiles(state.boardState, first, second)
                val nextStatus = GameReducer.evaluateStatus(swapped, state.hasContinuedAfterWin)
                state.copy(
                    boardState = swapped.copy(status = nextStatus),
                )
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

        _uiState.update {
            it.copy(
                boardState = BoardState(
                    size = snapshot.size,
                    board = snapshot.board,
                    tiles = snapshot.tiles,
                    tilesByIds = snapshot.tilesByIds,
                    hasChanged = false,
                    score = snapshot.score,
                    status = GameStatus.ONGOING,
                ),
                coins = newCoins,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = undoStack.isNotEmpty(),
                slideTrails = emptyList(),
                mergeBursts = emptyList(),
                mergeCallout = null,
            )
        }
    }

    fun continueAfterWin() {
        _uiState.update {
            it.copy(
                hasContinuedAfterWin = true,
                boardState = it.boardState.copy(status = GameStatus.ONGOING),
            )
        }
    }

    fun requestRestart() {
        _uiState.update { it.copy(showRestartDialog = true) }
    }

    fun dismissRestartDialog() {
        _uiState.update { it.copy(showRestartDialog = false) }
    }

    fun selectBoardSize(option: BoardSizeOption) {
        if (option == _uiState.value.boardSize) return
        pendingMoveJob?.cancel()
        pendingMoveJob = null
        pendingToolJob?.cancel()
        pendingToolJob = null
        undoStack.clear()
        prefs.edit { putInt(KEY_BOARD_SIZE, option.dimension) }
        val fresh = GameReducer.startFreshGame(option.dimension)
        _uiState.update { state ->
            state.copy(
                boardSize = option,
                boardState = fresh,
                bestScore = readBestScore(option),
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = false,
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

    fun startNewGame() {
        pendingMoveJob?.cancel()
        pendingMoveJob = null
        pendingToolJob?.cancel()
        pendingToolJob = null
        undoStack.clear()
        val sizeOption = _uiState.value.boardSize
        val fresh = GameReducer.startFreshGame(sizeOption.dimension)
        _uiState.update { state ->
            state.copy(
                boardState = fresh,
                activeTool = ActiveTool.NONE,
                swapSelection = null,
                canUndo = false,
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
