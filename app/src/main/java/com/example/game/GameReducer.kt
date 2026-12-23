package com.example.game

import java.util.UUID
import kotlin.random.Random

data class MoveOutcome(
    val nextState: BoardState,
    val trails: List<SlideTrail>,
    val merges: List<MergeBurst>,
    val coinsEarned: Int,
)

object GameReducer {

    fun newTileId(): String = UUID.randomUUID().toString()

    fun createTile(
        state: BoardState,
        position: GridPos,
        value: Int,
        isNew: Boolean = true,
    ): BoardState {
        val id = newTileId()
        val mutableBoard = state.board.map { it.toMutableList() }
        mutableBoard[position.y][position.x] = id
        val tile = Tile(id = id, position = position, value = value, isNew = isNew)
        return state.copy(
            board = mutableBoard.map { it.toList() },
            tiles = state.tiles + (id to tile),
            tilesByIds = state.tilesByIds + id,
        )
    }

    fun startFreshGame(
        size: Int = GameConstants.DEFAULT_BOARD_SIZE,
        random: Random = Random.Default,
    ): BoardState {
        val empty = BoardState(
            size = size,
            board = BoardState.emptyBoard(size),
        )
        var state = createTile(empty, GridPos(0, 1), 2, isNew = true)
        state = createTile(state, GridPos(0, 2), 2, isNew = true)
        if (size >= 5) {
            state = appendRandomTile(state, random)
        }
        return state
    }

    fun cleanUp(state: BoardState): BoardState {
        val keptIds = linkedSetOf<String>()
        for (row in state.board) {
            for (cell in row) {
                if (cell != null) keptIds.add(cell)
            }
        }
        val cleanedTiles = keptIds.mapNotNull { id ->
            state.tiles[id]?.copy(isNew = false, justMerged = false)?.let { id to it }
        }.toMap()
        return state.copy(
            tiles = cleanedTiles,
            tilesByIds = cleanedTiles.keys.toList(),
            hasChanged = false,
        )
    }

