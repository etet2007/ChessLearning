package com.chesslearning

import com.chesslearning.chess.ChessRules
import com.chesslearning.endgame.*
import com.github.bhlangonijr.chesslib.Side
import org.junit.Assert.*
import org.junit.Test

class EndgameTest {
    @Test fun acceptsDifferentLegalRoutesRatherThanOneScript() {
        assertTrue(EndgameSession(Endgames.all[0]).play("e7e6"))
        assertTrue(EndgameSession(Endgames.all[0]).play("f6f5"))
    }
    @Test fun successfulMateAndStalemateHaveDifferentResults() {
        val win = EndgameSession(Endgames.all[0])
        assertTrue(win.play("e7g7"))
        assertEquals(EndgameResult.SUCCESS, win.result)
        val stalemate = Endgame("draw", "test", "7k/4Q3/6K1/8/8/8/8/8 w - - 0 1", EndgameGoal.MATE, emptyList())
        val draw = EndgameSession(stalemate)
        assertTrue(draw.play("e7f7"))
        assertEquals(EndgameResult.DRAW, draw.result)
    }
    @Test fun rookStartingPositionCanActuallyBeWon() {
        val session = EndgameSession(Endgames.all[1])
        assertTrue(session.play("b7b8"))
        assertEquals(EndgameResult.SUCCESS, session.result)
        session.restart()
        assertEquals(EndgameResult.ACTIVE, session.result)
        assertEquals(Endgames.all[1].fen, session.rules.fen)
    }
    @Test fun promotionChoiceEndsPawnExercise() {
        for (promotion in listOf("q", "r", "b", "n")) {
            val session = EndgameSession(Endgames.all[2])
            assertTrue(session.play("d6d7"))
            assertTrue(session.play("g8h8"))
            assertTrue(session.play("d7d8$promotion"))
            assertEquals(EndgameResult.SUCCESS, session.result)
        }
    }
    @Test fun opponentReturnsALegalMoveWithoutMutatingPosition() {
        val rules = ChessRules(Endgames.all[0].fen)
        rules.play("e7e6")
        val before = rules.fen
        val move = EndgameOpponent.choose(before, Side.WHITE)
        assertNotNull(move)
        assertTrue(move in rules.legalMoves())
        assertEquals(before, rules.fen)
    }
}
