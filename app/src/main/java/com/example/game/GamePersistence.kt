package com.example.game

import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

data class SavedGame(
    val boardState: BoardState,
    val hasContinuedAfterWin: Boolean,
)

object GamePersistence {

    private const val KEY_SAVED_GAME_PREFIX = "saved_game_"
    private const val KEY_SAVED_UNDO_PREFIX = "saved_undo_"
    private const val KEY_STATS_PREFIX = "stats_"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"

    private fun gameKeyFor(size: BoardSizeOption): String = "$KEY_SAVED_GAME_PREFIX${size.dimension}"
    private fun undoKeyFor(size: BoardSizeOption): String = "$KEY_SAVED_UNDO_PREFIX${size.dimension}"
    private fun statsKeyFor(size: BoardSizeOption): String = "$KEY_STATS_PREFIX${size.dimension}"

    fun readSoundEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_SOUND_ENABLED, true)

    fun saveSoundEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SOUND_ENABLED, enabled) }
    }

    fun readHapticsEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_HAPTICS_ENABLED, true)

    fun saveHapticsEnabled(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit { putBoolean(KEY_HAPTICS_ENABLED, enabled) }
    }

    fun saveGame(
        prefs: SharedPreferences,
        sizeOption: BoardSizeOption,
        boardState: BoardState,
        hasContinuedAfterWin: Boolean,
    ) {
        runCatching {
            val tilesArray = encodeTiles(boardState.size, boardState.board, boardState.tiles)
            val root = JSONObject()
                .put("size", boardState.size)
                .put("score", boardState.score.coerceAtLeast(0))
                .put("status", boardState.status.name)
                .put("continued", hasContinuedAfterWin)
                .put("tiles", tilesArray)

            prefs.edit { putString(gameKeyFor(sizeOption), root.toString()) }
        }
    }

    fun loadGame(
        prefs: SharedPreferences,
        sizeOption: BoardSizeOption,
    ): SavedGame? = runCatching {
        val raw = prefs.getString(gameKeyFor(sizeOption), null) ?: return null
        if (raw.isBlank()) return null

        val root = JSONObject(raw)
        val size = root.optInt("size", sizeOption.dimension)
        if (size != sizeOption.dimension || size !in 3..6) return null

        val score = root.optInt("score", 0).coerceAtLeast(0)
        val continued = root.optBoolean("continued", false)
        val statusStr = root.optString("status", GameStatus.ONGOING.name)
        val status = runCatching { GameStatus.valueOf(statusStr) }.getOrDefault(GameStatus.ONGOING)

        val tilesArray = root.optJSONArray("tiles") ?: return null
        val decoded = decodeTiles(size, tilesArray) ?: return null

        val restoredBoard = BoardState(
            size = size,
            board = decoded.first,
            tiles = decoded.second,
            tilesByIds = decoded.second.keys.toList(),
            hasChanged = false,
            score = score,
            status = status,
        )
        // Re-evaluate status safely in case rules changed
        val verifiedStatus = GameReducer.evaluateStatus(restoredBoard, continued)
        SavedGame(
            boardState = restoredBoard.copy(status = verifiedStatus),
            hasContinuedAfterWin = continued,
        )
    }.getOrNull()

    fun saveUndoStack(
        prefs: SharedPreferences,
        sizeOption: BoardSizeOption,
        stack: List<UndoSnapshot>,
    ) {
        runCatching {
            val array = JSONArray()
            for (snapshot in stack) {
                val obj = JSONObject()
                    .put("size", snapshot.size)
                    .put("score", snapshot.score.coerceAtLeast(0))
                    .put("moves", snapshot.moveCount.coerceAtLeast(0))
                    .put("tiles", encodeTiles(snapshot.size, snapshot.board, snapshot.tiles))
                array.put(obj)
            }
            prefs.edit { putString(undoKeyFor(sizeOption), array.toString()) }
        }
    }

    fun loadUndoStack(
        prefs: SharedPreferences,
        sizeOption: BoardSizeOption,
        maxSize: Int,
    ): List<UndoSnapshot> = runCatching {
        val raw = prefs.getString(undoKeyFor(sizeOption), null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()

        val array = JSONArray(raw)
        val result = mutableListOf<UndoSnapshot>()
        val startIndex = (array.length() - maxSize).coerceAtLeast(0)
        for (i in startIndex until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val size = obj.optInt("size", sizeOption.dimension)
            if (size != sizeOption.dimension || size !in 3..6) continue
            val tilesArray = obj.optJSONArray("tiles") ?: continue
            val decoded = decodeTiles(size, tilesArray) ?: continue
            result.add(
                UndoSnapshot(
                    size = size,
                    board = decoded.first,
                    tiles = decoded.second,
                    tilesByIds = decoded.second.keys.toList(),
                    score = obj.optInt("score", 0).coerceAtLeast(0),
                    moveCount = obj.optInt("moves", 0).coerceAtLeast(0),
                ),
            )
        }
        result
    }.getOrDefault(emptyList())

    fun saveStats(
        prefs: SharedPreferences,
        sizeOption: BoardSizeOption,
        stats: BoardStats,
    ) {
        runCatching {
            val obj = JSONObject()
                .put("gamesPlayed", stats.gamesPlayed.coerceAtLeast(0))
                .put("totalMoves", stats.totalMoves.coerceAtLeast(0))
                .put("currentMoves", stats.currentMoves.coerceAtLeast(0))
                .put("highestTile", stats.highestTile.coerceAtLeast(0))
                .put("bestScore", stats.bestScore.coerceAtLeast(0))
            prefs.edit { putString(statsKeyFor(sizeOption), obj.toString()) }
        }
    }

    fun loadStats(
        prefs: SharedPreferences,
        sizeOption: BoardSizeOption,
        legacyBestScore: Int = 0,
    ): BoardStats = runCatching {
        val raw = prefs.getString(statsKeyFor(sizeOption), null)
        if (raw.isNullOrBlank()) {
            return BoardStats(bestScore = legacyBestScore.coerceAtLeast(0))
        }
        val obj = JSONObject(raw)
        BoardStats(
            gamesPlayed = obj.optInt("gamesPlayed", 0).coerceAtLeast(0),
            totalMoves = obj.optInt("totalMoves", 0).coerceAtLeast(0),
            currentMoves = obj.optInt("currentMoves", 0).coerceAtLeast(0),
            highestTile = obj.optInt("highestTile", 0).coerceAtLeast(0),
            bestScore = maxOf(obj.optInt("bestScore", 0), legacyBestScore).coerceAtLeast(0),
        )
    }.getOrDefault(BoardStats(bestScore = legacyBestScore.coerceAtLeast(0)))

    private fun encodeTiles(
        size: Int,
        board: List<List<String?>>,
        tiles: Map<String, Tile>,
    ): JSONArray {
        val tilesArray = JSONArray()
        val seenIds = mutableSetOf<String>()
        for (y in 0 until size) {
            val row = board.getOrNull(y) ?: continue
            for (x in 0 until size) {
                val tileId = row.getOrNull(x) ?: continue
                val tile = tiles[tileId] ?: continue
                if (tile.value <= 0 || !seenIds.add(tile.id)) continue
                tilesArray.put(
                    JSONObject()
                        .put("id", tile.id)
                        .put("x", x)
                        .put("y", y)
                        .put("value", tile.value),
                )
            }
        }
        return tilesArray
    }

    private fun decodeTiles(
        size: Int,
        tilesArray: JSONArray,
    ): Pair<List<List<String?>>, Map<String, Tile>>? {
        if (tilesArray.length() == 0) return null
        val board = Array(size) { Array<String?>(size) { null } }
        val tiles = linkedMapOf<String, Tile>()
        for (i in 0 until tilesArray.length()) {
            val obj = tilesArray.optJSONObject(i) ?: continue
            val x = obj.optInt("x", -1)
            val y = obj.optInt("y", -1)
            val value = obj.optInt("value", 0)
            if (x !in 0 until size || y !in 0 until size || value < 2) continue
            if (board[y][x] != null) continue
            val id = obj.optString("id", "").ifBlank { GameReducer.newTileId() }
            if (tiles.containsKey(id)) continue
            board[y][x] = id
            tiles[id] = Tile(
                id = id,
                position = GridPos(x, y),
                value = value,
                isNew = false,
                justMerged = false,
            )
        }
        if (tiles.isEmpty()) return null
        return board.map { it.toList() } to tiles
    }
}