    fun appendRandomTile(state: BoardState, random: Random = Random.Default): BoardState {
        val size = state.size
        val emptyCells = mutableListOf<GridPos>()
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (state.board[y][x] == null) {
                    emptyCells.add(GridPos(x, y))
                }
            }
        }
        if (emptyCells.isEmpty()) return state
        val pos = emptyCells[random.nextInt(emptyCells.size)]
        val value = if (random.nextFloat() < 0.9f) 2 else 4
        return createTile(state, pos, value, isNew = true)
    }

    fun move(
        state: BoardState,
        direction: MoveDirection,
        nextEventId: () -> Long,
    ): MoveOutcome {
        val size = state.size
        val newBoard = Array(size) { Array<String?>(size) { null } }
        val newTiles = mutableMapOf<String, Tile>()
        val trails = mutableListOf<SlideTrail>()
        val merges = mutableListOf<MergeBurst>()
        var hasChanged = false
        var score = state.score
        var coinsEarned = 0

        for (line in 0 until size) {
            var targetIdx = when (direction) {
                MoveDirection.UP, MoveDirection.LEFT -> 0
                MoveDirection.DOWN, MoveDirection.RIGHT -> size - 1
            }
            val step = when (direction) {
                MoveDirection.UP, MoveDirection.LEFT -> 1
                MoveDirection.DOWN, MoveDirection.RIGHT -> -1
            }
            var previousTile: Tile? = null

            val scanIndices = when (direction) {
                MoveDirection.UP, MoveDirection.LEFT -> 0 until size
                MoveDirection.DOWN, MoveDirection.RIGHT -> (size - 1) downTo 0
            }

            for (idx in scanIndices) {
                val (srcX, srcY) = when (direction) {
                    MoveDirection.UP, MoveDirection.DOWN -> line to idx
                    MoveDirection.LEFT, MoveDirection.RIGHT -> idx to line
                }
                val tileId = state.board[srcY][srcX] ?: continue
                val currentTile = state.tiles[tileId] ?: continue

                if (previousTile != null && previousTile.value == currentTile.value) {
                    val mergeValue = previousTile.value * 2
                    score += mergeValue
                    coinsEarned += GameConstants.COINS_PER_MERGE + when {
                        mergeValue >= 512 -> 40
                        mergeValue >= 128 -> 20
                        mergeValue >= 64 -> 10
                        else -> 0
                    }
                    val mergePos = previousTile.position
                    newTiles[previousTile.id] = previousTile.copy(
                        value = mergeValue,
                        justMerged = true,
                        isNew = false,
                    )
                    newTiles[tileId] = currentTile.copy(
                        position = mergePos,
                        isNew = false,
                        justMerged = false,
                    )
                    if (currentTile.position != mergePos) {
                        trails.add(
                            SlideTrail(
                                id = nextEventId(),
                                from = currentTile.position,
                                to = mergePos,
                                value = currentTile.value,
                            ),
                        )
                    }
                    merges.add(
                        MergeBurst(
                            id = nextEventId(),
                            position = mergePos,
                            newValue = mergeValue,
                            pointsEarned = mergeValue,
                        ),
                    )
                    previousTile = null
                    hasChanged = true
                    continue
                }

                val (dstX, dstY) = when (direction) {
                    MoveDirection.UP, MoveDirection.DOWN -> line to targetIdx
                    MoveDirection.LEFT, MoveDirection.RIGHT -> targetIdx to line
                }
                val dstPos = GridPos(dstX, dstY)
                newBoard[dstY][dstX] = tileId
                val updated = currentTile.copy(
                    position = dstPos,
                    isNew = false,
                    justMerged = false,
                )
                newTiles[tileId] = updated
                previousTile = updated
                if (currentTile.position != dstPos) {
                    hasChanged = true
                    trails.add(
                        SlideTrail(
                            id = nextEventId(),
                            from = currentTile.position,
                            to = dstPos,
                            value = currentTile.value,
                        ),
                    )
                }
                targetIdx += step
            }
        }

        val nextState = state.copy(
            board = newBoard.map { it.toList() },
            tiles = newTiles,
            hasChanged = hasChanged,
            score = score,
        )
        return MoveOutcome(
            nextState = nextState,
            trails = trails,
            merges = merges,
            coinsEarned = coinsEarned,
        )
    }

    fun removeTileAt(state: BoardState, pos: GridPos): BoardState {
        val tileId = state.board[pos.y][pos.x] ?: return state
        val mutableBoard = state.board.map { it.toMutableList() }
        mutableBoard[pos.y][pos.x] = null
        return state.copy(
            board = mutableBoard.map { it.toList() },
            tiles = state.tiles - tileId,
            tilesByIds = state.tilesByIds.filterNot { it == tileId },
        )
    }

    fun swapTiles(state: BoardState, first: GridPos, second: GridPos): BoardState {
        if (first == second) return state
        val firstId = state.board[first.y][first.x] ?: return state
        val secondId = state.board[second.y][second.x] ?: return state
        val firstTile = state.tiles[firstId] ?: return state
        val secondTile = state.tiles[secondId] ?: return state

        val mutableBoard = state.board.map { it.toMutableList() }
        mutableBoard[first.y][first.x] = secondId
        mutableBoard[second.y][second.x] = firstId

        val updatedTiles = state.tiles.toMutableMap()
        updatedTiles[firstId] = firstTile.copy(position = second, isNew = false, justMerged = false)
        updatedTiles[secondId] = secondTile.copy(position = first, isNew = false, justMerged = false)

        return state.copy(
            board = mutableBoard.map { it.toList() },
            tiles = updatedTiles,
        )
    }

    fun evaluateStatus(state: BoardState, hasContinuedAfterWin: Boolean): GameStatus {
        val winTarget = BoardSizeOption.fromDimension(state.size).winTarget
        if (!hasContinuedAfterWin && state.tiles.values.any { it.value >= winTarget }) {
            return GameStatus.WON
        }
        val size = state.size
        for (y in 0 until size) {
            for (x in 0 until size) {
                val id = state.board[y][x] ?: return GameStatus.ONGOING
                val value = state.tiles[id]?.value ?: return GameStatus.ONGOING
                if (x + 1 < size) {
                    val rightId = state.board[y][x + 1] ?: return GameStatus.ONGOING
                    if (state.tiles[rightId]?.value == value) return GameStatus.ONGOING
                }
                if (y + 1 < size) {
                    val downId = state.board[y + 1][x] ?: return GameStatus.ONGOING
                    if (state.tiles[downId]?.value == value) return GameStatus.ONGOING
                }
            }
        }
        return GameStatus.LOST
    }

    fun snapshot(state: BoardState, moveCount: Int = 0): UndoSnapshot = UndoSnapshot(
        size = state.size,
        board = state.board.map { it.toList() },
        tiles = state.tiles.mapValues { (_, tile) -> tile.copy(isNew = false, justMerged = false) },
        tilesByIds = state.tilesByIds.toList(),
        score = state.score,
        moveCount = moveCount,
    )

    fun tileCount(state: BoardState): Int = state.board.sumOf { row -> row.count { it != null } }
}
