package com.chesslearning.endgame

import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Square
import kotlin.math.abs
import kotlin.math.max

/** A modest local opponent for these small endgames, not a rated chess engine. */
object EndgameOpponent {
    fun choose(fen: String, learner: Side): String? {
        val board = Board().apply { loadFromFen(fen) }
        val moves = board.legalMoves()
        if (moves.isEmpty()) return null
        var best = Double.POSITIVE_INFINITY
        var chosen = moves.first()
        for (move in moves) {
            if (Thread.currentThread().isInterrupted) return null
            board.doMove(move)
            val score = search(board, learner, 2, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY)
            board.undoMove()
            if (score < best) { best = score; chosen = move }
        }
        return chosen.toString().lowercase()
    }
    private fun search(board: Board, learner: Side, depth: Int, low: Double, high: Double): Double {
        if (Thread.currentThread().isInterrupted) return evaluate(board, learner)
        if (board.isMated) return if (board.sideToMove == learner) -100000.0 - depth else 100000.0 + depth
        if (board.isDraw) return 0.0
        if (depth == 0) return evaluate(board, learner)
        var alpha = low
        var beta = high
        val maximizing = board.sideToMove == learner
        var best = if (maximizing) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY
        for (move in board.legalMoves()) {
            board.doMove(move)
            val value = search(board, learner, depth - 1, alpha, beta)
            board.undoMove()
            best = if (maximizing) maxOf(best, value) else minOf(best, value)
            if (maximizing) alpha = maxOf(alpha, best) else beta = minOf(beta, best)
            if (beta <= alpha) break
        }
        return best
    }
    private fun evaluate(board: Board, learner: Side): Double {
        var score = 0.0
        for (square in Square.entries.take(64)) {
            val piece = board.getPiece(square)
            if (piece == Piece.NONE) continue
            val value = when (piece.pieceType) { PieceType.PAWN -> 100; PieceType.KNIGHT -> 320; PieceType.BISHOP -> 330; PieceType.ROOK -> 500; PieceType.QUEEN -> 900; else -> 0 }
            val sign = if (piece.pieceSide == learner) 1 else -1
            score += value * sign
            if (piece.pieceType == PieceType.PAWN) {
                val rank = square.ordinal / 8
                score += (if (piece.pieceSide == Side.WHITE) rank else 7 - rank) * 12 * sign
            }
        }
        val own = board.getKingSquare(learner).ordinal
        val enemy = board.getKingSquare(learner.flip()).ordinal
        val distance = max(abs(own % 8 - enemy % 8), abs(own / 8 - enemy / 8))
        if (score > 400) {
            val edge = max(abs(enemy % 8 - 3.5), abs(enemy / 8 - 3.5))
            score += edge * 16 - distance * 12
        }
        return score
    }
}
