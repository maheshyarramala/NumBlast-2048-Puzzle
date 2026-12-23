package com.example.game

object GameConstants {
    const val DEFAULT_BOARD_SIZE = 4
    const val MERGE_ANIMATION_MS = 130L
    const val MOVE_ANIMATION_MS = 180L
    const val GAME_WIN_TILE_VALUE = 2048

    const val STARTER_COINS = 500
    const val HAMMER_COST = 100
    const val SWAP_COST = 150
    const val UNDO_COST = 50
    const val COINS_PER_MERGE = 10
}

enum class BoardSizeOption(val dimension: Int, val label: String, val winTarget: Int) {
    MINI(3, "3×3", 512),
    CLASSIC(4, "4×4", 2048),
    LARGE(5, "5×5", 2048),
    MEGA(6, "6×6", 4096);

    companion object {
        fun fromDimension(dim: Int): BoardSizeOption =
            entries.find { it.dimension == dim } ?: CLASSIC
    }
}

data class GridPos(val x: Int, val y: Int)

data class Tile(
    val id: String,
    val position: GridPos,
    val value: Int,
    val isNew: Boolean = false,
    val justMerged: Boolean = false,
)

enum class MoveDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT,
}

enum class GameStatus {
    ONGOING,
    WON,
    LOST,
}

enum class ActiveTool {
    NONE,
    HAMMER,
    SWAP,
}

data class SlideTrail(
    val id: Long,
    val from: GridPos,
    val to: GridPos,
    val value: Int,
)

data class MergeBurst(
    val id: Long,
    val position: GridPos,
    val newValue: Int,
    val pointsEarned: Int,
)

data class MergeCallout(
    val id: Long,
    val text: String,
    val isCombo: Boolean,
    val position: GridPos,
)

data class HammerEffect(
    val id: Long,
    val target: GridPos,
    val tileValue: Int,
    val impacted: Boolean = false,
)

data class SwapEffect(
    val id: Long,
    val first: GridPos,
    val second: GridPos,
    val firstValue: Int,
    val secondValue: Int,
)

data class BoardStats(
    val gamesPlayed: Int = 0,
    val totalMoves: Int = 0,
    val currentMoves: Int = 0,
    val highestTile: Int = 0,
    val bestScore: Int = 0,
)

data class UndoSnapshot(
    val size: Int,
    val board: List<List<String?>>,
    val tiles: Map<String, Tile>,
    val tilesByIds: List<String>,
    val score: Int,
    val moveCount: Int = 0,
)

data class BoardState(
    val size: Int = GameConstants.DEFAULT_BOARD_SIZE,
    val board: List<List<String?>> = emptyBoard(GameConstants.DEFAULT_BOARD_SIZE),
    val tiles: Map<String, Tile> = emptyMap(),
    val tilesByIds: List<String> = emptyList(),
    val hasChanged: Boolean = false,
    val score: Int = 0,
    val status: GameStatus = GameStatus.ONGOING,
) {
    companion object {
        fun emptyBoard(size: Int = GameConstants.DEFAULT_BOARD_SIZE): List<List<String?>> =
            List(size) {
                List(size) { null }
            }
    }
}

data class GameUiState(
    val boardSize: BoardSizeOption = BoardSizeOption.CLASSIC,
    val boardState: BoardState = BoardState(),
    val bestScore: Int = 0,
    val coins: Int = GameConstants.STARTER_COINS,
    val activeTool: ActiveTool = ActiveTool.NONE,
    val swapSelection: GridPos? = null,
    val canUndo: Boolean = false,
    val undoCount: Int = 0,
    val hasContinuedAfterWin: Boolean = false,
    val showRestartDialog: Boolean = false,
    val showStatsDialog: Boolean = false,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val currentMoves: Int = 0,
    val allStats: Map<BoardSizeOption, BoardStats> = emptyMap(),
    val coinToastId: Long = 0L,
    val scoreBumpToken: Long = 0L,
    val shakeToken: Long = 0L,
    val slideTrails: List<SlideTrail> = emptyList(),
    val mergeBursts: List<MergeBurst> = emptyList(),
    val mergeCallout: MergeCallout? = null,
    val hammerEffect: HammerEffect? = null,
    val swapEffect: SwapEffect? = null,
    val isAnimatingTool: Boolean = false,
) {
    val visibleTiles: List<Tile>
        get() = boardState.tilesByIds
            .distinct()
            .mapNotNull { boardState.tiles[it] }

    val highestTileValue: Int
        get() = boardState.tiles.values.maxOfOrNull { it.value } ?: 0

    val highestTileId: String?
        get() {
            val top = boardState.tiles.values
                .filter { tile ->
                    boardState.board.getOrNull(tile.position.y)?.getOrNull(tile.position.x) == tile.id
                }
                .maxByOrNull { it.value }
            return if (top != null && top.value >= 8) top.id else null
        }
}
