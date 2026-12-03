package com.chesslearning

import com.chesslearning.game.StockfishEngine
import com.github.bhlangonijr.chesslib.Side
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class StockfishEngineTest {
    @Test fun hintUsesFinalBestmoveWhenItDiffersFromLastPrincipalVariation() {
        val result = searchWithFinalMove("d2d4")
        assertEquals("d2d4", result.move)
        assertEquals(result.move, result.analysis?.bestMove)
        assertEquals(12, result.analysis?.depth)
    }

    @Test fun missingFinalMoveDoesNotExposeAnIntermediateHint() {
        val result = searchWithFinalMove("(none)")
        assertNull(result.move)
        assertNull(result.analysis?.bestMove)
    }

    private fun searchWithFinalMove(move: String): com.chesslearning.game.EngineResult {
        val executable = File.createTempFile("uci-test-", ".sh")
        try {
            executable.writeText("""
                #!/bin/sh
                while IFS= read -r command; do
                    case "${'$'}command" in
                        uci) echo uciok ;;
                        isready) echo readyok ;;
                        go*)
                            echo 'info depth 12 score cp 30 wdl 100 850 50 pv e2e4 e7e5'
                            echo 'bestmove $move'
                            ;;
                        quit) exit 0 ;;
                    esac
                done
            """.trimIndent() + "\n")
            check(executable.setExecutable(true))
            return StockfishEngine(executable).search("position startpos", Side.WHITE, Side.WHITE)
        } finally {
            executable.delete()
        }
    }
}
