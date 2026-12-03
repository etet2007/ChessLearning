package com.chesslearning.game

import com.chesslearning.chess.ChessRules
import com.github.bhlangonijr.chesslib.Side

enum class Difficulty(val label: String, val skill: Int) { BEGINNER("入门", 0), PRACTICE("练习", 5), CHALLENGE("挑战", 10) }
enum class GameResult { ACTIVE, WON, LOST, DRAW }

class GameSession(val learner: Side, val difficulty: Difficulty = Difficulty.BEGINNER) {
    private val history = mutableListOf<String>()
    val moves: List<String> get() = history.toList()
    var rules = ChessRules(START_FEN)
        private set
    val result: GameResult get() = when {
        rules.mate() -> if (rules.board.sideToMove == learner) GameResult.LOST else GameResult.WON
        rules.draw() -> GameResult.DRAW
        else -> GameResult.ACTIVE
    }
    fun play(move: String): Boolean {
        if (result != GameResult.ACTIVE || !rules.play(move)) return false
        history += move.lowercase()
        return true
    }
    // Undo to the previous decision by the learner, also while the opponent is thinking.
    fun undo(): Boolean {
        var target = history.size - 1
        while (target >= 0 && (if (target % 2 == 0) Side.WHITE else Side.BLACK) != learner) target--
        if (target < 0) return false
        while (history.size > target) history.removeAt(history.lastIndex)
        rules = positionAt(history.size)
        return true
    }
    fun positionAt(ply: Int): ChessRules {
        require(ply in 0..history.size)
        return ChessRules(START_FEN).apply { history.take(ply).forEach { check(play(it)) } }
    }
    fun positionCommand(): String = "position startpos" + if (history.isEmpty()) "" else " moves " + history.joinToString(" ")
    fun serialize(): String = "${learner.name}|${difficulty.name}|${history.joinToString(" ")}"
    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        fun restore(value: String): GameSession? = runCatching {
            val parts = value.split('|')
            require(parts.size == 3)
            GameSession(Side.valueOf(parts[0]), Difficulty.valueOf(parts[1])).apply {
                if (parts[2].isNotBlank()) parts[2].split(' ').forEach { require(play(it)) }
            }
        }.getOrNull()
    }
}
