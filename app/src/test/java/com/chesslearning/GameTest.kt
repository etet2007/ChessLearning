package com.chesslearning

import com.chesslearning.game.*
import com.github.bhlangonijr.chesslib.Side
import org.junit.Assert.*
import org.junit.Test

class GameTest {
    @Test fun blackPlayerSeesReversedWdlAndEvaluation() {
        val a = UciAnalysis.parse("info depth 12 score cp 180 wdl 650 300 50 nodes 123 pv e2e4 e7e5", Side.WHITE, Side.BLACK)!!
        assertEquals(-180, a.centipawns)
        assertEquals(Wdl(50, 300, 650), a.wdl)
        assertEquals("e2e4", a.bestMove)
        assertNull(UciAnalysis.parse("info depth 13 score cp 200 lowerbound pv e2e4", Side.WHITE, Side.BLACK))
        assertNull(UciAnalysis.parse("info depth 13 multipv 2 score cp 20 pv d2d4", Side.WHITE, Side.WHITE))
    }
    @Test fun missingWdlIsNotInventedAndMateKeepsPlayerPerspective() {
        val a = UciAnalysis.parse("info depth 8 score mate -2 pv h8g8", Side.BLACK, Side.WHITE)!!
        assertEquals(2, a.mateIn)
        assertNull(a.wdl)
    }
    @Test fun legalTurnUndoAndReplayPreserveLivePosition() {
        val game = GameSession(Side.WHITE)
        assertFalse(game.play("e2e5"))
        assertTrue(game.play("e2e4")); assertTrue(game.play("e7e5"))
        val live = game.rules.fen
        assertEquals(GameSession.START_FEN, game.positionAt(0).fen)
        assertEquals(live, game.rules.fen)
        assertTrue(game.undo())
        assertEquals(GameSession.START_FEN, game.rules.fen)
        assertTrue(game.moves.isEmpty())
        val black = GameSession(Side.BLACK)
        black.play("e2e4"); black.play("e7e5"); black.play("g1f3")
        assertTrue(black.undo())
        assertEquals(listOf("e2e4"), black.moves)
        assertEquals(Side.BLACK, black.rules.board.sideToMove)
        assertFalse(black.undo())
    }
    @Test fun mateAndThreefoldRepetitionEndGame() {
        val mate = GameSession(Side.WHITE)
        listOf("f2f3", "e7e5", "g2g4", "d8h4").forEach { assertTrue(mate.play(it)) }
        assertEquals(GameResult.LOST, mate.result)
        assertFalse(mate.play("a2a3"))
        val draw = GameSession(Side.WHITE)
        repeat(2) { listOf("g1f3", "g8f6", "f3g1", "f6g8").forEach { assertTrue(draw.play(it)) } }
        assertEquals(GameResult.DRAW, draw.result)
        assertTrue(draw.undo()); assertEquals(GameResult.ACTIVE, draw.result)
    }
    @Test fun savedGameRetainsMovesSideAndRepetition() {
        val game = GameSession(Side.BLACK, Difficulty.PRACTICE)
        listOf("e2e4", "e7e5", "g1f3").forEach { game.play(it) }
        val restored = GameSession.restore(game.serialize())!!
        assertEquals(Side.BLACK, restored.learner)
        assertEquals(Difficulty.PRACTICE, restored.difficulty)
        assertEquals(game.rules.fen, restored.rules.fen)
        assertEquals(game.positionCommand(), restored.positionCommand())
        assertNull(GameSession.restore("broken"))
        assertNull(GameSession.restore("WHITE|PRACTICE|e2e5"))
    }
}
