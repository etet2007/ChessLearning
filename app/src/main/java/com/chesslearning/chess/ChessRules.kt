package com.chesslearning.chess

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.Side
import com.github.bhlangonijr.chesslib.Square

class ChessRules(fen: String) {
    val board = Board().apply { loadFromFen(fen) }
    val fen: String get() = board.fen
    fun play(uci: String): Boolean {
        val move = board.legalMoves().firstOrNull { it.toString().equals(uci, ignoreCase = true) } ?: return false
        return board.doMove(move, true)
    }
    fun legalMoves(): List<String> = board.legalMoves().map { it.toString().lowercase() }
    fun mate(): Boolean = board.isMated
    fun stalemate(): Boolean = board.isStaleMate
    fun draw(): Boolean = board.isDraw
    fun piece(square: String): Piece = board.getPiece(Square.valueOf(square.uppercase()))
    fun attacked(square: String, by: Side): Boolean = board.squareAttackedBy(Square.valueOf(square.uppercase()), by) != 0L
    fun copy(): ChessRules = ChessRules(fen)
}
