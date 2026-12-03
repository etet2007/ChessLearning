package com.chesslearning

import com.chesslearning.chess.ChessRules
import com.chesslearning.training.*
import com.github.bhlangonijr.chesslib.*
import org.junit.Assert.*
import org.junit.Test

class TacticalContentTest {
    private fun value(piece: Piece): Int = when (piece.pieceType) {
        PieceType.PAWN -> 1; PieceType.KNIGHT, PieceType.BISHOP -> 3
        PieceType.ROOK -> 5; PieceType.QUEEN -> 9; else -> 0
    }
    private fun balance(rules: ChessRules, side: Side): Int = Square.entries.take(64).sumOf { square ->
        val piece = rules.board.getPiece(square)
        value(piece) * if (piece.pieceSide == side) 1 else -1
    }
    @Test fun eachCourseHasSixDistinctPositionsPerStageAndNoMirrors() {
        for (topic in listOf(Topic.FORK, Topic.PIN)) for (stage in LessonStage.entries) {
            assertEquals("$topic / $stage", 6, Lessons.all.count { it.topic == topic && it.stage == stage })
        }
        assertEquals(78, Lessons.all.map { it.fen.substringBefore(' ') }.toSet().size)
        assertFalse(Lessons.all.any { it.id.endsWith("-black") })
    }
    @Test fun completeSolutionLinesAreLegalAndEarnAdvertisedMaterial() {
        for (lesson in Lessons.all) {
            assertEquals(lesson.id, lesson.answers.toSet(), lesson.lines.map { it.first() }.toSet())
            for (line in lesson.lines) {
                assertTrue(lesson.id, line.size % 2 == 1)
                val rules = ChessRules(lesson.fen)
                val learner = rules.board.sideToMove
                val before = balance(rules, learner)
                for (move in line) assertTrue("${lesson.id}: $move", rules.play(move))
                lesson.minimumGain?.let { minimum ->
                    assertTrue("${lesson.id}: gain ${balance(rules, learner) - before} below $minimum", balance(rules, learner) - before >= minimum)
                }
                if (lesson.stage == LessonStage.CALCULATE) assertTrue(lesson.id, line.size >= 3)
            }
        }
    }
    @Test fun nonKnightForksAttackBothAdvertisedTargetsWithTheMovingPiece() {
        for (lesson in Lessons.all.filter { it.forkTargets.isNotEmpty() }) for (move in lesson.answers) {
            val rules = ChessRules(lesson.fen)
            val learner = rules.board.sideToMove
            rules.play(move)
            val destination = Square.valueOf(move.substring(2, 4).uppercase())
            val attacker = rules.board.getPiece(destination)
            val bit = 1L shl destination.ordinal
            assertEquals(2, lesson.forkTargets.size)
            for (target in lesson.forkTargets) {
                val square = Square.valueOf(target.uppercase())
                assertTrue("${lesson.id}: $target", rules.board.squareAttackedByPieceType(square, learner, attacker.pieceType) and bit != 0L)
            }
        }
    }
    @Test fun temptingIllegalMovesAreRejectedAndFalseTacticsHaveLegalRefutations() {
        for (lesson in Lessons.all.filter { it.stage == LessonStage.TRAP }) {
            val rules = ChessRules(lesson.fen)
            for (move in lesson.illegalTemptations) assertFalse(lesson.id, move in rules.legalMoves())
            if (lesson.wrongLine.isNotEmpty()) {
                assertFalse(lesson.id, lesson.wrongLine.first() in lesson.answers)
                val learner = rules.board.sideToMove
                val before = balance(rules, learner)
                for (move in lesson.wrongLine) assertTrue(lesson.id, rules.play(move))
                assertTrue("${lesson.id}: claimed refutation loses no material", balance(rules, learner) < before || rules.mate())
            }
        }
    }
}
