package com.chesslearning

import com.chesslearning.chess.ChessRules
import com.chesslearning.training.Lessons
import com.chesslearning.training.Topic
import org.junit.Assert.*
import org.junit.Test
import com.github.bhlangonijr.chesslib.PieceType
import com.github.bhlangonijr.chesslib.Square
import com.github.bhlangonijr.chesslib.Piece

class LessonValidationTest {
    @Test fun illegalMoveCannotChangePosition() {
        val rules = ChessRules("4k3/8/8/8/8/8/8/4K2R w - - 0 1")
        val initial = rules.fen
        assertFalse(rules.play("h1g2"))
        assertEquals(initial, rules.fen)
        assertTrue(rules.play("h1h7"))
    }
    @Test fun everyLessonHasLegalSolutionsAndValidatedExamples() {
        assertEquals(78, Lessons.all.size)
        for (topic in Topic.entries) assertEquals(if (topic == Topic.FORK || topic == Topic.PIN) 18 else if (topic == Topic.SAFETY || topic == Topic.MATE) 9 else 6, Lessons.all.count { it.topic == topic })
        assertEquals(78, Lessons.all.map { it.id }.distinct().size)
        assertFalse(Lessons.all.any { it.id.endsWith("-black") })
        assertEquals(Lessons.all.groupBy { it.fen.substringBefore(" ") }.filterValues { it.size > 1 }.values.map { it.map { lesson -> lesson.id } }.toString(), 78, Lessons.all.map { it.fen.substringBefore(" ") }.distinct().size)
        for (lesson in Lessons.all) {
            assertTrue(lesson.id, lesson.answers.isNotEmpty())
            for (answer in lesson.answers) {
                val rules = ChessRules(lesson.fen)
                assertTrue("${lesson.id}: $answer", rules.play(answer))
                if (lesson.topic == Topic.MATE) assertTrue(lesson.id, rules.mate())
                lesson.pinnedRecapture?.let { assertFalse(lesson.id, rules.play(it)) }
            }
            val demo = ChessRules(lesson.fen)
            for (move in lesson.demonstration) assertTrue("${lesson.id} demo $move", demo.play(move))
            val wrong = ChessRules(lesson.fen)
            for (move in lesson.wrongLine) assertTrue("${lesson.id} refutation $move", wrong.play(move))
        }
    }
    @Test fun mateAndStalemateMustNotBeConfused() {
        assertTrue(ChessRules("7k/6Q1/6K1/8/8/8/8/8 b - - 0 1").mate())
        val draw = ChessRules("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertTrue(draw.stalemate())
        assertFalse(draw.mate())
    }
    @Test fun forkExamplesActuallyAttackTwoKingOrMajorTargets() {
        for (lesson in Lessons.all.filter { it.topic == Topic.FORK && it.id in setOf("fork-king-queen", "fork-central", "fork-close-king") }) {
            val rules = ChessRules(lesson.fen)
            val mover = rules.board.sideToMove
            val first = lesson.demonstration.first()
            rules.play(first)
            val knightBit = 1L shl Square.valueOf(first.substring(2, 4).uppercase()).ordinal
            val attackedTargets = Square.entries.take(64).count { square ->
                val piece = rules.board.getPiece(square)
                piece != Piece.NONE && piece.pieceSide != mover && piece.pieceType in listOf(PieceType.KING, PieceType.QUEEN, PieceType.ROOK) &&
                    rules.board.squareAttackedByPieceType(square, mover, PieceType.KNIGHT) and knightBit != 0L
            }
            assertEquals(lesson.id, 2, attackedTargets)
        }
    }
    @Test fun knownMatingMovesAndSafeAlternativeAreAccepted() {
        assertTrue("f7g7" in Lessons.all.first { it.id == "mate-queen" }.answers)
        assertTrue("f7h7" in Lessons.all.first { it.id == "mate-queen" }.answers)
        assertTrue("a1a8" in Lessons.all.first { it.id == "mate-backrank" }.answers)
        assertTrue("g5f7" in Lessons.all.first { it.id == "mate-knight" }.answers)
        val safety = Lessons.all.first { it.id == "safety-queen" }
        assertTrue("d4e3" in safety.answers)
        assertFalse("d4d5" in safety.answers)
    }
    @Test fun advertisedForkGainSurvivesEveryLegalOpponentReply() {
        for (lesson in Lessons.all.filter { it.topic == Topic.FORK && it.id in setOf("fork-king-queen", "fork-central", "fork-close-king") }) {
            val fork = lesson.answers.first()
            val capture = fork.substring(2, 4) + lesson.demonstration.last().substring(2, 4)
            val position = ChessRules(lesson.fen)
            position.play(fork)
            for (reply in position.legalMoves()) {
                val after = position.copy()
                after.play(reply)
                assertTrue("${lesson.id}: counterplay $reply prevents $capture", capture in after.legalMoves())
                val target = after.piece(capture.substring(2, 4))
                assertTrue("${lesson.id}: target escaped after $reply", target.pieceType in listOf(PieceType.QUEEN, PieceType.ROOK))
            }
        }
    }
}
