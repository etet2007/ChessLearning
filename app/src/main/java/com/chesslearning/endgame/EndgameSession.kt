package com.chesslearning.endgame

import com.chesslearning.chess.ChessRules
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.PieceType

enum class EndgameResult { ACTIVE, SUCCESS, DRAW, LOST }
class EndgameSession(val exercise: Endgame) {
    var rules = ChessRules(exercise.fen)
        private set
    val learner: Side = rules.board.sideToMove
    var result = EndgameResult.ACTIVE
        private set
    var message = ""
        private set
    fun play(move: String): Boolean {
        if (result != EndgameResult.ACTIVE) return false
        val movingSide = rules.board.sideToMove
        val promotes = move.length == 5 && rules.piece(move.take(2)).pieceType == PieceType.PAWN
        if (!rules.play(move)) {
            message = "这步不能走：请检查走棋规则和王的安全。"
            return false
        }
        result = when {
            promotes && movingSide == learner && exercise.goal == EndgameGoal.PROMOTE -> EndgameResult.SUCCESS
            rules.mate() -> if (movingSide == learner) EndgameResult.SUCCESS else EndgameResult.LOST
            rules.draw() -> EndgameResult.DRAW
            exercise.goal == EndgameGoal.PROMOTE && rules.board.getPieceLocation(if (learner == Side.WHITE) com.github.bhlangonijr.chesslib.Piece.WHITE_PAWN else com.github.bhlangonijr.chesslib.Piece.BLACK_PAWN).isEmpty() -> EndgameResult.LOST
            else -> EndgameResult.ACTIVE
        }
        message = when (result) {
            EndgameResult.SUCCESS -> if (exercise.goal == EndgameGoal.PROMOTE) "成功升变！本局目标已完成。" else "将杀成功！你把优势赢下来了。"
            EndgameResult.DRAW -> if (rules.stalemate()) "逼和了：对方没有合法走法，但王没有被将军。再试一次。" else "这局已达到和棋条件，可以重新练习。"
            EndgameResult.LOST -> "本局目标未完成。重新开始，先保护棋子。"
            EndgameResult.ACTIVE -> if (rules.board.isKingAttacked) "将军！必须先解除王受到的攻击。" else "落子前，检查对手的将军、吃子和威胁。"
        }
        return true
    }
    fun restart() {
        rules = ChessRules(exercise.fen)
        result = EndgameResult.ACTIVE
        message = "重新开始。你可以选择不同的合法走法。"
    }
}
